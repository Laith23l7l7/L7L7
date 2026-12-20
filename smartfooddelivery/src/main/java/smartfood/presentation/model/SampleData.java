package smartfood.presentation.model;

import java.time.LocalDateTime;
import java.util.Random;

import smartfood.domain.DriverType;
import smartfood.domain.OrderType;
import smartfood.domain.Restaurant;
import smartfood.domain.user;

/** Demo data so every screen has something to show on the first run. */
public final class SampleData {

    private SampleData() {
    }

    public static AppStore create() {
        AppStore store = new AppStore();
        populate(store, LocalDateTime.now());
        return store;
    }

    public static void populate(AppStore store, LocalDateTime now) {
        AppSettings settings = store.getSettings();
        settings.addDeliveryZone("Nablus Center");
        settings.addDeliveryZone("Rafidia");
        settings.addDeliveryZone("Old City");
        settings.addDeliveryZone("University");
        settings.putPromoCode("WELCOME10", 0.10);
        settings.putPromoCode("STUDENT20", 0.20);

        user demo = store.registerUser("Demo Customer", "customer@smartfood.com", "1234", Roles.CUSTOMER);
        store.registerUser("Admin", "admin@smartfood.com", "admin", Roles.ADMIN);
        user sara = store.registerUser("Sara Ahmad", "sara@smartfood.com", "1234", Roles.CUSTOMER);
        user omar = store.registerUser("Omar Khalil", "omar@smartfood.com", "1234", Roles.CUSTOMER);

        Restaurant burger = store.addRestaurant("Burger House", true, "Nablus Center", 20);
        store.addMenuItem(burger, "Classic Burger", "Beef patty, lettuce, tomato and house sauce", 25, true);
        store.addMenuItem(burger, "Cheese Burger", "Double cheddar with caramelized onions", 30, true);
        store.addMenuItem(burger, "Chicken Burger", "Crispy chicken breast with coleslaw", 27, true);
        store.addMenuItem(burger, "French Fries", "Crispy fries with sea salt", 10, true);
        store.addMenuItem(burger, "Onion Rings", "Golden battered onion rings", 12, true);
        store.addMenuItem(burger, "Milkshake", "Vanilla milkshake", 14, false);

        Restaurant pizza = store.addRestaurant("Pizza Corner", true, "Rafidia", 30);
        store.addMenuItem(pizza, "Margherita", "Tomato sauce, mozzarella and basil", 35, true);
        store.addMenuItem(pizza, "Pepperoni", "Pepperoni and mozzarella", 45, true);
        store.addMenuItem(pizza, "Vegetarian", "Peppers, olives, mushrooms and onions", 40, true);
        store.addMenuItem(pizza, "Garlic Bread", "Toasted bread with garlic butter", 12, true);

        Restaurant shawarma = store.addRestaurant("Shawarma Station", true, "Nablus Center", 0);
        store.addMenuItem(shawarma, "Chicken Shawarma", "Wrap with garlic sauce and pickles", 15, true);
        store.addMenuItem(shawarma, "Meat Shawarma", "Wrap with tahini and parsley", 20, true);
        store.addMenuItem(shawarma, "Shawarma Plate", "Chicken, fries, salad and garlic sauce", 32, true);
        store.addMenuItem(shawarma, "Hummus", "Chickpea dip with olive oil", 8, true);

        Restaurant sweets = store.addRestaurant("Sweet Corner", true, "Old City", 10);
        store.addMenuItem(sweets, "Knafeh", "Warm cheese knafeh with syrup", 18, true);
        store.addMenuItem(sweets, "Baklava Box", "Twelve pieces of mixed baklava", 25, true);
        store.addMenuItem(sweets, "Qatayef", "Stuffed with walnuts or cheese", 15, true);

        Restaurant sushi = store.addRestaurant("Sushi Bar", false, "Rafidia", 40);
        store.addMenuItem(sushi, "Salmon Roll", "Eight pieces", 40, true);
        store.addMenuItem(sushi, "Tuna Nigiri", "Four pieces", 36, true);

        store.addDriver(DriverType.BICYCLE, "Ahmad", 1.2, 15, 5);
        store.addDriver(DriverType.BICYCLE, "Yousef", 0.6, 18, 5);
        store.addDriver(DriverType.MOTORCYCLE, "Rami", 3.5, 40, 25);
        store.addDriver(DriverType.MOTORCYCLE, "Huda", 2.4, 45, 25);
        store.addDriver(DriverType.CAR, "Khaled", 5.0, 50, 10);
        store.addDriver(DriverType.ELECTRIC_VEHICLE, "Lina", 2.0, 45, 30);

        seedOrders(store, now, demo, sara, omar);
    }

    private static void seedOrders(AppStore store, LocalDateTime now, user demo, user sara, user omar) {
        DemoOrderGenerator generator = new DemoOrderGenerator(store, new Random(42));
        OrderSimulator simulator = new OrderSimulator(store);

        user[] owners = {demo, sara, omar, demo, sara, omar, demo};
        int[] steps = {12, 12, 9, 6, 3, 1, 0};
        for (int i = 0; i < owners.length; i++) {
            OrderRecord record = generator.generateFor(owners[i], now);
            if (record.getOrder().getOrderType() == OrderType.SCHEDULED) {
                steps[i] = Math.min(steps[i], 1);
            }
            for (int s = 0; s < steps[i]; s++) {
                simulator.advance(record, now);
            }
        }
        OrderRecord cancelled = generator.generateFor(omar, now);
        store.cancel(cancelled);
    }
}
