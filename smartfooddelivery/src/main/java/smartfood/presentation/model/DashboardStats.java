package smartfood.presentation.model;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import smartfood.domain.Driver;
import smartfood.domain.OrderStatus;
import smartfood.domain.OrderType;
import smartfood.domain.Payment;
import smartfood.domain.Restaurant;

/** Figures shown on the administrator dashboard. */
public final class DashboardStats {

    private final int totalOrders;
    private final int activeOrders;
    private final int unpaidActive;
    private final double revenue;
    private final int paidOrders;
    private final int availableDrivers;
    private final int busyDrivers;
    private final Map<OrderStatus, Integer> byStatus;
    private final Map<OrderType, Integer> byType;
    private final Map<String, Double> revenueByRestaurant;

    private DashboardStats(int totalOrders, int activeOrders, int unpaidActive, double revenue, int paidOrders,
            int availableDrivers, int busyDrivers, Map<OrderStatus, Integer> byStatus,
            Map<OrderType, Integer> byType, Map<String, Double> revenueByRestaurant) {
        this.totalOrders = totalOrders;
        this.activeOrders = activeOrders;
        this.unpaidActive = unpaidActive;
        this.revenue = revenue;
        this.paidOrders = paidOrders;
        this.availableDrivers = availableDrivers;
        this.busyDrivers = busyDrivers;
        this.byStatus = byStatus;
        this.byType = byType;
        this.revenueByRestaurant = revenueByRestaurant;
    }

    public static DashboardStats compute(List<OrderRecord> orders, List<Driver> drivers,
            List<Restaurant> restaurants) {
        Map<OrderStatus, Integer> byStatus = new EnumMap<>(OrderStatus.class);
        for (OrderStatus status : OrderStatus.values()) {
            byStatus.put(status, 0);
        }
        Map<OrderType, Integer> byType = new EnumMap<>(OrderType.class);
        for (OrderType type : OrderType.values()) {
            byType.put(type, 0);
        }
        Map<String, Double> revenueByRestaurant = new LinkedHashMap<>();
        for (Restaurant restaurant : restaurants) {
            revenueByRestaurant.put(restaurant.getName(), 0.0);
        }

        int active = 0;
        int unpaidActive = 0;
        int paid = 0;
        double revenue = 0;
        for (OrderRecord record : orders) {
            byStatus.put(record.getStatus(), byStatus.get(record.getStatus()) + 1);
            OrderType type = record.getOrder().getOrderType();
            byType.put(type, byType.get(type) + 1);
            if (record.isActive()) {
                active++;
                if (!record.isPaid()) {
                    unpaidActive++;
                }
            }
            Payment payment = record.getOrder().getCompletedPayment();
            if (payment != null) {
                paid++;
                revenue += payment.getAmountDue();
                String name = record.getRestaurant().getName();
                Double sum = revenueByRestaurant.get(name);
                revenueByRestaurant.put(name, (sum == null ? 0 : sum) + payment.getAmountDue());
            }
        }

        int available = 0;
        for (Driver driver : drivers) {
            if (driver.isAvailable()) {
                available++;
            }
        }
        return new DashboardStats(orders.size(), active, unpaidActive, revenue, paid,
                available, drivers.size() - available, byStatus, byType, revenueByRestaurant);
    }

    public int getTotalOrders() {
        return totalOrders;
    }

    public int getActiveOrders() {
        return activeOrders;
    }

    public int getUnpaidActive() {
        return unpaidActive;
    }

    public int getDelivered() {
        return byStatus.get(OrderStatus.DELIVERED);
    }

    public int getCancelled() {
        return byStatus.get(OrderStatus.CANCELLED);
    }

    public double getRevenue() {
        return revenue;
    }

    public double getAverageOrderValue() {
        return paidOrders == 0 ? 0 : revenue / paidOrders;
    }

    public int getAvailableDrivers() {
        return availableDrivers;
    }

    public int getBusyDrivers() {
        return busyDrivers;
    }

    public Map<OrderStatus, Integer> getByStatus() {
        return byStatus;
    }

    public Map<OrderType, Integer> getByType() {
        return byType;
    }

    public Map<String, Double> getRevenueByRestaurant() {
        return revenueByRestaurant;
    }
}
