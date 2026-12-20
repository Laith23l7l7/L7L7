package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import smartfood.domain.Restaurant;
import smartfood.domain.RestaurantMenuItem;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.CartModel;
import smartfood.presentation.model.Money;
import smartfood.presentation.ui.Avatar;
import smartfood.presentation.ui.Badge;
import smartfood.presentation.ui.Clickable;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.PromptTextField;
import smartfood.presentation.ui.QuantityStepper;
import smartfood.presentation.ui.Refreshable;
import smartfood.presentation.ui.RoundedPanel;
import smartfood.presentation.ui.Stack;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Toast;
import smartfood.presentation.ui.Ui;
import smartfood.presentation.ui.WrapLayout;
import smartfood.service.MenuService;
import smartfood.service.RestaurantService;

/** Restaurants, their menus and the cart side by side. */
public class BrowsePanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final Session session;
    private final AppStore store;
    private final CartModel cart;
    private final RestaurantService restaurantService = new RestaurantService();
    private final MenuService menuService = new MenuService();

    private final PromptTextField search = new PromptTextField("Search restaurants or dishes...", 28);
    private final JCheckBox showClosed = new JCheckBox("Show closed restaurants");
    private final Stack restaurantList = new Stack(8);
    private final JPanel menuHeader = Ui.transparent(new BorderLayout());
    private final JPanel menuGrid = Ui.transparent(new WrapLayout(FlowLayout.LEFT, 12, 12));
    private final CartPanel cartPanel;
    private Restaurant selected;
    private String signature = "";

    public BrowsePanel(Session session) {
        super(new BorderLayout(16, 14));
        setOpaque(false);
        this.session = session;
        this.store = session.store();
        this.cart = store.cartFor(session.user());
        this.cartPanel = new CartPanel(session, this::openCheckout);

        search.onEdit(this::refresh);
        showClosed.setOpaque(false);
        showClosed.addActionListener(e -> refresh());
        JPanel toolbar = Ui.transparent(new BorderLayout(12, 0));
        toolbar.add(search, BorderLayout.WEST);
        toolbar.add(Ui.row(0, showClosed), BorderLayout.CENTER);
        add(toolbar, BorderLayout.NORTH);

        JPanel left = Ui.transparent(new BorderLayout(0, 8));
        left.setPreferredSize(new Dimension(280, 100));
        left.add(Ui.label("RESTAURANTS", Theme.bold(11), Theme.MUTED), BorderLayout.NORTH);
        left.add(Ui.scroll(restaurantList), BorderLayout.CENTER);
        add(left, BorderLayout.WEST);

        JPanel center = Ui.transparent(new BorderLayout(0, 10));
        center.add(menuHeader, BorderLayout.NORTH);
        menuGrid.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        center.add(Ui.scroll(menuGrid), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        cartPanel.setPreferredSize(new Dimension(330, 100));
        add(cartPanel, BorderLayout.EAST);
    }

    @Override
    public void refresh() {
        String now = computeSignature();
        if (!now.equals(signature)) {
            signature = now;
            rebuild();
        }
        cartPanel.refresh();
    }

    /** Changes whenever something visible on this page changes. */
    private String computeSignature() {
        StringBuilder sb = new StringBuilder(search.getText()).append('|').append(showClosed.isSelected());
        sb.append('|').append(selected == null ? 0 : selected.getId());
        for (Restaurant r : store.getRestaurants()) {
            sb.append('|').append(r.getId()).append(r.getName()).append(r.isOpen()).append(r.getDeliveryZone())
                    .append(r.getMinimumOrderValue());
            for (RestaurantMenuItem item : r.getMenuItems()) {
                sb.append(',').append(item.getId()).append(item.getMeal().getName()).append(item.getPrice())
                        .append(item.isAvailable()).append(cart.getQuantity(item));
            }
        }
        return sb.toString();
    }

    private void rebuild() {
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        List<Restaurant> visible = new ArrayList<>();
        for (Restaurant r : restaurantService.getOpenRestaurants(new ArrayList<>(store.getRestaurants()))) {
            if (matches(r, query)) {
                visible.add(r);
            }
        }
        if (showClosed.isSelected()) {
            for (Restaurant r : store.getRestaurants()) {
                if (!r.isOpen() && matches(r, query)) {
                    visible.add(r);
                }
            }
        }
        if (selected == null || !visible.contains(selected)) {
            selected = visible.isEmpty() ? null : visible.get(0);
            signature = computeSignature();
        }

        restaurantList.removeAll();
        for (Restaurant r : visible) {
            restaurantList.block(restaurantCard(r));
        }
        if (visible.isEmpty()) {
            restaurantList.block(Ui.emptyState("No restaurants found", "Try another search"));
        }
        restaurantList.revalidate();
        restaurantList.repaint();
        rebuildMenu(query);
    }

    private boolean matches(Restaurant r, String query) {
        if (query.isEmpty() || r.getName().toLowerCase(Locale.ROOT).contains(query)) {
            return true;
        }
        for (RestaurantMenuItem item : r.getMenuItems()) {
            if (itemMatches(item, query)) {
                return true;
            }
        }
        return false;
    }

    private static boolean itemMatches(RestaurantMenuItem item, String query) {
        return item.getMeal().getName().toLowerCase(Locale.ROOT).contains(query)
                || item.getMeal().getDescription().toLowerCase(Locale.ROOT).contains(query);
    }

    private RoundedPanel restaurantCard(Restaurant r) {
        boolean isSelected = r == selected;
        RoundedPanel card = new RoundedPanel(new BorderLayout(12, 0)).padding(12, 12, 12, 12);
        Color border = isSelected ? Theme.PRIMARY : Theme.BORDER;
        card.borderColor(border).borderWidth(isSelected ? 2 : 1);
        if (isSelected) {
            card.fill(Theme.PRIMARY_SOFT);
        }
        card.add(new Avatar(r.getName(), Theme.paletteColor(r.getId()), 44, true), BorderLayout.WEST);

        JPanel texts = Ui.transparent(new BorderLayout(0, 2));
        texts.add(Ui.label(r.getName(), Theme.bold(14), Theme.TEXT), BorderLayout.NORTH);
        texts.add(Ui.muted(r.getDeliveryZone() + "  \u00B7  Min " + Money.format(r.getMinimumOrderValue())),
                BorderLayout.CENTER);
        int available = menuService.getAvailableMenuItems(r).size();
        texts.add(Ui.muted(available + " dishes available"), BorderLayout.SOUTH);
        card.add(texts, BorderLayout.CENTER);

        Badge state = r.isOpen() ? new Badge("Open", Theme.SUCCESS) : new Badge("Closed", Theme.DANGER);
        JPanel badgeHolder = Ui.transparent(new BorderLayout());
        badgeHolder.add(state, BorderLayout.NORTH);
        card.add(badgeHolder, BorderLayout.EAST);

        Clickable.install(card, () -> {
            selected = r;
            refresh();
        }, Theme.PRIMARY, border);
        return card;
    }

    private void rebuildMenu(String query) {
        menuHeader.removeAll();
        menuGrid.removeAll();
        if (selected == null) {
            menuHeader.add(Ui.title("No restaurant selected", 18), BorderLayout.WEST);
            menuGrid.add(Ui.emptyState("Nothing to show", "Choose a restaurant on the left"));
        } else {
            JPanel texts = Ui.transparent(new BorderLayout(0, 2));
            JPanel titleRow = Ui.row(10, Ui.title(selected.getName(), 20),
                    selected.isOpen() ? new Badge("Open now", Theme.SUCCESS) : new Badge("Closed", Theme.DANGER));
            texts.add(titleRow, BorderLayout.NORTH);
            texts.add(Ui.muted("Delivers to " + selected.getDeliveryZone() + "  \u00B7  Minimum order "
                    + Money.format(selected.getMinimumOrderValue()) + " of food"), BorderLayout.CENTER);
            menuHeader.add(texts, BorderLayout.WEST);
            if (!selected.isOpen()) {
                RoundedPanel banner = new RoundedPanel(new BorderLayout()).fill(Theme.soft(Theme.DANGER))
                        .borderColor(null).padding(8, 12, 8, 12);
                banner.add(Ui.label("This restaurant is closed. You can look at the menu but cannot order.",
                        Theme.regular(12), Theme.DANGER.darker()));
                menuHeader.add(banner, BorderLayout.SOUTH);
            }

            boolean showAll = query.isEmpty() || selected.getName().toLowerCase(Locale.ROOT).contains(query);
            List<RestaurantMenuItem> items = new ArrayList<>(menuService.getAvailableMenuItems(selected));
            for (RestaurantMenuItem item : selected.getMenuItems()) {
                if (!item.isAvailable()) {
                    items.add(item);
                }
            }
            int shown = 0;
            for (RestaurantMenuItem item : items) {
                if (showAll || itemMatches(item, query)) {
                    menuGrid.add(menuCard(item));
                    shown++;
                }
            }
            if (shown == 0) {
                menuGrid.add(Ui.emptyState("No dishes match your search", "Clear the search to see the full menu"));
            }
        }
        menuHeader.revalidate();
        menuGrid.revalidate();
        menuGrid.repaint();
    }

    private RoundedPanel menuCard(RestaurantMenuItem item) {
        boolean orderable = item.isAvailable() && item.getRestaurant().isOpen();
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 8)).padding(14, 14, 12, 14);
        card.setPreferredSize(new Dimension(250, 178));
        if (!item.isAvailable()) {
            card.fill(new Color(0xFAFAFB));
        }

        JPanel top = Ui.transparent(new BorderLayout(6, 4));
        JLabel name = Ui.label(item.getMeal().getName(), Theme.bold(15), orderable ? Theme.TEXT : Theme.FAINT);
        top.add(name, BorderLayout.CENTER);
        if (!item.isAvailable()) {
            top.add(new Badge("Sold out", Theme.DANGER), BorderLayout.EAST);
        } else if (cart.getQuantity(item) > 0) {
            top.add(new Badge(cart.getQuantity(item) + " in cart", Theme.PRIMARY), BorderLayout.EAST);
        }
        top.add(Ui.wrapped(item.getMeal().getDescription(), 200, Theme.regular(12), Theme.MUTED), BorderLayout.SOUTH);
        card.add(top, BorderLayout.NORTH);

        card.add(Ui.label(Money.format(item.getPrice()), Theme.bold(17),
                orderable ? Theme.PRIMARY_DARK : Theme.FAINT), BorderLayout.CENTER);

        QuantityStepper quantity = new QuantityStepper(1, 1, 20);
        FlatButton add = new FlatButton("Add", FlatButton.Style.PRIMARY).small();
        quantity.setEnabled(orderable);
        add.setEnabled(orderable);
        add.addActionListener(e -> addToCart(item, quantity.getValue()));
        JPanel bottom = Ui.transparent(new BorderLayout());
        bottom.add(quantity, BorderLayout.WEST);
        bottom.add(add, BorderLayout.EAST);
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    private void addToCart(RestaurantMenuItem item, int quantity) {
        if (!cart.canAdd(item)) {
            boolean replace = Ui.confirm(this, "Start a new cart?",
                    "Your cart has items from " + cart.getRestaurant().getName() + ".\n"
                            + "An order can only contain dishes from one restaurant.\n\n"
                            + "Empty the cart and add " + item.getMeal().getName() + "?");
            if (!replace) {
                return;
            }
            cart.clear();
        }
        if (Ui.attempt(this, () -> cart.add(item, quantity))) {
            Toast.show(this, "Added to cart", quantity + " \u00D7 " + item.getMeal().getName(), Theme.PRIMARY);
            store.fireChanged();
        }
    }

    private void openCheckout() {
        CheckoutDialog dialog = new CheckoutDialog(session);
        dialog.setVisible(true);
        if (dialog.getPlacedOrder() != null) {
            session.frame().openOrder(dialog.getPlacedOrder().getId());
        }
    }
}
