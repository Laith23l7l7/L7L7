package smartfood.presentation.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import smartfood.domain.ExpressOrder;
import smartfood.domain.Order;
import smartfood.domain.OrderItem;
import smartfood.domain.OrderStatus;
import smartfood.domain.Payment;
import smartfood.domain.Restaurant;
import smartfood.domain.ScheduledOrder;
import smartfood.domain.user;

/** A domain order plus the details the screens need around it. */
public final class OrderRecord {

    private final Order order;
    private final Restaurant restaurant;
    private final user customer;
    private final LocalDateTime placedAt;
    private final String address;
    private final String zone;
    private PricingPlan pricingPlan;
    private final List<Payment> receipts = new ArrayList<>();

    public OrderRecord(Order order, Restaurant restaurant, user customer, LocalDateTime placedAt,
            String address, String zone, PricingPlan pricingPlan) {
        this.order = order;
        this.restaurant = restaurant;
        this.customer = customer;
        this.placedAt = placedAt;
        this.address = address;
        this.zone = zone;
        this.pricingPlan = pricingPlan == null ? PricingPlan.none() : pricingPlan;
    }

    public Order getOrder() {
        return order;
    }

    public int getId() {
        return order.getOrderId();
    }

    public OrderStatus getStatus() {
        return order.getStatus();
    }

    public Restaurant getRestaurant() {
        return restaurant;
    }

    public user getCustomer() {
        return customer;
    }

    public LocalDateTime getPlacedAt() {
        return placedAt;
    }

    public String getAddress() {
        return address;
    }

    public String getZone() {
        return zone;
    }

    public PricingPlan getPricingPlan() {
        return pricingPlan;
    }

    void setPricingPlan(PricingPlan pricingPlan) {
        this.pricingPlan = pricingPlan;
    }

    public List<Payment> getReceipts() {
        return Collections.unmodifiableList(receipts);
    }

    void addReceipt(Payment receipt) {
        receipts.add(receipt);
    }

    public boolean isPaid() {
        return order.getCompletedPayment() != null;
    }

    public boolean isActive() {
        OrderStatus status = order.getStatus();
        return status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED;
    }

    /** @return true while the domain still allows changing the price */
    public boolean isPriceEditable() {
        return isActive() && !isPaid();
    }

    public LocalDateTime getScheduledTime() {
        return order instanceof ScheduledOrder ? ((ScheduledOrder) order).getScheduledDeliveryTime() : null;
    }

    public double getFoodTotal() {
        double sum = 0;
        for (OrderItem item : order.getItems()) {
            sum += item.calculateSubtotal();
        }
        return sum;
    }

    public double getTypeFee() {
        return order instanceof ExpressOrder ? ((ExpressOrder) order).getExpressFee() : 0;
    }

    public double getBaseAmount() {
        return getFoodTotal() + order.getDeliveryCost() + getTypeFee();
    }

    public List<PriceLine> getAdjustments() {
        return pricingPlan.adjustments(getBaseAmount());
    }

    public int getUnits() {
        int units = 0;
        for (OrderItem item : order.getItems()) {
            units += item.getQuantity();
        }
        return units;
    }
}
