package smartfood.presentation.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The price of a cart as the domain would charge it, or the reason it cannot be ordered. */
public final class PriceQuote {

    private final String error;
    private final double food;
    private final double deliveryFee;
    private final double typeFee;
    private final List<PriceLine> adjustments;
    private final double total;
    private final List<String> notes;

    private PriceQuote(String error, double food, double deliveryFee, double typeFee,
            List<PriceLine> adjustments, double total, List<String> notes) {
        this.error = error;
        this.food = food;
        this.deliveryFee = deliveryFee;
        this.typeFee = typeFee;
        this.adjustments = new ArrayList<>(adjustments);
        this.total = total;
        this.notes = new ArrayList<>(notes);
    }

    public static PriceQuote valid(double food, double deliveryFee, double typeFee,
            List<PriceLine> adjustments, double total, List<String> notes) {
        return new PriceQuote(null, food, deliveryFee, typeFee, adjustments, total, notes);
    }

    public static PriceQuote invalid(String error, double food, List<String> notes) {
        return new PriceQuote(error, food, 0, 0, Collections.<PriceLine>emptyList(), 0, notes);
    }

    public boolean isValid() {
        return error == null;
    }

    public String getError() {
        return error;
    }

    public double getFood() {
        return food;
    }

    public double getDeliveryFee() {
        return deliveryFee;
    }

    public double getTypeFee() {
        return typeFee;
    }

    public double getBase() {
        return food + deliveryFee + typeFee;
    }

    public List<PriceLine> getAdjustments() {
        return Collections.unmodifiableList(adjustments);
    }

    public double getTotal() {
        return total;
    }

    public List<String> getNotes() {
        return Collections.unmodifiableList(notes);
    }
}
