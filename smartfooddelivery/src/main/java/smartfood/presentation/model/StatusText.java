package smartfood.presentation.model;

import smartfood.domain.DriverType;
import smartfood.domain.OrderStatus;
import smartfood.domain.OrderType;

/** Human friendly names for the domain enums. */
public final class StatusText {

    private StatusText() {
    }

    public static String of(OrderStatus status) {
        switch (status) {
            case PENDING:
                return "Pending";
            case CONFIRMED:
                return "Confirmed";
            case PREPARING:
                return "Preparing";
            case READY:
                return "Ready";
            case OUT_FOR_DELIVERY:
                return "Out for delivery";
            case DELIVERED:
                return "Delivered";
            default:
                return "Cancelled";
        }
    }

    public static String of(OrderType type) {
        switch (type) {
            case EXPRESS:
                return "Express";
            case SCHEDULED:
                return "Scheduled";
            default:
                return "Standard";
        }
    }

    public static String of(DriverType type) {
        switch (type) {
            case BICYCLE:
                return "Bicycle";
            case MOTORCYCLE:
                return "Motorcycle";
            case CAR:
                return "Car";
            case ELECTRIC_VEHICLE:
                return "Electric vehicle";
            default:
                return "Generic";
        }
    }
}
