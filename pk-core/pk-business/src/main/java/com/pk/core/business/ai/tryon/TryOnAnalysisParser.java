package com.pk.core.business.ai.tryon;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Parse JSON analyze / product-pick (tách để unit test không cần Spring). */
public final class TryOnAnalysisParser {

    private static final Set<String> AUDIENCES = Set.of(
            TryOnAnalysis.AUDIENCE_FEMININE,
            TryOnAnalysis.AUDIENCE_MASCULINE,
            TryOnAnalysis.AUDIENCE_NEUTRAL,
            TryOnAnalysis.AUDIENCE_UNKNOWN);

    private TryOnAnalysisParser() {
    }

    public static TryOnAnalysis parseAnalysis(ObjectMapper mapper, String text) {
        try {
            if (text == null || text.isBlank()) {
                return TryOnAnalysis.rejected("AI không trả kết quả phân tích");
            }
            JsonNode root = mapper.readTree(unwrap(text));
            List<String> regions = readStringList(root.get("regions"));
            List<String> styles = readStringList(root.get("styles"));
            String reject = textOrNull(root.get("rejectReason"));
            String audience = normalizeAudience(textOrNull(root.get("audienceHint")));
            String note = textOrNull(root.get("handOrBodyNote"));
            List<String> cleanRegions = regions.stream().filter(TryOnBodyRegion::supported).distinct().toList();
            List<String> cleanStyles = styles.isEmpty() ? TryOnBodyRegion.STYLES : styles.stream()
                    .map(s -> s.toLowerCase(Locale.ROOT))
                    .filter(TryOnBodyRegion.STYLES::contains)
                    .distinct()
                    .toList();
            if (cleanRegions.isEmpty()) {
                String reason = reject == null || reject.isBlank()
                        ? "Không nhận diện được bộ phận đeo trang sức trên ảnh"
                        : reject;
                return new TryOnAnalysis(List.of(), cleanStyles, audience, note, reason);
            }
            return new TryOnAnalysis(
                    cleanRegions,
                    cleanStyles.isEmpty() ? TryOnBodyRegion.STYLES : cleanStyles,
                    audience,
                    note,
                    null);
        } catch (Exception ex) {
            return TryOnAnalysis.rejected("Không đọc được kết quả phân tích ảnh");
        }
    }

    public static List<Long> parseProductIds(ObjectMapper mapper, String text, int max) {
        try {
            if (text == null || text.isBlank()) {
                return List.of();
            }
            JsonNode root = mapper.readTree(unwrap(text));
            JsonNode ids = root.get("productIds");
            if (ids == null || !ids.isArray()) {
                return List.of();
            }
            List<Long> out = new ArrayList<>();
            for (JsonNode item : ids) {
                if (out.size() >= Math.max(1, max)) {
                    break;
                }
                Long id = readLong(item);
                if (id != null && !out.contains(id)) {
                    out.add(id);
                }
            }
            return out;
        } catch (Exception ex) {
            return List.of();
        }
    }

    static String normalizeAudience(String raw) {
        if (raw == null || raw.isBlank()) {
            return TryOnAnalysis.AUDIENCE_UNKNOWN;
        }
        String key = raw.trim().toLowerCase(Locale.ROOT);
        return AUDIENCES.contains(key) ? key : TryOnAnalysis.AUDIENCE_UNKNOWN;
    }

    static String unwrap(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int start = trimmed.indexOf('{');
            int end = trimmed.lastIndexOf('}');
            if (start >= 0 && end > start) {
                return trimmed.substring(start, end + 1);
            }
        }
        return trimmed;
    }

    private static List<String> readStringList(JsonNode node) {
        if (node == null || !node.isArray()) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (JsonNode item : node) {
            if (item != null && item.isTextual() && !item.asText().isBlank()) {
                values.add(item.asText().trim().toLowerCase(Locale.ROOT));
            }
        }
        return values;
    }

    private static String textOrNull(JsonNode node) {
        if (node == null || node.isNull() || !node.isTextual()) {
            return null;
        }
        String value = node.asText();
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static Long readLong(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isNumber()) {
            return node.longValue();
        }
        if (node.isTextual()) {
            try {
                return Long.parseLong(node.asText().trim());
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }
}
