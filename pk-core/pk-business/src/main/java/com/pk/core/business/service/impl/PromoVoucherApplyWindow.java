package com.pk.core.business.service.impl;

import com.pk.core.model.entity.PromoVoucherCodeEntity;

import java.util.Date;
import java.util.Map;

/**
 * Đồ án: một cửa sổ áp dụng voucher — usage* là nguồn, issuance* luôn sync cùng giá trị
 * (không tách phát hành / sử dụng như SevaTrading).
 */
final class PromoVoucherApplyWindow {

    private PromoVoucherApplyWindow() {
    }

    /** Ưu tiên usage; fallback issuance cho bản ghi cũ chưa sync. */
    static Date preferUsage(Date usage, Date issuance) {
        return usage != null ? usage : issuance;
    }

    /**
     * Đọc body (ưu tiên usage*), ghi cả usage* và issuance* cùng một cửa sổ.
     * Không đụng field nếu body không gửi start/end tương ứng.
     */
    static void applyFromBody(PromoVoucherCodeEntity voucher, Map<String, Object> body) {
        if (body.containsKey("usageStartsAt") || body.containsKey("issuanceStartsAt")) {
            Object raw = body.containsKey("usageStartsAt") ? body.get("usageStartsAt") : body.get("issuanceStartsAt");
            String field = body.containsKey("usageStartsAt") ? "usageStartsAt" : "issuanceStartsAt";
            Date start = PromoJson.date(raw, field);
            voucher.setUsageStartsAt(start);
            voucher.setIssuanceStartsAt(start);
        }
        if (body.containsKey("usageEndsAt") || body.containsKey("issuanceEndsAt")) {
            Object raw = body.containsKey("usageEndsAt") ? body.get("usageEndsAt") : body.get("issuanceEndsAt");
            String field = body.containsKey("usageEndsAt") ? "usageEndsAt" : "issuanceEndsAt";
            Date end = PromoJson.date(raw, field);
            voucher.setUsageEndsAt(end);
            voucher.setIssuanceEndsAt(end);
        }
        assertValid(voucher.getUsageStartsAt(), voucher.getUsageEndsAt());
    }

    static void assertValid(Date from, Date to) {
        if (from != null && to != null && !to.after(from)) {
            throw PromoJson.invalid("Thời gian kết thúc phải sau thời gian bắt đầu", "usageEndsAt");
        }
    }
}
