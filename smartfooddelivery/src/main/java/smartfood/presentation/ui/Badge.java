package smartfood.presentation.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.JLabel;

import smartfood.domain.DriverType;
import smartfood.domain.OrderStatus;
import smartfood.domain.OrderType;
import smartfood.presentation.model.StatusText;

/** A small rounded label, for example an order status. */
public class Badge extends JLabel {

    private static final long serialVersionUID = 1L;

    private Color background;

    public Badge(String text, Color color) {
        super(text);
        setFont(Theme.bold(11));
        setBorder(BorderFactory.createEmptyBorder(3, 9, 3, 9));
        setColors(color);
    }

    public static Badge status(OrderStatus status) {
        return new Badge(StatusText.of(status), Theme.statusColor(status));
    }

    public static Badge type(OrderType type) {
        return new Badge(StatusText.of(type), Theme.typeColor(type));
    }

    public static Badge driverType(DriverType type) {
        return new Badge(StatusText.of(type), Theme.driverTypeColor(type));
    }

    public final void setColors(Color color) {
        setForeground(color.darker());
        this.background = Theme.soft(color);
        repaint();
    }

    public void setSolid(Color color) {
        setForeground(Color.WHITE);
        this.background = color;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.smooth(g);
        g2.setColor(background);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }
}
