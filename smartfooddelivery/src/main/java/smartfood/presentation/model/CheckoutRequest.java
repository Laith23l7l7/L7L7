package smartfood.presentation.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import smartfood.domain.OrderItem;
import smartfood.domain.OrderType;
import smartfood.domain.Restaurant;
import smartfood.domain.user;

/** Everything the customer chose on the checkout screen. */
public class CheckoutRequest {

    private user customer;
    private Restaurant restaurant;
    private List<OrderItem> items = new ArrayList<>();
    private OrderType type = OrderType.STANDARD;
    private String address = "";
    private String zone = "";
    private double distanceKm = 2.0;
    private LocalDateTime scheduledTime;
    private String promoCode = "";

    public static CheckoutRequest fromCart(user customer, CartModel cart) {
        CheckoutRequest request = new CheckoutRequest();
        request.customer = customer;
        request.restaurant = cart.getRestaurant();
        request.items = cart.toOrderItems();
        if (request.restaurant != null && request.restaurant.getDeliveryZone() != null) {
            request.zone = request.restaurant.getDeliveryZone();
        }
        return request;
    }

    public user getCustomer() {
        return customer;
    }

    public CheckoutRequest setCustomer(user customer) {
        this.customer = customer;
        return this;
    }

    public Restaurant getRestaurant() {
        return restaurant;
    }

    public CheckoutRequest setRestaurant(Restaurant restaurant) {
        this.restaurant = restaurant;
        return this;
    }

    public List<OrderItem> getItems() {
        return new ArrayList<>(items);
    }

    public CheckoutRequest setItems(List<OrderItem> items) {
        this.items = new ArrayList<>(items);
        return this;
    }

    public OrderType getType() {
        return type;
    }

    public CheckoutRequest setType(OrderType type) {
        this.type = type;
        return this;
    }

    public String getAddress() {
        return address;
    }

    public CheckoutRequest setAddress(String address) {
        this.address = address;
        return this;
    }

    public String getZone() {
        return zone;
    }

    public CheckoutRequest setZone(String zone) {
        this.zone = zone;
        return this;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public CheckoutRequest setDistanceKm(double distanceKm) {
        this.distanceKm = distanceKm;
        return this;
    }

    public LocalDateTime getScheduledTime() {
        return scheduledTime;
    }

    public CheckoutRequest setScheduledTime(LocalDateTime scheduledTime) {
        this.scheduledTime = scheduledTime;
        return this;
    }

    public String getPromoCode() {
        return promoCode;
    }

    public CheckoutRequest setPromoCode(String promoCode) {
        this.promoCode = promoCode;
        return this;
    }
}
