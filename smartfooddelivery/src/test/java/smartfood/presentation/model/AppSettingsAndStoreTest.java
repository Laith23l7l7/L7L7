package smartfood.presentation.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalTime;

import org.junit.jupiter.api.Test;

import smartfood.domain.user;

class AppSettingsAndStoreTest {

    @Test
    void peakHoursFollowTheMode() {
        AppSettings settings = new AppSettings();
        settings.setPeakWindows("12-14");
        assertTrue(settings.isPeakActive(LocalTime.of(12, 30)));
        assertFalse(settings.isPeakActive(LocalTime.of(10, 0)));

        settings.setPeakMode(AppSettings.PeakMode.ALWAYS);
        assertTrue(settings.isPeakActive(LocalTime.of(10, 0)));
        settings.setPeakMode(AppSettings.PeakMode.OFF);
        assertFalse(settings.isPeakActive(LocalTime.of(12, 30)));
    }

    @Test
    void invalidSettingsAreRejected() {
        AppSettings settings = new AppSettings();
        assertThrows(IllegalArgumentException.class, () -> settings.setPeakWindows("noon"));
        assertThrows(IllegalArgumentException.class, () -> settings.setPeakMultiplier(0.5));
        assertThrows(IllegalArgumentException.class, () -> settings.setDeliveryRatePerKm(-1));
        assertThrows(IllegalArgumentException.class, () -> settings.putPromoCode("BIG", 1.5));
    }

    @Test
    void promoCodesAreCaseInsensitive() {
        AppSettings settings = new AppSettings();
        settings.putPromoCode("save5", 0.05);
        assertEquals(0.05, settings.findPromo(" SAVE5 "), 1e-9);
        settings.removePromoCode("Save5");
        assertNull(settings.findPromo("SAVE5"));
    }

    @Test
    void pricingPlanDescribesEachStep() {
        PricingPlan plan = PricingPlan.custom(1.25, 0.1, 0.2, "WELCOME");
        assertEquals(3, plan.getSteps().size());
        assertEquals(100 * 1.25 * 1.1 * 0.8, plan.asStrategy().calculatePrice(100), 1e-9);
        double sum = 0;
        for (PriceLine line : plan.adjustments(100)) {
            sum += line.getAmount();
        }
        assertEquals(10.0, sum, 1e-9);
        assertTrue(PricingPlan.none().isEmpty());
        assertEquals(100, PricingPlan.none().asStrategy().calculatePrice(100), 1e-9);
    }

    @Test
    void userRegistrationIsValidated() {
        AppStore store = new AppStore();
        user u = store.registerUser("Ali", "ali@test.com", "1234", Roles.CUSTOMER);
        assertSame(u, store.findUserByEmail("ALI@test.com"));

        assertThrows(IllegalArgumentException.class,
                () -> store.registerUser("Ali 2", "ali@test.com", "1234", Roles.CUSTOMER));
        assertThrows(IllegalArgumentException.class,
                () -> store.registerUser("Bad", "not-an-email", "1234", Roles.CUSTOMER));
        assertThrows(IllegalArgumentException.class,
                () -> store.registerUser("Short", "s@test.com", "12", Roles.CUSTOMER));
        assertThrows(IllegalArgumentException.class, () -> store.registerUser(" ", "x@test.com", "1234", "boss"));
    }

    @Test
    void updatingWithABlankPasswordKeepsTheOldOne() {
        AppStore store = new AppStore();
        user u = store.registerUser("Ali", "ali@test.com", "1234", Roles.CUSTOMER);
        store.updateUser(u, "Ali K", "ali@test.com", "", Roles.ADMIN);
        assertEquals("Ali K", u.getName());
        assertEquals("1234", u.getPassword());
        assertTrue(Roles.isAdmin(u));
    }

    @Test
    void usersCannotDeleteThemselvesOrCustomersWithOrders() {
        StoreFixture f = new StoreFixture();
        assertThrows(IllegalStateException.class, () -> f.store.deleteUser(f.admin, f.admin));

        f.store.getCheckout().place(f.twoBurgers(), StoreFixture.MORNING);
        assertThrows(IllegalStateException.class, () -> f.store.deleteUser(f.customer, f.admin));

        f.store.deleteUser(f.otherCustomer, f.admin);
        assertNull(f.store.findUserByEmail("other@test.com"));
    }

    @Test
    void storeListenersAreNotifiedOfChanges() {
        AppStore store = new AppStore();
        int[] calls = {0};
        Runnable listener = () -> calls[0]++;
        store.addListener(listener);
        store.addRestaurant("Cafe", true, "Center", 0);
        store.removeListener(listener);
        store.addRestaurant("Cafe 2", true, "Center", 0);
        assertEquals(1, calls[0]);
    }

    @Test
    void sampleDataBuildsAWorkingDemo() {
        AppStore store = SampleData.create();
        assertTrue(store.getOrders().size() >= 7);
        assertTrue(Roles.isAdmin(store.findUserByEmail("admin@smartfood.com")));
        assertEquals(Money.format(12.5), "\u20AA12.50");
    }
}
