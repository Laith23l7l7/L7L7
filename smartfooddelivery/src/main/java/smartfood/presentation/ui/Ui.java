package smartfood.presentation.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

import smartfood.domain.DriverStatus;
import smartfood.domain.DriverType;
import smartfood.domain.OrderStatus;
import smartfood.domain.OrderType;
import smartfood.presentation.model.RecipientType;
import smartfood.presentation.model.StatusText;

/** Factory methods for the building blocks used across the screens. */
public final class Ui {

    private Ui() {
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    public static JLabel title(String text, float size) {
        return label(text, Theme.bold(size), Theme.TEXT);
    }

    public static JLabel muted(String text) {
        return label(text, Theme.regular(12), Theme.MUTED);
    }

    public static JLabel text(String text) {
        return label(text, Theme.regular(13), Theme.TEXT);
    }

    /** A label that wraps its text inside the given width. */
    public static JLabel wrapped(String text, int width, Font font, Color color) {
        // Swing's HTML renderer scales CSS pixels by 1.3, so convert to real pixels.
        int css = Math.round(width / 1.3f);
        return label("<html><body style='width:" + css + "px'>" + escape(text) + "</body></html>", font, color);
    }

    /** A segmented-control style toggle that never truncates its text. */
    public static javax.swing.JToggleButton toggle(String text, boolean selected) {
        javax.swing.JToggleButton b = new javax.swing.JToggleButton(text, selected);
        b.setFocusPainted(false);
        b.setFont(Theme.bold(12));
        b.setMargin(new java.awt.Insets(4, 12, 4, 12));
        java.awt.FontMetrics fm = b.getFontMetrics(b.getFont());
        b.setPreferredSize(new java.awt.Dimension(fm.stringWidth(text) + 34, 30));
        return b;
    }

    public static String escape(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static JPanel row(int gap, Component... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, gap, 0));
        row.setOpaque(false);
        for (Component c : components) {
            row.add(c);
        }
        return row;
    }

    public static JPanel rightRow(int gap, Component... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.RIGHT, gap, 0));
        row.setOpaque(false);
        for (Component c : components) {
            row.add(c);
        }
        return row;
    }

    public static JPanel transparent(java.awt.LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    /** A card with a bold title and optional actions on the right. */
    public static RoundedPanel card(String title, JComponent body, Component... actions) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10));
        if (title != null) {
            JPanel header = transparent(new BorderLayout());
            header.add(title(title, 15), BorderLayout.WEST);
            if (actions.length > 0) {
                header.add(rightRow(6, actions), BorderLayout.EAST);
            }
            card.add(header, BorderLayout.NORTH);
        }
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    /** A page heading with a subtitle and actions. */
    public static JPanel pageHeader(String title, String subtitle, Component... actions) {
        JPanel header = transparent(new BorderLayout());
        JPanel texts = transparent(new BorderLayout(0, 2));
        texts.add(title(title, 20), BorderLayout.NORTH);
        if (subtitle != null) {
            texts.add(muted(subtitle), BorderLayout.CENTER);
        }
        header.add(texts, BorderLayout.WEST);
        if (actions.length > 0) {
            header.add(rightRow(8, actions), BorderLayout.EAST);
        }
        return header;
    }

    public static JScrollPane scroll(Component view) {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    public static JComponent separator() {
        JSeparator separator = new JSeparator();
        separator.setForeground(Theme.BORDER);
        return separator;
    }

    /** A centered message for empty lists. */
    public static JComponent emptyState(String title, String subtitle) {
        JPanel panel = transparent(new GridBagLayout());
        JPanel inner = transparent(new BorderLayout(0, 4));
        JLabel t = label(title, Theme.bold(15), Theme.MUTED);
        t.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel s = muted(subtitle);
        s.setHorizontalAlignment(SwingConstants.CENTER);
        inner.add(t, BorderLayout.NORTH);
        inner.add(s, BorderLayout.CENTER);
        inner.setBorder(BorderFactory.createEmptyBorder(30, 10, 30, 10));
        panel.add(inner);
        return panel;
    }

    /** A two-column label/value line used in summaries. */
    public static JPanel keyValue(String key, String value, Font valueFont, Color valueColor) {
        JPanel line = transparent(new BorderLayout(10, 0));
        line.add(label(key, Theme.regular(13), Theme.MUTED), BorderLayout.WEST);
        line.add(label(value, valueFont, valueColor), BorderLayout.EAST);
        line.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
        return line;
    }

    public static JPanel keyValue(String key, String value) {
        return keyValue(key, value, Theme.regular(13), Theme.TEXT);
    }

    // ----------------------------------------------------------------- forms

    /** Builds label/field rows with GridBagLayout. */
    public static final class Form {
        private final JPanel panel = transparent(new GridBagLayout());
        private int row;

        public Form add(String label, Component field) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = row;
            c.anchor = GridBagConstraints.WEST;
            c.insets = new Insets(5, 0, 5, 12);
            panel.add(label(label, Theme.regular(13), Theme.MUTED), c);
            c = new GridBagConstraints();
            c.gridx = 1;
            c.gridy = row++;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.insets = new Insets(5, 0, 5, 0);
            panel.add(field, c);
            return this;
        }

        public Form full(Component component) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = row++;
            c.gridwidth = 2;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.insets = new Insets(5, 0, 5, 0);
            panel.add(component, c);
            return this;
        }

        public JPanel build() {
            return panel;
        }
    }

    // ---------------------------------------------------------------- tables

    public static void styleTable(JTable table) {
        table.setRowHeight(34);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.setSelectionBackground(Theme.PRIMARY_SOFT);
        table.setSelectionForeground(Theme.TEXT);
        table.setFont(Theme.regular(13));
        table.setBackground(Theme.SURFACE);
        JTableHeader header = table.getTableHeader();
        header.setFont(Theme.bold(12));
        header.setForeground(Theme.MUTED);
        header.setBackground(Theme.BACKGROUND);
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 32));
        table.setDefaultRenderer(Object.class, new PaddedRenderer());
        table.setDefaultRenderer(Integer.class, new PaddedRenderer());
        table.setDefaultRenderer(Double.class, new PaddedRenderer());
        table.setDefaultRenderer(OrderStatus.class, badgeRenderer());
        table.setDefaultRenderer(OrderType.class, badgeRenderer());
        table.setDefaultRenderer(DriverType.class, badgeRenderer());
        table.setDefaultRenderer(DriverStatus.class, badgeRenderer());
        table.setDefaultRenderer(RecipientType.class, badgeRenderer());
    }

    public static JScrollPane tableScroll(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.getViewport().setBackground(Theme.SURFACE);
        return scroll;
    }

    /** Pads cells and keeps zebra striping. */
    public static class PaddedRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            if (!isSelected) {
                setBackground(row % 2 == 0 ? Theme.SURFACE : new Color(0xFAFBFC));
                setForeground(Theme.TEXT);
            }
            if (value instanceof Double) {
                setText(String.format(java.util.Locale.US, "%.1f", (Double) value));
            }
            return this;
        }
    }

    /** Draws enum values as colored badges. */
    public static TableCellRenderer badgeRenderer() {
        return new TableCellRenderer() {
            private final JPanel holder = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 7));
            private final Badge badge = new Badge("", Theme.MUTED);

            {
                holder.add(badge);
            }

            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Color color = Theme.MUTED;
                String text = value == null ? "" : value.toString();
                if (value instanceof OrderStatus) {
                    color = Theme.statusColor((OrderStatus) value);
                    text = StatusText.of((OrderStatus) value);
                } else if (value instanceof OrderType) {
                    color = Theme.typeColor((OrderType) value);
                    text = StatusText.of((OrderType) value);
                } else if (value instanceof DriverType) {
                    color = Theme.driverTypeColor((DriverType) value);
                    text = StatusText.of((DriverType) value);
                } else if (value instanceof DriverStatus) {
                    color = value == DriverStatus.AVAILABLE ? Theme.SUCCESS : Theme.WARNING;
                    text = value == DriverStatus.AVAILABLE ? "Available" : "Busy";
                } else if (value instanceof RecipientType) {
                    color = Theme.recipientColor((RecipientType) value);
                }
                badge.setText(text);
                badge.setColors(color);
                holder.setBackground(isSelected ? table.getSelectionBackground()
                        : row % 2 == 0 ? Theme.SURFACE : new Color(0xFAFBFC));
                return holder;
            }
        };
    }

    // --------------------------------------------------------------- dialogs

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message == null ? "Something went wrong" : message,
                "Cannot do that", JOptionPane.WARNING_MESSAGE);
    }

    public static boolean confirm(Component parent, String title, String message) {
        return JOptionPane.showConfirmDialog(parent, message, title, JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Runs an action and shows the domain's message if a business rule rejects it. */
    public static boolean attempt(Component parent, Runnable action) {
        try {
            action.run();
            return true;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            error(parent, ex.getMessage());
            return false;
        }
    }
}
