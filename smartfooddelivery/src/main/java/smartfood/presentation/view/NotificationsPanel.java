package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.table.AbstractTableModel;

import smartfood.domain.user;
import smartfood.presentation.model.AppNotification;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.RecipientType;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.PromptTextField;
import smartfood.presentation.ui.Refreshable;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Ui;

/** Every message produced by the observer workflow, filterable by recipient. */
public class NotificationsPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final Session session;
    private final AppStore store;
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private final PromptTextField search = new PromptTextField("Search messages...", 22);
    private final List<JToggleButton> chips = new ArrayList<>();
    private long seenBefore;
    private int lastCount = -1;

    public NotificationsPanel(Session session) {
        super(new BorderLayout());
        setOpaque(false);
        this.session = session;
        this.store = session.store();

        ButtonGroup group = new ButtonGroup();
        JPanel filters = Ui.row(4);
        JToggleButton all = chip("All", null, group);
        all.setSelected(true);
        filters.add(all);
        for (RecipientType type : RecipientType.values()) {
            filters.add(chip(type.getLabel(), type, group));
        }
        search.onEdit(this::reload);
        JCheckBox popups = new JCheckBox("Show pop-ups", true);
        popups.setOpaque(false);
        popups.addActionListener(e -> session.frame().setPopups(popups.isSelected()));
        FlatButton read = new FlatButton("Mark all read", FlatButton.Style.SECONDARY).small();
        read.addActionListener(e -> {
            store.getNotifications().markAllRead(session.user());
            seenBefore = store.getNotifications().getLastSeen(session.user());
            model.fireTableDataChanged();
            store.fireChanged();
        });
        JPanel toolbar = Ui.transparent(new BorderLayout());
        toolbar.add(Ui.row(10, search, filters), BorderLayout.WEST);
        toolbar.add(Ui.rightRow(10, popups, read), BorderLayout.EAST);

        Ui.styleTable(table);
        table.getColumnModel().getColumn(0).setMaxWidth(110);
        table.getColumnModel().getColumn(1).setMaxWidth(130);
        table.getColumnModel().getColumn(3).setMaxWidth(80);
        table.getColumnModel().getColumn(4).setPreferredWidth(560);
        table.setDefaultRenderer(String.class, new UnreadRenderer());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.getSelectedRow();
                if (e.getClickCount() == 2 && row >= 0) {
                    AppNotification n = model.rows.get(table.convertRowIndexToModel(row));
                    if (n.getOrderId() > 0) {
                        session.frame().openOrder(n.getOrderId());
                    }
                }
            }
        });

        JPanel body = Ui.transparent(new BorderLayout(0, 10));
        body.add(toolbar, BorderLayout.NORTH);
        body.add(Ui.tableScroll(table), BorderLayout.CENTER);
        body.add(Ui.muted("New messages are bold. Double-click a message to open its order."), BorderLayout.SOUTH);
        add(Ui.card(null, body));
    }

    private JToggleButton chip(String text, RecipientType type, ButtonGroup group) {
        JToggleButton b = Ui.toggle(text, false);
        b.putClientProperty("type", type);
        b.setFocusPainted(false);
        b.addActionListener(e -> reload());
        group.add(b);
        chips.add(b);
        return b;
    }

    /** Called when the page is shown: remembers what was unread, then marks everything read. */
    void onOpened() {
        seenBefore = store.getNotifications().getLastSeen(session.user());
        store.getNotifications().markAllRead(session.user());
        lastCount = -1;
    }

    @Override
    public void refresh() {
        int count = store.getNotifications().getAll().size();
        if (count != lastCount) {
            lastCount = count;
            if (isShowing()) {
                store.getNotifications().markAllRead(session.user());
            }
            reload();
        }
    }

    private void reload() {
        RecipientType type = null;
        for (JToggleButton b : chips) {
            if (b.isSelected()) {
                type = (RecipientType) b.getClientProperty("type");
            }
        }
        String q = search.getText().trim().toLowerCase(Locale.ROOT);
        user me = session.user();
        List<AppNotification> rows = new ArrayList<>();
        for (AppNotification n : store.getNotifications().visibleTo(me, id -> store.owns(me, id))) {
            if (type != null && n.getRecipientType() != type) {
                continue;
            }
            if (!q.isEmpty() && !n.getMessage().toLowerCase(Locale.ROOT).contains(q)
                    && !n.getRecipientName().toLowerCase(Locale.ROOT).contains(q)) {
                continue;
            }
            rows.add(n);
        }
        Collections.reverse(rows);
        model.setRows(rows);
    }

    private final class Model extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private final String[] columns = {"Time", "To", "Recipient", "Order", "Message"};
        private List<AppNotification> rows = new ArrayList<>();

        void setRows(List<AppNotification> rows) {
            this.rows = rows;
            fireTableDataChanged();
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
            return column == 1 ? RecipientType.class : String.class;
        }

        @Override
        public Object getValueAt(int row, int column) {
            AppNotification n = rows.get(row);
            switch (column) {
                case 0:
                    return Theme.clock(n.getTime());
                case 1:
                    return n.getRecipientType();
                case 2:
                    return n.getRecipientName();
                case 3:
                    return n.getOrderId() > 0 ? "#" + n.getOrderId() : "";
                default:
                    return n.getMessage();
            }
        }
    }

    /** Bold for messages that arrived since the page was last opened. */
    private final class UnreadRenderer extends Ui.PaddedRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
            AppNotification n = model.rows.get(t.convertRowIndexToModel(row));
            setFont(getFont().deriveFont(n.getSequence() > seenBefore ? Font.BOLD : Font.PLAIN));
            return this;
        }
    }
}
