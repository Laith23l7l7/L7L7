package smartfood.presentation.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.JButton;

/** A flat, rounded button in one of the application styles. */
public class FlatButton extends JButton {

    private static final long serialVersionUID = 1L;

    /** Visual style of the button. */
    public enum Style {
        PRIMARY,
        SECONDARY,
        GHOST,
        DANGER,
        SUCCESS,
        DARK
    }

    private Style style;

    public FlatButton(String text) {
        this(text, Style.SECONDARY);
    }

    public FlatButton(String text, Style style) {
        super(text);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(Theme.font(java.awt.Font.BOLD, 13));
        setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        setStyle(style);
    }

    public FlatButton small() {
        setFont(Theme.font(java.awt.Font.BOLD, 12));
        setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        return this;
    }

    public FlatButton large() {
        setFont(Theme.font(java.awt.Font.BOLD, 15));
        setBorder(BorderFactory.createEmptyBorder(11, 20, 11, 20));
        return this;
    }

    public FlatButton tip(String text) {
        setToolTipText(text);
        return this;
    }

    public final void setStyle(Style style) {
        this.style = style;
        setForeground(textColor());
        repaint();
    }

    public Style getStyle() {
        return style;
    }

    private Color textColor() {
        switch (style) {
            case SECONDARY:
                return Theme.TEXT;
            case GHOST:
                return Theme.PRIMARY_DARK;
            default:
                return Color.WHITE;
        }
    }

    private Color base() {
        switch (style) {
            case PRIMARY:
                return Theme.PRIMARY;
            case DANGER:
                return Theme.DANGER;
            case SUCCESS:
                return Theme.SUCCESS;
            case DARK:
                return Theme.SIDEBAR;
            case GHOST:
                return new Color(0, 0, 0, 0);
            default:
                return Theme.SURFACE;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.smooth(g);
        ButtonModel model = getModel();
        Color fill = base();
        if (!isEnabled()) {
            fill = style == Style.GHOST ? fill : Theme.tint(style == Style.SECONDARY ? Theme.BACKGROUND : fill, 0.55);
        } else if (model.isPressed()) {
            fill = style == Style.SECONDARY || style == Style.GHOST ? Theme.BORDER : fill.darker();
        } else if (model.isRollover()) {
            fill = style == Style.SECONDARY || style == Style.GHOST ? Theme.BACKGROUND : blend(fill);
        }
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
        if (style == Style.SECONDARY) {
            g2.setColor(Theme.BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
        }
        g2.dispose();
        setForeground(isEnabled() ? textColor() : (style == Style.SECONDARY || style == Style.GHOST
                ? Theme.FAINT : Color.WHITE));
        super.paintComponent(g);
    }

    private static Color blend(Color c) {
        return new Color(Math.max(0, c.getRed() - 18), Math.max(0, c.getGreen() - 18), Math.max(0, c.getBlue() - 18));
    }
}
