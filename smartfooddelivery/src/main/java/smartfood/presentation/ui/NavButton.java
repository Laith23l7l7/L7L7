package smartfood.presentation.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.SwingConstants;

/** A sidebar navigation entry with an optional counter. */
public class NavButton extends JButton {

    private static final long serialVersionUID = 1L;

    private boolean selected;
    private int count;
    private Color countColor = Theme.PRIMARY;

    public NavButton(String text) {
        super(text);
        setHorizontalAlignment(SwingConstants.LEFT);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setForeground(Theme.SIDEBAR_TEXT);
        setFont(Theme.regular(14));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 14));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        setAlignmentX(LEFT_ALIGNMENT);
    }

    public void setSelectedPage(boolean selected) {
        this.selected = selected;
        setForeground(selected ? Color.WHITE : Theme.SIDEBAR_TEXT);
        setFont(selected ? Theme.bold(14) : Theme.regular(14));
        repaint();
    }

    public void setCount(int count, Color color) {
        this.count = count;
        this.countColor = color;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.smooth(g);
        if (selected || getModel().isRollover()) {
            g2.setColor(selected ? Theme.SIDEBAR_HOVER.brighter() : Theme.SIDEBAR_HOVER);
            g2.fillRoundRect(8, 2, getWidth() - 16, getHeight() - 4, 10, 10);
        }
        if (selected) {
            g2.setColor(Theme.PRIMARY);
            g2.fillRoundRect(8, 8, 4, getHeight() - 16, 4, 4);
        }
        if (count > 0) {
            String text = count > 99 ? "99+" : String.valueOf(count);
            g2.setFont(Theme.bold(11));
            FontMetrics fm = g2.getFontMetrics();
            int w = Math.max(20, fm.stringWidth(text) + 12);
            int h = 18;
            int x = getWidth() - w - 16;
            int y = (getHeight() - h) / 2;
            g2.setColor(countColor);
            g2.fillRoundRect(x, y, w, h, h, h);
            g2.setColor(Color.WHITE);
            g2.drawString(text, x + (w - fm.stringWidth(text)) / 2, y + (h - fm.getHeight()) / 2 + fm.getAscent());
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
