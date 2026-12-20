package smartfood.presentation.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CartModelTest {

    private final StoreFixture f = new StoreFixture();
    private final CartModel cart = new CartModel();

    @Test
    void addingTheSameItemMergesQuantities() {
        cart.add(f.burger, 1);
        cart.add(f.burger, 2);
        cart.add(f.fries, 1);

        assertEquals(2, cart.getLines().size());
        assertEquals(3, cart.getQuantity(f.burger));
        assertEquals(4, cart.getTotalUnits());
        assertEquals(83.0, cart.getSubtotal(), 1e-9);
        assertEquals(f.burgers, cart.getRestaurant());
    }

    @Test
    void itemsFromAnotherRestaurantAreRejected() {
        cart.add(f.burger, 1);
        assertFalse(cart.canAdd(f.sushi));
        assertThrows(IllegalStateException.class, () -> cart.add(f.sushi, 1));
    }

    @Test
    void soldOutItemsAndZeroQuantitiesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> cart.add(f.soldOut, 1));
        assertThrows(IllegalArgumentException.class, () -> cart.add(f.burger, 0));
        assertTrue(cart.isEmpty());
    }

    @Test
    void quantityIsCappedAndZeroRemovesTheLine() {
        cart.add(f.burger, 500);
        assertEquals(CartModel.MAX_QUANTITY, cart.getQuantity(f.burger));

        cart.setQuantity(f.burger, 0);
        assertTrue(cart.isEmpty());
        assertNull(cart.getRestaurant());
    }

    @Test
    void amountToMinimumCountsDownToZero() {
        cart.add(f.fries, 1);
        assertEquals(12.0, cart.getAmountToMinimum(), 1e-9);
        cart.add(f.fries, 2);
        assertEquals(0.0, cart.getAmountToMinimum(), 1e-9);
    }

    @Test
    void convertsToDomainOrderItems() {
        cart.add(f.burger, 2);
        assertEquals(1, cart.toOrderItems().size());
        assertEquals(50.0, cart.toOrderItems().get(0).calculateSubtotal(), 1e-9);
    }
}
