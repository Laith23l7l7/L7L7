package smartfood.presentation.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import java.util.function.Supplier;

import smartfood.domain.Driver;
import smartfood.domain.Order;
import smartfood.domain.OrderStatus;
import smartfood.domain.Restaurant;
import smartfood.domain.user;
import smartfood.service.NotificationService;

/**
 * Receives the events of the order workflow (Observer pattern) and keeps them
 * as an inbox that the screens can filter, count and display.
 */
public class NotificationCenter implements NotificationService {

    private final List<AppNotification> entries = new ArrayList<>();
    private final List<Consumer<AppNotification>> listeners = new ArrayList<>();
    private final Map<Integer, Long> lastSeenByUser = new HashMap<>();
    private final Supplier<LocalDateTime> clock;
    private long nextSequence = 1;

    public NotificationCenter() {
        this(LocalDateTime::now);
    }

    public NotificationCenter(Supplier<LocalDateTime> clock) {
        this.clock = clock;
    }

    // ------------------------------------------------------------ NotificationService

    @Override
    public void notifyStatusChanged(Order order, OrderStatus previousStatus, OrderStatus newStatus) {
        post(RecipientType.SYSTEM, 0, "Operations", order.getOrderId(),
                "Order #" + order.getOrderId() + " moved from " + StatusText.of(previousStatus)
                        + " to " + StatusText.of(newStatus));
    }

    @Override
    public void notifyDriverAssigned(user customer, Order order, Driver driver) {
        post(RecipientType.CUSTOMER, customer.getId(), customer.getName(), order.getOrderId(),
                driver.getName() + " (" + StatusText.of(driver.getDriverType()) + ") will deliver your order #"
                        + order.getOrderId());
    }

    @Override
    public void notifyRestaurantOrderStatus(Restaurant restaurant, Order order, OrderStatus status) {
        String text = status == OrderStatus.CONFIRMED
                ? "New order #" + order.getOrderId() + " confirmed - please start preparing it"
                : "Order #" + order.getOrderId() + " is " + StatusText.of(status).toLowerCase();
        post(RecipientType.RESTAURANT, restaurant.getId(), restaurant.getName(), order.getOrderId(), text);
    }

    @Override
    public void notifyDriverAssignment(Driver driver, Order order) {
        post(RecipientType.DRIVER, driver.getId(), driver.getName(), order.getOrderId(),
                "You were assigned order #" + order.getOrderId());
    }

    @Override
    public void notifyDriverOrderStatus(Driver driver, Order order, OrderStatus status) {
        String text = status == OrderStatus.READY
                ? "Order #" + order.getOrderId() + " is ready for pickup"
                : "Order #" + order.getOrderId() + " is " + StatusText.of(status).toLowerCase();
        post(RecipientType.DRIVER, driver.getId(), driver.getName(), order.getOrderId(), text);
    }

    @Override
    public void notifyCustomerDeliveryStatus(user customer, Order order, OrderStatus status) {
        String text = status == OrderStatus.DELIVERED
                ? "Your order #" + order.getOrderId() + " was delivered. Enjoy your meal!"
                : "Your order #" + order.getOrderId() + " is on its way";
        post(RecipientType.CUSTOMER, customer.getId(), customer.getName(), order.getOrderId(), text);
    }

    // ------------------------------------------------------------------ inbox

    /** Adds an application message, for example a payment receipt or a new order. */
    public AppNotification post(RecipientType type, int recipientId, String recipientName,
            int orderId, String message) {
        AppNotification entry = new AppNotification(nextSequence++, clock.get(), type,
                recipientId, recipientName, orderId, message);
        entries.add(entry);
        for (Consumer<AppNotification> listener : new ArrayList<>(listeners)) {
            listener.accept(entry);
        }
        return entry;
    }

    public List<AppNotification> getAll() {
        return Collections.unmodifiableList(entries);
    }

    /**
     * Messages a user may read. Administrators read everything. Customers read
     * messages addressed to them and workflow events of their own orders.
     */
    public List<AppNotification> visibleTo(user viewer, IntPredicate ownsOrder) {
        List<AppNotification> visible = new ArrayList<>();
        for (AppNotification entry : entries) {
            if (isVisibleTo(entry, viewer, ownsOrder)) {
                visible.add(entry);
            }
        }
        return visible;
    }

    public boolean isVisibleTo(AppNotification entry, user viewer, IntPredicate ownsOrder) {
        if (viewer == null) {
            return false;
        }
        if (Roles.isAdmin(viewer)) {
            return true;
        }
        if (entry.getRecipientType() == RecipientType.CUSTOMER) {
            return entry.getRecipientId() == viewer.getId();
        }
        return entry.getRecipientType() == RecipientType.SYSTEM
                && entry.getOrderId() > 0 && ownsOrder.test(entry.getOrderId());
    }

    public List<AppNotification> forOrder(int orderId) {
        List<AppNotification> result = new ArrayList<>();
        for (AppNotification entry : entries) {
            if (entry.getOrderId() == orderId) {
                result.add(entry);
            }
        }
        return result;
    }

    public long getLastSeen(user viewer) {
        Long seen = lastSeenByUser.get(viewer.getId());
        return seen == null ? 0 : seen;
    }

    public int unreadCount(user viewer, IntPredicate ownsOrder) {
        long seen = getLastSeen(viewer);
        int count = 0;
        for (AppNotification entry : entries) {
            if (entry.getSequence() > seen && isVisibleTo(entry, viewer, ownsOrder)) {
                count++;
            }
        }
        return count;
    }

    public void markAllRead(user viewer) {
        lastSeenByUser.put(viewer.getId(), nextSequence - 1);
    }

    public void clear() {
        entries.clear();
    }

    public void addListener(Consumer<AppNotification> listener) {
        listeners.add(listener);
    }

    public void removeListener(Consumer<AppNotification> listener) {
        listeners.remove(listener);
    }
}
