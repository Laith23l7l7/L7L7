package smartfood.presentation.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** Small pop-up messages in the bottom-right corner of the main window. */
public final class Toast {

    private static final int MAX_VISIBLE = 4;
    private static final List<JWindow> VISIBLE = new ArrayList<>();

    private Toast() {
    }

    public static void show(java.awt.Component anchor, String title, String message, Color accent) {
        Window owner = anchor instanceof Window ? (Window) anchor : SwingUtilities.getWindowAncestor(anchor);
        if (owner == null || !owner.isShowing()) {
            return;
        }
        final JWindow window = new JWindow(owner);
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 2)).accent(accent).padding(10, 16, 10, 14);
        card.borderColor(Theme.tint(accent, 0.6));
        JLabel heading = new JLabel(title);
        heading.setFont(Theme.bold(13));
        heading.setForeground(Theme.TEXT);
        JLabel body = new JLabel("<html><body style='width:250px'>" + escape(message) + "</body></html>");
        body.setFont(Theme.regular(12));
        body.setForeground(Theme.MUTED);
        card.add(heading, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout());
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder());
        content.add(card);
        window.setContentPane(content);
        try {
            window.setBackground(new Color(0, 0, 0, 0));
        } catch (UnsupportedOperationException ignored) {
            // Translucent windows are not supported: keep the default background.
        }
        window.pack();
        window.setSize(new Dimension(320, window.getHeight()));

        final Timer timer = new Timer(4200, e -> close(window));
        timer.setRepeats(false);
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                timer.stop();
                close(window);
            }
        });

        VISIBLE.add(window);
        while (VISIBLE.size() > MAX_VISIBLE) {
            close(VISIBLE.get(0));
        }
        layout(owner);
        window.setVisible(true);
        timer.start();
    }

    private static void close(JWindow window) {
        Window owner = window.getOwner();
        VISIBLE.remove(window);
        window.dispose();
        if (owner != null) {
            layout(owner);
        }
    }

    private static void layout(Window owner) {
        Rectangle bounds = owner.getBounds();
        int y = bounds.y + bounds.height - 48;
        for (int i = VISIBLE.size() - 1; i >= 0; i--) {
            JWindow window = VISIBLE.get(i);
            y -= window.getHeight();
            window.setLocation(bounds.x + bounds.width - window.getWidth() - 24, y);
            y -= 8;
        }
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
