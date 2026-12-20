package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.table.AbstractTableModel;

import smartfood.domain.Driver;
import smartfood.domain.OrderStatus;
import smartfood.domain.OrderType;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.Money;
import smartfood.presentation.model.OrderRecord;
import smartfood.presentation.model.StatusText;
import smartfood.presentation.ui.Badge;
import smartfood.presentation.ui.Clickable;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.PromptTextField;
import smartfood.presentation.ui.Refreshable;
import smartfood.presentation.ui.RoundedPanel;
import smartfood.presentation.ui.Stack;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Toast;
import smartfood.presentation.ui.Ui;

/** All orders as a Kanban board (one column per status) or as a sortable table. */
public class OrdersBoardPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private static final OrderStatus[] COLUMNS = {
        OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY,
        OrderStatus.OUT_FOR_DELIVERY, null};

    private final Session session;
    private final AppStore store;
    private final PromptTextField search = new PromptTextField("Search by #, customer or restaurant", 26);
    private final JComboBox<Object> typeFilter = new JComboBox<>();
    private final JToggleButton boardToggle = Ui.toggle("Board", true);
    private final JToggleButton tableToggle = Ui.toggle("Table", false);
    private final CardLayout views = new CardLayout();
    private final JPanel viewHolder = Ui.transparent(views);
    private final JPanel board = Ui.transparent(new GridLayout(1, COLUMNS.length, 10, 0));
    private final OrdersTableModel tableModel = new OrdersTableModel();
    private final JTable table = new JTable(tableModel);
    private String signature = "";

    public OrdersBoardPanel(Session session) {
        super(new BorderLayout(0, 14));
        setOpaque(false);
        this.session = session;
        this.store = session.store();

        typeFilter.addItem("All types");
        for (OrderType t : OrderType.values()) {
            typeFilter.addItem(t);
        }
        typeFilter.addActionListener(e -> forceRefresh());
        search.onEdit(this::forceRefresh);
        ButtonGroup group = new ButtonGroup();
        group.add(boardToggle);
        group.add(tableToggle);
        boardToggle.addActionListener(e -> views.show(viewHolder, "board"));
        tableToggle.addActionListener(e -> views.show(viewHolder, "table"));
        FlatButton demo = new FlatButton("New random order", FlatButton.Style.SECONDARY);
        demo.addActionListener(e -> Ui.attempt(this, () -> {
            OrderRecord r = session.simulation().generateOrder();
            store.fireChanged();
            Toast.show(this, "Order #" + r.getId() + " placed", r.getCustomer().getName() + " ordered from "
                    + r.getRestaurant().getName(), Theme.PRIMARY);
        }));
        JPanel toolbar = Ui.transparent(new BorderLayout());
        toolbar.add(Ui.row(8, search, typeFilter), BorderLayout.WEST);
        toolbar.add(Ui.rightRow(4, boardToggle, tableToggle, demo), BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        Ui.styleTable(table);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.getSelectedRow();
                if (e.getClickCount() == 2 && row >= 0) {
                    open(tableModel.recordAt(table.convertRowIndexToModel(row)));
                }
            }
        });
        RoundedPanel tableCard = Ui.card(null, Ui.tableScroll(table));
        tableCard.add(Ui.muted("Double-click an order to open it. Click a column header to sort."), BorderLayout.SOUTH);

        viewHolder.add(board, "board");
        viewHolder.add(tableCard, "table");
        add(viewHolder, BorderLayout.CENTER);
    }

    private void forceRefresh() {
        signature = "";
        refresh();
    }

    private List<OrderRecord> filtered() {
        String q = search.getText().trim().toLowerCase(Locale.ROOT).replace("#", "");
        Object type = typeFilter.getSelectedItem();
        List<OrderRecord> result = new ArrayList<>();
        for (OrderRecord r : store.getOrders()) {
            if (type instanceof OrderType && r.getOrder().getOrderType() != type) {
                continue;
            }
            if (!q.isEmpty() && !String.valueOf(r.getId()).equals(q)
                    && !r.getCustomer().getName().toLowerCase(Locale.ROOT).contains(q)
                    && !r.getRestaurant().getName().toLowerCase(Locale.ROOT).contains(q)) {
                continue;
            }
            result.add(r);
        }
        return result;
    }

    @Override
    public void refresh() {
        List<OrderRecord> orders = filtered();
        StringBuilder sb = new StringBuilder();
        for (OrderRecord r : orders) {
            sb.append(r.getId()).append(r.getStatus()).append(r.isPaid()).append(r.getOrder().getAssignedDriver())
                    .append(r.getOrder().getTotal()).append('|');
        }
        if (sb.toString().equals(signature)) {
            return;
        }
        signature = sb.toString();
        tableModel.setRecords(orders);
        rebuildBoard(orders);
    }

    private void rebuildBoard(List<OrderRecord> orders) {
        board.removeAll();
        for (OrderStatus status : COLUMNS) {
            List<OrderRecord> inColumn = new ArrayList<>();
            for (OrderRecord r : orders) {
                boolean done = !r.isActive();
                if ((status == null && done) || (status != null && r.getStatus() == status)) {
                    inColumn.add(r);
                }
            }
            if (status == null) {
                Collections.reverse(inColumn);
            }
            board.add(column(status, inColumn));
        }
        board.revalidate();
        board.repaint();
    }

    private JPanel column(OrderStatus status, List<OrderRecord> records) {
        RoundedPanel column = new RoundedPanel(new BorderLayout(0, 10)).fill(new java.awt.Color(0xECEEF3))
                .borderColor(null).padding(12, 10, 10, 10);
        String title = status == null ? "Completed" : StatusText.of(status);
        java.awt.Color color = status == null ? Theme.SUCCESS : Theme.statusColor(status);
        JPanel head = Ui.transparent(new BorderLayout());
        head.add(Ui.row(6, Ui.label("\u25CF", Theme.bold(12), color), Ui.label(title, Theme.bold(13), Theme.TEXT)),
                BorderLayout.WEST);
        head.add(new Badge(String.valueOf(records.size()), color), BorderLayout.EAST);
        column.add(head, BorderLayout.NORTH);
        Stack cards = new Stack(8);
        for (OrderRecord r : records) {
            cards.block(orderCard(r));
        }
        if (records.isEmpty()) {
            cards.block(Ui.muted("  No orders"));
        }
        column.add(Ui.scroll(cards), BorderLayout.CENTER);
        return column;
    }

    private RoundedPanel orderCard(OrderRecord r) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 6)).padding(10, 12, 10, 10);
        card.accent(Theme.statusColor(r.getStatus()));
        JPanel top = Ui.transparent(new BorderLayout());
        top.add(Ui.label("#" + r.getId(), Theme.bold(14), Theme.TEXT), BorderLayout.WEST);
        top.add(Badge.type(r.getOrder().getOrderType()), BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        Stack info = new Stack(2);
        info.block(Ui.label(r.getCustomer().getName(), Theme.regular(12), Theme.TEXT));
        info.block(Ui.muted(r.getRestaurant().getName()));
        Driver driver = r.getOrder().getAssignedDriver();
        info.block(Ui.label(driver == null ? "No driver" : "Driver: " + driver.getName(), Theme.regular(11),
                driver == null ? Theme.WARNING.darker() : Theme.TEAL));
        JPanel money = Ui.row(4, Ui.label(Money.format(r.getOrder().getTotal()), Theme.bold(13), Theme.TEXT));
        if (r.isPaid()) {
            money.add(new Badge("Paid", Theme.SUCCESS));
        }
        info.block(money);
        if (!r.isActive()) {
            info.block(Ui.row(0, Badge.status(r.getStatus())));
        }
        card.add(info, BorderLayout.CENTER);

        JPanel actions = Ui.row(4);
        String next = AppStore.nextActionLabel(r.getStatus());
        if (r.getStatus() == OrderStatus.READY && driver == null) {
            FlatButton assign = new FlatButton("Assign driver", FlatButton.Style.PRIMARY).small();
            assign.addActionListener(e -> new DispatchDialog(session.frame(), session, r).setVisible(true));
            actions.add(assign);
        } else if (next != null) {
            FlatButton advance = new FlatButton(next, FlatButton.Style.PRIMARY).small();
            advance.addActionListener(e -> Ui.attempt(this, () -> store.advance(r)));
            actions.add(advance);
        }
        if (r.getStatus() == OrderStatus.PENDING) {
            FlatButton cancel = new FlatButton("Cancel", FlatButton.Style.GHOST).small();
            cancel.addActionListener(e -> {
                if (Ui.confirm(this, "Cancel order", "Cancel order #" + r.getId() + "?")) {
                    Ui.attempt(this, () -> store.cancel(r));
                }
            });
            actions.add(cancel);
        }
        if (actions.getComponentCount() > 0) {
            card.add(actions, BorderLayout.SOUTH);
        }
        Clickable.install(card, () -> open(r), Theme.PRIMARY, Theme.BORDER);
        return card;
    }

    private void open(OrderRecord r) {
        new OrderDetailsDialog(session.frame(), session, r).setVisible(true);
    }

    /** Table view of the orders. */
    private static final class OrdersTableModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private final String[] columns = {"#", "Placed", "Customer", "Restaurant", "Type", "Status", "Items",
            "Total", "Driver", "Paid"};
        private List<OrderRecord> records = new ArrayList<>();

        void setRecords(List<OrderRecord> records) {
            this.records = new ArrayList<>(records);
            fireTableDataChanged();
        }

        OrderRecord recordAt(int row) {
            return records.get(row);
        }

        @Override
        public int getRowCount() {
            return records.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Class<?> getColumnClass(int column) {
            switch (column) {
                case 0:
                case 6:
                    return Integer.class;
                case 4:
                    return OrderType.class;
                case 5:
                    return OrderStatus.class;
                default:
                    return String.class;
            }
        }

        @Override
        public Object getValueAt(int row, int column) {
            OrderRecord r = records.get(row);
            switch (column) {
                case 0:
                    return r.getId();
                case 1:
                    return Theme.time(r.getPlacedAt());
                case 2:
                    return r.getCustomer().getName();
                case 3:
                    return r.getRestaurant().getName();
                case 4:
                    return r.getOrder().getOrderType();
                case 5:
                    return r.getStatus();
                case 6:
                    return r.getUnits();
                case 7:
                    return Money.format(r.getOrder().getTotal());
                case 8:
                    Driver d = r.getOrder().getAssignedDriver();
                    return d == null ? "-" : d.getName();
                default:
                    return r.isPaid() ? "Yes" : "No";
            }
        }
    }
}
