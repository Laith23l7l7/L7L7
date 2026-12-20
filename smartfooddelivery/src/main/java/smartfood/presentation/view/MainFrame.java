package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

import smartfood.domain.user;
import smartfood.presentation.model.AppNotification;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.CartModel;
import smartfood.presentation.model.Money;
import smartfood.presentation.model.OrderRecord;
import smartfood.presentation.model.RecipientType;
import smartfood.presentation.ui.Avatar;
import smartfood.presentation.ui.Badge;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.NavButton;
import smartfood.presentation.ui.Refreshable;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Toast;
import smartfood.presentation.ui.Ui;

/** The application shell: sidebar navigation, page header, pages and status bar. */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    static final String BROWSE = "browse";
    static final String MY_ORDERS = "orders";
    static final String DASHBOARD = "dashboard";
    static final String BOARD = "board";
    static final String DISPATCH = "dispatch";
    static final String RESTAURANTS = "restaurants";
    static final String DRIVERS = "drivers";
    static final String USERS = "users";
    static final String SETTINGS = "settings";
    static final String NOTIFICATIONS = "notifications";

    private final Session session;
    private final AppStore store;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, JComponent> pages = new LinkedHashMap<>();
    private final Map<String, NavButton> nav = new LinkedHashMap<>();
    private final Map<String, String[]> titles = new LinkedHashMap<>();
    private final JPanel navList = new JPanel();
    private final JLabel pageTitle = Ui.title("", 22);
    private final JLabel pageSubtitle = Ui.muted("");
    private final JLabel statusText = Ui.muted(" ");
    private final Badge liveBadge = new Badge("\u25CF Live simulation", Theme.SUCCESS);
    private final FlatButton cartButton = new FlatButton("Cart", FlatButton.Style.SECONDARY);
    private final Runnable storeListener = this::onStoreChanged;
    private final Consumer<AppNotification> notificationListener = this::onNotification;
    private final Runnable simulationListener = this::updateStatus;
    private String current;
    private boolean popups = true;

    public MainFrame(AppStore store, user currentUser, SimulationController simulation) {
        super("Smart Food Delivery");
        this.store = store;
        this.session = new Session(store, currentUser, this, simulation);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        content.setOpaque(false);
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.BACKGROUND);
        main.add(createHeader(), BorderLayout.NORTH);
        JPanel pageHolder = Ui.transparent(new BorderLayout());
        pageHolder.setBorder(BorderFactory.createEmptyBorder(4, 24, 16, 24));
        pageHolder.add(content);
        main.add(pageHolder, BorderLayout.CENTER);
        main.add(createStatusBar(), BorderLayout.SOUTH);

        JPanel root = new JPanel(new BorderLayout());
        root.add(createSidebar(), BorderLayout.WEST);
        root.add(main, BorderLayout.CENTER);
        setContentPane(root);

        registerPages();
        store.addListener(storeListener);
        store.getNotifications().addListener(notificationListener);
        simulation.addListener(simulationListener);

        setSize(1360, 840);
        setMinimumSize(new Dimension(1120, 700));
        setLocationRelativeTo(null);
        navigate(session.isAdmin() ? DASHBOARD : BROWSE);
        updateStatus();
    }

    private void registerPages() {
        if (session.isAdmin()) {
            addPage(DASHBOARD, "Dashboard", "Live overview of orders, revenue and drivers", new DashboardPanel(session));
            addPage(BOARD, "Orders", "Move orders through the workflow and manage them", new OrdersBoardPanel(session));
            addPage(DISPATCH, "Dispatch", "Match waiting orders with eligible drivers", new DispatchView(session, null));
            addPage(RESTAURANTS, "Restaurants & menus", "Open hours, delivery zones, minimum orders and dishes",
                    new RestaurantsPanel(session));
            addPage(DRIVERS, "Drivers", "Fleet, vehicle limits and availability", new DriversPanel(session));
            addPage(USERS, "Users", "Customer and administrator accounts", new UsersPanel(session));
            addPage(SETTINGS, "Pricing & settings", "Delivery fees, peak hours, promo codes and dispatch rules",
                    new SettingsPanel(session));
        } else {
            addPage(BROWSE, "Browse food", "Choose a restaurant, fill your cart and check out", new BrowsePanel(session));
            addPage(MY_ORDERS, "My orders", "Track your deliveries, pay and see every update", new MyOrdersPanel(session));
        }
        addPage(NOTIFICATIONS, "Notifications", "Messages sent by the order workflow", new NotificationsPanel(session));
    }

    private void addPage(String id, String title, String subtitle, JComponent page) {
        pages.put(id, page);
        titles.put(id, new String[] {title, subtitle});
        content.add(page, id);
        NavButton button = new NavButton(title);
        button.addActionListener(e -> navigate(id));
        nav.put(id, button);
        navList.add(button);
        navList.add(Box.createVerticalStrut(2));
    }

    // ------------------------------------------------------------- layout

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.SIDEBAR);
        sidebar.setPreferredSize(new Dimension(240, 100));

        JPanel brand = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brand.setBorder(BorderFactory.createEmptyBorder(22, 12, 22, 12));
        Avatar logo = new Avatar("Smart Food", Theme.PRIMARY, 38, true);
        JPanel names = Ui.transparent(new BorderLayout());
        names.add(Ui.label("Smart Food", Theme.bold(16), Color.WHITE), BorderLayout.NORTH);
        names.add(Ui.label("Delivery platform", Theme.regular(11), Theme.SIDEBAR_TEXT), BorderLayout.CENTER);
        brand.add(logo);
        brand.add(names);
        sidebar.add(brand, BorderLayout.NORTH);

        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        JLabel section = Ui.label(session.isAdmin() ? "ADMINISTRATION" : "CUSTOMER", Theme.bold(10),
                new Color(0x7D8596));
        section.setBorder(BorderFactory.createEmptyBorder(0, 20, 8, 0));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        navList.add(section);
        sidebar.add(navList, BorderLayout.CENTER);

        JPanel userBox = Ui.transparent(new BorderLayout(10, 0));
        userBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.SIDEBAR_HOVER),
                BorderFactory.createEmptyBorder(14, 16, 16, 12)));
        userBox.add(new Avatar(session.user().getName(), Theme.PRIMARY, 36, false), BorderLayout.WEST);
        JPanel who = Ui.transparent(new BorderLayout());
        who.add(Ui.label(session.user().getName(), Theme.bold(13), Color.WHITE), BorderLayout.NORTH);
        who.add(Ui.label(session.isAdmin() ? "Administrator" : "Customer", Theme.regular(11), Theme.SIDEBAR_TEXT),
                BorderLayout.CENTER);
        userBox.add(who, BorderLayout.CENTER);
        FlatButton logout = new FlatButton("Log out", FlatButton.Style.DARK).small();
        logout.setBackground(Theme.SIDEBAR_HOVER);
        logout.addActionListener(e -> logout());
        userBox.add(logout, BorderLayout.EAST);
        sidebar.add(userBox, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel createHeader() {
        JPanel header = Ui.transparent(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(20, 24, 14, 24));
        JPanel texts = Ui.transparent(new BorderLayout(0, 2));
        texts.add(pageTitle, BorderLayout.NORTH);
        texts.add(pageSubtitle, BorderLayout.CENTER);
        header.add(texts, BorderLayout.WEST);

        liveBadge.setToolTipText("Orders are advancing automatically");
        liveBadge.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        liveBadge.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (session.isAdmin()) {
                    navigate(DASHBOARD);
                }
            }
        });
        JPanel right = Ui.rightRow(10, liveBadge);
        if (!session.isAdmin()) {
            cartButton.addActionListener(e -> navigate(BROWSE));
            right.add(cartButton);
        }
        FlatButton bell = new FlatButton("Notifications", FlatButton.Style.SECONDARY);
        bell.addActionListener(e -> navigate(NOTIFICATIONS));
        right.add(bell);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel createStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.SURFACE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(6, 24, 6, 24)));
        bar.add(statusText, BorderLayout.CENTER);
        bar.add(Ui.muted("Signed in as " + session.user().getEmail()), BorderLayout.EAST);
        return bar;
    }

    // --------------------------------------------------------- navigation

    public void navigate(String id) {
        if (!pages.containsKey(id)) {
            return;
        }
        current = id;
        cards.show(content, id);
        for (Map.Entry<String, NavButton> entry : nav.entrySet()) {
            entry.getValue().setSelectedPage(entry.getKey().equals(id));
        }
        pageTitle.setText(titles.get(id)[0]);
        pageSubtitle.setText(titles.get(id)[1]);
        JComponent page = pages.get(id);
        if (page instanceof NotificationsPanel) {
            ((NotificationsPanel) page).onOpened();
        }
        if (page instanceof Refreshable) {
            ((Refreshable) page).refresh();
        }
        updateBadges();
    }

    /** Shows an order: customers see it in My orders, administrators in a dialog. */
    public void openOrder(int orderId) {
        OrderRecord record = store.findOrder(orderId);
        if (record == null) {
            return;
        }
        if (session.isAdmin()) {
            new OrderDetailsDialog(this, session, record).setVisible(true);
        } else if (record.getCustomer() == session.user()) {
            navigate(MY_ORDERS);
            ((MyOrdersPanel) pages.get(MY_ORDERS)).select(orderId);
        }
    }

    public boolean isPopups() {
        return popups;
    }

    public void setPopups(boolean popups) {
        this.popups = popups;
    }

    // -------------------------------------------------------------- events

    private void onStoreChanged() {
        JComponent page = pages.get(current);
        if (page instanceof Refreshable && page.isShowing()) {
            ((Refreshable) page).refresh();
        }
        updateBadges();
    }

    private void updateBadges() {
        user me = session.user();
        int unread = store.getNotifications().unreadCount(me, id -> store.owns(me, id));
        if (NOTIFICATIONS.equals(current)) {
            unread = 0;
        }
        nav.get(NOTIFICATIONS).setCount(unread, Theme.DANGER);
        if (session.isAdmin()) {
            int active = 0;
            int waiting = 0;
            for (OrderRecord record : store.getOrders()) {
                if (record.isActive()) {
                    active++;
                    if (record.getOrder().getAssignedDriver() == null) {
                        waiting++;
                    }
                }
            }
            nav.get(BOARD).setCount(active, Theme.PRIMARY);
            nav.get(DISPATCH).setCount(waiting, Theme.WARNING);
        } else {
            CartModel cart = store.cartFor(me);
            nav.get(BROWSE).setCount(cart.getTotalUnits(), Theme.PRIMARY);
            int active = 0;
            for (OrderRecord record : store.ordersOf(me)) {
                if (record.isActive()) {
                    active++;
                }
            }
            nav.get(MY_ORDERS).setCount(active, Theme.INFO);
            cartButton.setText(cart.isEmpty() ? "Cart is empty"
                    : "Cart \u00B7 " + cart.getTotalUnits() + " items \u00B7 " + Money.format(cart.getSubtotal()));
        }
    }

    private void onNotification(AppNotification n) {
        user me = session.user();
        if (!store.getNotifications().isVisibleTo(n, me, id -> store.owns(me, id))) {
            return;
        }
        statusText.setText(Theme.clock(n.getTime()) + "  " + n.getMessage());
        boolean relevant = session.isAdmin()
                ? n.getRecipientType() == RecipientType.SYSTEM
                : n.getRecipientType() == RecipientType.CUSTOMER;
        if (popups && relevant && isShowing()) {
            String title = n.getOrderId() > 0 ? "Order #" + n.getOrderId() : n.getRecipientType().getLabel();
            Toast.show(this, title, n.getMessage(), Theme.recipientColor(n.getRecipientType()));
        }
    }

    private void updateStatus() {
        SimulationController simulation = session.simulation();
        liveBadge.setVisible(simulation.isRunning());
        if (simulation.isRunning() && session.isAdmin()) {
            statusText.setText("Simulation: " + simulation.getLastEvent());
        }
    }

    private void logout() {
        store.removeListener(storeListener);
        store.getNotifications().removeListener(notificationListener);
        session.simulation().removeListener(simulationListener);
        dispose();
        new LoginFrame(store, session.simulation()).setVisible(true);
    }
}
