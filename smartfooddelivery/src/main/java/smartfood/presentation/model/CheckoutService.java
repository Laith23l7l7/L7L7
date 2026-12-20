package smartfood.presentation.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import smartfood.domain.DeliveryDetails;
import smartfood.domain.ExpressOrder;
import smartfood.domain.Order;
import smartfood.domain.OrderItem;
import smartfood.domain.Restaurant;
import smartfood.domain.ScheduledOrder;
import smartfood.domain.StandardOrder;
import smartfood.service.DistanceBasedDeliveryCostStrategy;
import smartfood.service.OrderService;

/**
 * Prices and places orders. A quote builds a throw-away domain order, so the
 * preview uses exactly the same validation and arithmetic as a real order.
 */
public class CheckoutService {

    private final AppStore store;

    public CheckoutService(AppStore store) {
        this.store = store;
    }

    public PriceQuote quote(CheckoutRequest request, LocalDateTime now) {
        List<String> notes = new ArrayList<>();
        double food = foodTotal(request.getItems());
        String problem = precheck(request, now);
        if (problem != null) {
            return PriceQuote.invalid(problem, food, notes);
        }

        PricingPlan plan = PricingPlan.forCheckout(store.getSettings(), request.getType(),
                request.getPromoCode(), now.toLocalTime());
        addNotes(request, now, notes);

        try {
            Order preview = createOrder(request, store.peekNextOrderId(), null);
            price(preview, request, plan);
            double typeFee = preview instanceof ExpressOrder ? ((ExpressOrder) preview).getExpressFee() : 0;
            double base = food + preview.getDeliveryCost() + typeFee;
            return PriceQuote.valid(food, preview.getDeliveryCost(), typeFee,
                    plan.adjustments(base), preview.getTotal(), notes);
        } catch (RuntimeException ex) {
            return PriceQuote.invalid(explain(ex.getMessage(), request), food, notes);
        }
    }

    /** Places the order through {@link OrderService} so that notifications are sent. */
    public OrderRecord place(CheckoutRequest request, LocalDateTime now) {
        String problem = precheck(request, now);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        PricingPlan plan = PricingPlan.forCheckout(store.getSettings(), request.getType(),
                request.getPromoCode(), now.toLocalTime());
        Order order;
        try {
            order = createOrder(request, store.peekNextOrderId(), store.getOrderService());
            price(order, request, plan);
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException(explain(ex.getMessage(), request), ex);
        }

        OrderRecord record = new OrderRecord(order, request.getRestaurant(), request.getCustomer(), now,
                request.getAddress() == null ? "" : request.getAddress().trim(),
                request.getZone(), plan);
        store.addOrder(record);
        store.getNotifications().post(RecipientType.SYSTEM, 0, "Operations", order.getOrderId(),
                "New " + StatusText.of(order.getOrderType()).toLowerCase() + " order #" + order.getOrderId()
                        + " from " + request.getCustomer().getName() + " at " + request.getRestaurant().getName()
                        + " (" + Money.format(order.getTotal()) + ")");
        store.fireChanged();
        return record;
    }

    private String precheck(CheckoutRequest request, LocalDateTime now) {
        if (request.getCustomer() == null) {
            return "Please log in first";
        }
        if (request.getItems().isEmpty() || request.getRestaurant() == null) {
            return "Your cart is empty";
        }
        if (!request.getRestaurant().isOpen()) {
            return request.getRestaurant().getName() + " is closed right now";
        }
        if (request.getType() == null) {
            return "Choose an order type";
        }
        if (request.getType() == smartfood.domain.OrderType.SCHEDULED
                && (request.getScheduledTime() == null || !request.getScheduledTime().isAfter(now))) {
            return "Choose a delivery time in the future";
        }
        if (!Double.isFinite(request.getDistanceKm()) || request.getDistanceKm() < 0) {
            return "Distance must be zero or more";
        }
        if (needsAddress(request.getRestaurant())
                && (request.getAddress() == null || request.getAddress().trim().isEmpty())) {
            return "Enter a delivery address";
        }
        return null;
    }

    private void addNotes(CheckoutRequest request, LocalDateTime now, List<String> notes) {
        AppSettings settings = store.getSettings();
        if (settings.isPeakActive(now.toLocalTime())) {
            notes.add("Peak-hour pricing is active (x" + PricingPlan.trim(settings.getPeakMultiplier()) + ")");
        }
        String code = request.getPromoCode();
        if (code != null && !code.trim().isEmpty()) {
            if (settings.findPromo(code) == null) {
                notes.add("Promo code " + AppSettings.normalizeCode(code) + " is not valid");
            } else {
                notes.add("Promo code " + AppSettings.normalizeCode(code) + " applied");
            }
        }
    }

    private Order createOrder(CheckoutRequest request, int id, OrderService service) {
        Restaurant restaurant = request.getRestaurant();
        DeliveryDetails delivery = needsAddress(restaurant)
                ? new DeliveryDetails(restaurant, request.getAddress(), request.getZone())
                : null;
        List<OrderItem> items = request.getItems();
        switch (request.getType()) {
            case EXPRESS:
                return service == null
                        ? new ExpressOrder(id, items, request.getCustomer(), delivery)
                        : service.placeExpressOrder(id, items, request.getCustomer(), delivery);
            case SCHEDULED:
                return service == null
                        ? new ScheduledOrder(id, items, request.getCustomer(), delivery, request.getScheduledTime())
                        : service.placeScheduledOrder(id, items, request.getCustomer(), delivery,
                                request.getScheduledTime());
            default:
                return service == null
                        ? new StandardOrder(id, items, request.getCustomer(), delivery)
                        : service.placeOrder(id, items, request.getCustomer(), delivery);
        }
    }

    private void price(Order order, CheckoutRequest request, PricingPlan plan) {
        order.calculateDeliveryCost(request.getDistanceKm(),
                new DistanceBasedDeliveryCostStrategy(store.getSettings().getDeliveryRatePerKm()));
        order.applyPricingStrategy(plan.asStrategy());
    }

    static boolean needsAddress(Restaurant restaurant) {
        return restaurant.getDeliveryZone() != null && !restaurant.getDeliveryZone().trim().isEmpty();
    }

    private static double foodTotal(List<OrderItem> items) {
        double sum = 0;
        for (OrderItem item : items) {
            sum += item.calculateSubtotal();
        }
        return sum;
    }

    /** Turns domain error messages into advice for the customer. */
    static String explain(String message, CheckoutRequest request) {
        Restaurant restaurant = request.getRestaurant();
        if (message == null) {
            return "The order could not be placed";
        }
        if (message.startsWith("Outside delivery zone")) {
            return restaurant.getName() + " delivers only to " + restaurant.getDeliveryZone();
        }
        if (message.startsWith("Invalid subtotal or below minimum")) {
            return "The minimum order at " + restaurant.getName() + " is "
                    + Money.format(restaurant.getMinimumOrderValue()) + " of food";
        }
        if (message.startsWith("Invalid delivery address")) {
            return "Enter a valid delivery address";
        }
        if (message.startsWith("Invalid or unavailable menu item")) {
            return "An item in your cart is no longer available";
        }
        if (message.startsWith("Scheduled delivery time")) {
            return "Choose a delivery time in the future";
        }
        return message;
    }
}
