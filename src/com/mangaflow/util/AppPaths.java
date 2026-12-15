package com.mangaflow.util;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Resolves the user-writable application folders used by MangaFlow.
 *
 * <p>The application must work when the repository or jar is launched from any
 * working directory. Mutable files are therefore stored under the current
 * user's home directory by default. The {@code mangaflow.home} system
 * property can point the application at a different folder, which is useful
 * for testing or for portable installations.</p>
 */
public final class AppPaths {
    /**
     * System property that overrides the application data folder.
     */
    public static final String APP_HOME_PROPERTY = "mangaflow.home";

    private static final String APP_DIRECTORY = ".mangaflow";
    private static final String DATA_DIRECTORY = "data";
    private static final String LOGIN_DETAILS_FILE = "login-details.txt";

    private AppPaths() {
    }

    /**
     * Returns the root folder for MangaFlow's mutable data.
     *
     * @return an absolute, normalised application home path
     */
    public static Path appHome() {
        String override = System.getProperty(APP_HOME_PROPERTY);
        if (override != null && !override.isBlank()) {
            return normalise(Paths.get(override));
        }
        String userHome = System.getProperty("user.home");
        if (userHome == null || userHome.isBlank()) {
            throw new IllegalStateException(
                    "The user.home system property is required to locate MangaFlow data.");
        }
        return normalise(Paths.get(userHome).resolve(APP_DIRECTORY));
    }

    /**
     * Returns the folder containing the serialized application database.
     *
     * @return the data directory under {@link #appHome()}
     */
    public static Path dataDir() {
        return dataDir(appHome());
    }

    /**
     * Returns the database folder for an explicit application home.
     *
     * @param appHome application home directory
     * @return the data directory under {@code appHome}
     */
    public static Path dataDir(Path appHome) {
        return normalise(appHome).resolve(DATA_DIRECTORY);
    }

    /**
     * Returns the credential export file used by the demo login screen.
     *
     * @return the login details path under {@link #appHome()}
     */
    public static Path loginDetailsFile() {
        return loginDetailsFile(appHome());
    }

    /**
     * Returns the credential export file for an explicit application home.
     *
     * @param appHome application home directory
     * @return the login details path under {@code appHome}
     */
    public static Path loginDetailsFile(Path appHome) {
        return normalise(appHome).resolve(LOGIN_DETAILS_FILE);
    }

    private static Path normalise(Path path) {
        return path.toAbsolutePath().normalize();
    }
}
