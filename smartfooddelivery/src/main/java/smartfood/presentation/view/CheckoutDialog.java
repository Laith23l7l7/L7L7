package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;

import smartfood.domain.OrderItem;
import smartfood.domain.OrderType;
import smartfood.domain.Restaurant;
import smartfood.presentation.model.AppSettings;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.CartModel;
import smartfood.presentation.model.CheckoutRequest;
import smartfood.presentation.model.Money;
import smartfood.presentation.model.OrderRecord;
import smartfood.presentation.model.PriceLine;
import smartfood.presentation.model.PriceQuote;
import smartfood.presentation.ui.Clickable;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.PromptTextField;
import smartfood.presentation.ui.RoundedPanel;
import smartfood.presentation.ui.Stack;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Ui;

/**
 * Checkout with a live price: every change asks {@link smartfood.presentation.model.CheckoutService}
 * for a quote calculated by the domain classes.
 */
public class CheckoutDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final Session session;
    private final AppStore store;
    private final CartModel cart;
    private final Restaurant restaurant;

    private OrderType type = OrderType.STANDARD;
    private final RoundedPanel[] typeCards = new RoundedPanel[OrderType.values().length];
    private final JSpinner timeSpinner = new JSpinner(new SpinnerDateModel());
    private final JPanel timeRow = Ui.transparent(new BorderLayout(10, 0));
    private final PromptTextField address = new PromptTextField("Street and building, e.g. Faisal St 12", 24);
    private final JComboBox<String> zone = new JComboBox<>();
    private final JLabel zoneStatus = Ui.muted(" ");
    private final JSlider distance = new JSlider(1, 60, 6);
    private final JLabel distanceLabel = Ui.label("", Theme.bold(13), Theme.TEXT);
    private final PromptTextField promo = new PromptTextField("Promo code", 12);
    private final JLabel promoStatus = Ui.muted(" ");
    private final JCheckBox payNow = new JCheckBox("Pay in cash now (otherwise pay on delivery)");
    private String appliedPromo = "";

    private final Stack summary = new Stack(4);
    private final JLabel total = Ui.label("", Theme.bold(24), Theme.TEXT);
    private final JLabel error = Ui.label(" ", Theme.bold(12), Theme.DANGER);
    private final FlatButton place = new FlatButton("Place order", FlatButton.Style.PRIMARY).large();
    private OrderRecord placed;

    public CheckoutDialog(Session session) {
        super(session.frame(), "Checkout", ModalityType.APPLICATION_MODAL);
        this.session = session;
        this.store = session.store();
        this.cart = store.cartFor(session.user());
        this.restaurant = cart.getRestaurant();

        JPanel root = new JPanel(new BorderLayout(18, 0));
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        root.add(Ui.scroll(createForm()), BorderLayout.CENTER);
        root.add(createSummary(), BorderLayout.EAST);
        setContentPane(root);
        getRootPane().setDefaultButton(place);

        setSize(1040, 720);
        setLocationRelativeTo(session.frame());
        update();
    }

    public OrderRecord getPlacedOrder() {
        return placed;
    }

    // ------------------------------------------------------------- form

    private Stack createForm() {
        Stack form = new Stack(14);
        form.block(Ui.pageHeader("Checkout", "Ordering from " + restaurant.getName()));

        JPanel types = Ui.transparent(new GridLayout(1, 3, 10, 0));
        String[][] texts = {
            {"Standard", "Regular delivery as soon as possible"},
            {"Express", "Priority handling, fixed " + Money.format(5) + " fee"},
            {"Scheduled", "Choose when the food should arrive"}};
        for (OrderType t : OrderType.values()) {
            RoundedPanel card = new RoundedPanel(new BorderLayout(0, 4)).padding(12, 14, 12, 14);
            card.add(Ui.label(texts[t.ordinal()][0], Theme.bold(14), Theme.TEXT), BorderLayout.NORTH);
            card.add(Ui.wrapped(texts[t.ordinal()][1], 150, Theme.regular(12), Theme.MUTED), BorderLayout.CENTER);
            Clickable.install(card, () -> selectType(t), Theme.PRIMARY, Theme.BORDER);
            typeCards[t.ordinal()] = card;
            types.add(card);
        }

        Calendar inOneHour = Calendar.getInstance();
        inOneHour.add(Calendar.MINUTE, 90);
        timeSpinner.setValue(inOneHour.getTime());
        timeSpinner.setEditor(new JSpinner.DateEditor(timeSpinner, "EEE d MMM, HH:mm"));
        timeSpinner.addChangeListener(e -> update());
        timeRow.add(Ui.label("Deliver at", Theme.regular(13), Theme.MUTED), BorderLayout.WEST);
        timeRow.add(timeSpinner, BorderLayout.CENTER);
        Stack typeBody = new Stack(10);
        typeBody.block(types);
        typeBody.block(timeRow);
        form.block(Ui.card("1. How should we deliver?", typeBody));

        for (String z : store.getSettings().getDeliveryZones()) {
            zone.addItem(z);
        }
        zone.setSelectedItem(restaurant.getDeliveryZone());
        zone.addActionListener(e -> update());
        address.onEdit(this::update);
        distance.setOpaque(false);
        distance.addChangeListener(e -> update());
        JPanel distanceRow = Ui.transparent(new BorderLayout(10, 0));
        distanceRow.add(distance, BorderLayout.CENTER);
        distanceRow.add(distanceLabel, BorderLayout.EAST);
        form.block(Ui.card("2. Where to?", new Ui.Form()
                .add("Address", address)
                .add("Zone", zone)
                .full(zoneStatus)
                .add("Distance", distanceRow)
                .full(Ui.muted("Bicycles deliver up to 5 km, motorcycles 25 km and electric vehicles 30 km."))
                .build()));

        FlatButton apply = new FlatButton("Apply", FlatButton.Style.SECONDARY);
        apply.addActionListener(e -> {
            appliedPromo = promo.getText().trim();
            update();
        });
        FlatButton removePromo = new FlatButton("Remove", FlatButton.Style.GHOST).small();
        removePromo.addActionListener(e -> {
            appliedPromo = "";
            promo.setText("");
            update();
        });
        JPanel promoRow = Ui.row(8, promo, apply, removePromo);
        Stack promoBody = new Stack(6);
        promoBody.block(promoRow);
        promoBody.block(promoStatus);
        promoBody.block(Ui.muted("Try WELCOME10 or STUDENT20."));
        form.block(Ui.card("3. Discounts", promoBody));

        payNow.setOpaque(false);
        Stack payBody = new Stack(6);
        payBody.block(Ui.muted("Payment is in cash. You can pay now or when the driver arrives."));
        payBody.block(payNow);
        form.block(Ui.card("4. Payment", payBody));

        selectType(OrderType.STANDARD);
        return form;
    }

    private void selectType(OrderType selectedType) {
        type = selectedType;
        for (OrderType t : OrderType.values()) {
            boolean on = t == selectedType;
            typeCards[t.ordinal()].fill(on ? Theme.PRIMARY_SOFT : Theme.SURFACE)
                    .borderColor(on ? Theme.PRIMARY : Theme.BORDER).borderWidth(on ? 2 : 1);
        }
        timeRow.setVisible(selectedType == OrderType.SCHEDULED);
        update();
    }

    // ---------------------------------------------------------- summary

    private RoundedPanel createSummary() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12));
        card.setPreferredSize(new Dimension(360, 100));
        card.add(Ui.title("Order summary", 17), BorderLayout.NORTH);
        card.add(Ui.scroll(summary), BorderLayout.CENTER);

        Stack bottom = new Stack(8);
        bottom.block(Ui.separator());
        JPanel totalRow = Ui.transparent(new BorderLayout());
        totalRow.add(Ui.label("Total", Theme.bold(15), Theme.TEXT), BorderLayout.WEST);
        totalRow.add(total, BorderLayout.EAST);
        bottom.block(totalRow);
        bottom.block(error);
        place.addActionListener(e -> placeOrder());
        bottom.block(place);
        FlatButton back = new FlatButton("Back to menu", FlatButton.Style.GHOST);
        back.addActionListener(e -> dispose());
        bottom.block(back);
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    private CheckoutRequest buildRequest() {
        Date date = (Date) timeSpinner.getValue();
        return CheckoutRequest.fromCart(session.user(), cart)
                .setType(type)
                .setAddress(address.getText())
                .setZone((String) zone.getSelectedItem())
                .setDistanceKm(distance.getValue() / 2.0)
                .setScheduledTime(date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime())
                .setPromoCode(appliedPromo);
    }

    private void update() {
        if (typeCards[OrderType.values().length - 1] == null) {
            return;
        }
        double km = distance.getValue() / 2.0;
        distanceLabel.setText(String.format(Locale.US, "%.1f km", km));

        String chosenZone = (String) zone.getSelectedItem();
        boolean zoneOk = chosenZone != null && chosenZone.equalsIgnoreCase(restaurant.getDeliveryZone());
        zoneStatus.setForeground(zoneOk ? Theme.SUCCESS : Theme.DANGER);
        zoneStatus.setText(zoneOk ? "\u221A " + restaurant.getName() + " delivers to " + chosenZone
                : "\u00D7 " + restaurant.getName() + " delivers only to " + restaurant.getDeliveryZone());

        AppSettings settings = store.getSettings();
        if (appliedPromo.isEmpty()) {
            promoStatus.setText(" ");
        } else if (settings.findPromo(appliedPromo) == null) {
            promoStatus.setForeground(Theme.DANGER);
            promoStatus.setText("\u00D7 " + AppSettings.normalizeCode(appliedPromo) + " is not a valid code");
        } else {
            promoStatus.setForeground(Theme.SUCCESS);
            promoStatus.setText("\u221A " + AppSettings.normalizeCode(appliedPromo) + " gives "
                    + Math.round(settings.findPromo(appliedPromo) * 100) + "% off");
        }

        CheckoutRequest request = buildRequest();
        PriceQuote quote = store.getCheckout().quote(request, LocalDateTime.now());
        renderSummary(request, quote);
    }

    private void renderSummary(CheckoutRequest request, PriceQuote quote) {
        summary.removeAll();
        summary.block(Ui.muted(restaurant.getName().toUpperCase(Locale.ROOT)));
        for (OrderItem item : request.getItems()) {
            summary.block(Ui.keyValue(item.getQuantity() + " \u00D7 " + item.getMenuItem().getMeal().getName(),
                    Money.format(item.calculateSubtotal())));
        }
        summary.block(Ui.separator());
        summary.block(Ui.keyValue("Food", Money.format(quote.getFood())));
        if (quote.isValid()) {
            summary.block(Ui.keyValue(String.format(Locale.US, "Delivery (%.1f km \u00D7 %s)",
                    request.getDistanceKm(), Money.format(store.getSettings().getDeliveryRatePerKm())),
                    Money.format(quote.getDeliveryFee())));
            if (quote.getTypeFee() > 0) {
                summary.block(Ui.keyValue("Express fee", Money.format(quote.getTypeFee())));
            }
            for (PriceLine line : quote.getAdjustments()) {
                Color color = line.getAmount() < 0 ? Theme.SUCCESS : Theme.DANGER;
                summary.block(Ui.keyValue(line.getLabel(), Money.signed(line.getAmount()), Theme.bold(13), color));
            }
        }
        for (String note : quote.getNotes()) {
            summary.block(Ui.label("\u2022 " + note, Theme.regular(12), Theme.INFO));
        }
        summary.revalidate();
        summary.repaint();

        total.setText(quote.isValid() ? Money.format(quote.getTotal()) : "\u2014");
        error.setText(quote.isValid() ? " " : quote.getError());
        place.setEnabled(quote.isValid());
        place.setText(quote.isValid() ? "Place order \u00B7 " + Money.format(quote.getTotal()) : "Place order");
    }

    private void placeOrder() {
        try {
            placed = store.getCheckout().place(buildRequest(), LocalDateTime.now());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Ui.error(this, ex.getMessage());
            return;
        }
        cart.clear();
        store.fireChanged();
        if (payNow.isSelected()) {
            new PaymentDialog(this, session, placed).setVisible(true);
        }
        dispose();
    }
}
