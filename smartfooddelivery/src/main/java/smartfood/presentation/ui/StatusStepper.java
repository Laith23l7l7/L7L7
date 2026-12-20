package smartfood.presentation.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JComponent;

import smartfood.domain.OrderStatus;

/** Draws the order workflow as connected steps and highlights the current one. */
public class StatusStepper extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final OrderStatus[] STEPS = {
        OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.PREPARING,
        OrderStatus.READY, OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED
    };
    private static final String[] LABELS = {"Placed", "Confirmed", "Preparing", "Ready", "On the way", "Delivered"};
    private static final int DOT = 26;

    private OrderStatus status = OrderStatus.PENDING;

    public StatusStepper() {
        setPreferredSize(new Dimension(520, 66));
        setMinimumSize(new Dimension(300, 66));
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
        repaint();
    }

    private int currentIndex() {
        for (int i = 0; i < STEPS.length; i++) {
            if (STEPS[i] == status) {
                return i;
            }
        }
        return 0;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.smooth(g);
        boolean cancelled = status == OrderStatus.CANCELLED;
        int current = cancelled ? 0 : currentIndex();
        int n = STEPS.length;
        int margin = 40;
        int usable = Math.max(1, getWidth() - 2 * margin);
        int y = 8;
        int cy = y + DOT / 2;

        for (int i = 0; i < n - 1; i++) {
            int x1 = margin + usable * i / (n - 1);
            int x2 = margin + usable * (i + 1) / (n - 1);
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(!cancelled && i < current ? Theme.SUCCESS : Theme.BORDER);
            g2.drawLine(x1 + DOT / 2, cy, x2 - DOT / 2, cy);
        }

        g2.setFont(Theme.regular(11));
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i < n; i++) {
            int cx = margin + usable * i / (n - 1);
            int x = cx - DOT / 2;
            String label = LABELS[i];
            Color labelColor = Theme.MUTED;
            if (cancelled && i == 0) {
                g2.setColor(Theme.DANGER);
                g2.fillOval(x, y, DOT, DOT);
                drawCross(g2, cx, cy);
                label = "Cancelled";
                labelColor = Theme.DANGER;
            } else if (!cancelled && i < current) {
                g2.setColor(Theme.SUCCESS);
                g2.fillOval(x, y, DOT, DOT);
                drawCheck(g2, cx, cy);
            } else if (!cancelled && i == current) {
                Color c = status == OrderStatus.DELIVERED ? Theme.SUCCESS : Theme.statusColor(status);
                g2.setColor(Theme.soft(c));
                g2.fillOval(x - 5, y - 5, DOT + 10, DOT + 10);
                g2.setColor(c);
                g2.fillOval(x, y, DOT, DOT);
                if (status == OrderStatus.DELIVERED) {
                    drawCheck(g2, cx, cy);
                } else {
                    g2.setColor(Color.WHITE);
                    g2.fillOval(cx - 4, cy - 4, 8, 8);
                }
                labelColor = Theme.TEXT;
                g2.setFont(Theme.bold(11));
            } else {
                g2.setColor(Theme.SURFACE);
                g2.fillOval(x, y, DOT, DOT);
                g2.setColor(Theme.BORDER);
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(x + 1, y + 1, DOT - 2, DOT - 2);
            }
            fm = g2.getFontMetrics();
            g2.setColor(labelColor);
            g2.drawString(label, cx - fm.stringWidth(label) / 2, y + DOT + 18);
            g2.setFont(Theme.regular(11));
        }
        g2.dispose();
    }

    private static void drawCheck(Graphics2D g2, int cx, int cy) {
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(cx - 5, cy, cx - 1, cy + 4);
        g2.drawLine(cx - 1, cy + 4, cx + 6, cy - 4);
    }

    private static void drawCross(Graphics2D g2, int cx, int cy) {
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(cx - 4, cy - 4, cx + 4, cy + 4);
        g2.drawLine(cx + 4, cy - 4, cx - 4, cy + 4);
    }
}
