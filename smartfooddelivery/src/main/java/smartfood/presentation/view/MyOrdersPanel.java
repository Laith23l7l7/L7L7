package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.Money;
import smartfood.presentation.model.OrderRecord;
import smartfood.presentation.ui.Badge;
import smartfood.presentation.ui.Clickable;
import smartfood.presentation.ui.Refreshable;
import smartfood.presentation.ui.RoundedPanel;
import smartfood.presentation.ui.Stack;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Ui;

/** The customer's orders on the left and the selected order's details on the right. */
public class MyOrdersPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final Session session;
    private final AppStore store;
    private final Stack list = new Stack(8);
    private final OrderDetailsView details;
    private final JToggleButton active = Ui.toggle("Active", true);
    private final JToggleButton past = Ui.toggle("Past", false);
    private final JToggleButton all = Ui.toggle("All", false);
    private int selectedId;
    private String signature = "";

    public MyOrdersPanel(Session session) {
        super(new BorderLayout(16, 0));
        setOpaque(false);
        this.session = session;
        this.store = session.store();
        this.details = new OrderDetailsView(session, false);

        ButtonGroup group = new ButtonGroup();
        JPanel filters = Ui.row(4);
        for (JToggleButton b : new JToggleButton[] {active, past, all}) {
            group.add(b);
            b.setFocusPainted(false);
            b.addActionListener(e -> {
                signature = "";
                refresh();
            });
            filters.add(b);
        }
        JPanel left = Ui.transparent(new BorderLayout(0, 10));
        left.setPreferredSize(new Dimension(330, 100));
        left.add(filters, BorderLayout.NORTH);
        left.add(Ui.scroll(list), BorderLayout.CENTER);
        add(left, BorderLayout.WEST);
        add(details, BorderLayout.CENTER);
    }

    public void select(int orderId) {
        selectedId = orderId;
        OrderRecord record = store.findOrder(orderId);
        if (record != null && !record.isActive() && active.isSelected()) {
            all.setSelected(true);
        }
        signature = "";
        refresh();
    }

    @Override
    public void refresh() {
        List<OrderRecord> mine = new ArrayList<>(store.ordersOf(session.user()));
        Collections.reverse(mine);
        List<OrderRecord> shown = new ArrayList<>();
        for (OrderRecord r : mine) {
            if (all.isSelected() || (active.isSelected() == r.isActive())) {
                shown.add(r);
            }
        }
        if (store.findOrder(selectedId) == null || !shown.contains(store.findOrder(selectedId))) {
            selectedId = shown.isEmpty() ? 0 : shown.get(0).getId();
        }

        StringBuilder sb = new StringBuilder().append(selectedId);
        for (OrderRecord r : shown) {
            sb.append('|').append(r.getId()).append(r.getStatus()).append(r.isPaid()).append(r.getOrder().getTotal());
        }
        if (!sb.toString().equals(signature)) {
            signature = sb.toString();
            list.removeAll();
            for (OrderRecord r : shown) {
                list.block(orderCard(r));
            }
            if (shown.isEmpty()) {
                list.block(Ui.emptyState(active.isSelected() ? "No active orders" : "No orders yet",
                        "Place an order from Browse food"));
            }
            list.revalidate();
            list.repaint();
        }

        OrderRecord selected = store.findOrder(selectedId);
        if (details.getRecord() != selected) {
            details.setRecord(selected);
        } else {
            details.refresh();
        }
    }

    private RoundedPanel orderCard(OrderRecord r) {
        boolean isSelected = r.getId() == selectedId;
        RoundedPanel card = new RoundedPanel(new BorderLayout(8, 4)).padding(12, 14, 12, 14);
        card.borderColor(isSelected ? Theme.PRIMARY : Theme.BORDER).borderWidth(isSelected ? 2 : 1);
        if (isSelected) {
            card.fill(Theme.PRIMARY_SOFT);
        }
        card.accent(Theme.statusColor(r.getStatus()));
        JPanel top = Ui.transparent(new BorderLayout());
        top.add(Ui.row(6, Ui.label("#" + r.getId(), Theme.bold(15), Theme.TEXT), Badge.type(r.getOrder().getOrderType())),
                BorderLayout.WEST);
        top.add(Ui.label(Money.format(r.getOrder().getTotal()), Theme.bold(14), Theme.TEXT), BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);
        card.add(Ui.muted(r.getRestaurant().getName() + "  \u00B7  " + Theme.time(r.getPlacedAt())), BorderLayout.CENTER);
        JPanel bottom = Ui.row(6, Badge.status(r.getStatus()));
        if (r.isPaid()) {
            bottom.add(new Badge("Paid", Theme.SUCCESS));
        }
        card.add(bottom, BorderLayout.SOUTH);
        Clickable.install(card, () -> {
            selectedId = r.getId();
            signature = "";
            refresh();
        }, Theme.PRIMARY, isSelected ? Theme.PRIMARY : Theme.BORDER);
        return card;
    }
}
