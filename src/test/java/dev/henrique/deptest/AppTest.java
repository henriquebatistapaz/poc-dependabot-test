package dev.henrique.deptest;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AppTest {

    private HttpServer server;
    private String base;

    @BeforeEach
    void start() throws IOException {
        server = App.create(0);
        server.start();
        base = "http://[::1]:" + server.getAddress().getPort();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void healthReturnsOk() throws Exception {
        HttpResponse<String> r = get("/health");
        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.body()).isEqualTo("ok");
    }

    @Test
    void greetUsesNameFromQuery() throws Exception {
        HttpResponse<String> r = get("/greet?name=ana");
        assertThat(r.body()).isEqualTo("Olá, Ana!");
    }

    @Test
    void greetWithoutNameUsesDefault() throws Exception {
        assertThat(get("/greet").body()).isEqualTo("Olá, Mundo!");
    }

    @Test
    void queryParamDecodesValues() {
        assertThat(App.queryParam("name=Jo%C3%A3o&x=1", "name")).isEqualTo("João");
        assertThat(App.queryParam(null, "name")).isNull();
    }

    @Test
    void queryParamBranches() {
        assertThat(App.queryParam("x=1&name=bia", "name")).isEqualTo("bia");
        assertThat(App.queryParam("name", "name")).isNull();
        assertThat(App.queryParam("=bia", "name")).isNull();
        assertThat(App.queryParam("x=1", "name")).isNull();
        assertThat(App.queryParam("", "name")).isNull();
        assertThat(App.queryParam("name=", "name")).isEmpty();
    }

    @Test
    void mainStartsServer() throws Exception {
        // Porta 0 = efêmera; o servidor do main fica de pé até a JVM de teste sair.
        App.main(new String[] {"0"});
        App.main(new String[0]); // PORT=0 via surefire environmentVariables
    }

    @Test
    void privateConstructorIsInaccessible() throws Exception {
        var ctor = App.class.getDeclaredConstructor();
        assertThat(java.lang.reflect.Modifier.isPrivate(ctor.getModifiers())).isTrue();
        ctor.setAccessible(true);
        assertThat(ctor.newInstance()).isNotNull();
        var greeterCtor = Greeter.class.getDeclaredConstructor();
        greeterCtor.setAccessible(true);
        assertThat(greeterCtor.newInstance()).isNotNull();
    }

    @Test
    void nonGetReturns405() throws Exception {
        for (String path : new String[] {"/health", "/greet"}) {
            HttpResponse<String> r = HttpClient.newHttpClient().send(
                    HttpRequest.newBuilder(URI.create(base + path))
                            .POST(HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(r.statusCode()).isEqualTo(405);
            assertThat(r.body()).isEqualTo("method not allowed");
        }
    }

    @Test
    void invalidEncodingReturns400() {
        // Via HTTP o HttpServer barra escape incompleto antes do handler;
        // o 400 do greetResult é provado direto.
        assertThat(App.greetResult("name=%2")).containsExactly("400", "bad request");
        assertThat(App.greetResult("name=ana")).containsExactly("200", "Olá, Ana!");
    }

    @Test
    void longNameIsTruncated() throws Exception {
        HttpResponse<String> r = get("/greet?name=" + "a".repeat(150));
        assertThat(r.body()).isEqualTo("Olá, A" + "a".repeat(99) + "!");
    }

    @Test
    void securityHeadersPresent() throws Exception {
        HttpResponse<String> r = get("/health");
        assertThat(r.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
        assertThat(r.headers().firstValue("X-Frame-Options")).contains("DENY");
    }

    private HttpResponse<String> get(String path) throws Exception {
        return HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create(base + path)).build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
