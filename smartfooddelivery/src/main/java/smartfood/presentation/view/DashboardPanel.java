package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;

import smartfood.domain.OrderStatus;
import smartfood.domain.OrderType;
import smartfood.presentation.model.AppNotification;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.DashboardStats;
import smartfood.presentation.model.Money;
import smartfood.presentation.model.OrderRecord;
import smartfood.presentation.model.StatusText;
import smartfood.presentation.ui.BarChart;
import smartfood.presentation.ui.Badge;
import smartfood.presentation.ui.Clickable;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.Refreshable;
import smartfood.presentation.ui.RoundedPanel;
import smartfood.presentation.ui.Stack;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Toast;
import smartfood.presentation.ui.Ui;

/** Live figures, charts, recent activity and the simulation controls. */
public class DashboardPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final Session session;
    private final AppStore store;
    private final SimulationController simulation;
    private final JPanel kpis = Ui.transparent(new GridLayout(2, 4, 12, 12));
    private final BarChart statusChart = new BarChart();
    private final BarChart revenueChart = new BarChart().formatter(Money::format).labelWidth(140);
    private final BarChart typeChart = new BarChart();
    private final Stack activity = new Stack(8);
    private final Badge simState = new Badge("Stopped", Theme.MUTED);
    private final FlatButton startStop = new FlatButton("Start simulation", FlatButton.Style.PRIMARY);
    private final JLabel simEvent = Ui.muted(" ");
    private final JLabel speedLabel = Ui.muted("");

    public DashboardPanel(Session session) {
        super(new BorderLayout());
        setOpaque(false);
        this.session = session;
        this.store = session.store();
        this.simulation = session.simulation();

        Stack page = new Stack(14);
        page.block(kpis);

        JPanel row = Ui.transparent(new BorderLayout(14, 0));
        RoundedPanel sim = simulationCard();
        sim.setPreferredSize(new Dimension(380, sim.getPreferredSize().height));
        row.add(sim, BorderLayout.WEST);
        row.add(Ui.card("Orders by status", statusChart), BorderLayout.CENTER);
        page.block(row);

        JPanel charts = Ui.transparent(new GridLayout(1, 3, 14, 0));
        charts.add(Ui.card("Revenue by restaurant", revenueChart));
        charts.add(Ui.card("Orders by type", typeChart));
        charts.add(Ui.card("Recent activity", activity));
        page.block(charts);

        add(Ui.scroll(page));
        simulation.addListener(this::updateSimulation);
        updateSimulation();
    }

    private RoundedPanel simulationCard() {
        Stack body = new Stack(10);
        body.block(Ui.wrapped("The simulator plays the restaurants, the dispatcher and the drivers. Every tick it "
                + "moves each active order one step through the real domain workflow, assigns drivers with the "
                + "default strategy and collects cash on delivery.", 330, Theme.regular(12), Theme.MUTED));
        startStop.addActionListener(e -> {
            if (simulation.isRunning()) {
                simulation.stop();
            } else {
                simulation.start();
            }
        });
        FlatButton step = new FlatButton("Step once", FlatButton.Style.SECONDARY);
        step.addActionListener(e -> simulation.step());
        FlatButton generate = new FlatButton("New random order", FlatButton.Style.SECONDARY);
        generate.addActionListener(e -> {
            if (Ui.attempt(this, () -> {
                OrderRecord r = simulation.generateOrder();
                Toast.show(this, "Order #" + r.getId() + " placed",
                        r.getCustomer().getName() + " ordered from " + r.getRestaurant().getName(), Theme.PRIMARY);
            })) {
                store.fireChanged();
            }
        });
        body.block(Ui.row(8, startStop, step));
        body.block(Ui.row(8, generate));

        JSlider speed = new JSlider(1, 10, simulation.getIntervalSeconds());
        speed.setOpaque(false);
        speed.addChangeListener(e -> simulation.setIntervalSeconds(speed.getValue()));
        JPanel speedRow = Ui.transparent(new BorderLayout(8, 0));
        speedRow.add(Ui.muted("Tick every"), BorderLayout.WEST);
        speedRow.add(speed, BorderLayout.CENTER);
        speedRow.add(speedLabel, BorderLayout.EAST);
        body.block(speedRow);

        JCheckBox auto = new JCheckBox("Customers place new orders automatically", simulation.isAutoGenerate());
        auto.setOpaque(false);
        auto.addActionListener(e -> simulation.setAutoGenerate(auto.isSelected()));
        body.block(auto);
        body.block(simEvent);
        return Ui.card("Live simulation", body, simState);
    }

    private void updateSimulation() {
        boolean running = simulation.isRunning();
        simState.setText(running ? "Running" : "Stopped");
        simState.setColors(running ? Theme.SUCCESS : Theme.MUTED);
        startStop.setText(running ? "Stop simulation" : "Start simulation");
        startStop.setStyle(running ? FlatButton.Style.DANGER : FlatButton.Style.PRIMARY);
        speedLabel.setText(simulation.getIntervalSeconds() + " s");
        simEvent.setText("<html><body style='width:320px'>" + Ui.escape(simulation.getLastEvent()) + "</body></html>");
    }

    @Override
    public void refresh() {
        DashboardStats stats = DashboardStats.compute(store.getOrders(), store.getDrivers(), store.getRestaurants());
        kpis.removeAll();
        kpis.add(kpi("Total orders", String.valueOf(stats.getTotalOrders()), "All time", Theme.INFO, MainFrame.BOARD));
        kpis.add(kpi("Active orders", String.valueOf(stats.getActiveOrders()),
                stats.getUnpaidActive() + " not paid yet", Theme.PRIMARY, MainFrame.BOARD));
        kpis.add(kpi("Delivered", String.valueOf(stats.getDelivered()), "Completed orders", Theme.SUCCESS,
                MainFrame.BOARD));
        kpis.add(kpi("Cancelled", String.valueOf(stats.getCancelled()), "Cancelled while pending", Theme.DANGER,
                MainFrame.BOARD));
        kpis.add(kpi("Revenue", Money.format(stats.getRevenue()), "Completed cash payments", Theme.TEAL,
                MainFrame.BOARD));
        kpis.add(kpi("Average order", Money.format(stats.getAverageOrderValue()), "Per paid order", Theme.VIOLET,
                MainFrame.BOARD));
        kpis.add(kpi("Drivers available", String.valueOf(stats.getAvailableDrivers()),
                stats.getBusyDrivers() + " busy or off duty", Theme.SUCCESS, MainFrame.DRIVERS));
        kpis.add(kpi("Restaurants", String.valueOf(store.getRestaurants().size()), openCount() + " open now",
                Theme.WARNING, MainFrame.RESTAURANTS));
        kpis.revalidate();

        List<BarChart.Bar> statusBars = new ArrayList<>();
        for (Map.Entry<OrderStatus, Integer> e : stats.getByStatus().entrySet()) {
            statusBars.add(new BarChart.Bar(StatusText.of(e.getKey()), e.getValue(), Theme.statusColor(e.getKey())));
        }
        statusChart.setBars(statusBars);

        List<BarChart.Bar> revenueBars = new ArrayList<>();
        int i = 0;
        for (Map.Entry<String, Double> e : stats.getRevenueByRestaurant().entrySet()) {
            revenueBars.add(new BarChart.Bar(e.getKey(), e.getValue(), Theme.paletteColor(++i)));
        }
        revenueChart.setBars(revenueBars);

        List<BarChart.Bar> typeBars = new ArrayList<>();
        for (Map.Entry<OrderType, Integer> e : stats.getByType().entrySet()) {
            typeBars.add(new BarChart.Bar(StatusText.of(e.getKey()), e.getValue(), Theme.typeColor(e.getKey())));
        }
        typeChart.setBars(typeBars);

        activity.removeAll();
        List<AppNotification> all = new ArrayList<>(store.getNotifications().getAll());
        Collections.reverse(all);
        int shown = 0;
        for (AppNotification n : all) {
            if (shown++ == 7) {
                break;
            }
            JPanel row = Ui.transparent(new BorderLayout(8, 0));
            row.add(Ui.label(Theme.clock(n.getTime()), Theme.regular(11), Theme.FAINT), BorderLayout.WEST);
            row.add(Ui.wrapped(n.getMessage(), 210, Theme.regular(12), Theme.TEXT), BorderLayout.CENTER);
            activity.block(row);
        }
        if (all.isEmpty()) {
            activity.block(Ui.muted("No activity yet"));
        }
        activity.revalidate();
        revalidate();
        repaint();
    }

    private int openCount() {
        int open = 0;
        for (smartfood.domain.Restaurant r : store.getRestaurants()) {
            if (r.isOpen()) {
                open++;
            }
        }
        return open;
    }

    private RoundedPanel kpi(String title, String value, String caption, Color color, String target) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 4)).accent(color).padding(14, 18, 14, 16);
        card.add(Ui.label(title, Theme.regular(12), Theme.MUTED), BorderLayout.NORTH);
        card.add(Ui.label(value, Theme.bold(26), Theme.TEXT), BorderLayout.CENTER);
        card.add(Ui.label(caption, Theme.regular(11), Theme.FAINT), BorderLayout.SOUTH);
        Clickable.install(card, () -> session.frame().navigate(target), color, Theme.BORDER);
        return card;
    }
}
