package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.Window;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JPanel;

import smartfood.presentation.model.OrderRecord;
import smartfood.presentation.ui.Theme;

/** Assigns a driver to one specific order. */
public class DispatchDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    public DispatchDialog(Window owner, Session session, OrderRecord record) {
        super(owner, "Assign a driver \u00B7 Order #" + record.getId(), ModalityType.APPLICATION_MODAL);
        DispatchView view = new DispatchView(session, record).onAssigned(this::dispose);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        root.add(view);
        setContentPane(root);
        view.refresh();
        setSize(1100, 640);
        setLocationRelativeTo(owner);
    }
}
