package smartfood.presentation.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;

import javax.swing.JComponent;

/** A horizontal bar chart drawn with Java2D. */
public class BarChart extends JComponent {

    private static final long serialVersionUID = 1L;
    private static final int ROW = 30;

    /** One bar. */
    public static final class Bar {
        final String label;
        final double value;
        final Color color;

        public Bar(String label, double value, Color color) {
            this.label = label;
            this.value = value;
            this.color = color;
        }
    }

    private List<Bar> bars = new ArrayList<>();
    private DoubleFunction<String> formatter = v -> String.valueOf((long) v);
    private int labelWidth = 130;

    public BarChart() {
        setPreferredSize(new Dimension(360, 200));
    }

    public BarChart formatter(DoubleFunction<String> formatter) {
        this.formatter = formatter;
        return this;
    }

    public BarChart labelWidth(int width) {
        this.labelWidth = width;
        return this;
    }

    public void setBars(List<Bar> bars) {
        this.bars = new ArrayList<>(bars);
        setPreferredSize(new Dimension(360, Math.max(80, this.bars.size() * ROW + 10)));
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.smooth(g);
        double max = 0;
        for (Bar bar : bars) {
            max = Math.max(max, bar.value);
        }
        g2.setFont(Theme.regular(12));
        FontMetrics fm = g2.getFontMetrics();
        if (bars.isEmpty()) {
            g2.setColor(Theme.MUTED);
            g2.drawString("No data yet", 4, 20);
            g2.dispose();
            return;
        }
        int valueWidth = 70;
        int barArea = Math.max(20, getWidth() - labelWidth - valueWidth - 10);
        int y = 4;
        for (Bar bar : bars) {
            int textY = y + (ROW - 8) / 2 + fm.getAscent() / 2 - 1;
            g2.setColor(Theme.TEXT);
            g2.drawString(ellipsize(bar.label, fm, labelWidth - 8), 0, textY);

            g2.setColor(Theme.BACKGROUND);
            g2.fillRoundRect(labelWidth, y + 4, barArea, ROW - 14, 8, 8);
            int w = max <= 0 ? 0 : (int) Math.round(barArea * bar.value / max);
            if (w > 0) {
                g2.setColor(bar.color);
                g2.fillRoundRect(labelWidth, y + 4, Math.max(6, w), ROW - 14, 8, 8);
            }
            g2.setColor(Theme.MUTED);
            g2.drawString(formatter.apply(bar.value), labelWidth + barArea + 8, textY);
            y += ROW;
        }
        g2.dispose();
    }

    private static String ellipsize(String text, FontMetrics fm, int width) {
        if (fm.stringWidth(text) <= width) {
            return text;
        }
        String result = text;
        while (result.length() > 1 && fm.stringWidth(result + "...") > width) {
            result = result.substring(0, result.length() - 1);
        }
        return result + "...";
    }
}
