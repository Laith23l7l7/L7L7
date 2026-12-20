package smartfood.presentation.model;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Business settings the administrator can change at runtime. */
public class AppSettings {

    /** How peak-hour pricing is applied. */
    public enum PeakMode {
        AUTOMATIC("During peak hours"),
        ALWAYS("Always on"),
        OFF("Off");

        private final String label;

        PeakMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private double deliveryRatePerKm = 1.5;
    private PeakMode peakMode = PeakMode.AUTOMATIC;
    private double peakMultiplier = 1.25;
    private final List<int[]> peakWindows = new ArrayList<>();
    private double expressSurchargeRate = 0.0;
    private final Map<String, Double> promoCodes = new LinkedHashMap<>();
    private DriverStrategyOption defaultDriverStrategy = DriverStrategyOption.NEAREST;
    private final List<String> deliveryZones = new ArrayList<>();

    public AppSettings() {
        setPeakWindows("12-14, 19-21");
    }

    // ------------------------------------------------------------- delivery

    public double getDeliveryRatePerKm() {
        return deliveryRatePerKm;
    }

    public void setDeliveryRatePerKm(double rate) {
        if (!Double.isFinite(rate) || rate < 0) {
            throw new IllegalArgumentException("Delivery rate must be zero or more");
        }
        this.deliveryRatePerKm = rate;
    }

    public List<String> getDeliveryZones() {
        return Collections.unmodifiableList(deliveryZones);
    }

    public void addDeliveryZone(String zone) {
        String clean = zone == null ? "" : zone.trim();
        if (clean.isEmpty()) {
            throw new IllegalArgumentException("Zone name is required");
        }
        for (String existing : deliveryZones) {
            if (existing.equalsIgnoreCase(clean)) {
                throw new IllegalArgumentException("Zone \"" + clean + "\" already exists");
            }
        }
        deliveryZones.add(clean);
    }

    public void removeDeliveryZone(String zone) {
        deliveryZones.remove(zone);
    }

    // ------------------------------------------------------------ peak hours

    public PeakMode getPeakMode() {
        return peakMode;
    }

    public void setPeakMode(PeakMode mode) {
        if (mode == null) {
            throw new IllegalArgumentException("Peak mode is required");
        }
        this.peakMode = mode;
    }

    public double getPeakMultiplier() {
        return peakMultiplier;
    }

    public void setPeakMultiplier(double multiplier) {
        if (!Double.isFinite(multiplier) || multiplier < 1.0) {
            throw new IllegalArgumentException("Peak multiplier must be at least 1");
        }
        this.peakMultiplier = multiplier;
    }

    /**
     * Parses windows such as {@code "12-14, 19-21"}; each hour range starts
     * inclusive and ends exclusive.
     */
    public final void setPeakWindows(String text) {
        List<int[]> parsed = new ArrayList<>();
        if (text != null && !text.trim().isEmpty()) {
            for (String part : text.split(",")) {
                String[] bounds = part.trim().split("-");
                if (bounds.length != 2) {
                    throw new IllegalArgumentException("Use hour ranges like 12-14, 19-21");
                }
                int start;
                int end;
                try {
                    start = Integer.parseInt(bounds[0].trim());
                    end = Integer.parseInt(bounds[1].trim());
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("Use hour ranges like 12-14, 19-21");
                }
                if (start < 0 || end > 24 || start >= end) {
                    throw new IllegalArgumentException("Invalid hour range: " + part.trim());
                }
                parsed.add(new int[] {start, end});
            }
        }
        peakWindows.clear();
        peakWindows.addAll(parsed);
    }

    public String getPeakWindowsText() {
        StringBuilder sb = new StringBuilder();
        for (int[] window : peakWindows) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(window[0]).append('-').append(window[1]);
        }
        return sb.toString();
    }

    public boolean isPeakActive(LocalTime time) {
        if (peakMode == PeakMode.ALWAYS) {
            return true;
        }
        if (peakMode == PeakMode.OFF || time == null) {
            return false;
        }
        int hour = time.getHour();
        for (int[] window : peakWindows) {
            if (hour >= window[0] && hour < window[1]) {
                return true;
            }
        }
        return false;
    }

    // --------------------------------------------------------------- express

    public double getExpressSurchargeRate() {
        return expressSurchargeRate;
    }

    public void setExpressSurchargeRate(double rate) {
        if (!Double.isFinite(rate) || rate < 0 || rate > 1) {
            throw new IllegalArgumentException("Express surcharge must be between 0% and 100%");
        }
        this.expressSurchargeRate = rate;
    }

    // ----------------------------------------------------------- promo codes

    public Map<String, Double> getPromoCodes() {
        return Collections.unmodifiableMap(promoCodes);
    }

    public void putPromoCode(String code, double discountRate) {
        String clean = normalizeCode(code);
        if (clean.isEmpty() || !clean.matches("[A-Z0-9]+")) {
            throw new IllegalArgumentException("Promo codes use letters and digits only");
        }
        if (!Double.isFinite(discountRate) || discountRate <= 0 || discountRate > 1) {
            throw new IllegalArgumentException("Discount must be between 1% and 100%");
        }
        promoCodes.put(clean, discountRate);
    }

    public void removePromoCode(String code) {
        promoCodes.remove(normalizeCode(code));
    }

    /** @return the discount rate, or {@code null} for an unknown code */
    public Double findPromo(String code) {
        return promoCodes.get(normalizeCode(code));
    }

    public static String normalizeCode(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    // -------------------------------------------------------------- dispatch

    public DriverStrategyOption getDefaultDriverStrategy() {
        return defaultDriverStrategy;
    }

    public void setDefaultDriverStrategy(DriverStrategyOption option) {
        if (option == null) {
            throw new IllegalArgumentException("Strategy is required");
        }
        this.defaultDriverStrategy = option;
    }
}
