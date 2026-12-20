package smartfood.presentation.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import smartfood.domain.Order;
import smartfood.domain.OrderStatus;

/**
 * Plays the roles of restaurant, dispatcher and driver: each tick moves every
 * active order one step further through the real domain workflow.
 */
public class OrderSimulator {

    /** Scheduled orders start preparing this many minutes before delivery. */
    public static final int SCHEDULED_PREP_MINUTES = 30;

    private final AppStore store;

    public OrderSimulator(AppStore store) {
        this.store = store;
    }

    /** @return a description of what changed for each order, oldest first */
    public List<String> tick(LocalDateTime now) {
        List<String> events = new ArrayList<>();
        for (OrderRecord record : new ArrayList<>(store.getOrders())) {
            if (record.isActive()) {
                String event = advance(record, now);
                if (event != null) {
                    events.add(event);
                }
            }
        }
        return events;
    }

    /** @return what happened, or {@code null} if the order has to wait */
    public String advance(OrderRecord record, LocalDateTime now) {
        Order order = record.getOrder();
        int id = record.getId();
        switch (order.getStatus()) {
            case PENDING:
                store.advance(record);
                return "#" + id + " confirmed by " + record.getRestaurant().getName();
            case CONFIRMED:
                LocalDateTime scheduled = record.getScheduledTime();
                if (scheduled != null && now.isBefore(scheduled.minusMinutes(SCHEDULED_PREP_MINUTES))) {
                    return null;
                }
                store.advance(record);
                return "#" + id + " is being prepared";
            case PREPARING:
                store.advance(record);
                return "#" + id + " is ready for pickup";
            case READY:
                if (order.getAssignedDriver() == null) {
                    try {
                        return "#" + id + " assigned to "
                                + store.assignDriver(record, store.getSettings().getDefaultDriverStrategy()).getName();
                    } catch (IllegalStateException noDriver) {
                        return null;
                    }
                }
                store.advance(record);
                return "#" + id + " is out for delivery";
            case OUT_FOR_DELIVERY:
                if (!record.isPaid()) {
                    store.payCash(record, roundUp(order.getTotal()));
                }
                store.advance(record);
                return "#" + id + " delivered";
            default:
                return null;
        }
    }

    /** Customers paying cash on delivery round up to the next whole amount. */
    static double roundUp(double amount) {
        return Math.ceil(amount - 1e-9);
    }

    /** @return true when the order cannot move until a driver is free */
    public boolean isWaitingForDriver(OrderRecord record) {
        return record.getStatus() == OrderStatus.READY && record.getOrder().getAssignedDriver() == null
                && DriverEligibility.eligibleDrivers(store.getDrivers(), record.getOrder()).isEmpty();
    }
}
