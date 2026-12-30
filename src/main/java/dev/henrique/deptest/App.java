package dev.henrique.deptest;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/** Serviço HTTP mínimo (só JDK) usado para o container e o Kubernetes. */
public final class App {

    private App() {
    }

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0])
                : Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = create(port);
        server.start();
        System.out.println("listening on " + server.getAddress().getPort());
    }

    public static HttpServer create(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/health", exchange -> {
            if (!"GET".equals(exchange.getRequestMethod())) {
                send(exchange, 405, "method not allowed");
                return;
            }
            send(exchange, 200, "ok");
        });
        server.createContext("/greet", exchange -> {
            if (!"GET".equals(exchange.getRequestMethod())) {
                send(exchange, 405, "method not allowed");
                return;
            }
            String[] result = greetResult(exchange.getRequestURI().getRawQuery());
            send(exchange, Integer.parseInt(result[0]), result[1]);
        });
        return server;
    }

    /** {status, corpo} do /greet; separado do handler para teste direto do 400. */
    static String[] greetResult(String rawQuery) {
        String name;
        try {
            name = queryParam(rawQuery, "name");
        } catch (IllegalArgumentException invalidEncoding) {
            return new String[] {"400", "bad request"};
        }
        if (name != null && name.length() > 100) {
            name = name.substring(0, 100);
        }
        return new String[] {"200", Greeter.greet(name)};
    }

    static String queryParam(String rawQuery, String key) {
        if (rawQuery == null) {
            return null;
        }
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equals(key)) {
                return URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private static void send(com.sun.net.httpserver.HttpExchange exchange, int status, String body)
            throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        var headers = exchange.getResponseHeaders();
        headers.add("Content-Type", "text/plain; charset=utf-8");
        headers.add("X-Content-Type-Options", "nosniff");
        headers.add("X-Frame-Options", "DENY");
        headers.add("Referrer-Policy", "no-referrer");
        headers.add("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'");
        headers.add("Cache-Control", "no-store");
        headers.add("X-Robots-Tag", "noindex, nofollow");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
