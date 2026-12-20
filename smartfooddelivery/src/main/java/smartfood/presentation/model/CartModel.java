package smartfood.presentation.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import smartfood.domain.OrderItem;
import smartfood.domain.Restaurant;
import smartfood.domain.RestaurantMenuItem;

/** A customer's cart. All items must come from one restaurant, as the domain requires. */
public class CartModel {

    public static final int MAX_QUANTITY = 99;

    /** One menu item and its quantity. */
    public static final class Line {
        private final RestaurantMenuItem item;
        private final int quantity;

        Line(RestaurantMenuItem item, int quantity) {
            this.item = item;
            this.quantity = quantity;
        }

        public RestaurantMenuItem getItem() {
            return item;
        }

        public int getQuantity() {
            return quantity;
        }

        public double getTotal() {
            return item.getPrice() * quantity;
        }
    }

    private final List<Line> lines = new ArrayList<>();

    public Restaurant getRestaurant() {
        return lines.isEmpty() ? null : lines.get(0).getItem().getRestaurant();
    }

    /** @return true if the item can join the cart without starting a new one */
    public boolean canAdd(RestaurantMenuItem item) {
        Restaurant current = getRestaurant();
        return current == null || current == item.getRestaurant();
    }

    public void add(RestaurantMenuItem item, int quantity) {
        if (item == null || quantity <= 0) {
            throw new IllegalArgumentException("Choose a quantity of at least 1");
        }
        if (!item.isAvailable()) {
            throw new IllegalArgumentException(item.getMeal().getName() + " is sold out");
        }
        if (!canAdd(item)) {
            throw new IllegalStateException("Your cart already has items from "
                    + getRestaurant().getName());
        }
        int index = indexOf(item);
        if (index >= 0) {
            int merged = Math.min(MAX_QUANTITY, lines.get(index).getQuantity() + quantity);
            lines.set(index, new Line(item, merged));
        } else {
            lines.add(new Line(item, Math.min(MAX_QUANTITY, quantity)));
        }
    }

    /** Sets a new quantity; zero or less removes the item. */
    public void setQuantity(RestaurantMenuItem item, int quantity) {
        int index = indexOf(item);
        if (index < 0) {
            return;
        }
        if (quantity <= 0) {
            lines.remove(index);
        } else {
            lines.set(index, new Line(item, Math.min(MAX_QUANTITY, quantity)));
        }
    }

    public void remove(RestaurantMenuItem item) {
        setQuantity(item, 0);
    }

    public void clear() {
        lines.clear();
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    public List<Line> getLines() {
        return Collections.unmodifiableList(new ArrayList<>(lines));
    }

    public int getQuantity(RestaurantMenuItem item) {
        int index = indexOf(item);
        return index < 0 ? 0 : lines.get(index).getQuantity();
    }

    public int getTotalUnits() {
        int units = 0;
        for (Line line : lines) {
            units += line.getQuantity();
        }
        return units;
    }

    public double getSubtotal() {
        double sum = 0;
        for (Line line : lines) {
            sum += line.getTotal();
        }
        return sum;
    }

    /** @return how much food is still needed to reach the restaurant minimum */
    public double getAmountToMinimum() {
        Restaurant restaurant = getRestaurant();
        if (restaurant == null) {
            return 0;
        }
        return Math.max(0, restaurant.getMinimumOrderValue() - getSubtotal());
    }

    public List<OrderItem> toOrderItems() {
        List<OrderItem> items = new ArrayList<>();
        for (Line line : lines) {
            items.add(new OrderItem(line.getItem(), line.getQuantity(), line.getItem().getPrice()));
        }
        return items;
    }

    private int indexOf(RestaurantMenuItem item) {
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).getItem() == item) {
                return i;
            }
        }
        return -1;
    }
}
