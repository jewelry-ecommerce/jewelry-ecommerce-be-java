package com.pk.core.business.shipping;

/**
 * Lưu mã tỉnh/phường GHN v3 vào cột {@code district} (không migration): {@code {provinceCode}:{wardCode}}.
 */
public final class LocationCodeCodec {

    private LocationCodeCodec() {
    }

    public static String encode(Long provinceCode, Long wardCode) {
        if (provinceCode == null || wardCode == null || provinceCode <= 0 || wardCode <= 0) {
            return "";
        }
        return provinceCode + ":" + wardCode;
    }

    public static Long provinceCode(String district) {
        return part(district, 0);
    }

    public static Long wardCode(String district) {
        return part(district, 1);
    }

    private static Long part(String district, int index) {
        if (district == null || district.isBlank() || !district.contains(":")) {
            return null;
        }
        String[] parts = district.trim().split(":", 2);
        if (parts.length <= index) {
            return null;
        }
        try {
            long value = Long.parseLong(parts[index].trim());
            return value > 0 ? value : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
