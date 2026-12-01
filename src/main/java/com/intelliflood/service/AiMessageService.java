package com.intelliflood.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intelliflood.config.IntelliFloodProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AiMessageService {

    private static final Logger log = LoggerFactory.getLogger(AiMessageService.class);
    private static final Pattern JSON_OBJ = Pattern.compile("\\{.*\\}", Pattern.DOTALL);

    private static final String SYSTEM_PROMPT = """
            Tu es le module de rédaction d'alertes du système IntelliFlood (prévention des inondations, Côte d'Ivoire).
            Le niveau d'alerte est DÉJÀ décidé par le système : tu ne le discutes pas et tu ne le modifies pas.
            Tu rédiges deux messages en français, à partir UNIQUEMENT des données JSON fournies.
            Règles strictes :
            - N'invente aucune information.
            - Utilise uniquement les chiffres fournis.
            - Ne donne JAMAIS d'ordre d'évacuation (pas de « évacuez », « quittez la zone »...) et ne cite aucune autorité.
            - "habitants" : 160 caractères maximum, ton calme et clair.
            - "onpc" : 500 caractères maximum, factuel.
            - Réponds uniquement par un objet JSON valide : {"habitants": "...", "onpc": "..."} sans aucun texte autour.""";

    public record GeneratedMessages(MessageGuardrails.Messages messages, String source, String error) {}

    private final IntelliFloodProperties props;
    private final MessageGuardrails guardrails;
    private final ObjectMapper mapper;

    public AiMessageService(IntelliFloodProperties props, MessageGuardrails guardrails, ObjectMapper mapper) {
        this.props = props;
        this.guardrails = guardrails;
        this.mapper = mapper;
    }

    public GeneratedMessages generateMessages(MessageGuardrails.AlertContext ctx) {
        MessageGuardrails.Messages fallback = guardrails.fallbackMessages(ctx);
        String provider = props.getAi().getProvider();
        if ("none".equalsIgnoreCase(provider) || provider == null || provider.isBlank()) {
            return new GeneratedMessages(fallback, "fallback", null);
        }
        if (("gemini".equalsIgnoreCase(provider) || "anthropic".equalsIgnoreCase(provider))
                && (props.getAi().getApiKey() == null || props.getAi().getApiKey().isBlank())) {
            return new GeneratedMessages(fallback, "fallback", "IA non configurée");
        }

        try {
            Map<String, Object> promptData = new LinkedHashMap<>();
            promptData.put("quartier", ctx.zoneName());
            promptData.put("commune", ctx.commune());
            promptData.put("point", ctx.pointName());
            promptData.put("niveau_alerte", ctx.level());
            promptData.put("niveau_eau_pct", ctx.waterLevelPct());
            promptData.put("hauteur_eau_cm", ctx.waterHeightCm());
            promptData.put("vitesse_montee_cm_par_min", ctx.riseRateCmMin());
            promptData.put("obstruction_pct", ctx.obstructionPct());
            promptData.put("obstruction_classe", ctx.obstructionClass());
            promptData.put("blocage_amont_aval", ctx.blockageDetected());

            String userJson = mapper.writeValueAsString(promptData);
            String raw = callProvider(provider, userJson);

            Matcher m = JSON_OBJ.matcher(raw);
            if (!m.find()) {
                return new GeneratedMessages(fallback, "fallback", "sortie rejetée : aucun objet JSON");
            }
            JsonNode node = mapper.readTree(m.group(0));
            String habitants = node.path("habitants").asText(null);
            String onpc = node.path("onpc").asText(null);
            String problem = guardrails.validateAiOutput(ctx, habitants, onpc);
            if (problem != null) {
                log.warn("Sortie IA rejetée ({}) — message prédéfini utilisé", problem);
                return new GeneratedMessages(fallback, "fallback", "sortie rejetée : " + problem);
            }
            return new GeneratedMessages(new MessageGuardrails.Messages(habitants.trim(), onpc.trim()), "ia", null);
        } catch (Exception ex) {
            log.warn("IA indisponible ({}) — message prédéfini utilisé", ex.getMessage());
            String err = ex.getClass().getSimpleName() + ": " + ex.getMessage();
            return new GeneratedMessages(fallback, "fallback", err.substring(0, Math.min(300, err.length())));
        }
    }

    private String callProvider(String provider, String userJson) throws Exception {
        SimpleClientHttpRequestFactory rf = new SimpleClientHttpRequestFactory();
        int ms = (int) (props.getAi().getTimeoutSeconds() * 1000);
        rf.setConnectTimeout(Duration.ofMillis(ms));
        rf.setReadTimeout(Duration.ofMillis(ms));
        RestClient client = RestClient.builder().requestFactory(rf).build();

        if ("gemini".equalsIgnoreCase(provider)) {
            String base = props.getAi().getGeminiBaseUrl().replaceAll("/+$", "");
            Map<String, Object> body = Map.of(
                    "system_instruction", Map.of("parts", List.of(Map.of("text", SYSTEM_PROMPT))),
                    "contents", List.of(Map.of(
                            "role", "user",
                            "parts", List.of(Map.of("text", userJson))
                    )),
                    "generationConfig", Map.of(
                            "temperature", 0.2,
                            "maxOutputTokens", 500,
                            "responseMimeType", "application/json"
                    )
            );
            String resp = client.post()
                    .uri(base + "/models/" + props.getAi().getModel() + ":generateContent")
                    .header("x-goog-api-key", props.getAi().getApiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            JsonNode root = mapper.readTree(resp);
            StringBuilder sb = new StringBuilder();
            for (JsonNode part : root.path("candidates").path(0).path("content").path("parts")) {
                sb.append(part.path("text").asText(""));
            }
            return sb.toString();
        }

        if ("anthropic".equalsIgnoreCase(provider)) {
            Map<String, Object> body = Map.of(
                    "model", props.getAi().getModel(),
                    "max_tokens", 500,
                    "temperature", 0.2,
                    "system", SYSTEM_PROMPT,
                    "messages", List.of(Map.of("role", "user", "content", userJson))
            );
            String resp = client.post()
                    .uri("https://api.anthropic.com/v1/messages")
                    .header("x-api-key", props.getAi().getApiKey())
                    .header("anthropic-version", "2023-06-01")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            JsonNode root = mapper.readTree(resp);
            StringBuilder sb = new StringBuilder();
            for (JsonNode b : root.path("content")) {
                if ("text".equals(b.path("type").asText())) sb.append(b.path("text").asText(""));
            }
            return sb.toString();
        }

        if (!"openai_compatible".equalsIgnoreCase(provider)) {
            throw new IllegalArgumentException("Fournisseur IA inconnu : " + provider);
        }

        String base = props.getAi().getBaseUrl().replaceAll("/+$", "");
        Map<String, Object> body = Map.of(
                "model", props.getAi().getModel(),
                "temperature", 0.2,
                "max_tokens", 500,
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_PROMPT),
                        Map.of("role", "user", "content", userJson)
                )
        );
        RestClient.RequestBodySpec req = client.post().uri(base + "/chat/completions").contentType(MediaType.APPLICATION_JSON);
        if (props.getAi().getApiKey() != null && !props.getAi().getApiKey().isBlank()) {
            req = req.header("Authorization", "Bearer " + props.getAi().getApiKey());
        }
        String resp = req.body(body).retrieve().body(String.class);
        JsonNode root = mapper.readTree(resp);
        return root.path("choices").path(0).path("message").path("content").asText("");
    }
}
