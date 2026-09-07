package com.library.repository;

import com.library.exception.LibraryException;
import com.library.util.AppLogger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * File backed table storage. Each table is one UTF-8 CSV file inside the data
 * directory, written atomically through a temporary file so an interrupted save
 * can never leave a half written table behind.
 */
public class DataStore {

    private final Path directory;

    public DataStore(String directory) {
        this.directory = Path.of(directory);
        try {
            Files.createDirectories(this.directory);
        } catch (IOException e) {
            throw new LibraryException("Unable to create the data directory: " + directory, e);
        }
    }

    public Path directory() { return directory; }

    public Path fileFor(String table) { return directory.resolve(table + ".csv"); }

    public boolean exists(String table) { return Files.exists(fileFor(table)); }

    public synchronized List<Row> read(String table, String[] columns) {
        Path path = fileFor(table);
        List<Row> rows = new ArrayList<>();
        if (!Files.exists(path)) return rows;
        try (Stream<String> lines = Files.lines(path, StandardCharsets.UTF_8)) {
            List<String> all = lines.toList();
            if (all.isEmpty()) return rows;
            String[] header = Csv.parseLine(all.get(0)).toArray(new String[0]);
            for (int i = 1; i < all.size(); i++) {
                String line = all.get(i);
                if (line.isBlank()) continue;
                rows.add(Row.of(header, Csv.parseLine(line)));
            }
        } catch (IOException e) {
            throw new LibraryException("Unable to read table \"" + table + "\"", e);
        }
        return rows;
    }

    public synchronized void write(String table, String[] columns, List<Row> rows) {
        Path path = fileFor(table);
        Path tmp = directory.resolve(table + ".csv.tmp");
        List<String> lines = new ArrayList<>(rows.size() + 1);
        lines.add(Csv.encodeLine(List.of(columns)));
        for (Row r : rows) lines.add(Csv.encodeLine(r.orderedValues(columns)));
        try {
            Files.write(tmp, lines, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new LibraryException("Unable to write table \"" + table + "\"", e);
        }
    }

    /** Copies every table into a timestamped folder. Used by the backup feature. */
    public synchronized Path backupTo(Path target) {
        try {
            Files.createDirectories(target);
            try (Stream<Path> files = Files.list(directory)) {
                for (Path p : files.filter(f -> f.toString().endsWith(".csv")).toList()) {
                    Files.copy(p, target.resolve(p.getFileName()), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            AppLogger.info("Backup written to " + target.toAbsolutePath());
            return target;
        } catch (IOException e) {
            throw new LibraryException("Backup failed", e);
        }
    }

    public synchronized void restoreFrom(Path source) {
        if (!Files.isDirectory(source)) throw new LibraryException("Backup folder not found: " + source);
        try (Stream<Path> files = Files.list(source)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".csv")).toList()) {
                Files.copy(p, directory.resolve(p.getFileName()), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new LibraryException("Restore failed", e);
        }
    }
}
