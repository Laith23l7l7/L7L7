package smartfood.presentation.model;

/** A labelled amount in a price breakdown. */
public final class PriceLine {

    private final String label;
    private final double amount;

    public PriceLine(String label, double amount) {
        this.label = label;
        this.amount = amount;
    }

    public String getLabel() {
        return label;
    }

    public double getAmount() {
        return amount;
    }
}
