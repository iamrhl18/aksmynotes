package com.rahul.askmynotes;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.server.context.WebServerApplicationContext;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

/** Exercises the real HTTP API and local embeddings. Only the remote chat provider is simulated. */
@EnabledIfEnvironmentVariable(named = "RUN_MODEL_TEST", matches = "true")
class NotesFlowTest {
    private final HttpClient client = HttpClient.newHttpClient();
    private String base;

    @Test
    void storeSearchAndAsk() throws Exception {
        var calls = new AtomicInteger();
        var prompt = new AtomicReference<String>();
        var stub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        stub.createContext("/v1/chat/completions", exchange -> {
            calls.incrementAndGet();
            prompt.set(new String(exchange.getRequestBody().readAllBytes(), UTF_8));
            byte[] body = """
                    {"id":"chatcmpl-test","object":"chat.completion","created":1700000000,
                     "model":"test","choices":[{"index":0,"finish_reason":"stop",
                     "message":{"role":"assistant","content":"Rahul Kumar"}}],
                     "usage":{"prompt_tokens":32,"completion_tokens":2,"total_tokens":34}}
                    """.getBytes(UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (var out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        stub.start();
        try (var app = SpringApplication.run(AskMyNotesApplication.class,
                "--server.port=0", "--spring.ai.openai.api-key=test-only",
                "--spring.ai.openai.base-url=http://127.0.0.1:" + stub.getAddress().getPort() + "/v1")) {
            int port = ((WebServerApplicationContext) app).getWebServer().getPort();
            base = "http://127.0.0.1:" + port + "/api";
            String question = "Who built CareerConnect?";
            assertTrue(post("/ask", "text/plain", question).contains(ChatService.MISSING));
            assertEquals(0, calls.get());

            String file = Files.readString(Path.of("examples/java.txt"));
            String multipart = "--notes\r\nContent-Disposition: form-data; name=\"file\"; filename=\"java.txt\"\r\n"
                    + "Content-Type: text/plain\r\n\r\n" + file + "\r\n--notes--\r\n";
            assertTrue(post("/documents/store", "multipart/form-data; boundary=notes", multipart)
                    .contains("indexedChunks"));
            String hits = send(HttpRequest.newBuilder(URI.create(base
                    + "/documents/search?question=Who%20built%20CareerConnect%3F")).GET().build());
            assertTrue(hits.contains("Rahul Kumar"), hits);
            assertEquals(0, calls.get());

            String answer = post("/ask", "text/plain", question);
            assertEquals(1, calls.get());
            assertTrue(prompt.get().contains("Rahul Kumar built CareerConnect"));
            assertTrue(answer.contains("Rahul Kumar") && answer.contains("java.txt"), answer);
        } finally {
            stub.stop(0);
        }
    }

    private String post(String path, String type, String body) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(base + path)).header("Content-Type", type)
                .POST(HttpRequest.BodyPublishers.ofString(body)).build());
    }

    private String send(HttpRequest request) throws Exception {
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), response.body());
        return response.body();
    }
}
