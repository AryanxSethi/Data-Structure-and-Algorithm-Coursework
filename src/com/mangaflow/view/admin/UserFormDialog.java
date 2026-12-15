package com.mangaflow.view.admin;

import com.mangaflow.controller.AppContext;
import com.mangaflow.model.Role;
import com.mangaflow.model.User;
import com.mangaflow.service.ValidationException;
import com.mangaflow.view.UiTheme;
import com.mangaflow.view.components.PrimaryButton;
import com.mangaflow.view.components.RoundedPanel;
import com.mangaflow.view.components.WrappingTextArea;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Window;

/**
 * Modal form for creating a team account or editing an existing user's profile
 * and optional password.
 */
public class UserFormDialog extends JDialog {
    private final AppContext context;
    private final User existing;
    private final JTextField fullNameField = UiTheme.textField();
    private final JTextField usernameField = UiTheme.textField();
    private final JComboBox<Role> roleCombo =
            UiTheme.comboBox(new Role[]{Role.CLEANER, Role.TRANSLATOR, Role.QC});
    private final JPasswordField passwordField = UiTheme.passwordField();
    private final JPasswordField confirmField = UiTheme.passwordField();
    private final WrappingTextArea errorLabel =
            UiTheme.wrapLabel(" ", 11, java.awt.Font.PLAIN, UiTheme.DANGER);

    public UserFormDialog(Window owner, AppContext context, User existing) {
        super(owner, existing == null ? "Add user" : "Edit user",
                Dialog.ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.existing = existing;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(500, 560));
        setSize(560, 640);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UiTheme.BACKGROUND);
        populateFields();

        add(buildHeader(), BorderLayout.NORTH);
        add(buildForm(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(BorderFactory.createEmptyBorder(22, 26, 10, 26));
        JLabel title = UiTheme.titleLabel(existing == null ? "Add a team member" : "Edit user",
                24);
        JLabel subtitle = UiTheme.mutedLabel(existing == null
                ? "Create the account and choose the workflow role."
                : "Update account details or set a new password.");
        subtitle.setFont(UiTheme.font(12));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(title);
        header.add(Box.createVerticalStrut(5));
        header.add(subtitle);
        return header;
    }

    private JPanel buildForm() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(BorderFactory.createEmptyBorder(6, 26, 8, 26));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        addField(form, "Full name", fullNameField);
        addField(form, "Username", usernameField);
        addField(form, "Workflow role", roleCombo);
        addField(form, existing == null ? "Password" : "New password (optional)",
                passwordField);
        addField(form, existing == null ? "Confirm password" : "Confirm new password",
                confirmField);

        RoundedPanel note = new RoundedPanel(UiTheme.SOFT_ACCENT, 10);
        note.setLayout(new BorderLayout());
        note.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        WrappingTextArea noteLabel = UiTheme.wrapLabel("Credentials are written to "
                + "login-details.txt whenever an account is saved.", 11,
                java.awt.Font.PLAIN, UiTheme.ACCENT_DARK);
        note.add(noteLabel, BorderLayout.CENTER);
        form.add(note);

        wrapper.add(form, BorderLayout.NORTH);
        return wrapper;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setBackground(UiTheme.SURFACE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(12, 24, 14, 24)));

        errorLabel.setFont(UiTheme.font(11));
        errorLabel.setForeground(UiTheme.DANGER);
        errorLabel.setVisible(false);
        JPanel messageArea = new JPanel(new BorderLayout());
        messageArea.setOpaque(false);
        messageArea.add(errorLabel, BorderLayout.CENTER);

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        PrimaryButton cancel = new PrimaryButton("Cancel", UiTheme.SOFT_NEUTRAL, UiTheme.TEXT);
        cancel.addActionListener(e -> dispose());
        PrimaryButton save = UiTheme.primaryButton(existing == null ? "Create account" : "Save changes");
        save.addActionListener(e -> save());
        buttons.add(cancel);
        buttons.add(Box.createHorizontalStrut(8));
        buttons.add(save);

        footer.add(messageArea, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.EAST);
        getRootPane().setDefaultButton(save);
        return footer;
    }

    private void addField(JPanel form, String label, Component field) {
        JLabel fieldLabel = UiTheme.fieldLabel(label);
        fieldLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (field instanceof javax.swing.JComponent) {
            javax.swing.JComponent component = (javax.swing.JComponent) field;
            component.setAlignmentX(Component.LEFT_ALIGNMENT);
            component.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        }
        form.add(fieldLabel);
        form.add(Box.createVerticalStrut(6));
        form.add(field);
        form.add(Box.createVerticalStrut(14));
    }

    private void populateFields() {
        if (existing == null) {
            roleCombo.setSelectedItem(Role.CLEANER);
            return;
        }
        fullNameField.setText(existing.getFullName());
        usernameField.setText(existing.getUsername());
        usernameField.setEditable(false);
        usernameField.setBackground(UiTheme.SOFT_NEUTRAL);
        roleCombo.setSelectedItem(existing.getRole());
    }

    private void save() {
        errorLabel.setVisible(false);
        Role role = (Role) roleCombo.getSelectedItem();
        String password = new String(passwordField.getPassword());
        String confirm = new String(confirmField.getPassword());
        try {
            if (existing == null) {
                context.getAdminController().createUser(fullNameField.getText(),
                        usernameField.getText(), password, confirm, role);
            } else {
                context.getAdminController().updateUser(existing, fullNameField.getText(),
                        role, password, confirm);
            }
            dispose();
        } catch (ValidationException e) {
            showError(describe(e));
        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void showError(String message) {
        errorLabel.setText(message == null ? "Could not save the user." : message);
        errorLabel.setVisible(true);
    }

    private static String describe(ValidationException exception) {
        return String.join("  ", exception.getFieldErrors().values());
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
