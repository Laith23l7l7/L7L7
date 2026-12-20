package smartfood.presentation.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JComponent;

/** A thin rounded progress bar. */
public class ProgressLine extends JComponent {

    private static final long serialVersionUID = 1L;

    private double fraction;
    private Color color = Theme.PRIMARY;

    public ProgressLine() {
        setPreferredSize(new Dimension(200, 8));
    }

    public void setProgress(double fraction, Color color) {
        this.fraction = Math.max(0, Math.min(1, fraction));
        this.color = color;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.smooth(g);
        int h = getHeight();
        g2.setColor(Theme.BACKGROUND);
        g2.fillRoundRect(0, 0, getWidth(), h, h, h);
        int w = (int) Math.round(getWidth() * fraction);
        if (w > 0) {
            g2.setColor(color);
            g2.fillRoundRect(0, 0, Math.max(h, w), h, h, h);
        }
        g2.dispose();
    }
}
