package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;

import smartfood.domain.user;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.OrderRecord;
import smartfood.presentation.model.Roles;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.Refreshable;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Toast;
import smartfood.presentation.ui.Ui;

/** Accounts: add, edit and delete users. */
public class UsersPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final Session session;
    private final AppStore store;
    private final UsersModel model = new UsersModel();
    private final JTable table = new JTable(model);
    private final FlatButton edit = new FlatButton("Edit", FlatButton.Style.SECONDARY);
    private final FlatButton delete = new FlatButton("Delete", FlatButton.Style.DANGER);

    public UsersPanel(Session session) {
        super(new BorderLayout());
        setOpaque(false);
        this.session = session;
        this.store = session.store();
        Ui.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && selected() != null) {
                    editUser(selected());
                }
            }
        });
        FlatButton add = new FlatButton("+ Add user", FlatButton.Style.PRIMARY);
        add.addActionListener(e -> editUser(null));
        edit.addActionListener(e -> editUser(selected()));
        delete.addActionListener(e -> deleteUser(selected()));
        add(Ui.card("Accounts", Ui.tableScroll(table), add, edit, delete));
        updateButtons();
    }

    private user selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.users.get(table.convertRowIndexToModel(row));
    }

    private void updateButtons() {
        edit.setEnabled(selected() != null);
        delete.setEnabled(selected() != null && selected() != session.user());
    }

    @Override
    public void refresh() {
        user keep = selected();
        model.reload();
        if (keep != null) {
            int index = model.users.indexOf(keep);
            if (index >= 0) {
                int view = table.convertRowIndexToView(index);
                table.getSelectionModel().setSelectionInterval(view, view);
            }
        }
        updateButtons();
    }

    private void editUser(user target) {
        JTextField name = new JTextField(target == null ? "" : target.getName(), 20);
        JTextField email = new JTextField(target == null ? "" : target.getEmail(), 20);
        JPasswordField password = new JPasswordField(20);
        JComboBox<String> role = new JComboBox<>(new String[] {Roles.CUSTOMER, Roles.ADMIN});
        role.setSelectedItem(target == null ? Roles.CUSTOMER : target.getRole());
        if (target == session.user()) {
            role.setEnabled(false);
        }
        Ui.Form form = new Ui.Form().add("Name", name).add("Email", email).add("Password", password).add("Role", role);
        if (target != null) {
            form.full(Ui.muted("Leave the password empty to keep the current one."));
        }
        while (true) {
            int answer = JOptionPane.showConfirmDialog(this, form.build(), target == null ? "Add user" : "Edit user",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                String pass = new String(password.getPassword());
                if (target == null) {
                    store.registerUser(name.getText(), email.getText(), pass, (String) role.getSelectedItem());
                    Toast.show(this, "User added", name.getText().trim(), Theme.SUCCESS);
                } else {
                    store.updateUser(target, name.getText(), email.getText(), pass, (String) role.getSelectedItem());
                    Toast.show(this, "User updated", target.getName(), Theme.SUCCESS);
                }
                return;
            } catch (IllegalArgumentException | IllegalStateException ex) {
                Ui.error(this, ex.getMessage());
            }
        }
    }

    private void deleteUser(user target) {
        if (target != null && Ui.confirm(this, "Delete user", "Delete the account of " + target.getName() + "?")) {
            Ui.attempt(this, () -> store.deleteUser(target, session.user()));
        }
    }

    private final class UsersModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private final String[] columns = {"ID", "Name", "Email", "Role", "Orders", "Active orders"};
        private List<user> users = new ArrayList<>();

        void reload() {
            users = new ArrayList<>(store.getUsers());
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return users.size();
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
            return column == 0 || column >= 4 ? Integer.class : String.class;
        }

        @Override
        public Object getValueAt(int row, int column) {
            user u = users.get(row);
            switch (column) {
                case 0:
                    return u.getId();
                case 1:
                    return u.getName() + (u == session.user() ? "  (you)" : "");
                case 2:
                    return u.getEmail();
                case 3:
                    return Roles.isAdmin(u) ? "Administrator" : "Customer";
                case 4:
                    return store.ordersOf(u).size();
                default:
                    int active = 0;
                    for (OrderRecord r : store.ordersOf(u)) {
                        if (r.isActive()) {
                            active++;
                        }
                    }
                    return active;
            }
        }
    }
}
