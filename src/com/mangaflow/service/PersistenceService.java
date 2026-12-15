package com.mangaflow.service;

import com.mangaflow.model.AppData;
import com.mangaflow.util.AppPaths;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Persists the complete in-memory application state as a binary file.
 *
 * <p>Saves are written to a temporary file and moved into place atomically
 * where the file system supports it. The previous database is retained as a
 * backup so a damaged latest save can be recovered.</p>
 */
public class PersistenceService {
    private static final String DATA_FILE = "mangaflow.dat";
    private static final String BACKUP_FILE = "mangaflow.bak";

    private final Path dataDir;

    public PersistenceService() {
        this(AppPaths.dataDir());
    }

    public PersistenceService(Path dataDir) {
        this.dataDir = dataDir;
    }

    public Path getDataDir() {
        return dataDir;
    }

    public Path getDataFile() {
        return dataDir.resolve(DATA_FILE);
    }

    public Path getBackupFile() {
        return dataDir.resolve(BACKUP_FILE);
    }

    public boolean dataExists() {
        return Files.exists(getDataFile());
    }

    public AppData load() {
        return loadFrom(getDataFile());
    }

    public AppData loadBackup() {
        return loadFrom(getBackupFile());
    }

    public boolean backupExists() {
        return Files.exists(getBackupFile());
    }

    private AppData loadFrom(Path path) {
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(path))) {
            Object object = in.readObject();
            if (!(object instanceof AppData)) {
                throw new DataAccessException("The data file does not contain a valid MangaFlow database.");
            }
            return (AppData) object;
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            throw new DataAccessException("Could not read " + path.getFileName() + ": " + e.getMessage(), e);
        }
    }

    public void save(AppData data) {
        try {
            Files.createDirectories(dataDir);
            Path target = getDataFile();
            Path temp = dataDir.resolve("mangaflow.tmp");

            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(temp))) {
                out.writeObject(data);
            }

            if (Files.exists(target)) {
                Files.copy(target, getBackupFile(), StandardCopyOption.REPLACE_EXISTING);
            }

            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new DataAccessException("Could not save MangaFlow data: " + e.getMessage(), e);
        }
    }

    public Path quarantineCorruptData() {
        if (!Files.exists(getDataFile())) {
            return null;
        }
        String suffix = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path quarantined = dataDir.resolve("mangaflow.corrupt-" + suffix + ".dat");
        try {
            Files.move(getDataFile(), quarantined, StandardCopyOption.REPLACE_EXISTING);
            return quarantined;
        } catch (IOException e) {
            throw new DataAccessException("Could not move the corrupt data file: " + e.getMessage(), e);
        }
    }

    public static class DataAccessException extends RuntimeException {
        public DataAccessException(String message) {
            super(message);
        }

        public DataAccessException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
