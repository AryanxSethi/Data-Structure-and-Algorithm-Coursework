package com.mangaflow;

import com.mangaflow.controller.AppContext;
import com.mangaflow.service.SeedDataService;
import com.mangaflow.view.LoginFrame;
import com.mangaflow.view.UiTheme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.Arrays;

/**
 * Application entry point that starts the Swing sign-in window, or prepares
 * demo data only when run with the {@code --seed-only} flag.
 */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        if (Arrays.asList(args).contains("--seed-only")) {
            runSeedOnly();
            return;
        }
        SwingUtilities.invokeLater(Main::launchGui);
    }

    private static void runSeedOnly() {
        try {
            AppContext context;
            try {
                context = AppContext.bootstrap();
            } catch (RuntimeException e) {
                System.out.println("Existing data could not be loaded. Recreating demo data.");
                context = AppContext.bootstrapFresh();
            }
            System.out.println("MangaFlow data is ready.");
            System.out.println("Data file: " + context.getDataFile());
            System.out.println("Login details: " + context.getLoginDetailsFile());
            System.out.println("Users: " + context.getData().getUsers().size());
            System.out.println("Projects: " + context.getData().getProjects().size());
            System.out.println("Demo password set loaded for: "
                    + SeedDataService.defaultDemoPasswords().keySet());
        } catch (RuntimeException e) {
            System.err.println("Could not prepare MangaFlow data: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void launchGui() {
        UiTheme.install();
        AppContext context;
        try {
            context = AppContext.bootstrap();
        } catch (RuntimeException e) {
            int choice = JOptionPane.showConfirmDialog(null,
                    "MangaFlow could not open the saved data file.\n\n"
                            + e.getMessage()
                            + "\n\nStart with fresh demo data? The damaged file will be kept as a quarantine copy.",
                    "MangaFlow - Startup Problem",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.ERROR_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) {
                System.exit(1);
                return;
            }
            try {
                context = AppContext.bootstrapFresh();
            } catch (RuntimeException freshFailure) {
                JOptionPane.showMessageDialog(null,
                        "A fresh database could not be created:\n" + freshFailure.getMessage(),
                        "MangaFlow - Startup Failed", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
                return;
            }
        }

        try {
            UIManager.put("Table.alternateRowColor", UiTheme.BACKGROUND);
        } catch (RuntimeException ignored) {
        }

        LoginFrame loginFrame = new LoginFrame(context);
        loginFrame.setVisible(true);
    }
}
