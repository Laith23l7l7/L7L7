package smartfood.presentation.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Scrollable;

/**
 * A vertical list of full-width blocks. Each block gets its current preferred
 * height, and the panel follows the width of its scroll pane.
 */
public class Stack extends JPanel implements Scrollable {

    private static final long serialVersionUID = 1L;

    public Stack(int gap) {
        super(new StackLayout(gap));
        setOpaque(false);
    }

    /** Adds a block and returns it. */
    public <T extends JComponent> T block(T component) {
        add(component);
        return component;
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 18;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return Math.max(visibleRect.height - 40, 40);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }

    /** Lays children out top to bottom at full width. */
    private static final class StackLayout implements LayoutManager {
        private final int gap;

        StackLayout(int gap) {
            this.gap = gap;
        }

        @Override
        public void addLayoutComponent(String name, Component comp) {
            // Nothing to track.
        }

        @Override
        public void removeLayoutComponent(Component comp) {
            // Nothing to track.
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            Insets in = parent.getInsets();
            int width = 0;
            int height = 0;
            int visible = 0;
            for (Component c : parent.getComponents()) {
                if (c.isVisible()) {
                    Dimension d = c.getPreferredSize();
                    width = Math.max(width, d.width);
                    height += d.height;
                    visible++;
                }
            }
            height += Math.max(0, visible - 1) * gap;
            return new Dimension(width + in.left + in.right, height + in.top + in.bottom);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            Dimension pref = preferredLayoutSize(parent);
            return new Dimension(0, pref.height);
        }

        @Override
        public void layoutContainer(Container parent) {
            Insets in = parent.getInsets();
            int width = parent.getWidth() - in.left - in.right;
            int y = in.top;
            for (Component c : parent.getComponents()) {
                if (!c.isVisible()) {
                    continue;
                }
                c.setSize(width, Integer.MAX_VALUE);
                int h = c.getPreferredSize().height;
                c.setBounds(in.left, y, width, h);
                y += h + gap;
            }
        }
    }
}
