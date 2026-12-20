package smartfood.presentation.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.AbstractButton;
import javax.swing.SwingUtilities;

/** Makes a card react to hover and clicks, including clicks on its child labels. */
public final class Clickable {

    private Clickable() {
    }

    public static void install(RoundedPanel card, Runnable onClick, Color hoverBorder, Color normalBorder) {
        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    onClick.run();
                }
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                card.borderColor(hoverBorder);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                java.awt.Point p = SwingUtilities.convertPoint((Component) e.getSource(), e.getPoint(), card);
                if (!card.contains(p)) {
                    card.borderColor(normalBorder);
                }
            }
        };
        attach(card, adapter);
    }

    private static void attach(Component component, MouseAdapter adapter) {
        if (component instanceof AbstractButton) {
            return;
        }
        component.addMouseListener(adapter);
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                attach(child, adapter);
            }
        }
    }
}
