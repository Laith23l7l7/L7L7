package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalTime;
import java.util.Map;

import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import smartfood.presentation.model.AppSettings;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.DriverStrategyOption;
import smartfood.presentation.model.Money;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.PromptTextField;
import smartfood.presentation.ui.Refreshable;
import smartfood.presentation.ui.Stack;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Toast;
import smartfood.presentation.ui.Ui;

/** Pricing rules, promo codes, delivery zones and the dispatch strategy. */
public class SettingsPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final AppStore store;
    private final AppSettings settings;
    private final JSpinner rate = new JSpinner(new SpinnerNumberModel(1.5, 0.0, 100.0, 0.1));
    private final JComboBox<AppSettings.PeakMode> peakMode = new JComboBox<>(AppSettings.PeakMode.values());
    private final JSpinner peakMultiplier = new JSpinner(new SpinnerNumberModel(1.25, 1.0, 5.0, 0.05));
    private final JTextField peakWindows = new JTextField(16);
    private final JLabel peakNow = Ui.muted(" ");
    private final JSpinner expressSurcharge = new JSpinner(new SpinnerNumberModel(0, 0, 100, 5));
    private final JComboBox<DriverStrategyOption> strategy = new JComboBox<>(DriverStrategyOption.values());
    private final JLabel strategyHint = Ui.muted(" ");
    private final DefaultListModel<String> zones = new DefaultListModel<>();
    private final JList<String> zoneList = new JList<>(zones);
    private final DefaultListModel<String> promos = new DefaultListModel<>();
    private final JList<String> promoList = new JList<>(promos);

    public SettingsPanel(Session session) {
        super(new BorderLayout());
        setOpaque(false);
        this.store = session.store();
        this.settings = store.getSettings();

        Stack page = new Stack(14);
        JPanel columns = Ui.transparent(new GridLayout(1, 2, 14, 0));
        Stack left = new Stack(14);
        Stack right = new Stack(14);
        columns.add(left);
        columns.add(right);
        page.block(columns);

        FlatButton save = new FlatButton("Save pricing", FlatButton.Style.PRIMARY);
        save.addActionListener(e -> savePricing());
        left.block(Ui.card("Delivery & pricing", new Ui.Form()
                .add("Delivery rate (\u20AA/km)", rate)
                .add("Peak pricing", peakMode)
                .add("Peak multiplier", peakMultiplier)
                .add("Peak hours", peakWindows)
                .full(Ui.muted("Hours as ranges, e.g. 12-14, 19-21."))
                .full(peakNow)
                .add("Express surcharge %", expressSurcharge)
                .full(Ui.muted("Added on top of the fixed express fee, for new express orders."))
                .build(), save));

        strategy.addActionListener(e -> {
            DriverStrategyOption option = (DriverStrategyOption) strategy.getSelectedItem();
            strategyHint.setText(option == null ? " " : option.getDescription());
        });
        FlatButton saveStrategy = new FlatButton("Save", FlatButton.Style.PRIMARY).small();
        saveStrategy.addActionListener(e -> {
            settings.setDefaultDriverStrategy((DriverStrategyOption) strategy.getSelectedItem());
            store.fireChanged();
            Toast.show(this, "Dispatch", "Default strategy: " + strategy.getSelectedItem(), Theme.SUCCESS);
        });
        left.block(Ui.card("Dispatch", new Ui.Form().add("Default strategy", strategy).full(strategyHint).build(),
                saveStrategy));

        PromptTextField code = new PromptTextField("CODE", 10);
        JSpinner percent = new JSpinner(new SpinnerNumberModel(10, 1, 100, 5));
        FlatButton addPromo = new FlatButton("Add / update", FlatButton.Style.SECONDARY).small();
        addPromo.addActionListener(e -> {
            if (Ui.attempt(this, () -> settings.putPromoCode(code.getText(),
                    ((Number) percent.getValue()).intValue() / 100.0))) {
                code.setText("");
                reloadLists();
            }
        });
        FlatButton removePromo = new FlatButton("Remove selected", FlatButton.Style.GHOST).small();
        removePromo.addActionListener(e -> {
            String value = promoList.getSelectedValue();
            if (value != null) {
                settings.removePromoCode(value.substring(0, value.indexOf(' ')));
                reloadLists();
            }
        });
        Stack promoBody = new Stack(8);
        promoBody.block(Ui.scroll(promoList));
        promoBody.block(Ui.row(6, code, percent, Ui.muted("% off"), addPromo, removePromo));
        right.block(Ui.card("Promo codes", promoBody));

        PromptTextField zone = new PromptTextField("New zone", 14);
        FlatButton addZone = new FlatButton("Add zone", FlatButton.Style.SECONDARY).small();
        addZone.addActionListener(e -> {
            if (Ui.attempt(this, () -> settings.addDeliveryZone(zone.getText()))) {
                zone.setText("");
                reloadLists();
                store.fireChanged();
            }
        });
        FlatButton removeZone = new FlatButton("Remove selected", FlatButton.Style.GHOST).small();
        removeZone.addActionListener(e -> {
            String value = zoneList.getSelectedValue();
            if (value != null) {
                Ui.attempt(this, () -> settings.removeDeliveryZone(value));
                reloadLists();
                store.fireChanged();
            }
        });
        Stack zoneBody = new Stack(8);
        zoneBody.block(Ui.scroll(zoneList));
        zoneBody.block(Ui.row(6, zone, addZone, removeZone));
        right.block(Ui.card("Delivery zones", zoneBody));

        promoList.setVisibleRowCount(5);
        zoneList.setVisibleRowCount(5);
        add(Ui.scroll(page));
        load();
    }

    private void load() {
        rate.setValue(settings.getDeliveryRatePerKm());
        peakMode.setSelectedItem(settings.getPeakMode());
        peakMultiplier.setValue(settings.getPeakMultiplier());
        peakWindows.setText(settings.getPeakWindowsText());
        expressSurcharge.setValue((int) Math.round(settings.getExpressSurchargeRate() * 100));
        strategy.setSelectedItem(settings.getDefaultDriverStrategy());
        reloadLists();
        updatePeakNow();
    }

    private void reloadLists() {
        promos.clear();
        for (Map.Entry<String, Double> e : settings.getPromoCodes().entrySet()) {
            promos.addElement(e.getKey() + "  \u2013  " + Math.round(e.getValue() * 100) + "% off");
        }
        zones.clear();
        for (String z : settings.getDeliveryZones()) {
            zones.addElement(z);
        }
    }

    private void updatePeakNow() {
        boolean active = settings.isPeakActive(LocalTime.now());
        peakNow.setForeground(active ? Theme.WARNING.darker() : Theme.SUCCESS);
        peakNow.setText(active ? "Peak pricing applies to orders placed now" : "Normal pricing applies right now");
    }

    private void savePricing() {
        if (Ui.attempt(this, () -> {
            settings.setPeakWindows(peakWindows.getText());
            settings.setDeliveryRatePerKm(((Number) rate.getValue()).doubleValue());
            settings.setPeakMode((AppSettings.PeakMode) peakMode.getSelectedItem());
            settings.setPeakMultiplier(((Number) peakMultiplier.getValue()).doubleValue());
            settings.setExpressSurchargeRate(((Number) expressSurcharge.getValue()).intValue() / 100.0);
        })) {
            updatePeakNow();
            store.fireChanged();
            Toast.show(this, "Pricing saved", "Delivery " + Money.format(settings.getDeliveryRatePerKm())
                    + "/km, peak " + settings.getPeakMode(), Theme.SUCCESS);
        }
    }

    @Override
    public void refresh() {
        updatePeakNow();
    }
}
