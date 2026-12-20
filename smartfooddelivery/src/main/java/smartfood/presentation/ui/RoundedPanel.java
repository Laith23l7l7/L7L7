package smartfood.presentation.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

/** A white card with rounded corners, an optional border and an optional accent stripe. */
public class RoundedPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private Color fill = Theme.SURFACE;
    private Color borderColor = Theme.BORDER;
    private Color accent;
    private int arc = 14;
    private int borderWidth = 1;

    public RoundedPanel() {
        this(new BorderLayout());
    }

    public RoundedPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
    }

    public RoundedPanel padding(int top, int left, int bottom, int right) {
        setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
        return this;
    }

    public RoundedPanel fill(Color color) {
        this.fill = color;
        repaint();
        return this;
    }

    public RoundedPanel borderColor(Color color) {
        this.borderColor = color;
        repaint();
        return this;
    }

    public RoundedPanel borderWidth(int width) {
        this.borderWidth = width;
        repaint();
        return this;
    }

    public RoundedPanel accent(Color color) {
        this.accent = color;
        repaint();
        return this;
    }

    public RoundedPanel arc(int value) {
        this.arc = value;
        repaint();
        return this;
    }

    public Color getFill() {
        return fill;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.smooth(g);
        int w = getWidth();
        int h = getHeight();
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
        if (accent != null) {
            g2.setClip(0, 0, 5, h);
            g2.setColor(accent);
            g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            g2.setClip(null);
        }
        if (borderColor != null && borderWidth > 0) {
            g2.setColor(borderColor);
            for (int i = 0; i < borderWidth; i++) {
                g2.drawRoundRect(i, i, w - 1 - 2 * i, h - 1 - 2 * i, arc, arc);
            }
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
