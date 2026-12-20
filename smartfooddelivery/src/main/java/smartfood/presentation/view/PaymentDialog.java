package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.Window;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import smartfood.domain.Payment;
import smartfood.domain.PaymentStatus;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.Money;
import smartfood.presentation.model.OrderRecord;
import smartfood.presentation.ui.Badge;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.RoundedPanel;
import smartfood.presentation.ui.Stack;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Ui;

/**
 * Collects cash for an order. Insufficient cash produces a failed receipt and
 * the customer may try again; a completed payment locks the price.
 */
public class PaymentDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final AppStore store;
    private final OrderRecord record;
    private final JSpinner received;
    private final JLabel change = Ui.label(" ", Theme.bold(14), Theme.TEXT);
    private final JLabel result = Ui.label(" ", Theme.bold(13), Theme.DANGER);
    private final Stack attempts = new Stack(6);
    private final JPanel body = Ui.transparent(new BorderLayout());

    public PaymentDialog(Window owner, Session session, OrderRecord record) {
        super(owner, "Cash payment \u00B7 Order #" + record.getId(), ModalityType.APPLICATION_MODAL);
        this.store = session.store();
        this.record = record;
        double due = record.getOrder().getTotal();
        received = new JSpinner(new SpinnerNumberModel(Math.ceil(due), 0.0, 100000.0, 1.0));
        received.setEditor(new JSpinner.NumberEditor(received, "0.00"));
        received.addChangeListener(e -> updateChange());

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.SURFACE);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        root.add(body);
        setContentPane(root);
        if (record.isPaid()) {
            showReceipt(record.getOrder().getCompletedPayment());
        } else {
            showForm();
        }
        setSize(500, 560);
        setLocationRelativeTo(owner);
    }

    private void showForm() {
        body.removeAll();
        Stack form = new Stack(12);
        form.block(Ui.pageHeader("Collect cash", "Order #" + record.getId() + " from " + record.getRestaurant().getName()));

        RoundedPanel dueCard = new RoundedPanel(new BorderLayout()).fill(Theme.PRIMARY_SOFT).borderColor(null);
        dueCard.add(Ui.label("Amount due", Theme.regular(13), Theme.PRIMARY_DARK), BorderLayout.NORTH);
        dueCard.add(Ui.label(Money.format(record.getOrder().getTotal()), Theme.bold(30), Theme.PRIMARY_DARK),
                BorderLayout.CENTER);
        form.block(dueCard);

        form.block(Ui.label("Cash received", Theme.bold(12), Theme.MUTED));
        form.block(received);
        double due = record.getOrder().getTotal();
        JPanel quick = Ui.row(6);
        quick.add(quickButton("Exact", due));
        quick.add(quickButton(Money.format(Math.ceil(due / 10) * 10), Math.ceil(due / 10) * 10));
        for (double note : new double[] {20, 50, 100, 200}) {
            quick.add(quickButton(Money.format(note), note));
        }
        form.block(quick);
        form.block(change);
        form.block(result);

        FlatButton collect = new FlatButton("Collect cash", FlatButton.Style.PRIMARY).large();
        collect.addActionListener(e -> collect());
        FlatButton close = new FlatButton("Close", FlatButton.Style.GHOST);
        close.addActionListener(e -> dispose());
        form.block(Ui.row(8, collect, close));

        form.block(Ui.label("Attempts", Theme.bold(12), Theme.MUTED));
        form.block(attempts);
        body.add(Ui.scroll(form));
        getRootPane().setDefaultButton(collect);
        updateChange();
        renderAttempts();
        body.revalidate();
        body.repaint();
    }

    private FlatButton quickButton(String text, double amount) {
        FlatButton button = new FlatButton(text, FlatButton.Style.SECONDARY).small();
        button.addActionListener(e -> received.setValue(Math.round(amount * 100) / 100.0));
        return button;
    }

    private void updateChange() {
        double diff = ((Number) received.getValue()).doubleValue() - record.getOrder().getTotal();
        if (diff >= -1e-9) {
            change.setForeground(Theme.SUCCESS);
            change.setText("Change to return: " + Money.format(Math.max(0, diff)));
        } else {
            change.setForeground(Theme.DANGER);
            change.setText("Short by " + Money.format(-diff) + " \u2013 the payment will fail");
        }
    }

    private void renderAttempts() {
        attempts.removeAll();
        if (record.getReceipts().isEmpty()) {
            attempts.block(Ui.muted("No payment attempts yet"));
        }
        int n = 1;
        for (Payment p : record.getReceipts()) {
            JPanel row = Ui.transparent(new BorderLayout(8, 0));
            row.add(Ui.text("#" + n++ + "  received " + Money.format(p.getAmountReceived())), BorderLayout.CENTER);
            row.add(p.getStatus() == PaymentStatus.COMPLETED ? new Badge("Completed", Theme.SUCCESS)
                    : new Badge("Failed", Theme.DANGER), BorderLayout.EAST);
            attempts.block(row);
        }
        attempts.revalidate();
    }

    private void collect() {
        double amount = ((Number) received.getValue()).doubleValue();
        Payment receipt;
        try {
            receipt = store.payCash(record, amount);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            result.setText(ex.getMessage());
            return;
        }
        if (receipt.getStatus() == PaymentStatus.COMPLETED) {
            showReceipt(receipt);
        } else {
            result.setText("Payment failed: not enough cash. The receipt was recorded, try again.");
            renderAttempts();
        }
    }

    private void showReceipt(Payment receipt) {
        body.removeAll();
        Stack done = new Stack(10);
        RoundedPanel banner = new RoundedPanel(new BorderLayout(0, 4)).fill(Theme.soft(Theme.SUCCESS)).borderColor(null);
        banner.add(Ui.label("\u221A Payment completed", Theme.bold(20), Theme.SUCCESS.darker()), BorderLayout.NORTH);
        banner.add(Ui.label("The price of order #" + record.getId() + " is now locked.", Theme.regular(13),
                Theme.SUCCESS.darker()), BorderLayout.CENTER);
        done.block(banner);
        done.block(Ui.title("Receipt", 15));
        done.block(Ui.keyValue("Order", "#" + receipt.getOrderId()));
        done.block(Ui.keyValue("Method", receipt.getMethod().name().charAt(0)
                + receipt.getMethod().name().substring(1).toLowerCase(Locale.ROOT)));
        done.block(Ui.keyValue("Amount due", Money.format(receipt.getAmountDue())));
        done.block(Ui.keyValue("Cash received", Money.format(receipt.getAmountReceived())));
        done.block(Ui.keyValue("Change", Money.format(receipt.getChangeDue()), Theme.bold(14), Theme.SUCCESS));
        done.block(Ui.keyValue("Attempts", String.valueOf(record.getReceipts().size())));
        FlatButton close = new FlatButton("Done", FlatButton.Style.PRIMARY);
        close.addActionListener(e -> dispose());
        done.block(Ui.row(0, close));
        body.add(done, BorderLayout.NORTH);
        getRootPane().setDefaultButton(close);
        body.revalidate();
        body.repaint();
    }
}
