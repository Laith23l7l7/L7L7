package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.AbstractTableModel;

import smartfood.domain.Restaurant;
import smartfood.domain.RestaurantMenuItem;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.Money;
import smartfood.presentation.ui.Avatar;
import smartfood.presentation.ui.Badge;
import smartfood.presentation.ui.Clickable;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.Refreshable;
import smartfood.presentation.ui.RoundedPanel;
import smartfood.presentation.ui.Stack;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Toast;
import smartfood.presentation.ui.Ui;

/** Restaurants on the left; details and an editable menu on the right. */
public class RestaurantsPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final AppStore store;
    private final Stack list = new Stack(8);
    private final JTextField name = new JTextField(18);
    private final JCheckBox open = new JCheckBox("Open for orders");
    private final JComboBox<String> zone = new JComboBox<>();
    private final JSpinner minimum = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10000.0, 5.0));
    private final MenuTableModel menuModel = new MenuTableModel();
    private final JTable menuTable = new JTable(menuModel);
    private final JPanel detail = Ui.transparent(new BorderLayout(0, 14));
    private Restaurant selected;
    private String signature = "";

    public RestaurantsPanel(Session session) {
        super(new BorderLayout(16, 0));
        setOpaque(false);
        this.store = session.store();

        JPanel left = Ui.transparent(new BorderLayout(0, 10));
        left.setPreferredSize(new Dimension(290, 100));
        FlatButton add = new FlatButton("+ New restaurant", FlatButton.Style.PRIMARY);
        add.addActionListener(e -> addRestaurant());
        left.add(add, BorderLayout.NORTH);
        left.add(Ui.scroll(list), BorderLayout.CENTER);
        add(left, BorderLayout.WEST);

        open.setOpaque(false);
        zone.setEditable(true);
        FlatButton save = new FlatButton("Save changes", FlatButton.Style.PRIMARY);
        save.addActionListener(e -> saveRestaurant());
        RoundedPanel info = Ui.card("Restaurant details", new Ui.Form()
                .add("Name", name)
                .add("Status", open)
                .add("Delivery zone", zone)
                .add("Minimum order (\u20AA)", minimum)
                .full(Ui.muted("Orders must reach the minimum food value. Only addresses in the zone are accepted."))
                .build(), save);

        Ui.styleTable(menuTable);
        menuTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        menuTable.getColumnModel().getColumn(1).setPreferredWidth(320);
        FlatButton addItem = new FlatButton("+ Add dish", FlatButton.Style.SECONDARY).small();
        addItem.addActionListener(e -> addMenuItem());
        RoundedPanel menu = Ui.card("Menu", Ui.tableScroll(menuTable), addItem);
        menu.add(Ui.muted("Edit cells directly: name, description, price and availability are saved immediately."),
                BorderLayout.SOUTH);

        detail.add(info, BorderLayout.NORTH);
        detail.add(menu, BorderLayout.CENTER);
        add(detail, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        if (selected == null || !store.getRestaurants().contains(selected)) {
            selected = store.getRestaurants().isEmpty() ? null : store.getRestaurants().get(0);
            signature = "";
        }
        StringBuilder sb = new StringBuilder().append(selected == null ? 0 : selected.getId());
        for (Restaurant r : store.getRestaurants()) {
            sb.append('|').append(r.getName()).append(r.isOpen()).append(r.getDeliveryZone())
                    .append(r.getMinimumOrderValue()).append(r.getMenuItems().size());
        }
        if (sb.toString().equals(signature)) {
            return;
        }
        boolean selectionChanged = !signature.startsWith(String.valueOf(selected == null ? 0 : selected.getId()) + "|");
        signature = sb.toString();

        list.removeAll();
        for (Restaurant r : store.getRestaurants()) {
            list.block(card(r));
        }
        list.revalidate();
        list.repaint();

        zone.removeAllItems();
        for (String z : store.getSettings().getDeliveryZones()) {
            zone.addItem(z);
        }
        detail.setVisible(selected != null);
        if (selected != null && selectionChanged) {
            loadSelected();
        }
        menuModel.setRestaurant(selected);
    }

    private void loadSelected() {
        name.setText(selected.getName());
        open.setSelected(selected.isOpen());
        zone.setSelectedItem(selected.getDeliveryZone());
        minimum.setValue(selected.getMinimumOrderValue());
    }

    private RoundedPanel card(Restaurant r) {
        boolean isSelected = r == selected;
        RoundedPanel card = new RoundedPanel(new BorderLayout(10, 0)).padding(10, 12, 10, 12);
        card.borderColor(isSelected ? Theme.PRIMARY : Theme.BORDER).borderWidth(isSelected ? 2 : 1);
        if (isSelected) {
            card.fill(Theme.PRIMARY_SOFT);
        }
        card.add(new Avatar(r.getName(), Theme.paletteColor(r.getId()), 38, true), BorderLayout.WEST);
        JPanel texts = Ui.transparent(new BorderLayout());
        texts.add(Ui.label(r.getName(), Theme.bold(13), Theme.TEXT), BorderLayout.NORTH);
        texts.add(Ui.muted(r.getMenuItems().size() + " dishes \u00B7 min " + Money.format(r.getMinimumOrderValue())),
                BorderLayout.CENTER);
        card.add(texts, BorderLayout.CENTER);
        card.add(r.isOpen() ? new Badge("Open", Theme.SUCCESS) : new Badge("Closed", Theme.DANGER), BorderLayout.EAST);
        Clickable.install(card, () -> {
            selected = r;
            signature = "";
            refresh();
            loadSelected();
        }, Theme.PRIMARY, isSelected ? Theme.PRIMARY : Theme.BORDER);
        return card;
    }

    private void saveRestaurant() {
        if (selected == null) {
            return;
        }
        Object z = zone.getEditor().getItem();
        String zoneText = z == null ? "" : z.toString().trim();
        if (Ui.attempt(this, () -> {
            if (!zoneText.isEmpty() && !store.getSettings().getDeliveryZones().contains(zoneText)) {
                store.getSettings().addDeliveryZone(zoneText);
            }
            store.updateRestaurant(selected, name.getText(), open.isSelected(), zoneText,
                    ((Number) minimum.getValue()).doubleValue());
        })) {
            Toast.show(this, "Saved", selected.getName() + " was updated", Theme.SUCCESS);
        }
    }

    private void addRestaurant() {
        JTextField newName = new JTextField(18);
        JComboBox<String> newZone = new JComboBox<>(store.getSettings().getDeliveryZones().toArray(new String[0]));
        JSpinner newMin = new JSpinner(new SpinnerNumberModel(20.0, 0.0, 10000.0, 5.0));
        JPanel form = new Ui.Form().add("Name", newName).add("Zone", newZone).add("Minimum (\u20AA)", newMin).build();
        int answer = javax.swing.JOptionPane.showConfirmDialog(this, form, "New restaurant",
                javax.swing.JOptionPane.OK_CANCEL_OPTION, javax.swing.JOptionPane.PLAIN_MESSAGE);
        if (answer == javax.swing.JOptionPane.OK_OPTION) {
            Ui.attempt(this, () -> {
                selected = store.addRestaurant(newName.getText(), true, (String) newZone.getSelectedItem(),
                        ((Number) newMin.getValue()).doubleValue());
                signature = "";
                refresh();
                loadSelected();
            });
        }
    }

    private void addMenuItem() {
        if (selected == null) {
            return;
        }
        JTextField dish = new JTextField(18);
        JTextField description = new JTextField(24);
        JSpinner price = new JSpinner(new SpinnerNumberModel(10.0, 0.0, 10000.0, 0.5));
        JPanel form = new Ui.Form().add("Name", dish).add("Description", description).add("Price (\u20AA)", price)
                .build();
        int answer = javax.swing.JOptionPane.showConfirmDialog(this, form, "New dish for " + selected.getName(),
                javax.swing.JOptionPane.OK_CANCEL_OPTION, javax.swing.JOptionPane.PLAIN_MESSAGE);
        if (answer == javax.swing.JOptionPane.OK_OPTION) {
            Ui.attempt(this, () -> store.addMenuItem(selected, dish.getText(), description.getText(),
                    ((Number) price.getValue()).doubleValue(), true));
        }
    }

    /** Editable menu of the selected restaurant. */
    private final class MenuTableModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private final String[] columns = {"Dish", "Description", "Price (\u20AA)", "Available"};
        private List<RestaurantMenuItem> items = new ArrayList<>();

        void setRestaurant(Restaurant r) {
            items = r == null ? new ArrayList<RestaurantMenuItem>() : new ArrayList<>(r.getMenuItems());
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return items.size();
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
            return column == 2 ? Double.class : column == 3 ? Boolean.class : String.class;
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return true;
        }

        @Override
        public Object getValueAt(int row, int column) {
            RestaurantMenuItem item = items.get(row);
            switch (column) {
                case 0:
                    return item.getMeal().getName();
                case 1:
                    return item.getMeal().getDescription();
                case 2:
                    return item.getPrice();
                default:
                    return item.isAvailable();
            }
        }

        @Override
        public void setValueAt(Object value, int row, int column) {
            RestaurantMenuItem item = items.get(row);
            String dish = column == 0 ? String.valueOf(value) : item.getMeal().getName();
            String description = column == 1 ? String.valueOf(value) : item.getMeal().getDescription();
            double price = column == 2 && value != null ? ((Number) value).doubleValue() : item.getPrice();
            boolean available = column == 3 ? (Boolean) value : item.isAvailable();
            Ui.attempt(RestaurantsPanel.this, () -> store.updateMenuItem(item, dish, description, price, available));
            fireTableRowsUpdated(row, row);
        }
    }
}
