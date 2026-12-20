package smartfood.presentation.model;

import java.util.Locale;

/** Formats amounts in the currency used by the application. */
public final class Money {

    public static final String SYMBOL = "\u20AA";

    private Money() {
    }

    public static String format(double amount) {
        return SYMBOL + String.format(Locale.US, "%.2f", amount);
    }

    public static String signed(double amount) {
        return (amount < 0 ? "- " : "+ ") + format(Math.abs(amount));
    }
}
