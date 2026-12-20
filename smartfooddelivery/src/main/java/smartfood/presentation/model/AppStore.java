package smartfood.presentation.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import smartfood.domain.BicycleDriver;
import smartfood.domain.CarDriver;
import smartfood.domain.Driver;
import smartfood.domain.DriverType;
import smartfood.domain.ElectricVehicleDriver;
import smartfood.domain.Meal;
import smartfood.domain.MotorcycleDriver;
import smartfood.domain.Order;
import smartfood.domain.OrderStatus;
import smartfood.domain.Payment;
import smartfood.domain.PaymentStatus;
import smartfood.domain.Restaurant;
import smartfood.domain.RestaurantMenuItem;
import smartfood.domain.user;
import smartfood.service.CashPaymentService;
import smartfood.service.DistanceBasedDeliveryCostStrategy;
import smartfood.service.DriverAssignmentService;
import smartfood.service.OrderService;

/**
 * In-memory state of the application. Every screen reads from here and calls
 * these methods, which delegate the business rules to the domain and services.
 */
public class AppStore {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final List<user> users = new ArrayList<>();
    private final List<Restaurant> restaurants = new ArrayList<>();
    private final List<Driver> drivers = new ArrayList<>();
    private final List<OrderRecord> orders = new ArrayList<>();
    private final Map<Integer, CartModel> carts = new HashMap<>();
    private final List<Runnable> listeners = new ArrayList<>();

    private final AppSettings settings = new AppSettings();
    private final NotificationCenter notifications;
    private final OrderService orderService;
    private final CheckoutService checkout;

    private int nextOrderId = 1;
    private int nextUserId = 1;
    private int nextRestaurantId = 1;
    private int nextMenuItemId = 1;
    private int nextDriverId = 1;

    public AppStore() {
        this(new NotificationCenter());
    }

    public AppStore(NotificationCenter notifications) {
        this.notifications = notifications;
        this.orderService = new OrderService(new CashPaymentService(), notifications);
        this.checkout = new CheckoutService(this);
    }

    // ================================================================ events

    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    public void removeListener(Runnable listener) {
        listeners.remove(listener);
    }

    public void fireChanged() {
        for (Runnable listener : new ArrayList<>(listeners)) {
            listener.run();
        }
    }

    // ============================================================== services

    public AppSettings getSettings() {
        return settings;
    }

    public NotificationCenter getNotifications() {
        return notifications;
    }

    public OrderService getOrderService() {
        return orderService;
    }

    public CheckoutService getCheckout() {
        return checkout;
    }

    // ================================================================= users

    public List<user> getUsers() {
        return Collections.unmodifiableList(users);
    }

    public user findUserByEmail(String email) {
        if (email == null) {
            return null;
        }
        for (user u : users) {
            if (u.getEmail() != null && u.getEmail().equalsIgnoreCase(email.trim())) {
                return u;
            }
        }
        return null;
    }

    public user registerUser(String name, String email, String password, String role) {
        validateUser(null, name, email, password, role);
        user created = new user(nextUserId++, name.trim(), email.trim(), password, role);
        users.add(created);
        fireChanged();
        return created;
    }

    /** Updates a user; a blank password keeps the current one. */
    public void updateUser(user target, String name, String email, String password, String role) {
        boolean keepPassword = password == null || password.isEmpty();
        validateUser(target, name, email, keepPassword ? target.getPassword() : password, role);
        target.setName(name.trim());
        target.setEmail(email.trim());
        if (!keepPassword) {
            target.setPassword(password);
        }
        target.setRole(role);
        fireChanged();
    }

    public void deleteUser(user target, user actingUser) {
        if (target == actingUser) {
            throw new IllegalStateException("You cannot delete your own account");
        }
        if (!ordersOf(target).isEmpty()) {
            throw new IllegalStateException(target.getName() + " has orders and cannot be deleted");
        }
        users.remove(target);
        carts.remove(target.getId());
        fireChanged();
    }

    private void validateUser(user target, String name, String email, String password, String role) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name is required");
        }
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("Enter a valid email address");
        }
        user existing = findUserByEmail(email);
        if (existing != null && existing != target) {
            throw new IllegalArgumentException("An account with this email already exists");
        }
        if (password == null || password.length() < 4) {
            throw new IllegalArgumentException("Password must have at least 4 characters");
        }
        if (!Roles.isValid(role)) {
            throw new IllegalArgumentException("Choose a valid role");
        }
    }

    public CartModel cartFor(user customer) {
        CartModel cart = carts.get(customer.getId());
        if (cart == null) {
            cart = new CartModel();
            carts.put(customer.getId(), cart);
        }
        return cart;
    }

    // =========================================================== restaurants

    public List<Restaurant> getRestaurants() {
        return Collections.unmodifiableList(restaurants);
    }

    public Restaurant addRestaurant(String name, boolean open, String zone, double minimum) {
        validateRestaurant(name, minimum);
        Restaurant restaurant = new Restaurant(nextRestaurantId++, name.trim(), open);
        restaurant.setDeliveryZone(zone == null ? "" : zone.trim());
        restaurant.setMinimumOrderValue(minimum);
        restaurants.add(restaurant);
        fireChanged();
        return restaurant;
    }

    public void updateRestaurant(Restaurant restaurant, String name, boolean open, String zone, double minimum) {
        validateRestaurant(name, minimum);
        restaurant.setName(name.trim());
        restaurant.setOpen(open);
        restaurant.setDeliveryZone(zone == null ? "" : zone.trim());
        restaurant.setMinimumOrderValue(minimum);
        fireChanged();
    }

    private static void validateRestaurant(String name, double minimum) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Restaurant name is required");
        }
        if (!Double.isFinite(minimum) || minimum < 0) {
            throw new IllegalArgumentException("Minimum order must be zero or more");
        }
    }

    public RestaurantMenuItem addMenuItem(Restaurant restaurant, String name, String description,
            double price, boolean available) {
        validateMenuItem(name, price);
        int id = nextMenuItemId++;
        RestaurantMenuItem item = new RestaurantMenuItem(id, restaurant,
                new Meal(id, name.trim(), description == null ? "" : description.trim()), price, available);
        restaurant.addMenuItem(item);
        fireChanged();
        return item;
    }

    public void updateMenuItem(RestaurantMenuItem item, String name, String description,
            double price, boolean available) {
        validateMenuItem(name, price);
        item.getMeal().setName(name.trim());
        item.getMeal().setDescription(description == null ? "" : description.trim());
        item.setPrice(price);
        item.setAvailable(available);
        fireChanged();
    }

    private static void validateMenuItem(String name, double price) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Meal name is required");
        }
        if (!Double.isFinite(price) || price < 0) {
            throw new IllegalArgumentException("Price must be zero or more");
        }
    }

    // =============================================================== drivers

    public List<Driver> getDrivers() {
        return Collections.unmodifiableList(drivers);
    }

    /**
     * Creates a driver of the given type. {@code limit} is the maximum distance
     * (bicycle, motorcycle), battery range (electric) or item count (car).
     */
    public Driver addDriver(DriverType type, String name, double distanceToRestaurant,
            double speed, double limit) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Driver name is required");
        }
        int id = nextDriverId++;
        String clean = name.trim();
        Driver driver;
        switch (type) {
            case BICYCLE:
                driver = new BicycleDriver(id, clean, distanceToRestaurant, speed, limit);
                break;
            case MOTORCYCLE:
                driver = new MotorcycleDriver(id, clean, distanceToRestaurant, speed, limit);
                break;
            case CAR:
                driver = new CarDriver(id, clean, distanceToRestaurant, speed, (int) Math.round(limit));
                break;
            case ELECTRIC_VEHICLE:
                driver = new ElectricVehicleDriver(id, clean, distanceToRestaurant, speed, limit);
                break;
            default:
                driver = new Driver(id, clean, distanceToRestaurant, speed);
                break;
        }
        drivers.add(driver);
        fireChanged();
        return driver;
    }

    public OrderRecord activeOrderOf(Driver driver) {
        for (OrderRecord record : orders) {
            if (record.isActive() && record.getOrder().getAssignedDriver() == driver) {
                return record;
            }
        }
        return null;
    }

    public void removeDriver(Driver driver) {
        if (activeOrderOf(driver) != null) {
            throw new IllegalStateException(driver.getName() + " is delivering an order");
        }
        drivers.remove(driver);
        fireChanged();
    }

    /** Takes a driver off duty (busy) or back on duty (available). */
    public void setOnDuty(Driver driver, boolean onDuty) {
        if (activeOrderOf(driver) != null) {
            throw new IllegalStateException(driver.getName() + " is delivering an order");
        }
        if (onDuty) {
            driver.markAvailable();
        } else if (driver.isAvailable()) {
            driver.markBusy();
        }
        fireChanged();
    }

    // ================================================================ orders

    public List<OrderRecord> getOrders() {
        return Collections.unmodifiableList(orders);
    }

    public List<OrderRecord> ordersOf(user customer) {
        List<OrderRecord> result = new ArrayList<>();
        for (OrderRecord record : orders) {
            if (record.getCustomer() == customer) {
                result.add(record);
            }
        }
        return result;
    }

    public OrderRecord findOrder(int id) {
        for (OrderRecord record : orders) {
            if (record.getId() == id) {
                return record;
            }
        }
        return null;
    }

    public boolean owns(user customer, int orderId) {
        OrderRecord record = findOrder(orderId);
        return record != null && record.getCustomer() == customer;
    }

    public int peekNextOrderId() {
        return nextOrderId;
    }

    void addOrder(OrderRecord record) {
        orders.add(record);
        nextOrderId = Math.max(nextOrderId, record.getId() + 1);
    }

    /** @return the label of the next workflow step, or {@code null} at the end */
    public static String nextActionLabel(OrderStatus status) {
        switch (status) {
            case PENDING:
                return "Confirm";
            case CONFIRMED:
                return "Start preparing";
            case PREPARING:
                return "Mark ready";
            case READY:
                return "Send out";
            case OUT_FOR_DELIVERY:
                return "Mark delivered";
            default:
                return null;
        }
    }

    public void advance(OrderRecord record) {
        Order order = record.getOrder();
        switch (order.getStatus()) {
            case PENDING:
                order.confirm();
                break;
            case CONFIRMED:
                order.startPreparing();
                break;
            case PREPARING:
                order.markReady();
                break;
            case READY:
                order.markOutForDelivery();
                break;
            case OUT_FOR_DELIVERY:
                order.markDelivered();
                break;
            default:
                throw new IllegalStateException("Order #" + record.getId() + " is already "
                        + StatusText.of(order.getStatus()).toLowerCase());
        }
        fireChanged();
    }

    public void cancel(OrderRecord record) {
        record.getOrder().cancel();
        fireChanged();
    }

    public Driver assignDriver(OrderRecord record, DriverStrategyOption option) {
        Driver driver = new DriverAssignmentService(option.create())
                .assignDriver(record.getOrder(), new ArrayList<>(drivers));
        fireChanged();
        return driver;
    }

    public void assignDriver(OrderRecord record, Driver driver) {
        DriverEligibility check = DriverEligibility.evaluate(driver, record.getOrder());
        if (!check.isEligible()) {
            throw new IllegalStateException(driver.getName() + ": " + check.getReason());
        }
        record.getOrder().assignDriver(driver);
        fireChanged();
    }

    public Payment payCash(OrderRecord record, double amountReceived) {
        Payment receipt = orderService.payInCash(record.getOrder(), amountReceived);
        record.addReceipt(receipt);
        String text = receipt.getStatus() == PaymentStatus.COMPLETED
                ? "Order #" + record.getId() + " paid " + Money.format(receipt.getAmountReceived())
                        + " in cash, change " + Money.format(receipt.getChangeDue())
                : "Payment for order #" + record.getId() + " failed: received "
                        + Money.format(receipt.getAmountReceived()) + " of " + Money.format(receipt.getAmountDue());
        notifications.post(RecipientType.CUSTOMER, record.getCustomer().getId(),
                record.getCustomer().getName(), record.getId(), text);
        fireChanged();
        return receipt;
    }

    /** Recalculates the delivery fee with the current rate per kilometer. */
    public void updateDeliveryDistance(OrderRecord record, double distanceKm) {
        record.getOrder().calculateDeliveryCost(distanceKm,
                new DistanceBasedDeliveryCostStrategy(settings.getDeliveryRatePerKm()));
        fireChanged();
    }

    public void applyPricingPlan(OrderRecord record, PricingPlan plan) {
        record.getOrder().applyPricingStrategy(plan.asStrategy());
        record.setPricingPlan(plan);
        fireChanged();
    }
}
