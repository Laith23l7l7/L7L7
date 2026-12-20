package smartfood.presentation.view;

import java.awt.BorderLayout;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

import smartfood.domain.Restaurant;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.CartModel;
import smartfood.presentation.model.Money;
import smartfood.presentation.ui.Badge;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.ProgressLine;
import smartfood.presentation.ui.QuantityStepper;
import smartfood.presentation.ui.RoundedPanel;
import smartfood.presentation.ui.Stack;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Ui;

/** The cart: change quantities, see the minimum order progress and check out. */
class CartPanel extends RoundedPanel {

    private static final long serialVersionUID = 1L;

    private final AppStore store;
    private final CartModel cart;
    private final Stack lines = new Stack(10);
    private final Badge count = new Badge("0", Theme.PRIMARY);
    private final JLabel restaurant = Ui.muted(" ");
    private final JLabel subtotal = Ui.label("", Theme.bold(16), Theme.TEXT);
    private final ProgressLine progress = new ProgressLine();
    private final JLabel hint = Ui.muted(" ");
    private final FlatButton checkout = new FlatButton("Go to checkout", FlatButton.Style.PRIMARY).large();
    private final FlatButton clear = new FlatButton("Empty cart", FlatButton.Style.GHOST).small();

    CartPanel(Session session, Runnable onCheckout) {
        super(new BorderLayout(0, 12));
        this.store = session.store();
        this.cart = store.cartFor(session.user());

        JPanel header = Ui.transparent(new BorderLayout(0, 2));
        header.add(Ui.row(8, Ui.title("Your cart", 17), count), BorderLayout.NORTH);
        header.add(restaurant, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);

        add(Ui.scroll(lines), BorderLayout.CENTER);

        Stack footer = new Stack(8);
        footer.block(Ui.separator());
        JPanel total = Ui.transparent(new BorderLayout());
        total.add(Ui.label("Food subtotal", Theme.regular(13), Theme.MUTED), BorderLayout.WEST);
        total.add(subtotal, BorderLayout.EAST);
        footer.block(total);
        footer.block(progress);
        footer.block(hint);
        checkout.addActionListener(e -> onCheckout.run());
        footer.block(checkout);
        clear.addActionListener(e -> {
            if (Ui.confirm(this, "Empty cart", "Remove every item from your cart?")) {
                cart.clear();
                store.fireChanged();
            }
        });
        footer.block(Ui.row(0, clear));
        add(footer, BorderLayout.SOUTH);
        refresh();
    }

    void refresh() {
        lines.removeAll();
        Restaurant r = cart.getRestaurant();
        count.setText(cart.getTotalUnits() + (cart.getTotalUnits() == 1 ? " item" : " items"));
        restaurant.setText(r == null ? "Add dishes from a restaurant" : "From " + r.getName());
        if (cart.isEmpty()) {
            lines.block(Ui.emptyState("Your cart is empty", "Add dishes from the menu"));
        }
        for (CartModel.Line line : cart.getLines()) {
            lines.block(lineRow(line));
        }
        lines.revalidate();
        lines.repaint();

        subtotal.setText(Money.format(cart.getSubtotal()));
        double missing = cart.getAmountToMinimum();
        if (r == null) {
            progress.setProgress(0, Theme.PRIMARY);
            hint.setText(" ");
        } else if (missing > 0) {
            progress.setProgress(cart.getSubtotal() / r.getMinimumOrderValue(), Theme.WARNING);
            hint.setForeground(Theme.WARNING.darker());
            hint.setText("Add " + Money.format(missing) + " more to reach the " + Money.format(r.getMinimumOrderValue())
                    + " minimum");
        } else {
            progress.setProgress(1, Theme.SUCCESS);
            hint.setForeground(Theme.SUCCESS);
            hint.setText("\u221A Minimum order reached");
        }
        boolean open = r != null && r.isOpen();
        if (r != null && !open) {
            hint.setForeground(Theme.DANGER);
            hint.setText(r.getName() + " is closed right now");
        }
        checkout.setEnabled(!cart.isEmpty() && missing <= 0 && open);
        clear.setEnabled(!cart.isEmpty());
    }

    private JPanel lineRow(CartModel.Line line) {
        JPanel row = Ui.transparent(new BorderLayout(8, 4));
        row.setBorder(BorderFactory.createEmptyBorder(2, 0, 6, 0));
        JPanel texts = Ui.transparent(new BorderLayout());
        texts.add(Ui.label(line.getItem().getMeal().getName(), Theme.bold(13), Theme.TEXT), BorderLayout.NORTH);
        texts.add(Ui.muted(Money.format(line.getItem().getPrice()) + " each"), BorderLayout.CENTER);
        row.add(texts, BorderLayout.CENTER);
        row.add(Ui.label(Money.format(line.getTotal()), Theme.bold(13), Theme.TEXT), BorderLayout.EAST);

        QuantityStepper stepper = new QuantityStepper(line.getQuantity(), 0, CartModel.MAX_QUANTITY);
        stepper.onChange(value -> {
            cart.setQuantity(line.getItem(), value);
            store.fireChanged();
        });
        FlatButton remove = new FlatButton("Remove", FlatButton.Style.GHOST).small();
        remove.addActionListener(e -> {
            cart.remove(line.getItem());
            store.fireChanged();
        });
        JPanel controls = Ui.transparent(new BorderLayout());
        controls.add(stepper, BorderLayout.WEST);
        controls.add(remove, BorderLayout.EAST);
        row.add(controls, BorderLayout.SOUTH);
        return row;
    }
}
