package smartfood.presentation.ui;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** A text field that shows a hint while it is empty. */
public class PromptTextField extends JTextField {

    private static final long serialVersionUID = 1L;

    private final String prompt;

    public PromptTextField(String prompt, int columns) {
        super(columns);
        this.prompt = prompt;
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(6, 9, 6, 9)));
    }

    /** Runs the action after every edit. */
    public PromptTextField onEdit(Runnable action) {
        getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                action.run();
            }
        });
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (getText().isEmpty() && prompt != null) {
            Graphics2D g2 = Theme.smooth(g);
            Insets insets = getInsets();
            g2.setColor(Theme.FAINT);
            g2.setFont(getFont());
            g2.drawString(prompt, insets.left, (getHeight() - g2.getFontMetrics().getHeight()) / 2
                    + g2.getFontMetrics().getAscent());
            g2.dispose();
        }
    }
}
