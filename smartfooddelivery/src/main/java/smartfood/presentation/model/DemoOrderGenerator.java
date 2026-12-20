package smartfood.presentation.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import smartfood.domain.OrderType;
import smartfood.domain.Restaurant;
import smartfood.domain.RestaurantMenuItem;
import smartfood.domain.user;
import smartfood.service.MenuService;
import smartfood.service.RestaurantService;

/** Creates realistic random orders so the simulation always has work to show. */
public class DemoOrderGenerator {

    private static final String[] STREETS = {
        "Faisal St", "Rafidia St", "University St", "Al-Quds St", "Amman St", "Sufyan St", "Tunis St"
    };

    private final AppStore store;
    private final Random random;
    private final MenuService menuService = new MenuService();
    private final RestaurantService restaurantService = new RestaurantService();

    public DemoOrderGenerator(AppStore store, Random random) {
        this.store = store;
        this.random = random;
    }

    /** Places a random order for a random customer. */
    public OrderRecord generate(LocalDateTime now) {
        List<user> customers = new ArrayList<>();
        for (user u : store.getUsers()) {
            if (!Roles.isAdmin(u)) {
                customers.add(u);
            }
        }
        if (customers.isEmpty()) {
            throw new IllegalStateException("Add a customer account first");
        }
        return generateFor(customers.get(random.nextInt(customers.size())), now);
    }

    public OrderRecord generateFor(user customer, LocalDateTime now) {
        List<Restaurant> candidates = new ArrayList<>();
        for (Restaurant restaurant : restaurantService.getOpenRestaurants(new ArrayList<>(store.getRestaurants()))) {
            if (!menuService.getAvailableMenuItems(restaurant).isEmpty()) {
                candidates.add(restaurant);
            }
        }
        if (candidates.isEmpty()) {
            throw new IllegalStateException("No open restaurant has available meals");
        }
        Restaurant restaurant = candidates.get(random.nextInt(candidates.size()));
        List<RestaurantMenuItem> menu = menuService.getAvailableMenuItems(restaurant);

        CartModel cart = new CartModel();
        int guard = 0;
        do {
            cart.add(menu.get(random.nextInt(menu.size())), 1 + random.nextInt(2));
            guard++;
        } while ((cart.getAmountToMinimum() > 0 || cart.getTotalUnits() < 2) && guard < 20);

        int roll = random.nextInt(100);
        OrderType type = roll < 60 ? OrderType.STANDARD : roll < 85 ? OrderType.EXPRESS : OrderType.SCHEDULED;
        CheckoutRequest request = CheckoutRequest.fromCart(customer, cart)
                .setType(type)
                .setAddress(STREETS[random.nextInt(STREETS.length)] + " " + (1 + random.nextInt(80)))
                .setDistanceKm(0.5 * (1 + random.nextInt(24)));
        if (type == OrderType.SCHEDULED) {
            request.setScheduledTime(now.plusMinutes(40 + random.nextInt(80)));
        }
        return store.getCheckout().place(request, now);
    }
}
