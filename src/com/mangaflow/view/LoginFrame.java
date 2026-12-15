package com.mangaflow.view;

import com.mangaflow.controller.AppContext;
import com.mangaflow.controller.AuthController;
import com.mangaflow.model.User;
import com.mangaflow.service.ValidationException;
import com.mangaflow.view.components.RoundedPanel;
import com.mangaflow.view.components.WrappingTextArea;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;

/**
 * Swing sign-in screen that validates credentials through the auth controller
 * and opens the main workspace for the authenticated user.
 */
public class LoginFrame extends JFrame {
    private final AppContext context;
    private final AuthController authController;
    private final JTextField usernameField = UiTheme.textField();
    private final JPasswordField passwordField = UiTheme.passwordField();
    private final WrappingTextArea errorLabel =
            UiTheme.wrapLabel(" ", 12, java.awt.Font.PLAIN, UiTheme.DANGER);
    private final JCheckBox showPassword = new JCheckBox("Show password");

    public LoginFrame(AppContext context) {
        super("MangaFlow - Sign In");
        this.context = context;
        this.authController = context.getAuthController();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 660));
        setSize(1080, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UiTheme.BACKGROUND);

        add(new BrandPanel(), BorderLayout.WEST);
        add(buildFormArea(), BorderLayout.CENTER);

        usernameField.addActionListener(this::attemptLogin);
        passwordField.addActionListener(this::attemptLogin);
        showPassword.addActionListener(e -> passwordField.setEchoChar(
                showPassword.isSelected() ? (char) 0 : passwordField.getEchoChar() == 0 ? '\u2022' : passwordField.getEchoChar()));
        passwordField.setEchoChar('\u2022');

        SwingUtilities.invokeLater(usernameField::requestFocusInWindow);
    }

    private JPanel buildFormArea() {
        JPanel area = new JPanel(new GridBagLayout());
        area.setBackground(UiTheme.BACKGROUND);
        area.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));

        RoundedPanel card = new RoundedPanel(UiTheme.SURFACE, 22);
        card.setBorderColor(UiTheme.BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(30, 34, 28, 34));
        card.setPreferredSize(new Dimension(400, 560));

        JLabel badge = new JLabel("MANGAFLOW WORKSPACE");
        badge.setFont(UiTheme.font(10, java.awt.Font.BOLD));
        badge.setForeground(UiTheme.ACCENT);
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = UiTheme.titleLabel("Welcome back", 28);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        WrappingTextArea subtitle = UiTheme.wrapLabel("Sign in with an account created by your "
                + "administrator. Your role determines the workflow tools you can access.",
                12, java.awt.Font.PLAIN, UiTheme.MUTED);

        JLabel usernameLabel = UiTheme.fieldLabel("Username");
        usernameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        usernameField.setPreferredSize(new Dimension(300, 38));

        JLabel passwordLabel = UiTheme.fieldLabel("Password");
        passwordLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        passwordField.setPreferredSize(new Dimension(300, 38));

        showPassword.setOpaque(false);
        showPassword.setFont(UiTheme.font(11));
        showPassword.setForeground(UiTheme.MUTED);
        showPassword.setFocusPainted(false);
        showPassword.setAlignmentX(Component.LEFT_ALIGNMENT);
        showPassword.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        errorLabel.setFont(UiTheme.font(12));
        errorLabel.setForeground(UiTheme.DANGER);
        errorLabel.setVisible(false);

        com.mangaflow.view.components.PrimaryButton signInButton =
                UiTheme.primaryButton("Sign in");
        signInButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        signInButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        signInButton.addActionListener(this::attemptLogin);

        WrappingTextArea note = UiTheme.wrapLabel("Demo credentials: see login-details.txt "
                + "in your MangaFlow data folder.", 11, java.awt.Font.PLAIN, UiTheme.MUTED);
        note.setToolTipText(context.getLoginDetailsFile().toAbsolutePath().toString());

        card.add(badge);
        card.add(Box.createVerticalStrut(10));
        card.add(title);
        card.add(Box.createVerticalStrut(8));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(26));
        card.add(usernameLabel);
        card.add(Box.createVerticalStrut(7));
        card.add(usernameField);
        card.add(Box.createVerticalStrut(16));
        card.add(passwordLabel);
        card.add(Box.createVerticalStrut(7));
        card.add(passwordField);
        card.add(Box.createVerticalStrut(8));
        card.add(showPassword);
        card.add(Box.createVerticalStrut(6));
        card.add(errorLabel);
        card.add(Box.createVerticalStrut(14));
        card.add(signInButton);
        card.add(Box.createVerticalGlue());
        card.add(note);

        area.add(card);
        getRootPane().setDefaultButton(signInButton);
        return area;
    }

    private void attemptLogin(ActionEvent event) {
        errorLabel.setVisible(false);
        try {
            User user = authController.login(usernameField.getText(),
                    new String(passwordField.getPassword()));
            MainFrame mainFrame = new MainFrame(context);
            mainFrame.setVisible(true);
            dispose();
            SwingUtilities.invokeLater(mainFrame::requestFocusInWindow);
        } catch (ValidationException e) {
            showError(e.getMessage());
        } catch (RuntimeException e) {
            showError("Sign in failed: " + e.getMessage());
        }
    }

    private void showError(String message) {
        errorLabel.setText(message == null ? "Sign in failed." : message);
        errorLabel.setVisible(true);
        passwordField.selectAll();
        passwordField.requestFocusInWindow();
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private static class BrandPanel extends JPanel {
        BrandPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(500, 700));
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(46, 50, 38, 46));

            RoundedPanel logo = new RoundedPanel(UiTheme.ACCENT, 18);
            logo.setLayout(new GridBagLayout());
            logo.setPreferredSize(new Dimension(64, 64));
            logo.setMaximumSize(new Dimension(64, 64));
            logo.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel logoText = new JLabel("MF");
            logoText.setFont(UiTheme.font(22, java.awt.Font.BOLD));
            logoText.setForeground(Color.WHITE);
            logo.add(logoText);

            JLabel name = new JLabel("MangaFlow");
            name.setFont(UiTheme.font(34, java.awt.Font.BOLD));
            name.setForeground(Color.WHITE);
            name.setAlignmentX(Component.LEFT_ALIGNMENT);

            WrappingTextArea tagline = UiTheme.wrapLabel("One workspace for redraw, translation "
                    + "and quality control - from raw pages to final admin sign-off.",
                    13, java.awt.Font.PLAIN, new Color(0xAAB6CF));

            JLabel stepsTitle = new JLabel("PRODUCTION PIPELINE");
            stepsTitle.setFont(UiTheme.font(10, java.awt.Font.BOLD));
            stepsTitle.setForeground(new Color(0x8F9FBF));
            stepsTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel steps = new JPanel();
            steps.setOpaque(false);
            steps.setLayout(new BoxLayout(steps, BoxLayout.Y_AXIS));
            steps.setAlignmentX(Component.LEFT_ALIGNMENT);
            steps.add(step(1, "Redraw / Cleaning", "Cleaners repair pages and damage"));
            steps.add(Box.createVerticalStrut(12));
            steps.add(step(2, "QC - Redraw", "Quality check the cleaned pages"));
            steps.add(Box.createVerticalStrut(12));
            steps.add(step(3, "Translate", "Translators localise the chapter"));
            steps.add(Box.createVerticalStrut(12));
            steps.add(step(4, "QC - Translation", "Verify translation quality"));
            steps.add(Box.createVerticalStrut(12));
            steps.add(step(5, "Final Admin Check", "Admin signs off the project"));

            JLabel footer = new JLabel("Java Swing coursework build  |  Data saved locally");
            footer.setFont(UiTheme.font(10));
            footer.setForeground(new Color(0x7D8BA8));
            footer.setAlignmentX(Component.LEFT_ALIGNMENT);

            add(logo);
            add(Box.createVerticalStrut(26));
            add(name);
            add(Box.createVerticalStrut(10));
            add(tagline);
            add(Box.createVerticalStrut(36));
            add(stepsTitle);
            add(Box.createVerticalStrut(14));
            add(steps);
            add(Box.createVerticalGlue());
            add(footer);
        }

        private JPanel step(int number, String title, String detail) {
            JPanel row = new JPanel();
            row.setOpaque(false);
            row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
            row.setAlignmentX(Component.LEFT_ALIGNMENT);

            RoundedPanel circle = new RoundedPanel(new Color(0x263250), 30);
            circle.setLayout(new GridBagLayout());
            circle.setPreferredSize(new Dimension(30, 30));
            circle.setMaximumSize(new Dimension(30, 30));
            JLabel numberLabel = new JLabel(String.valueOf(number));
            numberLabel.setFont(UiTheme.font(11, java.awt.Font.BOLD));
            numberLabel.setForeground(Color.WHITE);
            circle.add(numberLabel);

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(UiTheme.font(12, java.awt.Font.BOLD));
            titleLabel.setForeground(Color.WHITE);
            JLabel detailLabel = new JLabel(detail);
            detailLabel.setFont(UiTheme.font(10));
            detailLabel.setForeground(new Color(0x93A2C0));
            text.add(titleLabel);
            text.add(Box.createVerticalStrut(2));
            text.add(detailLabel);

            row.add(circle);
            row.add(Box.createHorizontalStrut(12));
            row.add(text);
            return row;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, new Color(0x121828),
                    0, getHeight(), new Color(0x1F2D4C)));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(new Color(47, 111, 237, 26));
            g2.fillOval(getWidth() - 190, -80, 330, 330);
            g2.setColor(new Color(47, 111, 237, 18));
            g2.fillOval(-120, getHeight() - 220, 300, 300);
            g2.dispose();
            super.paintComponent(graphics);
        }
    }
}
