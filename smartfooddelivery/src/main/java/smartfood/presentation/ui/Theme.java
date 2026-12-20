package smartfood.presentation.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;

import javax.swing.ToolTipManager;
import javax.swing.UIDefaults;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;

import smartfood.domain.DriverType;
import smartfood.domain.OrderStatus;
import smartfood.domain.OrderType;
import smartfood.presentation.model.RecipientType;

/** Colors, fonts and formatting shared by every screen. */
public final class Theme {

    public static final Color BACKGROUND = new Color(0xF4F5F9);
    public static final Color SURFACE = Color.WHITE;
    public static final Color BORDER = new Color(0xE2E5EC);
    public static final Color TEXT = new Color(0x1F2430);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color FAINT = new Color(0x9CA3AF);

    public static final Color PRIMARY = new Color(0xE8590C);
    public static final Color PRIMARY_DARK = new Color(0xC2410C);
    public static final Color PRIMARY_SOFT = new Color(0xFFF0E6);

    public static final Color SUCCESS = new Color(0x2F9E44);
    public static final Color DANGER = new Color(0xE03131);
    public static final Color WARNING = new Color(0xF59F00);
    public static final Color INFO = new Color(0x1C7ED6);
    public static final Color VIOLET = new Color(0x7048E8);
    public static final Color TEAL = new Color(0x0CA678);

    public static final Color SIDEBAR = new Color(0x1B1F2A);
    public static final Color SIDEBAR_HOVER = new Color(0x272C3A);
    public static final Color SIDEBAR_TEXT = new Color(0xC9CED8);

    private static final List<Color> PALETTE = Arrays.asList(
            PRIMARY, INFO, VIOLET, TEAL, new Color(0xD6336C), new Color(0x5C940D), new Color(0x1098AD));

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.US);
    private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.US);
    private static final String FAMILY = pickFamily();

    private Theme() {
    }

    private static String pickFamily() {
        try {
            List<String> families = Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
            for (String candidate : new String[] {"Segoe UI", "Helvetica Neue", "Arial"}) {
                if (families.contains(candidate)) {
                    return candidate;
                }
            }
        } catch (RuntimeException ignored) {
            // Fall back to the logical font.
        }
        return Font.DIALOG;
    }

    public static Font font(int style, float size) {
        return new Font(FAMILY, style, Math.round(size));
    }

    public static Font regular(float size) {
        return font(Font.PLAIN, size);
    }

    public static Font bold(float size) {
        return font(Font.BOLD, size);
    }

    /** Installs the system look and feel with the application font. */
    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Keep the default look and feel.
        }
        FontUIResource base = new FontUIResource(regular(13));
        UIDefaults defaults = UIManager.getLookAndFeelDefaults();
        Enumeration<Object> keys = defaults.keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            if (defaults.get(key) instanceof Font) {
                UIManager.put(key, base);
            }
        }
        UIManager.put("ToolTip.background", new Color(0x2B3140));
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.border", javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8));
        UIManager.put("Table.selectionBackground", PRIMARY_SOFT);
        UIManager.put("Table.selectionForeground", TEXT);
        ToolTipManager.sharedInstance().setInitialDelay(250);
    }

    public static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    /** @return the color mixed with white; 0.88 gives a soft background tint */
    public static Color tint(Color color, double whiteness) {
        int r = (int) Math.round(color.getRed() + (255 - color.getRed()) * whiteness);
        int g = (int) Math.round(color.getGreen() + (255 - color.getGreen()) * whiteness);
        int b = (int) Math.round(color.getBlue() + (255 - color.getBlue()) * whiteness);
        return new Color(r, g, b);
    }

    public static Color soft(Color color) {
        return tint(color, 0.88);
    }

    public static Color paletteColor(int index) {
        return PALETTE.get(Math.abs(index) % PALETTE.size());
    }

    public static Color statusColor(OrderStatus status) {
        switch (status) {
            case PENDING:
                return WARNING;
            case CONFIRMED:
                return INFO;
            case PREPARING:
                return VIOLET;
            case READY:
                return TEAL;
            case OUT_FOR_DELIVERY:
                return PRIMARY;
            case DELIVERED:
                return SUCCESS;
            default:
                return DANGER;
        }
    }

    public static Color typeColor(OrderType type) {
        switch (type) {
            case EXPRESS:
                return DANGER;
            case SCHEDULED:
                return VIOLET;
            default:
                return MUTED;
        }
    }

    public static Color driverTypeColor(DriverType type) {
        switch (type) {
            case BICYCLE:
                return TEAL;
            case MOTORCYCLE:
                return PRIMARY;
            case CAR:
                return INFO;
            case ELECTRIC_VEHICLE:
                return SUCCESS;
            default:
                return MUTED;
        }
    }

    public static Color recipientColor(RecipientType type) {
        switch (type) {
            case CUSTOMER:
                return PRIMARY;
            case RESTAURANT:
                return VIOLET;
            case DRIVER:
                return TEAL;
            default:
                return INFO;
        }
    }

    public static String time(LocalDateTime time) {
        if (time == null) {
            return "";
        }
        return time.toLocalDate().equals(LocalDate.now()) ? "Today " + TIME.format(time) : DAY_TIME.format(time);
    }

    public static String clock(LocalDateTime time) {
        return time == null ? "" : TIME.format(time);
    }

    public static String initials(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String second = parts.length > 1 ? parts[1].substring(0, 1) : "";
        return (first + second).toUpperCase(Locale.ROOT);
    }
}
