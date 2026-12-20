package smartfood.presentation.model;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import smartfood.domain.OrderType;
import smartfood.service.ExpressDeliveryPricingStrategy;
import smartfood.service.NormalPricingStrategy;
import smartfood.service.PeakHourPricingStrategy;
import smartfood.service.PricingStrategy;
import smartfood.service.PromotionalPricingStrategy;

/**
 * Chains the domain pricing strategies (Strategy pattern) and explains the
 * effect of each one, so the screens can show a transparent breakdown.
 */
public final class PricingPlan {

    /** The kind of adjustment a step makes. */
    public enum Kind {
        PEAK,
        EXPRESS_SURCHARGE,
        DISCOUNT
    }

    /** One pricing strategy with the text shown to the user. */
    public static final class Step {
        private final String label;
        private final PricingStrategy strategy;
        private final Kind kind;
        private final double value;

        public Step(String label, PricingStrategy strategy, Kind kind, double value) {
            this.label = label;
            this.strategy = strategy;
            this.kind = kind;
            this.value = value;
        }

        public Kind getKind() {
            return kind;
        }

        /** @return the multiplier (peak) or the rate (surcharge, discount) */
        public double getValue() {
            return value;
        }

        public String getLabel() {
            return label;
        }

        public PricingStrategy getStrategy() {
            return strategy;
        }
    }

    private final List<Step> steps;

    public PricingPlan(List<Step> steps) {
        this.steps = new ArrayList<>(steps);
    }

    public static PricingPlan none() {
        return new PricingPlan(Collections.<Step>emptyList());
    }

    /** Builds the plan the checkout applies for the current settings. */
    public static PricingPlan forCheckout(AppSettings settings, OrderType type,
            String promoCode, LocalTime time) {
        Double discount = settings.findPromo(promoCode);
        return custom(settings.isPeakActive(time) ? settings.getPeakMultiplier() : 1.0,
                type == OrderType.EXPRESS ? settings.getExpressSurchargeRate() : 0.0,
                discount == null ? 0.0 : discount,
                discount == null ? null : AppSettings.normalizeCode(promoCode));
    }

    /**
     * Builds a plan from explicit values. A multiplier of 1 or a rate of 0
     * leaves that strategy out.
     */
    public static PricingPlan custom(double peakMultiplier, double expressSurcharge,
            double discountRate, String promoCode) {
        List<Step> steps = new ArrayList<>();
        if (peakMultiplier > 1.0) {
            steps.add(new Step("Peak hours (x" + trim(peakMultiplier) + ")",
                    new PeakHourPricingStrategy(peakMultiplier), Kind.PEAK, peakMultiplier));
        }
        if (expressSurcharge > 0) {
            steps.add(new Step("Express surcharge (+" + percent(expressSurcharge) + ")",
                    new ExpressDeliveryPricingStrategy(expressSurcharge), Kind.EXPRESS_SURCHARGE, expressSurcharge));
        }
        if (discountRate > 0) {
            String name = promoCode == null ? "Discount" : "Promo " + promoCode;
            steps.add(new Step(name + " (-" + percent(discountRate) + ")",
                    new PromotionalPricingStrategy(discountRate), Kind.DISCOUNT, discountRate));
        }
        return new PricingPlan(steps);
    }

    public List<Step> getSteps() {
        return Collections.unmodifiableList(steps);
    }

    /** @return the value of the first step of this kind, or {@code fallback} */
    public double valueOf(Kind kind, double fallback) {
        for (Step step : steps) {
            if (step.getKind() == kind) {
                return step.getValue();
            }
        }
        return fallback;
    }

    public boolean isEmpty() {
        return steps.isEmpty();
    }

    /** @return one strategy that applies every step in order */
    public PricingStrategy asStrategy() {
        if (steps.isEmpty()) {
            return new NormalPricingStrategy();
        }
        final List<Step> chain = new ArrayList<>(steps);
        return baseAmount -> {
            double amount = baseAmount;
            for (Step step : chain) {
                amount = step.getStrategy().calculatePrice(amount);
            }
            return amount;
        };
    }

    /** @return the amount each step adds (positive) or removes (negative) */
    public List<PriceLine> adjustments(double baseAmount) {
        List<PriceLine> lines = new ArrayList<>();
        double amount = baseAmount;
        for (Step step : steps) {
            double next = step.getStrategy().calculatePrice(amount);
            lines.add(new PriceLine(step.getLabel(), next - amount));
            amount = next;
        }
        return lines;
    }

    static String percent(double rate) {
        return trim(rate * 100) + "%";
    }

    static String trim(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.US, "%.2f", value).replaceAll("0+$", "");
    }
}
