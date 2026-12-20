package smartfood.presentation.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import smartfood.domain.OrderStatus;
import smartfood.domain.OrderType;

class CheckoutServiceTest {

    private final StoreFixture f = new StoreFixture();
    private final CheckoutService checkout = f.store.getCheckout();

    @Test
    void standardQuoteIsFoodPlusDistanceFee() {
        PriceQuote quote = checkout.quote(f.twoBurgers(), StoreFixture.MORNING);

        assertTrue(quote.isValid(), quote.getError());
        assertEquals(50.0, quote.getFood(), 1e-9);
        assertEquals(3.0, quote.getDeliveryFee(), 1e-9);
        assertEquals(53.0, quote.getTotal(), 1e-9);
        assertTrue(quote.getAdjustments().isEmpty());
    }

    @Test
    void expressOrdersAddTheExpressFee() {
        PriceQuote quote = checkout.quote(f.twoBurgers().setType(OrderType.EXPRESS), StoreFixture.MORNING);
        assertTrue(quote.isValid(), quote.getError());
        assertEquals(5.0, quote.getTypeFee(), 1e-9);
        assertEquals(58.0, quote.getTotal(), 1e-9);
    }

    @Test
    void promoCodeGivesADiscountLine() {
        PriceQuote quote = checkout.quote(f.twoBurgers().setPromoCode("welcome10"), StoreFixture.MORNING);
        assertTrue(quote.isValid(), quote.getError());
        assertEquals(47.7, quote.getTotal(), 1e-9);
        assertEquals(1, quote.getAdjustments().size());
        assertEquals(-5.3, quote.getAdjustments().get(0).getAmount(), 1e-9);
    }

    @Test
    void unknownPromoCodeIsIgnoredWithANote() {
        PriceQuote quote = checkout.quote(f.twoBurgers().setPromoCode("NOPE"), StoreFixture.MORNING);
        assertEquals(53.0, quote.getTotal(), 1e-9);
        assertTrue(quote.getNotes().get(0).contains("not valid"));
    }

    @Test
    void peakPricingAppliesWhenAlwaysOn() {
        f.store.getSettings().setPeakMode(AppSettings.PeakMode.ALWAYS);
        PriceQuote quote = checkout.quote(f.twoBurgers(), StoreFixture.MORNING);
        assertEquals(66.25, quote.getTotal(), 1e-9);
    }

    @Test
    void invalidRequestsExplainTheProblem() {
        assertFalse(checkout.quote(f.twoBurgers().setAddress(" "), StoreFixture.MORNING).isValid());
        assertFalse(checkout.quote(f.twoBurgers().setZone("Rafidia"), StoreFixture.MORNING).isValid());
        assertFalse(checkout.quote(f.twoBurgers().setDistanceKm(-1), StoreFixture.MORNING).isValid());

        CartModel cart = f.store.cartFor(f.customer);
        cart.clear();
        cart.add(f.fries, 1);
        PriceQuote belowMinimum = checkout.quote(
                CheckoutRequest.fromCart(f.customer, cart).setAddress("Main St 1"), StoreFixture.MORNING);
        assertFalse(belowMinimum.isValid());
    }

    @Test
    void closedRestaurantCannotBeQuoted() {
        CartModel cart = new CartModel();
        cart.add(f.sushi, 1);
        PriceQuote quote = checkout.quote(
                CheckoutRequest.fromCart(f.customer, cart).setAddress("X"), StoreFixture.MORNING);
        assertFalse(quote.isValid());
        assertTrue(quote.getError().contains("closed"));
    }

    @Test
    void scheduledTimeMustBeInTheFuture() {
        LocalDateTime now = LocalDateTime.now();
        CheckoutRequest past = f.twoBurgers().setType(OrderType.SCHEDULED).setScheduledTime(now.minusHours(1));
        assertFalse(checkout.quote(past, now).isValid());
    }

    @Test
    void placingAnOrderStoresItAndMatchesTheQuote() {
        CheckoutRequest request = f.twoBurgers();
        double quoted = checkout.quote(request, StoreFixture.MORNING).getTotal();
        int before = f.store.getNotifications().getAll().size();

        OrderRecord record = checkout.place(request, StoreFixture.MORNING);

        assertTrue(record.getId() > 0);
        assertSame(record, f.store.findOrder(record.getId()));
        assertEquals(OrderStatus.PENDING, record.getStatus());
        assertEquals(quoted, record.getOrder().getTotal(), 1e-9);
        assertEquals("Main St 1", record.getAddress());
        assertTrue(f.store.owns(f.customer, record.getId()));
        assertFalse(f.store.owns(f.otherCustomer, record.getId()));
        assertTrue(f.store.getNotifications().getAll().size() > before);
    }

    @Test
    void placingAnInvalidOrderThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> checkout.place(f.twoBurgers().setAddress(""), StoreFixture.MORNING));
        assertTrue(f.store.getOrders().isEmpty());
    }
}
