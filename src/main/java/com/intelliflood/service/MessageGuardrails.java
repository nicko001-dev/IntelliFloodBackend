package com.intelliflood.service;

import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MessageGuardrails {

    public static final int SMS_LIMIT = 160;
    public static final int ONPC_LIMIT = 500;

    private static final String GSM7 =
            "@£$¥èéùìòÇ\nØø\rÅåΔ_ΦΓΛΩΠΨΣΘΞÆæßÉ !\"#¤%&'()*+,-./0123456789:;<=>?¡"
                    + "ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÑÜ§¿abcdefghijklmnopqrstuvwxyzäöñüà";

    private static final Map<Character, String> TYPO = Map.of(
            '’', "'", '‘', "'", '“', "\"", '”', "\"",
            '–', "-", '—', "-", '…', "...", '\u00a0', " ",
            'œ', "oe", 'Œ', "OE"
    );

    private static final Pattern FORBIDDEN = Pattern.compile(
            "(?iu)(?:^|[^\\p{L}])(?:évacu\\p{L}*|evacu\\p{L}*|quitt\\p{L}*|abandonn\\p{L}*)"
    );
    private static final Pattern NUM_PATTERN = Pattern.compile("\\d+(?:[.,]\\d+)?");

    public record AlertContext(
            String zoneName,
            String commune,
            String pointName,
            String level,
            Double waterLevelPct,
            Double waterHeightCm,
            Double riseRateCmMin,
            Double obstructionPct,
            String obstructionClass,
            boolean blockageDetected
    ) {}

    public record Messages(String habitants, String onpc) {}

    public String toSmsText(String text, int limit) {
        StringBuilder out = new StringBuilder();
        for (char ch : text.toCharArray()) {
            String mapped = TYPO.getOrDefault(ch, String.valueOf(ch));
            for (char c : mapped.toCharArray()) {
                if (GSM7.indexOf(c) >= 0) {
                    out.append(c);
                } else {
                    String norm = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFKD)
                            .replaceAll("\\p{M}", "");
                    boolean ok = !norm.isEmpty() && norm.chars().allMatch(x -> GSM7.indexOf(x) >= 0);
                    out.append(ok ? norm : "?");
                }
            }
        }
        String s = out.toString();
        return s.length() <= limit ? s : s.substring(0, limit - 3).stripTrailing() + "...";
    }

    public Messages fallbackMessages(AlertContext ctx) {
        String pct = ctx.waterLevelPct() != null ? String.valueOf(Math.round(ctx.waterLevelPct())) : null;
        String zone = ctx.zoneName();
        List<String> templates;
        if ("rouge".equals(ctx.level())) {
            templates = List.of(
                    "ALERTE ROUGE inondation - " + zone + " : niveau d'eau critique (" + pct + " %). Eloignez-vous du canal, ne traversez pas les zones inondees. IntelliFlood",
                    "ALERTE ROUGE inondation - " + zone + " : risque de debordement. Eloignez-vous du canal. IntelliFlood"
            );
        } else {
            templates = List.of(
                    "PRE-ALERTE inondation - " + zone + " : l'eau monte dans le canal (" + pct + " %). Restez vigilant et evitez de vous approcher du canal. IntelliFlood",
                    "PRE-ALERTE inondation - " + zone + " : l'eau monte. Restez vigilant. IntelliFlood"
            );
        }
        if (pct == null) {
            templates = templates.stream().map(t -> t.replace(" (null %)", "")).toList();
        }
        String habitants = templates.stream().filter(t -> t.length() <= SMS_LIMIT).findFirst()
                .orElse(("ALERTE inondation - " + zone.substring(0, Math.min(60, zone.length())) + ". Eloignez-vous du canal. IntelliFlood"));
        if (habitants.length() > SMS_LIMIT) habitants = habitants.substring(0, SMS_LIMIT);

        List<String> parts = new ArrayList<>();
        parts.add("[IntelliFlood] " + ("rouge".equals(ctx.level()) ? "ALERTE ROUGE" : "PRE-ALERTE ORANGE")
                + " - " + zone + " (" + ctx.commune() + "), point « " + ctx.pointName() + " ».");
        if (ctx.waterLevelPct() != null) {
            String h = ctx.waterHeightCm() != null ? " (" + fmt(ctx.waterHeightCm(), 1) + " cm)" : "";
            parts.add("Niveau d'eau : " + fmt(ctx.waterLevelPct(), 0) + " % de la hauteur utile" + h + ".");
        }
        if (ctx.riseRateCmMin() != null) {
            parts.add("Évolution : " + fmt(ctx.riseRateCmMin(), 1) + " cm/min.");
        }
        if (ctx.obstructionClass() != null) {
            String o = ctx.obstructionPct() != null ? " (" + fmt(ctx.obstructionPct(), 0) + " %)" : "";
            parts.add("Obstruction : " + ctx.obstructionClass() + o + ".");
        }
        if (ctx.blockageDetected()) {
            parts.add("Blocage amont/aval détecté.");
        }
        String onpc = String.join(" ", parts);
        if (onpc.length() > ONPC_LIMIT) onpc = onpc.substring(0, ONPC_LIMIT);
        return new Messages(habitants, onpc);
    }

    public String validateAiOutput(AlertContext ctx, String habitants, String onpc) {
        if (habitants == null || onpc == null || habitants.isBlank() || onpc.isBlank()) {
            return "messages vides ou mal formés";
        }
        if (habitants.length() > SMS_LIMIT) {
            return "message habitants trop long (" + habitants.length() + " > " + SMS_LIMIT + ")";
        }
        if (onpc.length() > ONPC_LIMIT) {
            return "message ONPC trop long (" + onpc.length() + " > " + ONPC_LIMIT + ")";
        }
        if (FORBIDDEN.matcher(habitants).find()) return "ordre d'évacuation ou consigne interdite dans le message habitants";
        if (FORBIDDEN.matcher(onpc).find()) return "ordre d'évacuation ou consigne interdite dans le message onpc";

        Set<Double> allowed = allowedNumbers(ctx);
        for (Map.Entry<String, String> entry : Map.of("habitants", habitants, "onpc", onpc).entrySet()) {
            Matcher m = NUM_PATTERN.matcher(entry.getValue());
            while (m.find()) {
                double val = Double.parseDouble(m.group().replace(',', '.'));
                boolean ok = allowed.stream().anyMatch(a -> Math.abs(val - a) < 0.051);
                if (!ok) {
                    return "chiffre non fourni dans les données (" + m.group() + ") dans le message " + entry.getKey();
                }
            }
        }
        return null;
    }

    private Set<Double> allowedNumbers(AlertContext ctx) {
        Set<Double> allowed = new HashSet<>();
        for (Double v : Arrays.asList(ctx.waterLevelPct(), ctx.waterHeightCm(), ctx.riseRateCmMin(), ctx.obstructionPct())) {
            if (v != null) {
                allowed.add((double) Math.round(v));
                allowed.add(Math.round(v * 10.0) / 10.0);
                allowed.add(Math.round(v * 100.0) / 100.0);
                allowed.add((double) Math.abs(v.intValue()));
                allowed.add(Math.abs(Math.round(v * 10.0) / 10.0));
            }
        }
        for (String text : List.of(ctx.zoneName(), ctx.commune(), ctx.pointName())) {
            Matcher m = NUM_PATTERN.matcher(text);
            while (m.find()) {
                allowed.add(Double.parseDouble(m.group().replace(',', '.')));
            }
        }
        return allowed;
    }

    private static String fmt(double x, int decimals) {
        String s = String.format(Locale.US, "%." + decimals + "f", x);
        if (s.contains(".")) s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s;
    }
}
