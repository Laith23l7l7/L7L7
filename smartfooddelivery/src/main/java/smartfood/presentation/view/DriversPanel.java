package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.Locale;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import smartfood.domain.Driver;
import smartfood.domain.DriverType;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.DriverEligibility;
import smartfood.presentation.model.OrderRecord;
import smartfood.presentation.model.StatusText;
import smartfood.presentation.ui.Avatar;
import smartfood.presentation.ui.Badge;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.Refreshable;
import smartfood.presentation.ui.RoundedPanel;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Ui;
import smartfood.presentation.ui.WrapLayout;

/** The driver fleet as cards: add drivers, toggle duty and remove them. */
public class DriversPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final Session session;
    private final AppStore store;
    private final JPanel grid = Ui.transparent(new WrapLayout(FlowLayout.LEFT, 12, 12));
    private String signature = "";

    public DriversPanel(Session session) {
        super(new BorderLayout(0, 12));
        setOpaque(false);
        this.session = session;
        this.store = session.store();
        FlatButton add = new FlatButton("+ Add driver", FlatButton.Style.PRIMARY);
        add.addActionListener(e -> addDriver());
        JPanel toolbar = Ui.transparent(new BorderLayout());
        toolbar.add(Ui.muted("Bicycles and motorcycles have a maximum distance, electric vehicles a battery "
                + "range and cars a maximum number of items."), BorderLayout.WEST);
        toolbar.add(add, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);
        add(Ui.scroll(grid), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        StringBuilder sb = new StringBuilder();
        for (Driver d : store.getDrivers()) {
            OrderRecord current = store.activeOrderOf(d);
            sb.append(d.getId()).append(d.getStatus()).append(current == null ? 0 : current.getId())
                    .append(current == null ? "" : current.getStatus()).append('|');
        }
        if (sb.toString().equals(signature)) {
            return;
        }
        signature = sb.toString();
        grid.removeAll();
        for (Driver d : store.getDrivers()) {
            grid.add(card(d));
        }
        if (store.getDrivers().isEmpty()) {
            grid.add(Ui.emptyState("No drivers", "Add a driver to start delivering"));
        }
        grid.revalidate();
        grid.repaint();
    }

    private RoundedPanel card(Driver d) {
        OrderRecord current = store.activeOrderOf(d);
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10)).accent(Theme.driverTypeColor(d.getDriverType()));
        card.setPreferredSize(new java.awt.Dimension(300, 200));

        JPanel head = Ui.transparent(new BorderLayout(10, 0));
        head.add(new Avatar(d.getName(), Theme.driverTypeColor(d.getDriverType()), 42, false), BorderLayout.WEST);
        JPanel names = Ui.transparent(new BorderLayout());
        names.add(Ui.label(d.getName(), Theme.bold(15), Theme.TEXT), BorderLayout.NORTH);
        names.add(Ui.row(4, Badge.driverType(d.getDriverType())), BorderLayout.CENTER);
        head.add(names, BorderLayout.CENTER);
        Badge state;
        if (current != null) {
            state = new Badge("Delivering", Theme.WARNING);
        } else if (d.isAvailable()) {
            state = new Badge("Available", Theme.SUCCESS);
        } else {
            state = new Badge("Off duty", Theme.MUTED);
        }
        JPanel stateHolder = Ui.transparent(new BorderLayout());
        stateHolder.add(state, BorderLayout.NORTH);
        head.add(stateHolder, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        JPanel facts = Ui.transparent(new java.awt.GridLayout(3, 1, 0, 2));
        facts.add(Ui.keyValue("Speed", String.format(Locale.US, "%.0f km/h", d.getSpeed())));
        facts.add(Ui.keyValue("To restaurant", String.format(Locale.US, "%.1f km", d.getDistanceToRestaurant())));
        facts.add(Ui.keyValue("Limit", DriverEligibility.describeLimit(d)));
        card.add(facts, BorderLayout.CENTER);

        JPanel actions = Ui.row(6);
        if (current != null) {
            FlatButton open = new FlatButton("Order #" + current.getId(), FlatButton.Style.SECONDARY).small();
            open.addActionListener(e -> session.frame().openOrder(current.getId()));
            actions.add(open);
            JLabel status = Ui.muted(StatusText.of(current.getStatus()));
            actions.add(status);
        } else {
            FlatButton duty = new FlatButton(d.isAvailable() ? "Go off duty" : "Back on duty",
                    d.isAvailable() ? FlatButton.Style.SECONDARY : FlatButton.Style.SUCCESS).small();
            duty.addActionListener(e -> Ui.attempt(this, () -> store.setOnDuty(d, !d.isAvailable())));
            actions.add(duty);
            FlatButton remove = new FlatButton("Remove", FlatButton.Style.GHOST).small();
            remove.addActionListener(e -> {
                if (Ui.confirm(this, "Remove driver", "Remove " + d.getName() + " from the fleet?")) {
                    Ui.attempt(this, () -> store.removeDriver(d));
                }
            });
            actions.add(remove);
        }
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private void addDriver() {
        JTextField name = new JTextField(16);
        JComboBox<DriverType> type = new JComboBox<>(DriverType.values());
        type.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof DriverType) {
                    setText(StatusText.of((DriverType) value));
                }
                return this;
            }
        });
        JSpinner distance = new JSpinner(new SpinnerNumberModel(1.0, 0.0, 100.0, 0.5));
        JSpinner speed = new JSpinner(new SpinnerNumberModel(20.0, 1.0, 200.0, 1.0));
        JSpinner limit = new JSpinner(new SpinnerNumberModel(5.0, 0.0, 500.0, 1.0));
        JLabel limitLabel = Ui.text("");
        Runnable updateLimit = () -> {
            DriverType t = (DriverType) type.getSelectedItem();
            switch (t) {
                case BICYCLE:
                    limitLabel.setText("Max distance (km)");
                    limit.setValue(5.0);
                    speed.setValue(15.0);
                    break;
                case MOTORCYCLE:
                    limitLabel.setText("Max distance (km)");
                    limit.setValue(25.0);
                    speed.setValue(40.0);
                    break;
                case CAR:
                    limitLabel.setText("Max items");
                    limit.setValue(30.0);
                    speed.setValue(50.0);
                    break;
                default:
                    limitLabel.setText("Battery range (km)");
                    limit.setValue(30.0);
                    speed.setValue(35.0);
                    break;
            }
        };
        type.addActionListener(e -> updateLimit.run());
        updateLimit.run();
        JPanel form = new Ui.Form().add("Name", name).add("Vehicle", type).add("To restaurant (km)", distance)
                .add("Speed (km/h)", speed).build();
        JPanel limitRow = Ui.transparent(new BorderLayout(10, 0));
        limitRow.add(limitLabel, BorderLayout.WEST);
        limitRow.add(limit, BorderLayout.CENTER);
        JPanel wrapper = Ui.transparent(new BorderLayout(0, 8));
        wrapper.add(form, BorderLayout.CENTER);
        wrapper.add(limitRow, BorderLayout.SOUTH);
        int answer = JOptionPane.showConfirmDialog(this, wrapper, "Add driver", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (answer == JOptionPane.OK_OPTION) {
            Ui.attempt(this, () -> store.addDriver((DriverType) type.getSelectedItem(), name.getText(),
                    ((Number) distance.getValue()).doubleValue(), ((Number) speed.getValue()).doubleValue(),
                    ((Number) limit.getValue()).doubleValue()));
        }
    }
}
