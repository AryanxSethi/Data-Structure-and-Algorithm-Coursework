package com.mangaflow.view.admin;

import com.mangaflow.controller.AppContext;
import com.mangaflow.model.Project;
import com.mangaflow.model.ProjectDraft;
import com.mangaflow.service.ValidationException;
import com.mangaflow.view.UiTheme;
import com.mangaflow.view.components.PrimaryButton;
import com.mangaflow.view.components.ScrollableColumnPanel;
import com.mangaflow.view.components.WrappingTextArea;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Modal form for creating a new project or editing an existing project's
 * details and workspace links.
 */
public class ProjectFormDialog extends JDialog {
    private final AppContext context;
    private final Project existing;
    private final JTextField titleField = UiTheme.textField();
    private final JTextArea descriptionArea = UiTheme.textArea(3);
    private final JTextField pagesField = UiTheme.textField();
    private final JTextField deadlineField = UiTheme.textField();
    private final JTextField sharedDriveField = UiTheme.textField();
    private final JTextField rawPagesField = UiTheme.textField();
    private final JTextField cleanedPagesField = UiTheme.textField();
    private final JTextField translatedPagesField = UiTheme.textField();
    private final JTextArea qcNoteArea = UiTheme.textArea(2);
    private final JTextArea additionalNotesArea = UiTheme.textArea(2);
    private final WrappingTextArea errorLabel =
            UiTheme.wrapLabel(" ", 11, java.awt.Font.PLAIN, UiTheme.DANGER);

    public ProjectFormDialog(Window owner, AppContext context, Project existing) {
        super(owner, existing == null ? "New project" : "Edit project",
                Dialog.ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.existing = existing;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(640, 600));
        setSize(720, 800);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UiTheme.BACKGROUND);
        populateFields();

        add(buildHeader(), BorderLayout.NORTH);
        add(buildScrollableForm(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(BorderFactory.createEmptyBorder(22, 26, 6, 26));
        JLabel title = UiTheme.titleLabel(existing == null ? "Create a project" : "Edit project",
                24);
        JLabel subtitle = UiTheme.mutedLabel(existing == null
                ? "Set up the production space. You can assign cleaners after creating it."
                : "Update the shared workspace details and delivery schedule.");
        subtitle.setFont(UiTheme.font(12));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(title);
        header.add(Box.createVerticalStrut(5));
        header.add(subtitle);
        return header;
    }

    private JScrollPane buildScrollableForm() {
        ScrollableColumnPanel form = new ScrollableColumnPanel();
        form.setBorder(BorderFactory.createEmptyBorder(10, 26, 18, 26));

        addField(form, "Project title", titleField);
        addField(form, "Description", textAreaScroll(descriptionArea, 84));

        JPanel row = new JPanel(new GridLayout(1, 2, 14, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        row.add(fieldColumn("Page count", pagesField));
        row.add(fieldColumn("Deadline (yyyy-MM-dd)", deadlineField));
        form.add(row);
        form.add(Box.createVerticalStrut(14));

        addField(form, "Shared drive link", sharedDriveField);
        addField(form, "Raw pages link", rawPagesField);
        addField(form, "Cleaned pages link (optional)", cleanedPagesField);
        addField(form, "Translated pages link (optional)", translatedPagesField);
        addField(form, "Quality check note", textAreaScroll(qcNoteArea, 66));
        addField(form, "Additional notes", textAreaScroll(additionalNotesArea, 66));

        JScrollPane scroll = new JScrollPane(form);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UiTheme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        return scroll;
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
        PrimaryButton save = UiTheme.primaryButton(existing == null ? "Create project" : "Save changes");
        save.addActionListener(e -> save());
        buttons.add(cancel);
        buttons.add(Box.createHorizontalStrut(8));
        buttons.add(save);

        footer.add(messageArea, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.EAST);
        getRootPane().setDefaultButton(save);
        return footer;
    }

    private JPanel fieldColumn(String label, JTextField field) {
        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        JLabel fieldLabel = UiTheme.fieldLabel(label);
        fieldLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        column.add(fieldLabel);
        column.add(Box.createVerticalStrut(6));
        column.add(field);
        return column;
    }

    private void addField(JPanel form, String label, Component field) {
        JLabel fieldLabel = UiTheme.fieldLabel(label);
        fieldLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, field.getPreferredSize().height));
        if (field instanceof javax.swing.JComponent) {
            ((javax.swing.JComponent) field).setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        form.add(fieldLabel);
        form.add(Box.createVerticalStrut(6));
        form.add(field);
        form.add(Box.createVerticalStrut(15));
    }

    private JScrollPane textAreaScroll(JTextArea area, int height) {
        JScrollPane scroll = UiTheme.scroll(area);
        scroll.setPreferredSize(new Dimension(300, height));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        return scroll;
    }

    private void populateFields() {
        if (existing == null) {
            pagesField.setText("20");
            deadlineField.setText(LocalDate.now().plusDays(7).toString());
            return;
        }
        titleField.setText(existing.getTitle());
        descriptionArea.setText(existing.getDescription());
        pagesField.setText(String.valueOf(existing.getPageCount()));
        deadlineField.setText(existing.getDeadline() == null ? "" : existing.getDeadline().toString());
        sharedDriveField.setText(existing.getSharedDriveUrl());
        rawPagesField.setText(existing.getRawPagesUrl());
        cleanedPagesField.setText(existing.getCleanedPagesUrl());
        translatedPagesField.setText(existing.getTranslatedPagesUrl());
        qcNoteArea.setText(existing.getQcNote());
        additionalNotesArea.setText(existing.getAdditionalNotes());
    }

    private void save() {
        errorLabel.setVisible(false);
        int pages;
        try {
            pages = Integer.parseInt(pagesField.getText().trim());
        } catch (NumberFormatException e) {
            showError("Page count must be a whole number.");
            return;
        }
        LocalDate deadline;
        String deadlineText = deadlineField.getText().trim();
        if (deadlineText.isEmpty()) {
            deadline = null;
        } else {
            try {
                deadline = LocalDate.parse(deadlineText);
            } catch (DateTimeParseException e) {
                showError("Deadline must use the format yyyy-MM-dd.");
                return;
            }
        }

        ProjectDraft draft = new ProjectDraft(
                titleField.getText(),
                descriptionArea.getText(),
                pages,
                deadline,
                sharedDriveField.getText(),
                rawPagesField.getText(),
                cleanedPagesField.getText(),
                translatedPagesField.getText(),
                qcNoteArea.getText(),
                additionalNotesArea.getText()
        );
        try {
            if (existing == null) {
                context.getAdminController().createProject(draft);
            } else {
                context.getAdminController().updateProject(existing.getId(), draft);
            }
            dispose();
        } catch (ValidationException e) {
            showError(describe(e));
        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void showError(String message) {
        errorLabel.setText(message == null ? "Could not save the project." : message);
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
