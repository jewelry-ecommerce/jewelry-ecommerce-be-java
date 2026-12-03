package com.pk.core.business.ai.tryon;

import java.util.List;

/**
 * Kết quả vision: vùng đeo + traits người (để NV tư vấn chọn SP hợp từng người).
 * {@code audienceHint}: feminine | masculine | neutral | unknown
 */
public record TryOnAnalysis(
        List<String> regions,
        List<String> styles,
        String audienceHint,
        String handOrBodyNote,
        String rejectReason
) {
    public static final String AUDIENCE_FEMININE = "feminine";
    public static final String AUDIENCE_MASCULINE = "masculine";
    public static final String AUDIENCE_NEUTRAL = "neutral";
    public static final String AUDIENCE_UNKNOWN = "unknown";

    public static TryOnAnalysis rejected(String reason) {
        return new TryOnAnalysis(List.of(), List.of(), AUDIENCE_UNKNOWN, null, reason);
    }

    public boolean usable() {
        return rejectReason == null
                && regions != null
                && regions.stream().anyMatch(TryOnBodyRegion::supported);
    }

    public String audienceOrUnknown() {
        return audienceHint == null || audienceHint.isBlank() ? AUDIENCE_UNKNOWN : audienceHint;
    }
}
