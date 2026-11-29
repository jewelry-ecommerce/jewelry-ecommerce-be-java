package com.pk.core.business.shipping;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Parse master-data GHN v3 → shape FE ({@code code}, {@code name}). */
public final class GhnMasterDataParser {

    private GhnMasterDataParser() {
    }

    public static List<Map<String, Object>> provinces(JsonNode data, String search) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (JsonNode row : rows(data)) {
            // GHN v3 Get Province (New): canonical id = `_id` (vd HCM = 1000001).
            Long code = firstLong(row, "_id", "ProvinceID", "ProvinceId", "province_id", "Province_ID", "id");
            String name = firstText(row, "name", "ProvinceName", "Name", "province_name");
            if (code == null || code <= 0 || name == null || name.isBlank()) {
                continue;
            }
            if (!matches(name, search)) {
                continue;
            }
            out.add(locationItem(code, name.trim()));
        }
        return out;
    }

    public static List<Map<String, Object>> wards(JsonNode data, String search) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (JsonNode row : rows(data)) {
            // GHN v3 Get Ward (New): canonical id = `_id`, name = `name`.
            Long code = firstLong(row, "_id", "WardCode", "ward_code", "WardID", "ward_id", "Code", "code", "id");
            String name = firstText(row, "name", "WardName", "Name", "ward_name");
            if (code == null || code <= 0 || name == null || name.isBlank()) {
                continue;
            }
            if (!matches(name, search)) {
                continue;
            }
            out.add(locationItem(code, name.trim()));
        }
        return out;
    }

    public static Map<String, Object> page(List<Map<String, Object>> list) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("list", list);
        out.put("total", list.size());
        return out;
    }

    private static Map<String, Object> locationItem(long code, String name) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", String.valueOf(code));
        item.put("code", code);
        item.put("name", name);
        item.put("codename", slug(name));
        item.put("divisionType", name.toLowerCase(Locale.ROOT).contains("thành phố") ? "thanh-pho" : "tinh");
        item.put("phoneCode", 0);
        item.put("priority", 0);
        return item;
    }

    private static Iterable<JsonNode> rows(JsonNode data) {
        JsonNode cur = data;
        for (int i = 0; i < 6 && cur != null && !cur.isMissingNode(); i++) {
            if (cur.isArray()) {
                return cur;
            }
            JsonNode next = firstPresent(cur, "data", "Data", "provinces", "Provinces", "wards", "Wards", "items", "Items");
            if (next == null || next.isMissingNode() || next.isNull()) {
                break;
            }
            cur = next;
        }
        return List.of();
    }

    private static boolean matches(String name, String search) {
        if (search == null || search.isBlank()) {
            return true;
        }
        return name.toLowerCase(Locale.ROOT).contains(search.trim().toLowerCase(Locale.ROOT));
    }

    private static String slug(String name) {
        String base = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return base.isBlank() ? "unknown" : base;
    }

    private static Long firstLong(JsonNode row, String... keys) {
        for (String key : keys) {
            JsonNode node = row.get(key);
            if (node == null || node.isNull()) {
                continue;
            }
            if (node.isNumber()) {
                return node.asLong();
            }
            if (node.isTextual()) {
                String text = node.asText().trim();
                if (text.matches("-?\\d+")) {
                    return Long.parseLong(text);
                }
            }
        }
        return null;
    }

    private static String firstText(JsonNode row, String... keys) {
        for (String key : keys) {
            JsonNode node = row.get(key);
            if (node != null && node.isTextual() && !node.asText().isBlank()) {
                return node.asText();
            }
            if (node != null && !node.isNull() && !node.isMissingNode()) {
                return node.asText();
            }
        }
        return null;
    }

    private static JsonNode firstPresent(JsonNode row, String... keys) {
        for (String key : keys) {
            JsonNode node = row.get(key);
            if (node != null && !node.isNull() && !node.isMissingNode()) {
                return node;
            }
        }
        return null;
    }
}
