package smartfood.presentation.ui;

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.function.IntConsumer;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** A compact "- 2 +" control. */
public class QuantityStepper extends JPanel {

    private static final long serialVersionUID = 1L;

    private final FlatButton minus = new FlatButton("\u2212").small();
    private final FlatButton plus = new FlatButton("+").small();
    private final JLabel value = new JLabel("1", SwingConstants.CENTER);
    private final int min;
    private final int max;
    private int current;
    private IntConsumer onChange = v -> { };

    public QuantityStepper(int initial, int min, int max) {
        super(new FlowLayout(FlowLayout.LEFT, 4, 0));
        setOpaque(false);
        this.min = min;
        this.max = max;
        value.setFont(Theme.bold(13));
        value.setPreferredSize(new Dimension(26, 24));
        minus.addActionListener(e -> setValue(current - 1, true));
        plus.addActionListener(e -> setValue(current + 1, true));
        add(minus);
        add(value);
        add(plus);
        setValue(initial, false);
    }

    public QuantityStepper onChange(IntConsumer listener) {
        this.onChange = listener;
        return this;
    }

    public int getValue() {
        return current;
    }

    public void setValue(int newValue, boolean notify) {
        int clamped = Math.max(min, Math.min(max, newValue));
        boolean changed = clamped != current;
        current = clamped;
        value.setText(String.valueOf(current));
        minus.setEnabled(isEnabled() && current > min);
        plus.setEnabled(isEnabled() && current < max);
        if (changed && notify) {
            onChange.accept(current);
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        value.setEnabled(enabled);
        minus.setEnabled(enabled && current > min);
        plus.setEnabled(enabled && current < max);
    }
}
