package smartfood.presentation.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import smartfood.domain.DriverStatus;
import smartfood.domain.OrderStatus;
import smartfood.domain.Payment;
import smartfood.domain.PaymentStatus;

/** Workflow, payment, dispatch and simulation as the GUI drives them. */
class OrderWorkflowGuiTest {

    private final StoreFixture f = new StoreFixture();

    private OrderRecord place(double distanceKm) {
        return f.store.getCheckout().place(f.twoBurgers().setDistanceKm(distanceKm), StoreFixture.MORNING);
    }

    @Test
    void advanceFollowsTheStatusOrder() {
        OrderRecord record = place(2);
        assertEquals("Confirm", AppStore.nextActionLabel(OrderStatus.PENDING));
        f.store.advance(record);
        assertEquals(OrderStatus.CONFIRMED, record.getStatus());
        f.store.advance(record);
        assertEquals(OrderStatus.PREPARING, record.getStatus());
    }

    @Test
    void onlyPendingOrdersCanBeCancelled() {
        OrderRecord record = place(2);
        f.store.cancel(record);
        assertEquals(OrderStatus.CANCELLED, record.getStatus());
        assertFalse(record.isActive());

        OrderRecord confirmed = place(2);
        f.store.advance(confirmed);
        assertThrows(RuntimeException.class, () -> f.store.cancel(confirmed));
    }

    @Test
    void failedCashPaymentCanBeRetried() {
        OrderRecord record = place(2);
        Payment failed = f.store.payCash(record, 10);
        assertEquals(PaymentStatus.FAILED, failed.getStatus());
        assertFalse(record.isPaid());

        Payment paid = f.store.payCash(record, 60);
        assertEquals(PaymentStatus.COMPLETED, paid.getStatus());
        assertEquals(7.0, paid.getChangeDue(), 1e-9);
        assertTrue(record.isPaid());
        assertFalse(record.isPriceEditable());
        assertEquals(2, record.getReceipts().size());
    }

    @Test
    void eligibilityExplainsWhyADriverCannotDeliver() {
        OrderRecord far = place(8);

        DriverEligibility bike = DriverEligibility.evaluate(f.bicycle, far.getOrder());
        assertEquals(DriverEligibility.Verdict.OUT_OF_RANGE, bike.getVerdict());
        assertFalse(bike.isEligible());
        assertTrue(DriverEligibility.evaluate(f.motorcycle, far.getOrder()).isEligible());
        assertEquals(1, DriverEligibility.eligibleDrivers(f.store.getDrivers(), far.getOrder()).size());
    }

    @Test
    void assigningAnIneligibleDriverIsRefused() {
        OrderRecord far = place(8);
        assertThrows(IllegalStateException.class, () -> f.store.assignDriver(far, f.bicycle));
        assertEquals(DriverStatus.AVAILABLE, f.bicycle.getStatus());
    }

    @Test
    void strategyAssignmentMarksTheDriverBusy() {
        OrderRecord record = place(2);
        assertSame(f.bicycle, DriverEligibility.preview(
                DriverStrategyOption.NEAREST.create(), f.store.getDrivers(), record.getOrder()));

        assertSame(f.bicycle, f.store.assignDriver(record, DriverStrategyOption.NEAREST));
        assertEquals(DriverStatus.BUSY, f.bicycle.getStatus());
        assertSame(record, f.store.activeOrderOf(f.bicycle));
        assertEquals(DriverEligibility.Verdict.BUSY,
                DriverEligibility.evaluate(f.bicycle, place(2).getOrder()).getVerdict());
    }

    @Test
    void deliveryDistanceIsLockedOnceADriverIsAssigned() {
        OrderRecord record = place(2);
        f.store.updateDeliveryDistance(record, 4);
        assertEquals(56.0, record.getOrder().getTotal(), 1e-9);

        f.store.assignDriver(record, f.motorcycle);
        assertThrows(RuntimeException.class, () -> f.store.updateDeliveryDistance(record, 1));
    }

    @Test
    void pricingPlanCanBeChangedBeforePayment() {
        OrderRecord record = place(2);
        f.store.applyPricingPlan(record, PricingPlan.custom(1.0, 0, 0.5, null));
        assertEquals(26.5, record.getOrder().getTotal(), 1e-9);
        assertEquals(0.5, record.getPricingPlan().valueOf(PricingPlan.Kind.DISCOUNT, 0), 1e-9);
    }

    @Test
    void simulatorDeliversAndPaysAndReleasesTheDriver() {
        OrderRecord record = place(2);
        OrderSimulator simulator = new OrderSimulator(f.store);
        for (int i = 0; i < 10 && record.isActive(); i++) {
            simulator.tick(StoreFixture.MORNING);
        }
        assertEquals(OrderStatus.DELIVERED, record.getStatus());
        assertTrue(record.isPaid());
        assertNotNull(record.getOrder().getAssignedDriver());
        assertTrue(record.getOrder().getAssignedDriver().isAvailable());

        DashboardStats stats = DashboardStats.compute(f.store.getOrders(), f.store.getDrivers(),
                f.store.getRestaurants());
        assertEquals(1, stats.getDelivered());
        assertEquals(53.0, stats.getRevenue(), 1e-9);
        assertEquals(0, stats.getActiveOrders());
    }

    @Test
    void notificationsAreVisibleOnlyToTheirCustomer() {
        OrderRecord record = place(2);
        f.store.advance(record);
        NotificationCenter center = f.store.getNotifications();

        assertFalse(center.visibleTo(f.customer, id -> f.store.owns(f.customer, id)).isEmpty());
        assertTrue(center.visibleTo(f.otherCustomer, id -> f.store.owns(f.otherCustomer, id)).isEmpty());
        assertTrue(center.unreadCount(f.customer, id -> f.store.owns(f.customer, id)) > 0);
        center.markAllRead(f.customer);
        assertEquals(0, center.unreadCount(f.customer, id -> f.store.owns(f.customer, id)));
    }
}
