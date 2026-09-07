package com.library.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.*;

/** Configures a single application logger that writes to the console and to logs/library.log. */
public final class AppLogger {

    private static Logger logger;

    private AppLogger() { }

    public static synchronized Logger get() {
        if (logger != null) return logger;
        logger = Logger.getLogger("library");
        logger.setUseParentHandlers(false);
        logger.setLevel(Level.INFO);

        Formatter formatter = new Formatter() {
            @Override public String format(LogRecord r) {
                return String.format("%s  %-7s %s%n",
                        Dates.now().format(Dates.DATE_TIME), r.getLevel().getName(), r.getMessage());
            }
        };

        ConsoleHandler console = new ConsoleHandler();
        console.setFormatter(formatter);
        console.setLevel(Level.WARNING);
        logger.addHandler(console);

        try {
            Files.createDirectories(Path.of("logs"));
            FileHandler file = new FileHandler("logs/library.log", true);
            file.setFormatter(formatter);
            file.setLevel(Level.INFO);
            logger.addHandler(file);
        } catch (IOException e) {
            logger.warning("File logging unavailable: " + e.getMessage());
        }
        return logger;
    }

    public static void info(String msg) { get().info(msg); }
    public static void warn(String msg) { get().warning(msg); }
    public static void error(String msg, Throwable t) { get().log(Level.SEVERE, msg, t); }
}
