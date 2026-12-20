package smartfood.presentation.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import smartfood.domain.Driver;
import smartfood.domain.DriverType;
import smartfood.domain.Restaurant;
import smartfood.domain.RestaurantMenuItem;
import smartfood.domain.user;

/** A small, predictable store for the GUI model tests (no Swing involved). */
final class StoreFixture {

    /** 10:00 is outside the default peak hours (12-14, 19-21). */
    static final LocalDateTime MORNING = LocalDateTime.of(LocalDate.now(), LocalTime.of(10, 0));

    final AppStore store = new AppStore();
    final user customer;
    final user otherCustomer;
    final user admin;
    final Restaurant burgers;
    final Restaurant closed;
    final RestaurantMenuItem burger;
    final RestaurantMenuItem fries;
    final RestaurantMenuItem soldOut;
    final RestaurantMenuItem sushi;
    final Driver bicycle;
    final Driver motorcycle;

    StoreFixture() {
        store.getSettings().addDeliveryZone("Center");
        store.getSettings().addDeliveryZone("Rafidia");
        store.getSettings().putPromoCode("WELCOME10", 0.10);

        customer = store.registerUser("Test Customer", "customer@test.com", "1234", Roles.CUSTOMER);
        otherCustomer = store.registerUser("Other Customer", "other@test.com", "1234", Roles.CUSTOMER);
        admin = store.registerUser("Test Admin", "admin@test.com", "admin", Roles.ADMIN);

        burgers = store.addRestaurant("Burger Place", true, "Center", 20);
        burger = store.addMenuItem(burgers, "Burger", "Beef burger", 25, true);
        fries = store.addMenuItem(burgers, "Fries", "Crispy fries", 8, true);
        soldOut = store.addMenuItem(burgers, "Shake", "Vanilla shake", 12, false);

        closed = store.addRestaurant("Night Sushi", false, "Rafidia", 0);
        sushi = store.addMenuItem(closed, "Maki", "Salmon maki", 30, true);

        bicycle = store.addDriver(DriverType.BICYCLE, "Bike Rider", 1.0, 15, 5);
        motorcycle = store.addDriver(DriverType.MOTORCYCLE, "Moto Rider", 3.0, 40, 25);
    }

    /** Two burgers in the customer's cart: 50.00 of food. */
    CheckoutRequest twoBurgers() {
        CartModel cart = store.cartFor(customer);
        cart.clear();
        cart.add(burger, 2);
        return CheckoutRequest.fromCart(customer, cart).setAddress("Main St 1").setDistanceKm(2.0);
    }
}
