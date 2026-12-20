package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;

import smartfood.domain.Driver;
import smartfood.domain.Order;
import smartfood.domain.OrderItem;
import smartfood.domain.OrderStatus;
import smartfood.domain.OrderType;
import smartfood.domain.Payment;
import smartfood.domain.PaymentStatus;
import smartfood.presentation.model.AppNotification;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.DriverEligibility;
import smartfood.presentation.model.Money;
import smartfood.presentation.model.OrderRecord;
import smartfood.presentation.model.OrderSimulator;
import smartfood.presentation.model.PriceLine;
import smartfood.presentation.model.PricingPlan;
import smartfood.presentation.model.RecipientType;
import smartfood.presentation.model.StatusText;
import smartfood.presentation.ui.Avatar;
import smartfood.presentation.ui.Badge;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.Refreshable;
import smartfood.presentation.ui.RoundedPanel;
import smartfood.presentation.ui.Stack;
import smartfood.presentation.ui.StatusStepper;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Ui;

/**
 * Everything about one order: progress, items, price, driver, payment and the
 * notifications it produced. Administrators also get workflow and pricing controls.
 */
public class OrderDetailsView extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final Session session;
    private final AppStore store;
    private final boolean adminMode;
    private final Stack stack = new Stack(14);
    private OrderRecord record;
    private String signature = "";

    public OrderDetailsView(Session session, boolean adminMode) {
        super(new BorderLayout());
        setOpaque(false);
        this.session = session;
        this.store = session.store();
        this.adminMode = adminMode;
        add(Ui.scroll(stack));
        showEmpty();
    }

    public void setRecord(OrderRecord record) {
        this.record = record;
        this.signature = "";
        refresh();
    }

    public OrderRecord getRecord() {
        return record;
    }

    private void showEmpty() {
        stack.removeAll();
        stack.block(Ui.emptyState("No order selected", "Choose an order to see its details"));
        stack.revalidate();
        stack.repaint();
    }

    private String computeSignature() {
        Order o = record.getOrder();
        return o.getStatus() + "|" + o.getAssignedDriver() + "|" + o.getTotal() + "|" + o.getDeliveryDistanceKm()
                + "|" + record.getReceipts().size() + "|" + store.getNotifications().forOrder(record.getId()).size()
                + "|" + record.getPricingPlan().getSteps().size();
    }

    @Override
    public void refresh() {
        if (record == null) {
            showEmpty();
            return;
        }
        String now = computeSignature();
        if (now.equals(signature)) {
            return;
        }
        signature = now;
        stack.removeAll();
        stack.block(headerCard());
        stack.block(progressCard());
        JPanel columns = Ui.transparent(new GridLayout(1, 2, 14, 0));
        columns.add(priceCard());
        Stack right = new Stack(14);
        right.block(deliveryCard());
        right.block(paymentCard());
        columns.add(right);
        stack.block(columns);
        if (adminMode && record.isActive()) {
            stack.block(manageCard());
        }
        stack.block(timelineCard());
        stack.revalidate();
        stack.repaint();
    }

    // ----------------------------------------------------------------- cards

    private RoundedPanel headerCard() {
        Order order = record.getOrder();
        RoundedPanel card = new RoundedPanel(new BorderLayout(14, 6));
        JPanel left = Ui.transparent(new BorderLayout(0, 4));
        left.add(Ui.row(8, Ui.title("Order #" + record.getId(), 20), Badge.type(order.getOrderType()),
                Badge.status(order.getStatus())), BorderLayout.NORTH);
        String line = "Placed " + Theme.time(record.getPlacedAt()) + "  \u00B7  " + record.getRestaurant().getName();
        if (adminMode) {
            line += "  \u00B7  " + record.getCustomer().getName();
        }
        left.add(Ui.muted(line), BorderLayout.CENTER);
        if (record.getScheduledTime() != null) {
            left.add(Ui.label("Scheduled for " + Theme.time(record.getScheduledTime()), Theme.bold(12), Theme.VIOLET),
                    BorderLayout.SOUTH);
        }
        card.add(left, BorderLayout.CENTER);

        JPanel right = Ui.transparent(new BorderLayout(0, 6));
        JPanel totalBox = Ui.transparent(new BorderLayout());
        totalBox.add(Ui.label("Total", Theme.regular(12), Theme.MUTED), BorderLayout.NORTH);
        totalBox.add(Ui.label(Money.format(order.getTotal()), Theme.bold(22), Theme.TEXT), BorderLayout.CENTER);
        right.add(totalBox, BorderLayout.NORTH);
        if (!adminMode) {
            List<FlatButton> actions = new ArrayList<>();
            if (order.getStatus() == OrderStatus.PENDING) {
                FlatButton cancel = new FlatButton("Cancel order", FlatButton.Style.DANGER).small();
                cancel.addActionListener(e -> cancelOrder());
                actions.add(cancel);
            }
            if (!record.isPaid() && order.getStatus() != OrderStatus.CANCELLED) {
                FlatButton pay = new FlatButton("Pay cash", FlatButton.Style.PRIMARY).small();
                pay.addActionListener(e -> openPayment());
                actions.add(pay);
            }
            right.add(Ui.rightRow(6, actions.toArray(new FlatButton[0])), BorderLayout.SOUTH);
        }
        card.add(right, BorderLayout.EAST);
        return card;
    }

    private RoundedPanel progressCard() {
        StatusStepper stepper = new StatusStepper();
        stepper.setStatus(record.getStatus());
        Stack body = new Stack(8);
        body.block(stepper);
        body.block(Ui.label(statusHint(), Theme.regular(13), Theme.MUTED));
        return Ui.card("Progress", body);
    }

    private String statusHint() {
        Order order = record.getOrder();
        Driver driver = order.getAssignedDriver();
        switch (order.getStatus()) {
            case PENDING:
                return "Waiting for " + record.getRestaurant().getName() + " to confirm the order.";
            case CONFIRMED:
                return record.getScheduledTime() != null
                        ? "Confirmed. The kitchen starts " + OrderSimulator.SCHEDULED_PREP_MINUTES
                                + " minutes before the delivery time."
                        : "The restaurant accepted the order and will start cooking soon.";
            case PREPARING:
                return "The kitchen is preparing the food.";
            case READY:
                if (driver == null) {
                    boolean anyone = !DriverEligibility.eligibleDrivers(store.getDrivers(), order).isEmpty();
                    return anyone ? "Ready for pickup, waiting for a driver to be assigned."
                            : "Ready for pickup, but no eligible driver is free right now.";
                }
                return "Ready. " + driver.getName() + " is picking it up.";
            case OUT_FOR_DELIVERY:
                return (driver == null ? "The order" : driver.getName()) + " is on the way to " + record.getAddress() + ".";
            case DELIVERED:
                return "Delivered. Enjoy your meal!";
            default:
                return "This order was cancelled.";
        }
    }

    private RoundedPanel priceCard() {
        Stack body = new Stack(2);
        for (OrderItem item : record.getOrder().getItems()) {
            body.block(Ui.keyValue(item.getQuantity() + " \u00D7 " + item.getMenuItem().getMeal().getName(),
                    Money.format(item.calculateSubtotal())));
        }
        body.block(Ui.separator());
        body.block(Ui.keyValue("Food", Money.format(record.getFoodTotal())));
        body.block(Ui.keyValue(String.format(Locale.US, "Delivery (%.1f km)", record.getOrder().getDeliveryDistanceKm()),
                Money.format(record.getOrder().getDeliveryCost())));
        if (record.getTypeFee() > 0) {
            body.block(Ui.keyValue("Express fee", Money.format(record.getTypeFee())));
        }
        for (PriceLine line : record.getAdjustments()) {
            body.block(Ui.keyValue(line.getLabel(), Money.signed(line.getAmount()), Theme.bold(13),
                    line.getAmount() < 0 ? Theme.SUCCESS : Theme.DANGER));
        }
        body.block(Ui.separator());
        body.block(Ui.keyValue("Total", Money.format(record.getOrder().getTotal()), Theme.bold(15), Theme.TEXT));
        return Ui.card("Items & price", body);
    }

    private RoundedPanel deliveryCard() {
        Stack body = new Stack(8);
        body.block(Ui.keyValue("Address", record.getAddress().isEmpty() ? "-" : record.getAddress()));
        body.block(Ui.keyValue("Zone", record.getZone() == null || record.getZone().isEmpty() ? "-" : record.getZone()));
        Driver driver = record.getOrder().getAssignedDriver();
        JPanel driverRow = Ui.transparent(new BorderLayout(10, 0));
        if (driver == null) {
            driverRow.add(Ui.muted("No driver assigned yet"), BorderLayout.CENTER);
        } else {
            driverRow.add(new Avatar(driver.getName(), Theme.driverTypeColor(driver.getDriverType()), 36, false),
                    BorderLayout.WEST);
            JPanel texts = Ui.transparent(new BorderLayout());
            texts.add(Ui.label(driver.getName(), Theme.bold(13), Theme.TEXT), BorderLayout.NORTH);
            texts.add(Ui.muted(String.format(Locale.US, "%s \u00B7 %.0f km/h \u00B7 %s",
                    StatusText.of(driver.getDriverType()), driver.getSpeed(), DriverEligibility.describeLimit(driver))),
                    BorderLayout.CENTER);
            driverRow.add(texts, BorderLayout.CENTER);
        }
        body.block(Ui.separator());
        body.block(driverRow);
        return Ui.card("Delivery", body);
    }

    private RoundedPanel paymentCard() {
        Stack body = new Stack(6);
        Payment paid = record.getOrder().getCompletedPayment();
        if (paid != null) {
            body.block(Ui.row(8, new Badge("Paid", Theme.SUCCESS), Ui.muted("Cash, price locked")));
            body.block(Ui.keyValue("Received", Money.format(paid.getAmountReceived())));
            body.block(Ui.keyValue("Change", Money.format(paid.getChangeDue())));
        } else if (record.getStatus() == OrderStatus.CANCELLED) {
            body.block(Ui.row(8, new Badge("Not charged", Theme.MUTED)));
        } else {
            body.block(Ui.row(8, new Badge("Unpaid", Theme.WARNING), Ui.muted("Cash on delivery")));
        }
        int failed = 0;
        for (Payment p : record.getReceipts()) {
            if (p.getStatus() == PaymentStatus.FAILED) {
                failed++;
            }
        }
        if (failed > 0) {
            body.block(Ui.label(failed + " failed attempt" + (failed > 1 ? "s" : "") + " (not enough cash)",
                    Theme.regular(12), Theme.DANGER));
        }
        return Ui.card("Payment", body);
    }

    private RoundedPanel manageCard() {
        Order order = record.getOrder();
        Stack body = new Stack(12);

        List<FlatButton> flow = new ArrayList<>();
        String next = AppStore.nextActionLabel(order.getStatus());
        if (next != null) {
            FlatButton advance = new FlatButton(next, FlatButton.Style.PRIMARY);
            advance.addActionListener(e -> Ui.attempt(this, () -> store.advance(record)));
            flow.add(advance);
        }
        if (order.getStatus() == OrderStatus.PENDING) {
            FlatButton cancel = new FlatButton("Cancel", FlatButton.Style.DANGER);
            cancel.addActionListener(e -> cancelOrder());
            flow.add(cancel);
        }
        if (order.getAssignedDriver() == null) {
            FlatButton assign = new FlatButton("Assign driver...", FlatButton.Style.SECONDARY);
            assign.addActionListener(e -> new DispatchDialog(window(), session, record).setVisible(true));
            flow.add(assign);
        }
        if (!record.isPaid()) {
            FlatButton pay = new FlatButton("Collect cash...", FlatButton.Style.SECONDARY);
            pay.addActionListener(e -> openPayment());
            flow.add(pay);
        }
        body.block(Ui.label("Workflow", Theme.bold(12), Theme.MUTED));
        body.block(Ui.row(8, flow.toArray(new FlatButton[0])));

        if (record.isPriceEditable()) {
            body.block(Ui.separator());
            body.block(Ui.label("Adjust price", Theme.bold(12), Theme.MUTED));
            boolean hasDriver = order.getAssignedDriver() != null;
            JSpinner km = new JSpinner(new SpinnerNumberModel(order.getDeliveryDistanceKm(), 0.0, 100.0, 0.5));
            km.setEnabled(!hasDriver);
            FlatButton updateFee = new FlatButton("Update delivery fee", FlatButton.Style.SECONDARY).small();
            updateFee.setEnabled(!hasDriver);
            updateFee.addActionListener(e -> Ui.attempt(this,
                    () -> store.updateDeliveryDistance(record, ((Number) km.getValue()).doubleValue())));
            body.block(Ui.row(8, Ui.text("Distance (km)"), km, updateFee,
                    Ui.muted(hasDriver ? "Locked: a driver is assigned" : "Rate " + Money.format(
                            store.getSettings().getDeliveryRatePerKm()) + " per km")));

            PricingPlan plan = record.getPricingPlan();
            double multiplier = store.getSettings().getPeakMultiplier();
            JCheckBox peak = new JCheckBox("Peak pricing (x" + multiplier + ")",
                    plan.valueOf(PricingPlan.Kind.PEAK, 1.0) > 1.0);
            peak.setOpaque(false);
            JSpinner discount = new JSpinner(new SpinnerNumberModel(
                    (int) Math.round(plan.valueOf(PricingPlan.Kind.DISCOUNT, 0) * 100), 0, 100, 5));
            FlatButton apply = new FlatButton("Apply pricing", FlatButton.Style.SECONDARY).small();
            apply.addActionListener(e -> Ui.attempt(this, () -> {
                double surcharge = order.getOrderType() == OrderType.EXPRESS
                        ? store.getSettings().getExpressSurchargeRate() : 0;
                store.applyPricingPlan(record, PricingPlan.custom(peak.isSelected() ? multiplier : 1.0, surcharge,
                        ((Number) discount.getValue()).intValue() / 100.0, null));
            }));
            body.block(Ui.row(8, peak, Ui.text("Discount %"), discount, apply));
        } else if (record.isPaid()) {
            body.block(Ui.muted("The price is locked because the order is paid."));
        }
        return Ui.card("Manage order", body);
    }

    private RoundedPanel timelineCard() {
        Stack body = new Stack(8);
        List<AppNotification> events = new ArrayList<>(store.getNotifications().forOrder(record.getId()));
        Collections.reverse(events);
        if (events.isEmpty()) {
            body.block(Ui.muted("No updates yet"));
        }
        for (AppNotification n : events) {
            if (!adminMode && !store.getNotifications().isVisibleTo(n, session.user(), id -> store.owns(session.user(), id))) {
                continue;
            }
            JPanel row = Ui.transparent(new BorderLayout(10, 0));
            row.add(Ui.label(Theme.clock(n.getTime()), Theme.regular(12), Theme.FAINT), BorderLayout.WEST);
            row.add(Ui.wrapped(n.getMessage(), 520, Theme.regular(13), Theme.TEXT), BorderLayout.CENTER);
            Color color = Theme.recipientColor(n.getRecipientType());
            if (n.getRecipientType() != RecipientType.SYSTEM || adminMode) {
                row.add(new Badge(n.getRecipientType() == RecipientType.SYSTEM ? "Status"
                        : "To " + n.getRecipientType().getLabel().toLowerCase(Locale.ROOT), color), BorderLayout.EAST);
            }
            body.block(row);
        }
        return Ui.card("Timeline", body);
    }

    // --------------------------------------------------------------- actions

    private Window window() {
        return SwingUtilities.getWindowAncestor(this);
    }

    private void cancelOrder() {
        if (Ui.confirm(this, "Cancel order", "Cancel order #" + record.getId() + "? This cannot be undone.")) {
            Ui.attempt(this, () -> store.cancel(record));
        }
    }

    private void openPayment() {
        new PaymentDialog(window(), session, record).setVisible(true);
        refresh();
    }
}
