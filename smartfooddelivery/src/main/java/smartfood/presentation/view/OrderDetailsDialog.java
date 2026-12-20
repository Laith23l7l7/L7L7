package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JPanel;

import smartfood.presentation.model.OrderRecord;
import smartfood.presentation.ui.Theme;

/** An order opened by an administrator, kept up to date while it is open. */
public class OrderDetailsDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    public OrderDetailsDialog(Window owner, Session session, OrderRecord record) {
        super(owner, "Order #" + record.getId(), ModalityType.MODELESS);
        OrderDetailsView view = new OrderDetailsView(session, true);
        view.setRecord(record);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        root.add(view);
        setContentPane(root);

        Runnable listener = view::refresh;
        session.store().addListener(listener);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                session.store().removeListener(listener);
            }
        });
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(980, 760);
        setLocationRelativeTo(owner);
    }
}
