package com.mangaflow.view;

import com.mangaflow.controller.AppContext;
import com.mangaflow.model.Role;
import com.mangaflow.model.User;
import com.mangaflow.view.admin.ActivityPanel;
import com.mangaflow.view.admin.AdminDashboardPanel;
import com.mangaflow.view.admin.ProjectsPanel;
import com.mangaflow.view.admin.UsersPanel;
import com.mangaflow.view.components.AvatarLabel;
import com.mangaflow.view.components.NavButton;
import com.mangaflow.view.components.PrimaryButton;
import com.mangaflow.view.components.RoundedPanel;
import com.mangaflow.view.components.WrappingTextArea;
import com.mangaflow.view.user.MyTasksPanel;
import com.mangaflow.view.user.UserDashboardPanel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Main application window with a role-based sidebar that switches between the
 * administrator and general-user workspace panels.
 */
public class MainFrame extends JFrame {
    private final AppContext context;
    private final User currentUser;
    private final JPanel contentHost = new JPanel(new BorderLayout());
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();

    public MainFrame(AppContext context) {
        super("MangaFlow");
        this.context = context;
        this.currentUser = context.getCurrentUser();
        if (currentUser == null) {
            throw new IllegalStateException("No signed-in user.");
        }

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1240, 720));
        setSize(1320, 840);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UiTheme.BACKGROUND);
        setTitle("MangaFlow - " + currentUser.getRole().getDisplayName() + " Workspace");

        add(buildSidebar(), BorderLayout.WEST);
        contentHost.setBackground(UiTheme.BACKGROUND);
        add(contentHost, BorderLayout.CENTER);

        if (currentUser.getRole() == Role.ADMIN) {
            showAdminDashboard();
        } else {
            showUserDashboard();
        }
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UiTheme.SIDEBAR);
        sidebar.setPreferredSize(new Dimension(250, 800));
        sidebar.setBorder(BorderFactory.createEmptyBorder(22, 16, 18, 16));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.X_AXIS));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        RoundedPanel logo = new RoundedPanel(UiTheme.ACCENT, 13);
        logo.setLayout(new GridBagLayout());
        logo.setPreferredSize(new Dimension(42, 42));
        logo.setMaximumSize(new Dimension(42, 42));
        JLabel logoText = new JLabel("MF");
        logoText.setFont(UiTheme.font(15, java.awt.Font.BOLD));
        logoText.setForeground(Color.WHITE);
        logo.add(logoText);

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("MangaFlow");
        name.setFont(UiTheme.font(17, java.awt.Font.BOLD));
        name.setForeground(Color.WHITE);
        JLabel tagline = new JLabel("Production workspace");
        tagline.setFont(UiTheme.font(10));
        tagline.setForeground(new Color(0x8E9BB7));
        brandText.add(name);
        brandText.add(Box.createVerticalStrut(2));
        brandText.add(tagline);

        brand.add(logo);
        brand.add(Box.createHorizontalStrut(11));
        brand.add(brandText);

        top.add(brand);
        top.add(Box.createVerticalStrut(30));
        top.add(sectionLabel(currentUser.isAdmin() ? "ADMINISTRATION" : "MY WORKSPACE"));
        top.add(Box.createVerticalStrut(8));

        if (currentUser.isAdmin()) {
            addNav(top, "dashboard", "Dashboard", this::showAdminDashboard);
            addNav(top, "projects", "Projects", this::showAdminProjects);
            addNav(top, "users", "Users", this::showAdminUsers);
            addNav(top, "activity", "Activity history", this::showAdminActivity);
        } else {
            addNav(top, "dashboard", "Dashboard", this::showUserDashboard);
            addNav(top, "tasks", "My tasks", this::showUserTasks);
        }

        top.add(Box.createVerticalGlue());
        top.add(sectionLabel("SESSION"));
        top.add(Box.createVerticalStrut(8));
        top.add(buildUserCard());
        top.add(Box.createVerticalStrut(12));

        PrimaryButton signOut = new PrimaryButton("Sign out", new Color(0x2A2233),
                new Color(0xF0B7B7));
        signOut.setAlignmentX(Component.LEFT_ALIGNMENT);
        signOut.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        signOut.addActionListener(e -> signOut());
        top.add(signOut);
        UiTheme.alignLeftChildren(top);

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.X_AXIS));
        bottom.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel saved = new JLabel("Local data  |  Auto-saved");
        saved.setFont(UiTheme.font(9));
        saved.setForeground(new Color(0x6F7C97));
        bottom.add(saved);

        sidebar.add(top, BorderLayout.CENTER);
        sidebar.add(bottom, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildUserCard() {
        RoundedPanel card = new RoundedPanel(new Color(0x1D2639), 14) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        card.setLayout(new BorderLayout(10, 0));
        card.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        AvatarLabel avatar = new AvatarLabel(currentUser.getInitials(),
                UiTheme.avatarColor(currentUser.getUsername()));
        card.add(avatar, BorderLayout.WEST);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        WrappingTextArea name = UiTheme.wrapLabel(currentUser.getFullName(), 12,
                java.awt.Font.BOLD, Color.WHITE);
        WrappingTextArea role = UiTheme.wrapLabel(currentUser.getRole().getDisplayName()
                + "  |  @" + currentUser.getUsername(), 9, java.awt.Font.PLAIN,
                new Color(0x9BA8C3));
        text.add(name);
        text.add(Box.createVerticalStrut(3));
        text.add(role);
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    private JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(9, java.awt.Font.BOLD));
        label.setForeground(new Color(0x7886A3));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setHorizontalAlignment(SwingConstants.LEFT);
        return label;
    }

    private void addNav(JPanel container, String key, String text, Runnable action) {
        NavButton button = new NavButton(text);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.addActionListener(e -> action.run());
        navButtons.put(key, button);
        container.add(button);
        container.add(Box.createVerticalStrut(3));
    }

    private void showPanel(String key, JPanel panel) {
        contentHost.removeAll();
        contentHost.add(panel, BorderLayout.CENTER);
        navButtons.forEach((navKey, button) -> button.setActive(navKey.equals(key)));
        contentHost.revalidate();
        contentHost.repaint();
    }

    public void showAdminDashboard() {
        showPanel("dashboard", new AdminDashboardPanel(context, this));
    }

    public void showAdminProjects() {
        showPanel("projects", new ProjectsPanel(context, this));
    }

    public void showAdminUsers() {
        showPanel("users", new UsersPanel(context));
    }

    public void showAdminActivity() {
        showPanel("activity", new ActivityPanel(context));
    }

    public void showUserDashboard() {
        showPanel("dashboard", new UserDashboardPanel(context, this));
    }

    public void showUserTasks() {
        showPanel("tasks", new MyTasksPanel(context));
    }

    private void signOut() {
        int choice = JOptionPane.showConfirmDialog(this,
                "Sign out of MangaFlow?", "Sign out", JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        context.getAuthController().logout();
        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame(context);
            loginFrame.setVisible(true);
            dispose();
        });
    }
}
