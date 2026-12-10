import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;

public final class ShowcaseGateway {
    private static final int MAX_REQUEST_BYTES = 5 * 1024 * 1024;
    private static final Set<String> HOP_HEADERS = Set.of(
            "connection", "content-length", "expect", "keep-alive", "proxy-connection",
            "proxy-authenticate", "proxy-authorization", "te", "trailer", "transfer-encoding", "upgrade");
    private static final Map<String, String> CONTENT_TYPES = Map.ofEntries(
            Map.entry("css", "text/css; charset=UTF-8"), Map.entry("html", "text/html; charset=UTF-8"),
            Map.entry("js", "text/javascript; charset=UTF-8"), Map.entry("json", "application/json"),
            Map.entry("jpg", "image/jpeg"), Map.entry("jpeg", "image/jpeg"), Map.entry("png", "image/png"),
            Map.entry("gif", "image/gif"), Map.entry("webp", "image/webp"), Map.entry("svg", "image/svg+xml"),
            Map.entry("ico", "image/x-icon"), Map.entry("woff", "font/woff"), Map.entry("woff2", "font/woff2"));

    private final Path staticRoot;
    private final String apiOrigin;
    private final String webHost;
    private final HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5)).build();

    private ShowcaseGateway(Path staticRoot, int apiPort, int webPort) {
        this.staticRoot = staticRoot.toAbsolutePath().normalize();
        apiOrigin = "http://127.0.0.1:" + apiPort;
        webHost = "127.0.0.1:" + webPort;
    }

    public static void main(String[] args) throws IOException {
        int apiPort = Integer.parseInt(args[1]);
        int webPort = Integer.parseInt(args[2]);
        var gateway = new ShowcaseGateway(Path.of(args[0]), apiPort, webPort);
        var listener = HttpServer.create(new InetSocketAddress("127.0.0.1", webPort), 0);
        listener.createContext("/", gateway::serve);
        listener.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        listener.start();
    }

    private void serve(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!webHost.equals(exchange.getRequestHeaders().getFirst("Host"))) {
                sendError(exchange, 400, "Use the demo address printed by the launcher.");
                return;
            }
            String path = exchange.getRequestURI().getPath();
            if (path.startsWith("/api/") || path.startsWith("/uploads/")) {
                proxy(exchange);
            } else {
                serveFrontend(exchange, path);
            }
        }
    }

    private void proxy(HttpExchange exchange) throws IOException {
        byte[] body = exchange.getRequestBody().readNBytes(MAX_REQUEST_BYTES + 1);
        if (body.length > MAX_REQUEST_BYTES) {
            sendError(exchange, 413, "Request is too large.");
            return;
        }
        var publisher = body.length == 0 ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(body);
        URI target = URI.create(apiOrigin + exchange.getRequestURI().toASCIIString());
        var request = HttpRequest.newBuilder(target).timeout(Duration.ofSeconds(80))
                .header("Host", webHost).method(exchange.getRequestMethod(), publisher);
        exchange.getRequestHeaders().forEach((name, values) -> {
            if (!name.equalsIgnoreCase("Host") && !HOP_HEADERS.contains(name.toLowerCase(Locale.ROOT))) {
                for (String value : values) request.header(name, value);
            }
        });
        HttpResponse<byte[]> response;
        try {
            response = client.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            sendError(exchange, 502, "The demo backend was interrupted.");
            return;
        } catch (IOException e) {
            sendError(exchange, 502, "The demo backend is unavailable.");
            return;
        }
        response.headers().map().forEach((name, values) -> {
            if (!HOP_HEADERS.contains(name.toLowerCase(Locale.ROOT))) {
                for (String value : values) exchange.getResponseHeaders().add(name, value);
            }
        });
        int status = response.statusCode();
        if (exchange.getRequestMethod().equals("HEAD") || status == 204 || status == 304) {
            exchange.sendResponseHeaders(status, -1);
        } else {
            exchange.sendResponseHeaders(status, response.body().length == 0 ? -1 : response.body().length);
            exchange.getResponseBody().write(response.body());
        }
    }

    private void serveFrontend(HttpExchange exchange, String path) throws IOException {
        String method = exchange.getRequestMethod();
        if (!method.equals("GET") && !method.equals("HEAD")) {
            sendError(exchange, 405, "Method not allowed.");
            return;
        }
        if (!path.startsWith("/") || path.contains("\\") || path.contains(":")) {
            sendError(exchange, 404, "Page not found.");
            return;
        }
        Path file = staticRoot.resolve(path.substring(1)).normalize();
        if (!file.startsWith(staticRoot)) {
            sendError(exchange, 404, "Page not found.");
            return;
        }
        if (!Files.isRegularFile(file)) {
            if (path.startsWith("/assets/") || path.substring(path.lastIndexOf('/') + 1).contains(".")) {
                sendError(exchange, 404, "File not found.");
                return;
            }
            file = staticRoot.resolve("index.html");
        }
        String filename = file.getFileName().toString();
        String extension = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        var headers = exchange.getResponseHeaders();
        headers.set("Content-Type", CONTENT_TYPES.getOrDefault(extension, "application/octet-stream"));
        headers.set("Cache-Control", "no-store");
        long size = Files.size(file);
        if (method.equals("HEAD")) {
            headers.set("Content-Length", Long.toString(size));
            exchange.sendResponseHeaders(200, -1);
        } else {
            exchange.sendResponseHeaders(200, size);
            Files.copy(file, exchange.getResponseBody());
        }
    }

    private static void sendError(HttpExchange exchange, int status, String text) throws IOException {
        var data = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, data.length);
        exchange.getResponseBody().write(data);
    }
}
