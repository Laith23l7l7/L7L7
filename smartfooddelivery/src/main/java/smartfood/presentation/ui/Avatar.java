package smartfood.presentation.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JComponent;

/** A colored circle or rounded square with initials. */
public class Avatar extends JComponent {

    private static final long serialVersionUID = 1L;

    private String text;
    private Color color;
    private final int size;
    private final boolean square;

    public Avatar(String name, Color color, int size, boolean square) {
        this.text = Theme.initials(name);
        this.color = color;
        this.size = size;
        this.square = square;
        Dimension d = new Dimension(size, size);
        setPreferredSize(d);
        setMinimumSize(d);
        setMaximumSize(d);
    }

    public void set(String name, Color newColor) {
        this.text = Theme.initials(name);
        this.color = newColor;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.smooth(g);
        g2.setColor(Theme.soft(color));
        if (square) {
            g2.fillRoundRect(0, 0, size, size, size / 3, size / 3);
        } else {
            g2.fillOval(0, 0, size, size);
        }
        g2.setColor(color.darker());
        g2.setFont(Theme.bold(size * 0.38f));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, (size - fm.stringWidth(text)) / 2, (size - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}
