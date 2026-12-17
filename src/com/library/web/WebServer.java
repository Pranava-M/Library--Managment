package com.library.web;

import com.library.AppContext;
import com.library.model.Session;
import com.library.util.AppLogger;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/**
 * Serves the browser interface. Built on the HTTP server bundled with the JDK,
 * so the web front end adds no dependency to the project.
 *
 * <p>Static files come from the {@code web} folder, and everything under
 * {@code /api} is handled by {@link ApiRouter}. Sessions are tracked with a
 * random token in an HttpOnly cookie.
 */
public class WebServer {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppContext ctx;
    private final int port;
    private final Path webRoot;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private HttpServer server;

    public WebServer(AppContext ctx, int port) {
        this.ctx = ctx;
        this.port = port;
        this.webRoot = Path.of("web");
    }

    public void start() throws IOException {
        if (!Files.isDirectory(webRoot)) {
            throw new IOException("The \"web\" folder was not found next to the project. "
                    + "Run the command from inside the project directory.");
        }
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newFixedThreadPool(8));

        ApiRouter api = new ApiRouter(ctx, this);
        server.createContext("/api", api::handle);
        server.createContext("/", this::serveStatic);
        server.start();

        String url = "http://localhost:" + port;
        AppLogger.info("Web interface started on " + url);
        System.out.println("""

                ==============================================================
                  Athenaeum is running in your browser

                  Open:  %s

                  Sign in with  admin@library.edu  /  library123

                  Keep this window open. Press Ctrl+C to stop the server.
                ==============================================================
                """.formatted(url));
        openBrowser(url);
    }

    public void stop() {
        if (server != null) server.stop(0);
        ctx.shutdown();
    }

    // --------------------------------------------------------------- sessions

    public String createSession(Session session) {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        String token = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, session);
        return token;
    }

    public Session sessionFor(HttpExchange exchange) {
        List<String> cookies = exchange.getRequestHeaders().get("Cookie");
        if (cookies == null) return null;
        for (String header : cookies) {
            for (String part : header.split(";")) {
                String[] kv = part.trim().split("=", 2);
                if (kv.length == 2 && kv[0].equals("athenaeum")) return sessions.get(kv[1]);
            }
        }
        return null;
    }

    public void endSession(HttpExchange exchange) {
        List<String> cookies = exchange.getRequestHeaders().get("Cookie");
        if (cookies == null) return;
        for (String header : cookies) {
            for (String part : header.split(";")) {
                String[] kv = part.trim().split("=", 2);
                if (kv.length == 2 && kv[0].equals("athenaeum")) sessions.remove(kv[1]);
            }
        }
    }

    // ----------------------------------------------------------- static files

    private void serveStatic(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/") || path.isEmpty()) path = "/index.html";

        Path file = webRoot.resolve(path.substring(1)).normalize();
        if (!file.startsWith(webRoot.normalize()) || !Files.isRegularFile(file)) {
            byte[] body = "Not found".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(404, body.length);
            try (OutputStream out = exchange.getResponseBody()) { out.write(body); }
            return;
        }

        byte[] bytes = Files.readAllBytes(file);
        exchange.getResponseHeaders().set("Content-Type", contentType(file.toString()));
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) { out.write(bytes); }
    }

    private String contentType(String name) {
        Map<String, String> types = new HashMap<>();
        types.put(".html", "text/html; charset=utf-8");
        types.put(".css", "text/css; charset=utf-8");
        types.put(".js", "application/javascript; charset=utf-8");
        types.put(".svg", "image/svg+xml");
        types.put(".png", "image/png");
        types.put(".ico", "image/x-icon");
        for (Map.Entry<String, String> e : types.entrySet()) {
            if (name.endsWith(e.getKey())) return e.getValue();
        }
        return "text/plain; charset=utf-8";
    }

    // ---------------------------------------------------------------- helpers

    static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream in = exchange.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    static void respond(HttpExchange exchange, int status, Object payload) throws IOException {
        byte[] bytes = Json.write(payload).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) { out.write(bytes); }
    }

    private void openBrowser(String url) {
        try {
            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("win")) {
                new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
            } else if (os.contains("mac")) {
                new ProcessBuilder("open", url).start();
            } else {
                new ProcessBuilder("xdg-open", url).start();
            }
        } catch (Exception ignored) {
            // The URL is printed above, so the user can open it manually.
        }
    }
}
