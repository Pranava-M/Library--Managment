package com.library;

import com.library.repository.*;
import com.library.service.SeedService;
import com.library.ui.console.ConsoleApp;
import com.library.web.WebServer;
import com.library.ui.swing.LoginWindow;
import com.library.ui.swing.Theme;
import com.library.util.AppLogger;

import javax.swing.*;
import java.awt.*;

/**
 * Entry point.
 *
 * <pre>
 *   java -cp out com.library.LibraryApplication --web      serves the browser interface
 *   java -cp out com.library.LibraryApplication            launches the graphical desk
 *   java -cp out com.library.LibraryApplication --console  launches the text interface
 *   java -cp out com.library.LibraryApplication --seed     rebuilds the demo data
 *   java -cp out com.library.LibraryApplication --reset     empties every table
 * </pre>
 */
public final class LibraryApplication {

    public static void main(String[] args) {
        String mode = args.length > 0 ? args[0].toLowerCase() : "--gui";
        AppContext ctx = AppContext.get();

        switch (mode) {
            case "--seed" -> { seed(ctx, true); System.out.println("Demo data rebuilt in ./data"); }
            case "--reset" -> { seeder(ctx).wipe(); System.out.println("All tables emptied."); }
            case "--console" -> { seed(ctx, false); new ConsoleApp(ctx).run(); }
            case "--web" -> { seed(ctx, false); launchWeb(ctx, port(args)); }
            case "--help", "-h" -> printUsage();
            default -> { seed(ctx, false); launchGui(ctx); }
        }
    }

    /** Seeds only when the installation is empty, unless a rebuild is forced. */
    private static void seed(AppContext ctx, boolean force) {
        SeedService seeder = seeder(ctx);
        if (force) seeder.wipe();
        if (seeder.isEmpty()) {
            AppLogger.info("Empty installation detected, loading demo data");
            seeder.seed();
        }
    }

    private static SeedService seeder(AppContext ctx) {
        return new SeedService(ctx.books(), ctx.authors(), ctx.genres(), ctx.members(), ctx.loans(),
                ctx.reservations(), ctx.payments(), ctx.notifications(), ctx.auditEntries());
    }

    /** Reads an optional port from "--web 9090", falling back to 8080. */
    private static int port(String[] args) {
        if (args.length > 1) {
            try {
                return Integer.parseInt(args[1].trim());
            } catch (NumberFormatException ignored) { }
        }
        return 8080;
    }

    private static void launchWeb(AppContext ctx, int port) {
        WebServer server = new WebServer(ctx, port);
        try {
            server.start();
        } catch (java.io.IOException e) {
            System.out.println("\n  Could not start the web server on port " + port + ": " + e.getMessage());
            System.out.println("  If the port is already in use, try:  --web 8081\n");
            return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        try {
            Thread.currentThread().join();   // keep the JVM alive while the server serves
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void launchGui(AppContext ctx) {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("No display is available. Starting the console interface instead.\n");
            new ConsoleApp(ctx).run();
            return;
        }
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) { }
            Theme.applyGlobalDefaults();
            new LoginWindow(ctx).setVisible(true);
        });
    }

    private static void printUsage() {
        System.out.println("""
                Athenaeum Library Management System

                  (no argument)   desktop interface (Swing)
                  --web [port]    browser interface, default http://localhost:8080
                  --console       text interface
                  --seed          rebuild the demo catalogue, members and loans
                  --reset         delete every record
                  --help          this message

                Default sign-in: admin@library.edu / library123
                """);
    }
}
