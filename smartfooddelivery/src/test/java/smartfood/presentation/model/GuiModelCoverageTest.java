package smartfood.presentation.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import smartfood.domain.Driver;
import smartfood.domain.DriverType;
import smartfood.domain.OrderStatus;
import smartfood.domain.OrderType;

/** Further checks of the GUI model: notifications, drivers, settings and demo data. */
class GuiModelCoverageTest {

    private final StoreFixture f = new StoreFixture();

    private OrderRecord place(CheckoutRequest request) {
        return f.store.getCheckout().place(request, StoreFixture.MORNING);
    }

    @Test
    void fullWorkflowNotifiesEveryRecipient() {
        OrderRecord record = place(f.twoBurgers());
        List<AppNotification> received = new ArrayList<>();
        f.store.getNotifications().addListener(received::add);

        f.store.advance(record);
        f.store.advance(record);
        f.store.advance(record);
        f.store.assignDriver(record, f.motorcycle);
        f.store.advance(record);
        f.store.payCash(record, 53);
        f.store.advance(record);

        assertEquals(OrderStatus.DELIVERED, record.getStatus());
        Set<RecipientType> types = EnumSet.noneOf(RecipientType.class);
        for (AppNotification n : received) {
            types.add(n.getRecipientType());
            assertEquals(record.getId(), n.getOrderId());
            assertNotNull(n.getTime());
            assertNotNull(n.getRecipientName());
        }
        assertEquals(EnumSet.allOf(RecipientType.class), types);
        assertTrue(f.motorcycle.isAvailable());
        assertNull(AppStore.nextActionLabel(OrderStatus.DELIVERED));
        assertFalse(f.store.getNotifications().forOrder(record.getId()).isEmpty());
    }

    @Test
    void adminsSeeEverythingAndListenersCanBeRemoved() {
        NotificationCenter center = f.store.getNotifications();
        int[] calls = {0};
        java.util.function.Consumer<AppNotification> listener = n -> calls[0]++;
        center.addListener(listener);
        center.post(RecipientType.SYSTEM, 0, "Operations", 0, "Hello");
        center.removeListener(listener);
        center.post(RecipientType.SYSTEM, 0, "Operations", 0, "Again");

        assertEquals(1, calls[0]);
        assertEquals(2, center.visibleTo(f.admin, id -> false).size());
        assertTrue(center.visibleTo(f.customer, id -> true).isEmpty());
        assertFalse(center.isVisibleTo(center.getAll().get(0), null, id -> true));
        center.clear();
        assertTrue(center.getAll().isEmpty());
        assertTrue(RecipientType.DRIVER.getLabel().length() > 0);
    }

    @Test
    void orderRecordBreaksDownThePrice() {
        OrderRecord record = place(f.twoBurgers().setType(OrderType.EXPRESS).setPromoCode("WELCOME10"));

        assertEquals(50.0, record.getFoodTotal(), 1e-9);
        assertEquals(5.0, record.getTypeFee(), 1e-9);
        assertEquals(58.0, record.getBaseAmount(), 1e-9);
        assertEquals(2, record.getUnits());
        assertNull(record.getScheduledTime());
        assertEquals("Center", record.getZone());
        assertEquals(StoreFixture.MORNING, record.getPlacedAt());
        assertEquals(1, record.getAdjustments().size());
        assertEquals(52.2, record.getOrder().getTotal(), 1e-9);
        assertTrue(record.isPriceEditable());
    }

    @Test
    void scheduledOrdersWaitUntilShortlyBeforeDelivery() {
        f.store.getSettings().setPeakMode(AppSettings.PeakMode.OFF);
        LocalDateTime now = LocalDateTime.now();
        CheckoutRequest request = f.twoBurgers().setType(OrderType.SCHEDULED).setScheduledTime(now.plusHours(3));
        assertTrue(f.store.getCheckout().quote(request, now).isValid());
        OrderRecord record = f.store.getCheckout().place(request, now);
        assertNotNull(record.getScheduledTime());

        OrderSimulator simulator = new OrderSimulator(f.store);
        simulator.tick(now);
        assertEquals(OrderStatus.CONFIRMED, record.getStatus());
        assertNull(simulator.advance(record, now));
        assertEquals(OrderStatus.CONFIRMED, record.getStatus());
        assertFalse(simulator.isWaitingForDriver(record));
        simulator.advance(record, now.plusHours(3));
        assertEquals(OrderStatus.PREPARING, record.getStatus());
    }

    @Test
    void simulatorWaitsWhenNoDriverCanDeliver() {
        OrderRecord record = place(f.twoBurgers().setDistanceKm(40));
        OrderSimulator simulator = new OrderSimulator(f.store);
        for (int i = 0; i < 5; i++) {
            simulator.tick(StoreFixture.MORNING);
        }
        assertEquals(OrderStatus.READY, record.getStatus());
        assertTrue(simulator.isWaitingForDriver(record));
    }

    @Test
    void eachVehicleTypeExplainsItsLimit() {
        Driver car = f.store.addDriver(DriverType.CAR, "Car", 1, 50, 1);
        Driver ev = f.store.addDriver(DriverType.ELECTRIC_VEHICLE, "EV", 1, 40, 1);
        OrderRecord record = place(f.twoBurgers().setDistanceKm(2));

        assertEquals(DriverEligibility.Verdict.TOO_MANY_ITEMS,
                DriverEligibility.evaluate(car, record.getOrder()).getVerdict());
        assertEquals(DriverEligibility.Verdict.OUT_OF_RANGE,
                DriverEligibility.evaluate(ev, record.getOrder()).getVerdict());
        assertEquals("Up to 1 items", DriverEligibility.describeLimit(car));
        assertEquals("Battery 1 km", DriverEligibility.describeLimit(ev));
        assertEquals("Up to 5 km", DriverEligibility.describeLimit(f.bicycle));
        assertEquals("Up to 25 km", DriverEligibility.describeLimit(f.motorcycle));
        assertEquals("No limit", DriverEligibility.describeLimit(new Driver(99, "Plain")));

        OrderRecord far = place(f.twoBurgers().setDistanceKm(30));
        assertTrue(DriverEligibility.evaluate(f.motorcycle, far.getOrder()).getReason().contains("motorcycle"));
        assertNull(DriverEligibility.preview(DriverStrategyOption.FASTEST.create(), f.store.getDrivers(),
                far.getOrder()));
    }

    @Test
    void everyStrategyOptionPicksAnEligibleDriver() {
        OrderRecord record = place(f.twoBurgers());
        for (DriverStrategyOption option : DriverStrategyOption.values()) {
            assertFalse(option.getLabel().isEmpty());
            assertFalse(option.getDescription().isEmpty());
            assertNotNull(DriverEligibility.preview(option.create(), f.store.getDrivers(), record.getOrder()));
        }
        assertEquals(f.motorcycle, DriverEligibility.preview(DriverStrategyOption.FASTEST.create(),
                f.store.getDrivers(), record.getOrder()));
    }

    @Test
    void driversCanGoOffDutyButNotWhileDelivering() {
        f.store.setOnDuty(f.bicycle, false);
        assertFalse(f.bicycle.isAvailable());
        f.store.setOnDuty(f.bicycle, true);
        assertTrue(f.bicycle.isAvailable());

        OrderRecord record = place(f.twoBurgers());
        f.store.assignDriver(record, f.motorcycle);
        assertThrows(IllegalStateException.class, () -> f.store.setOnDuty(f.motorcycle, false));
        assertThrows(IllegalStateException.class, () -> f.store.removeDriver(f.motorcycle));
        assertThrows(IllegalArgumentException.class,
                () -> f.store.addDriver(DriverType.BICYCLE, " ", 1, 10, 5));

        f.store.removeDriver(f.bicycle);
        assertFalse(f.store.getDrivers().contains(f.bicycle));
    }

    @Test
    void restaurantsAndMenusCanBeEdited() {
        f.store.updateRestaurant(f.burgers, "Burger Palace", false, "Rafidia", 15);
        assertEquals("Burger Palace", f.burgers.getName());
        assertFalse(f.burgers.isOpen());
        assertEquals("Rafidia", f.burgers.getDeliveryZone());
        assertThrows(IllegalArgumentException.class, () -> f.store.updateRestaurant(f.burgers, "", true, "", 0));
        assertThrows(IllegalArgumentException.class, () -> f.store.addRestaurant("X", true, null, -1));

        f.store.updateMenuItem(f.fries, "Big Fries", "Large", 9.5, false);
        assertEquals("Big Fries", f.fries.getMeal().getName());
        assertEquals(9.5, f.fries.getPrice(), 1e-9);
        assertFalse(f.fries.isAvailable());
        assertThrows(IllegalArgumentException.class,
                () -> f.store.updateMenuItem(f.fries, "Fries", "", -2, true));
        assertThrows(IllegalArgumentException.class,
                () -> f.store.addMenuItem(f.burgers, " ", "", 1, true));
    }

    @Test
    void settingsManageZonesWindowsAndRates() {
        AppSettings settings = f.store.getSettings();
        assertThrows(IllegalArgumentException.class, () -> settings.addDeliveryZone("center"));
        assertThrows(IllegalArgumentException.class, () -> settings.addDeliveryZone(" "));
        settings.removeDeliveryZone("Rafidia");
        assertFalse(settings.getDeliveryZones().contains("Rafidia"));

        settings.setPeakWindows("7-9, 18-20");
        assertEquals("7-9, 18-20", settings.getPeakWindowsText());
        settings.setPeakWindows("");
        assertEquals("", settings.getPeakWindowsText());
        assertThrows(IllegalArgumentException.class, () -> settings.setPeakWindows("9-7"));
        assertThrows(IllegalArgumentException.class, () -> settings.setPeakWindows("a-b"));
        assertFalse(settings.isPeakActive(null));

        settings.setExpressSurchargeRate(0.2);
        assertEquals(0.2, settings.getExpressSurchargeRate(), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> settings.setExpressSurchargeRate(2));
        assertThrows(IllegalArgumentException.class, () -> settings.setPeakMode(null));
        assertThrows(IllegalArgumentException.class, () -> settings.setDefaultDriverStrategy(null));
        assertThrows(IllegalArgumentException.class, () -> settings.putPromoCode("no spaces", 0.1));
        settings.setDefaultDriverStrategy(DriverStrategyOption.FIRST_AVAILABLE);
        assertEquals(DriverStrategyOption.FIRST_AVAILABLE, settings.getDefaultDriverStrategy());
        assertEquals(1, settings.getPromoCodes().size());
        assertFalse(AppSettings.PeakMode.AUTOMATIC.toString().isEmpty());
    }

    @Test
    void demoGeneratorAndDashboardWorkOnSampleData() {
        AppStore store = SampleData.create();
        int before = store.getOrders().size();
        DemoOrderGenerator generator = new DemoOrderGenerator(store, new Random(7));
        OrderRecord created = generator.generate(LocalDateTime.now());
        assertNotNull(created);
        assertTrue(created.isActive());
        assertEquals(before + 1, store.getOrders().size());

        DashboardStats stats = DashboardStats.compute(store.getOrders(), store.getDrivers(), store.getRestaurants());
        assertEquals(store.getOrders().size(), stats.getTotalOrders());
        int byStatus = 0;
        for (int count : stats.getByStatus().values()) {
            byStatus += count;
        }
        assertEquals(stats.getTotalOrders(), byStatus);
        int byType = 0;
        for (int count : stats.getByType().values()) {
            byType += count;
        }
        assertEquals(stats.getTotalOrders(), byType);
        assertEquals(store.getDrivers().size(), stats.getAvailableDrivers() + stats.getBusyDrivers());
        assertTrue(stats.getRevenue() > 0);
        assertTrue(stats.getAverageOrderValue() > 0);
        assertTrue(stats.getCancelled() >= 1);
        assertTrue(stats.getUnpaidActive() <= stats.getActiveOrders());
        assertFalse(stats.getRevenueByRestaurant().isEmpty());
    }

    @Test
    void emptyDashboardHasNoAverage() {
        DashboardStats stats = DashboardStats.compute(new ArrayList<OrderRecord>(), f.store.getDrivers(),
                f.store.getRestaurants());
        assertEquals(0, stats.getTotalOrders());
        assertEquals(0.0, stats.getAverageOrderValue(), 1e-9);
    }

    @Test
    void textHelpersCoverEveryValue() {
        for (OrderStatus status : OrderStatus.values()) {
            assertFalse(StatusText.of(status).isEmpty());
        }
        for (OrderType type : OrderType.values()) {
            assertFalse(StatusText.of(type).isEmpty());
        }
        for (DriverType type : DriverType.values()) {
            assertFalse(StatusText.of(type).isEmpty());
        }
        assertTrue(Money.signed(-5.3).contains("5.30"));
        assertTrue(Money.signed(2).contains("2.00"));
        assertFalse(Roles.isAdmin(null));
        assertFalse(Roles.isValid("boss"));
        assertTrue(Roles.isValid(Roles.ADMIN));
    }
}
