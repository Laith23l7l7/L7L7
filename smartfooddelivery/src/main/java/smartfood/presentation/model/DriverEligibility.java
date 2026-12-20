package smartfood.presentation.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import smartfood.domain.BicycleDriver;
import smartfood.domain.CarDriver;
import smartfood.domain.Driver;
import smartfood.domain.ElectricVehicleDriver;
import smartfood.domain.MotorcycleDriver;
import smartfood.domain.Order;
import smartfood.service.DriverSelectionStrategy;

/** Explains whether a driver can take an order, using the drivers' own rules. */
public final class DriverEligibility {

    /** The outcome of the check. */
    public enum Verdict {
        ELIGIBLE,
        BUSY,
        OUT_OF_RANGE,
        TOO_MANY_ITEMS,
        NOT_ELIGIBLE
    }

    private final Driver driver;
    private final Verdict verdict;
    private final String reason;

    private DriverEligibility(Driver driver, Verdict verdict, String reason) {
        this.driver = driver;
        this.verdict = verdict;
        this.reason = reason;
    }

    public static DriverEligibility evaluate(Driver driver, Order order) {
        if (!driver.isAvailable()) {
            return new DriverEligibility(driver, Verdict.BUSY, "Not available (busy or off duty)");
        }
        if (driver.canDeliver(order)) {
            return new DriverEligibility(driver, Verdict.ELIGIBLE, "Can take this order");
        }
        double distance = order.getDeliveryDistanceKm();
        if (driver instanceof BicycleDriver) {
            return outOfRange(driver, distance, ((BicycleDriver) driver).getMaxDeliveryDistanceKm(), "bicycle limit");
        }
        if (driver instanceof MotorcycleDriver) {
            return outOfRange(driver, distance, ((MotorcycleDriver) driver).getMaxDeliveryDistanceKm(),
                    "motorcycle limit");
        }
        if (driver instanceof ElectricVehicleDriver) {
            return outOfRange(driver, distance, ((ElectricVehicleDriver) driver).getBatteryRangeKm(),
                    "battery range");
        }
        if (driver instanceof CarDriver) {
            int units = 0;
            for (smartfood.domain.OrderItem item : order.getItems()) {
                units += item.getQuantity();
            }
            return new DriverEligibility(driver, Verdict.TOO_MANY_ITEMS,
                    units + " items exceed the car limit of " + ((CarDriver) driver).getMaxOrderUnits());
        }
        return new DriverEligibility(driver, Verdict.NOT_ELIGIBLE, "Cannot deliver this order");
    }

    private static DriverEligibility outOfRange(Driver driver, double distance, double limit, String what) {
        return new DriverEligibility(driver, Verdict.OUT_OF_RANGE,
                km(distance) + " exceeds the " + what + " of " + km(limit));
    }

    /** @return the rule that limits this kind of driver */
    public static String describeLimit(Driver driver) {
        if (driver instanceof BicycleDriver) {
            return "Up to " + km(((BicycleDriver) driver).getMaxDeliveryDistanceKm());
        }
        if (driver instanceof MotorcycleDriver) {
            return "Up to " + km(((MotorcycleDriver) driver).getMaxDeliveryDistanceKm());
        }
        if (driver instanceof ElectricVehicleDriver) {
            return "Battery " + km(((ElectricVehicleDriver) driver).getBatteryRangeKm());
        }
        if (driver instanceof CarDriver) {
            return "Up to " + ((CarDriver) driver).getMaxOrderUnits() + " items";
        }
        return "No limit";
    }

    public static List<Driver> eligibleDrivers(List<Driver> drivers, Order order) {
        List<Driver> eligible = new ArrayList<>();
        for (Driver driver : drivers) {
            if (driver != null && evaluate(driver, order).isEligible()) {
                eligible.add(driver);
            }
        }
        return eligible;
    }

    /** @return the driver a strategy would choose, without assigning anyone */
    public static Driver preview(DriverSelectionStrategy strategy, List<Driver> drivers, Order order) {
        List<Driver> eligible = eligibleDrivers(drivers, order);
        return eligible.isEmpty() ? null : strategy.selectDriver(eligible);
    }

    static String km(double value) {
        return String.format(Locale.US, value == Math.rint(value) ? "%.0f km" : "%.1f km", value);
    }

    public Driver getDriver() {
        return driver;
    }

    public Verdict getVerdict() {
        return verdict;
    }

    public String getReason() {
        return reason;
    }

    public boolean isEligible() {
        return verdict == Verdict.ELIGIBLE;
    }
}
