package smartfood.presentation.view;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javax.swing.Timer;

import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.DemoOrderGenerator;
import smartfood.presentation.model.OrderRecord;
import smartfood.presentation.model.OrderSimulator;

/** Runs {@link OrderSimulator} on a Swing timer so the workflow plays out live. */
public class SimulationController {

    private final AppStore store;
    private final OrderSimulator simulator;
    private final DemoOrderGenerator generator;
    private final Random random = new Random();
    private final Timer timer;
    private final List<Runnable> listeners = new ArrayList<>();
    private boolean autoGenerate = true;
    private String lastEvent = "Simulation is stopped";

    public SimulationController(AppStore store) {
        this.store = store;
        this.simulator = new OrderSimulator(store);
        this.generator = new DemoOrderGenerator(store, random);
        this.timer = new Timer(3000, e -> step());
    }

    public void start() {
        timer.start();
        lastEvent = "Simulation started";
        fire();
    }

    public void stop() {
        timer.stop();
        lastEvent = "Simulation stopped";
        fire();
    }

    public boolean isRunning() {
        return timer.isRunning();
    }

    public int getIntervalSeconds() {
        return timer.getDelay() / 1000;
    }

    public void setIntervalSeconds(int seconds) {
        timer.setDelay(Math.max(1, seconds) * 1000);
        fire();
    }

    public boolean isAutoGenerate() {
        return autoGenerate;
    }

    public void setAutoGenerate(boolean autoGenerate) {
        this.autoGenerate = autoGenerate;
        fire();
    }

    public String getLastEvent() {
        return lastEvent;
    }

    /** Advances every active order once, and sometimes adds a new order. */
    public List<String> step() {
        LocalDateTime now = LocalDateTime.now();
        List<String> events = new ArrayList<>();
        try {
            if (autoGenerate && (activeOrders() < 2 || random.nextInt(100) < 30)) {
                OrderRecord created = generator.generate(now);
                events.add("#" + created.getId() + " placed by " + created.getCustomer().getName());
            }
        } catch (IllegalStateException | IllegalArgumentException ignored) {
            // No customer or restaurant can take a new order right now.
        }
        events.addAll(simulator.tick(now));
        lastEvent = events.isEmpty() ? "Waiting: no order can move right now" : String.join("  |  ", events);
        store.fireChanged();
        fire();
        return events;
    }

    public OrderRecord generateOrder() {
        OrderRecord created = generator.generate(LocalDateTime.now());
        lastEvent = "#" + created.getId() + " placed by " + created.getCustomer().getName();
        fire();
        return created;
    }

    private int activeOrders() {
        int count = 0;
        for (OrderRecord record : store.getOrders()) {
            if (record.isActive()) {
                count++;
            }
        }
        return count;
    }

    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    public void removeListener(Runnable listener) {
        listeners.remove(listener);
    }

    private void fire() {
        for (Runnable listener : new ArrayList<>(listeners)) {
            listener.run();
        }
    }
}
