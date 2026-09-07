package com.library.ui.swing;

import com.library.AppContext;
import com.library.exception.LibraryException;
import com.library.model.Session;
import com.library.ui.swing.component.*;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;

/** The sign-in screen: a branded panel on the left, the credential form on the right. */
public class LoginWindow extends JFrame {

    private final AppContext ctx;
    private final InputField emailField = new InputField("you@library.edu", 18);
    private final PasswordField passwordField = new PasswordField("Your password", 18);
    private final JLabel errorLabel = Ui.label("", Theme.small(), Theme.DANGER);

    public LoginWindow(AppContext ctx) {
        this.ctx = ctx;
        setTitle("Athenaeum \u2014 Library Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(920, 560);
        setMinimumSize(new Dimension(820, 520));
        setLocationRelativeTo(null);
        buildUi();
    }

    private void buildUi() {
        JPanel root = new JPanel(new GridLayout(1, 2));
        root.setBackground(Theme.bg());
        root.add(new BrandPanel());
        root.add(buildForm());
        setContentPane(root);
        SwingUtilities.invokeLater(emailField::requestFocusInWindow);
    }

    private JPanel buildForm() {
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setBackground(Theme.surface());

        JPanel form = Ui.transparent(null);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(320, 400));

        JLabel welcome = Ui.label("Welcome back", Theme.display(), Theme.text());
        JLabel hint = Ui.muted("Sign in to manage the collection");
        welcome.setAlignmentX(Component.LEFT_ALIGNMENT);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel emailBlock = Ui.field("EMAIL ADDRESS", emailField.icon("users"));
        JPanel passwordBlock = Ui.field("PASSWORD", passwordField);
        emailBlock.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordBlock.setAlignmentX(Component.LEFT_ALIGNMENT);
        emailBlock.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        passwordBlock.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));

        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        Btn signIn = Btn.primary("Sign in", "logout");
        signIn.setAlignmentX(Component.LEFT_ALIGNMENT);
        signIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        signIn.addActionListener(e -> attemptLogin());
        getRootPane().setDefaultButton(signIn);

        JPanel demo = new Card(new GridLayout(0, 1, 0, 3)).pad(12, 14, 12, 14);
        demo.add(Ui.label("Demo accounts \u2014 password: library123", Theme.smallBold(), Theme.textMuted()));
        demo.add(Ui.label("admin@library.edu  \u00b7  Administrator", Theme.small(), Theme.textMuted()));
        demo.add(Ui.label("librarian@library.edu  \u00b7  Librarian", Theme.small(), Theme.textMuted()));
        demo.add(Ui.label("pranav.menon@student.edu  \u00b7  Member", Theme.small(), Theme.textMuted()));
        demo.setAlignmentX(Component.LEFT_ALIGNMENT);
        demo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));

        form.add(welcome);
        form.add(Ui.gap(0, 6));
        form.add(hint);
        form.add(Ui.gap(0, 26));
        form.add(emailBlock);
        form.add(Ui.gap(0, 14));
        form.add(passwordBlock);
        form.add(Ui.gap(0, 10));
        form.add(errorLabel);
        form.add(Ui.gap(0, 14));
        form.add(signIn);
        form.add(Ui.gap(0, 22));
        form.add(demo);

        wrap.add(form);
        return wrap;
    }

    private void attemptLogin() {
        errorLabel.setText(" ");
        try {
            Session session = ctx.auth().login(emailField.getText(), new String(passwordField.getPassword()));
            ctx.startup();
            MainWindow main = new MainWindow(ctx);
            main.setVisible(true);
            dispose();
            Toast.success(main.getRootPane(), "Signed in as " + session.getMember().getFullName());
        } catch (LibraryException ex) {
            errorLabel.setText(ex.getMessage());
            passwordField.setText("");
            passwordField.requestFocusInWindow();
        }
    }

    /** The branded left half: gradient, logo and a few product highlights. */
    private static class BrandPanel extends JPanel {
        BrandPanel() {
            setLayout(new GridBagLayout());
            setOpaque(true);
            JPanel content = Ui.transparent(null);
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

            JLabel logo = new JLabel("  Athenaeum", Icons.of("library", 30, Color.WHITE), SwingConstants.LEFT);
            logo.setFont(Theme.font(26, Font.BOLD));
            logo.setForeground(Color.WHITE);
            logo.setAlignmentX(LEFT_ALIGNMENT);

            JLabel tagline = new JLabel("<html><div style='width:280px'>"
                    + "A complete circulation desk: catalogue, members, loans, reservations, "
                    + "fines and analytics in one place.</div></html>");
            tagline.setFont(Theme.body());
            tagline.setForeground(new Color(0xC7D2E6));
            tagline.setAlignmentX(LEFT_ALIGNMENT);

            content.add(logo);
            content.add(Ui.gap(0, 18));
            content.add(tagline);
            content.add(Ui.gap(0, 30));
            for (String[] item : new String[][] {
                    { "book", "Full catalogue with ISBN validation" },
                    { "swap", "Issue, return, renew and reserve" },
                    { "rupee", "Automatic fines and receipts" },
                    { "chart", "Live reports and charts" } }) {
                JLabel l = new JLabel("  " + item[1], Icons.of(item[0], 17, new Color(0x9BB4E8)), SwingConstants.LEFT);
                l.setFont(Theme.body());
                l.setForeground(new Color(0xD6DEEE));
                l.setAlignmentX(LEFT_ALIGNMENT);
                l.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
                content.add(l);
            }
            add(content);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, new Color(0x312E81), getWidth(), getHeight(), new Color(0x0E7490)));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(new Color(255, 255, 255, 16));
            g2.fill(new Ellipse2D.Double(-90, getHeight() - 180.0, 320, 320));
            g2.fill(new Ellipse2D.Double(getWidth() - 120.0, -110, 260, 260));
            g2.dispose();
        }
    }
}
