package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.Window;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;

import smartfood.domain.user;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.Roles;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.PromptTextField;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Ui;

/** Registers a new customer account. */
public class SignUpDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final AppStore store;
    private final PromptTextField name = new PromptTextField("Full name", 22);
    private final PromptTextField email = new PromptTextField("you@example.com", 22);
    private final JPasswordField password = new JPasswordField(22);
    private final JPasswordField confirm = new JPasswordField(22);
    private final JLabel error = Ui.label(" ", Theme.regular(12), Theme.DANGER);
    private user created;

    public SignUpDialog(Window owner, AppStore store) {
        super(owner, "Create account", ModalityType.APPLICATION_MODAL);
        this.store = store;
        password.setBorder(name.getBorder());
        confirm.setBorder(name.getBorder());

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBackground(Theme.SURFACE);
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));
        JPanel head = Ui.transparent(new BorderLayout(0, 4));
        head.add(Ui.title("Create your account", 18), BorderLayout.NORTH);
        head.add(Ui.muted("Customers can browse restaurants, order and track deliveries."), BorderLayout.CENTER);
        content.add(head, BorderLayout.NORTH);

        content.add(new Ui.Form()
                .add("Name", name)
                .add("Email", email)
                .add("Password", password)
                .add("Confirm", confirm)
                .full(error)
                .build(), BorderLayout.CENTER);

        FlatButton cancel = new FlatButton("Cancel");
        cancel.addActionListener(e -> dispose());
        FlatButton create = new FlatButton("Create account", FlatButton.Style.PRIMARY);
        create.addActionListener(e -> submit());
        content.add(Ui.rightRow(8, cancel, create), BorderLayout.SOUTH);

        setContentPane(content);
        getRootPane().setDefaultButton(create);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private void submit() {
        String pass = new String(password.getPassword());
        if (!pass.equals(new String(confirm.getPassword()))) {
            error.setText("The passwords do not match");
            return;
        }
        try {
            created = store.registerUser(name.getText(), email.getText(), pass, Roles.CUSTOMER);
            dispose();
        } catch (IllegalArgumentException ex) {
            error.setText(ex.getMessage());
        }
    }

    public user getCreatedUser() {
        return created;
    }
}
