package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;

import smartfood.domain.Driver;
import smartfood.domain.DriverStatus;
import smartfood.domain.DriverType;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.DriverEligibility;
import smartfood.presentation.model.DriverStrategyOption;
import smartfood.presentation.model.Money;
import smartfood.presentation.model.OrderRecord;
import smartfood.presentation.ui.Badge;
import smartfood.presentation.ui.Clickable;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.Refreshable;
import smartfood.presentation.ui.RoundedPanel;
import smartfood.presentation.ui.Stack;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Toast;
import smartfood.presentation.ui.Ui;

/**
 * Dispatch console: shows which drivers can take an order and why, compares the
 * three selection strategies, and assigns a driver.
 */
public class DispatchView extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final Session session;
    private final AppStore store;
    private final OrderRecord fixed;
    private Runnable onAssigned = () -> { };
    private final Stack waitingList = new Stack(8);
    private final JPanel summary = Ui.transparent(new BorderLayout());
    private final JPanel strategies = Ui.transparent(new GridLayout(1, 3, 12, 0));
    private final DriverTableModel model = new DriverTableModel();
    private final JTable table = new JTable(model);
    private final FlatButton assignSelected = new FlatButton("Assign selected driver", FlatButton.Style.PRIMARY);
    private final JPanel right = Ui.transparent(new BorderLayout(0, 14));
    private final JPanel rightContent = Ui.transparent(new BorderLayout(0, 14));
    private OrderRecord selected;
    private String signature = "";

    /** @param fixed the order to dispatch, or {@code null} to choose from all waiting orders */
    public DispatchView(Session session, OrderRecord fixed) {
        super(new BorderLayout(16, 0));
        setOpaque(false);
        this.session = session;
        this.store = session.store();
        this.fixed = fixed;
        this.selected = fixed;

        if (fixed == null) {
            JPanel left = Ui.transparent(new BorderLayout(0, 8));
            left.setPreferredSize(new Dimension(300, 100));
            left.add(Ui.label("WAITING FOR A DRIVER", Theme.bold(11), Theme.MUTED), BorderLayout.NORTH);
            left.add(Ui.scroll(waitingList), BorderLayout.CENTER);
            add(left, BorderLayout.WEST);
        }

        Ui.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setDefaultRenderer(DriverEligibility.class, new EligibilityRenderer());
        table.getSelectionModel().addListSelectionListener(e -> updateAssignButton());
        int[] widths = {80, 125, 100, 95, 85, 130, 95, 320};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        assignSelected.addActionListener(e -> assignSelectedDriver());

        rightContent.add(summary, BorderLayout.NORTH);
        JPanel middle = Ui.transparent(new BorderLayout(0, 14));
        middle.add(Ui.card("Selection strategies", strategies), BorderLayout.NORTH);
        RoundedPanel driversCard = Ui.card("Drivers and eligibility", Ui.tableScroll(table), assignSelected);
        middle.add(driversCard, BorderLayout.CENTER);
        rightContent.add(middle, BorderLayout.CENTER);
        right.add(rightContent);
        add(right, BorderLayout.CENTER);
    }

    public DispatchView onAssigned(Runnable action) {
        this.onAssigned = action;
        return this;
    }

    @Override
    public void refresh() {
        List<OrderRecord> waiting = new ArrayList<>();
        for (OrderRecord r : store.getOrders()) {
            if (r.isActive() && r.getOrder().getAssignedDriver() == null) {
                waiting.add(r);
            }
        }
        if (fixed == null && (selected == null || !waiting.contains(selected))) {
            selected = waiting.isEmpty() ? null : waiting.get(0);
        }

        StringBuilder sb = new StringBuilder(selected == null ? "-" : String.valueOf(selected.getId()));
        for (OrderRecord r : waiting) {
            sb.append('|').append(r.getId()).append(r.getStatus()).append(r.getOrder().getDeliveryDistanceKm());
        }
        for (Driver d : store.getDrivers()) {
            sb.append('|').append(d.getId()).append(d.getStatus());
        }
        sb.append(store.getSettings().getDefaultDriverStrategy());
        if (sb.toString().equals(signature)) {
            return;
        }
        signature = sb.toString();

        if (fixed == null) {
            waitingList.removeAll();
            for (OrderRecord r : waiting) {
                waitingList.block(waitingCard(r));
            }
            if (waiting.isEmpty()) {
                waitingList.block(Ui.emptyState("All caught up", "Every active order has a driver"));
            }
            waitingList.revalidate();
            waitingList.repaint();
        }

        summary.removeAll();
        strategies.removeAll();
        if (selected == null || selected.getOrder().getAssignedDriver() != null) {
            summary.add(Ui.card(null, Ui.emptyState(
                    selected == null ? "No order waiting for a driver" : "A driver is already assigned",
                    "New orders appear here as soon as they are placed")));
            model.setOrder(null);
        } else {
            summary.add(summaryCard(selected));
            for (DriverStrategyOption option : DriverStrategyOption.values()) {
                strategies.add(strategyCard(option));
            }
            model.setOrder(selected);
        }
        summary.revalidate();
        strategies.revalidate();
        strategies.repaint();
        updateAssignButton();
    }

    private RoundedPanel waitingCard(OrderRecord r) {
        boolean isSelected = r == selected;
        RoundedPanel card = new RoundedPanel(new BorderLayout(6, 4)).padding(12, 14, 12, 14);
        card.borderColor(isSelected ? Theme.PRIMARY : Theme.BORDER).borderWidth(isSelected ? 2 : 1);
        card.accent(Theme.statusColor(r.getStatus()));
        if (isSelected) {
            card.fill(Theme.PRIMARY_SOFT);
        }
        JPanel top = Ui.transparent(new BorderLayout());
        top.add(Ui.label("#" + r.getId() + "  " + r.getRestaurant().getName(), Theme.bold(13), Theme.TEXT),
                BorderLayout.WEST);
        top.add(Badge.status(r.getStatus()), BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);
        card.add(Ui.muted(String.format(Locale.US, "%.1f km  \u00B7  %d items  \u00B7  %s",
                r.getOrder().getDeliveryDistanceKm(), r.getUnits(), r.getCustomer().getName())), BorderLayout.CENTER);
        Clickable.install(card, () -> {
            selected = r;
            signature = "";
            refresh();
        }, Theme.PRIMARY, isSelected ? Theme.PRIMARY : Theme.BORDER);
        return card;
    }

    private RoundedPanel summaryCard(OrderRecord r) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(16, 0));
        JPanel texts = Ui.transparent(new BorderLayout(0, 4));
        texts.add(Ui.row(8, Ui.title("Order #" + r.getId(), 18), Badge.type(r.getOrder().getOrderType()),
                Badge.status(r.getStatus())), BorderLayout.NORTH);
        texts.add(Ui.muted(r.getRestaurant().getName() + " \u2192 " + r.getAddress() + " (" + r.getZone() + ")"),
                BorderLayout.CENTER);
        card.add(texts, BorderLayout.CENTER);
        JPanel facts = Ui.transparent(new GridLayout(1, 3, 18, 0));
        facts.add(fact("Distance", String.format(Locale.US, "%.1f km", r.getOrder().getDeliveryDistanceKm())));
        facts.add(fact("Items", String.valueOf(r.getUnits())));
        facts.add(fact("Total", Money.format(r.getOrder().getTotal())));
        card.add(facts, BorderLayout.EAST);
        return card;
    }

    private static JPanel fact(String label, String value) {
        JPanel p = Ui.transparent(new BorderLayout());
        p.add(Ui.muted(label), BorderLayout.NORTH);
        p.add(Ui.label(value, Theme.bold(16), Theme.TEXT), BorderLayout.CENTER);
        return p;
    }

    private RoundedPanel strategyCard(DriverStrategyOption option) {
        Driver pick = DriverEligibility.preview(option.create(), store.getDrivers(), selected.getOrder());
        boolean isDefault = option == store.getSettings().getDefaultDriverStrategy();
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 6)).padding(12, 14, 12, 14);
        if (isDefault) {
            card.borderColor(Theme.tint(Theme.PRIMARY, 0.4));
        }
        JPanel head = Ui.transparent(new BorderLayout());
        head.add(Ui.label(option.getLabel(), Theme.bold(14), Theme.TEXT), BorderLayout.WEST);
        if (isDefault) {
            head.add(new Badge("Default", Theme.PRIMARY), BorderLayout.EAST);
        }
        card.add(head, BorderLayout.NORTH);
        JPanel middle = Ui.transparent(new BorderLayout(0, 4));
        middle.add(Ui.muted(option.getDescription()), BorderLayout.NORTH);
        if (pick == null) {
            middle.add(Ui.label("No eligible driver", Theme.bold(13), Theme.DANGER), BorderLayout.CENTER);
        } else {
            middle.add(Ui.row(6, Ui.label("\u2192 " + pick.getName(), Theme.bold(14), Theme.TEXT),
                    Badge.driverType(pick.getDriverType())), BorderLayout.CENTER);
        }
        card.add(middle, BorderLayout.CENTER);
        FlatButton assign = new FlatButton("Assign with this strategy", FlatButton.Style.SECONDARY).small();
        assign.setEnabled(pick != null);
        assign.addActionListener(e -> {
            OrderRecord target = selected;
            if (Ui.attempt(this, () -> store.assignDriver(target, option))) {
                Driver d = target.getOrder().getAssignedDriver();
                Toast.show(this, "Driver assigned", d.getName() + " will deliver order #" + target.getId(), Theme.TEAL);
                onAssigned.run();
            }
        });
        card.add(Ui.row(0, assign), BorderLayout.SOUTH);
        return card;
    }

    private void updateAssignButton() {
        int row = table.getSelectedRow();
        boolean ok = false;
        if (row >= 0 && selected != null) {
            ok = model.eligibilityAt(table.convertRowIndexToModel(row)).isEligible();
        }
        assignSelected.setEnabled(ok);
    }

    private void assignSelectedDriver() {
        int row = table.getSelectedRow();
        if (row < 0 || selected == null) {
            return;
        }
        Driver driver = model.eligibilityAt(table.convertRowIndexToModel(row)).getDriver();
        OrderRecord target = selected;
        if (Ui.attempt(this, () -> store.assignDriver(target, driver))) {
            Toast.show(this, "Driver assigned", driver.getName() + " will deliver order #" + target.getId(), Theme.TEAL);
            onAssigned.run();
        }
    }

    /** Drivers with their eligibility for the selected order. */
    private final class DriverTableModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private final String[] columns = {"Driver", "Vehicle", "Status", "To restaurant (km)", "Speed (km/h)",
            "Limit", "Current order", "Eligibility"};
        private final List<DriverEligibility> rows = new ArrayList<>();

        void setOrder(OrderRecord record) {
            rows.clear();
            if (record != null) {
                for (Driver d : store.getDrivers()) {
                    rows.add(DriverEligibility.evaluate(d, record.getOrder()));
                }
            }
            fireTableDataChanged();
        }

        DriverEligibility eligibilityAt(int row) {
            return rows.get(row);
        }

        @Override
        public int getRowCount() {
            return rows.size();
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
                case 1:
                    return DriverType.class;
                case 2:
                    return DriverStatus.class;
                case 3:
                case 4:
                    return Double.class;
                case 7:
                    return DriverEligibility.class;
                default:
                    return String.class;
            }
        }

        @Override
        public Object getValueAt(int row, int column) {
            DriverEligibility e = rows.get(row);
            Driver d = e.getDriver();
            switch (column) {
                case 0:
                    return d.getName();
                case 1:
                    return d.getDriverType();
                case 2:
                    return d.getStatus();
                case 3:
                    return d.getDistanceToRestaurant();
                case 4:
                    return d.getSpeed();
                case 5:
                    return DriverEligibility.describeLimit(d);
                case 6:
                    OrderRecord current = store.activeOrderOf(d);
                    return current == null ? (d.isAvailable() ? "-" : "Off duty") : "#" + current.getId();
                default:
                    return e;
            }
        }
    }

    /** Green tick or red cross with the reason. */
    private static final class EligibilityRenderer extends Ui.PaddedRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            DriverEligibility e = (DriverEligibility) value;
            setText((e.isEligible() ? "\u221A " : "\u00D7 ") + e.getReason());
            setForeground(e.isEligible() ? Theme.SUCCESS : e.getVerdict() == DriverEligibility.Verdict.BUSY
                    ? Theme.MUTED : Theme.DANGER);
            setFont(Theme.bold(12));
            return this;
        }
    }
}
