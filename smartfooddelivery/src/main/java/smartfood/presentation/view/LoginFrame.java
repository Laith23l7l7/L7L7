package smartfood.presentation.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.WindowConstants;

import smartfood.domain.user;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.ui.FlatButton;
import smartfood.presentation.ui.PromptTextField;
import smartfood.presentation.ui.RoundedPanel;
import smartfood.presentation.ui.Stack;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.ui.Ui;
import smartfood.service.loginService;

/** Sign-in screen. Credentials are checked by {@link loginService}. */
public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final String SUCCESS = "Login successful.";

    private final AppStore store;
    private final SimulationController simulation;
    private final loginService loginService = new loginService();
    private final PromptTextField emailField = new PromptTextField("you@example.com", 24);
    private final JPasswordField passwordField = new JPasswordField(24);
    private final JLabel message = Ui.label(" ", Theme.regular(12), Theme.DANGER);

    public LoginFrame(AppStore store, SimulationController simulation) {
        super("Smart Food Delivery");
        this.store = store;
        this.simulation = simulation;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(createBrandPanel());
        root.add(createFormPanel());
        setContentPane(root);
        setSize(1040, 660);
        setMinimumSize(new Dimension(900, 620));
        setLocationRelativeTo(null);
    }

    private JPanel createBrandPanel() {
        JPanel brand = new JPanel(new GridBagLayout()) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.smooth(g);
                g2.setPaint(new GradientPaint(0, 0, Theme.PRIMARY, getWidth(), getHeight(), new Color(0xB8320B)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 25));
                g2.fillOval(getWidth() - 220, -80, 320, 320);
                g2.fillOval(-120, getHeight() - 200, 300, 300);
                g2.dispose();
            }
        };
        Stack text = new Stack(10);
        text.block(Ui.label("Smart Food Delivery", Theme.bold(30), Color.WHITE));
        text.block(Ui.label("From restaurant selection to your door.", Theme.regular(15), new Color(0xFFE8D9)));
        text.block(Ui.label(" ", Theme.regular(8), Color.WHITE));
        for (String feature : new String[] {
            "Browse open restaurants and live menus",
            "Live prices with delivery fees and promo codes",
            "Track every order step by step",
            "Smart driver assignment and cash payments"}) {
            text.block(Ui.label("\u221A  " + feature, Theme.regular(14), Color.WHITE));
        }
        text.setPreferredSize(new Dimension(380, 260));
        brand.add(text);
        return brand;
    }

    private JPanel createFormPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(Theme.BACKGROUND);

        Stack form = new Stack(8);
        form.block(Ui.title("Welcome back", 24));
        form.block(Ui.muted("Sign in to order food or manage the platform."));
        form.block(Ui.label(" ", Theme.regular(4), Theme.TEXT));
        form.block(Ui.label("Email", Theme.bold(12), Theme.MUTED));
        form.block(emailField);
        form.block(Ui.label("Password", Theme.bold(12), Theme.MUTED));
        passwordField.setBorder(emailField.getBorder());
        form.block(passwordField);

        JCheckBox show = new JCheckBox("Show password");
        show.setOpaque(false);
        show.setFont(Theme.regular(12));
        final char echo = passwordField.getEchoChar();
        show.addActionListener(e -> passwordField.setEchoChar(show.isSelected() ? (char) 0 : echo));
        form.block(show);

        FlatButton login = new FlatButton("Sign in", FlatButton.Style.PRIMARY).large();
        login.addActionListener(e -> attemptLogin());
        form.block(login);
        form.block(message);

        FlatButton signUp = new FlatButton("Create a customer account", FlatButton.Style.GHOST);
        signUp.addActionListener(e -> openSignUp());
        form.block(signUp);

        RoundedPanel demo = new RoundedPanel(new BorderLayout(0, 6)).fill(Theme.PRIMARY_SOFT)
                .borderColor(Theme.tint(Theme.PRIMARY, 0.7));
        demo.add(Ui.label("Demo accounts", Theme.bold(12), Theme.PRIMARY_DARK), BorderLayout.NORTH);
        FlatButton customer = new FlatButton("Customer", FlatButton.Style.SECONDARY).small();
        customer.addActionListener(e -> fill("customer@smartfood.com", "1234"));
        FlatButton admin = new FlatButton("Administrator", FlatButton.Style.SECONDARY).small();
        admin.addActionListener(e -> fill("admin@smartfood.com", "admin"));
        demo.add(Ui.row(6, customer, admin), BorderLayout.CENTER);
        form.block(demo);

        form.setPreferredSize(new Dimension(340, form.getPreferredSize().height));
        form.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        outer.add(form);
        getRootPane().setDefaultButton(login);
        return outer;
    }

    private void fill(String email, String password) {
        emailField.setText(email);
        passwordField.setText(password);
        message.setText(" ");
    }

    private void openSignUp() {
        SignUpDialog dialog = new SignUpDialog(this, store);
        dialog.setVisible(true);
        user created = dialog.getCreatedUser();
        if (created != null) {
            emailField.setText(created.getEmail());
            passwordField.setText("");
            message.setForeground(Theme.SUCCESS);
            message.setText("Account created. Enter your password to sign in.");
            passwordField.requestFocusInWindow();
        }
    }

    private void attemptLogin() {
        String email = emailField.getText();
        String password = new String(passwordField.getPassword());
        user account = store.findUserByEmail(email);
        String result = loginService.login(account, email, password);
        if (SUCCESS.equals(result)) {
            dispose();
            MainFrame main = new MainFrame(store, account, simulation);
            main.setVisible(true);
        } else {
            message.setForeground(Theme.DANGER);
            message.setText(result.replace("Error: ", ""));
            passwordField.setText("");
        }
    }
}
