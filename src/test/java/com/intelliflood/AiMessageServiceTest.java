package com.intelliflood;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.intelliflood.config.IntelliFloodProperties;
import com.intelliflood.service.AiMessageService;
import com.intelliflood.service.MessageGuardrails;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class AiMessageServiceTest {

    private final MessageGuardrails guardrails = new MessageGuardrails();
    private final ObjectMapper mapper = new ObjectMapper();

    private MessageGuardrails.AlertContext ctx() {
        return new MessageGuardrails.AlertContext(
                "Riviera", "Cocody", "Canal Riviera", "rouge",
                85.0, 85.0, 3.2, 60.0, "forte", false
        );
    }

    private IntelliFloodProperties geminiProps(String baseUrl, String apiKey) {
        IntelliFloodProperties p = new IntelliFloodProperties();
        p.getAi().setProvider("gemini");
        p.getAi().setApiKey(apiKey);
        p.getAi().setModel("gemini-2.5-flash-lite");
        p.getAi().setGeminiBaseUrl(baseUrl);
        p.getAi().setTimeoutSeconds(3.0);
        return p;
    }

    @Test
    void geminiSuccessUsesIaMessagesAndSendsApiKeyHeader() throws Exception {
        AtomicReference<String> seenKey = new AtomicReference<>();
        AtomicReference<String> seenPath = new AtomicReference<>();
        String payload = """
                {"candidates":[{"content":{"parts":[{"text":"{\\"habitants\\":\\"ALERTE ROUGE Riviera : eau a 85 %. Eloignez-vous du canal.\\",\\"onpc\\":\\"Alerte rouge Riviera (Cocody), Canal Riviera : eau 85 %, montee 3.2 cm/min, obstruction forte (60 %).\\"}"}]}}]}""";

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", ex -> {
            seenKey.set(ex.getRequestHeaders().getFirst("x-goog-api-key"));
            seenPath.set(ex.getRequestURI().getPath());
            byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            var ai = new AiMessageService(geminiProps(baseUrl, "test-gemini-key"), guardrails, mapper);
            var res = ai.generateMessages(ctx());
            assertEquals("ia", res.source());
            assertNull(res.error());
            assertEquals("test-gemini-key", seenKey.get());
            assertEquals("/models/gemini-2.5-flash-lite:generateContent", seenPath.get());
            assertTrue(res.messages().habitants().contains("85 %"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void geminiHallucinationFallsBackSafely() throws Exception {
        String payload = """
                {"candidates":[{"content":{"parts":[{"text":"{\\"habitants\\":\\"ALERTE ROUGE Riviera : eau a 99 %.\\",\\"onpc\\":\\"ONPC Riviera 85 %.\\"}"}]}}]}""";

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", ex -> {
            byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            var ai = new AiMessageService(geminiProps(baseUrl, "test-gemini-key"), guardrails, mapper);
            var res = ai.generateMessages(ctx());
            assertEquals("fallback", res.source());
            assertNotNull(res.error());
            assertTrue(res.error().contains("sortie rejetée"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void geminiMissingKeyOrHttpErrorFallsBackGracefully() throws Exception {
        var missingKeyAi = new AiMessageService(geminiProps("http://127.0.0.1:1", ""), guardrails, mapper);
        var missingRes = missingKeyAi.generateMessages(ctx());
        assertEquals("fallback", missingRes.source());
        assertEquals("IA non configurée", missingRes.error());

        AtomicInteger calls = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", ex -> {
            calls.incrementAndGet();
            byte[] bytes = "{\"error\":{\"code\":500}}".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(500, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            var ai = new AiMessageService(geminiProps(baseUrl, "test-gemini-key"), guardrails, mapper);
            var errRes = ai.generateMessages(ctx());
            assertEquals(1, calls.get());
            assertEquals("fallback", errRes.source());
            assertNotNull(errRes.error());
        } finally {
            server.stop(0);
        }
    }
}
