package com.pk.core.business.service.impl;

import com.pk.core.common.exception.BusinessException;
import com.pk.core.model.entity.PromoVoucherCodeEntity;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PromoVoucherApplyWindowTest {

    private static Date at(String iso) {
        return Date.from(Instant.parse(iso));
    }

    @Test
    void preferUsageFallsBackToIssuance() {
        Date usage = at("2026-12-01T00:00:00Z");
        Date issuance = at("2026-11-01T00:00:00Z");
        assertSame(usage, PromoVoucherApplyWindow.preferUsage(usage, issuance));
        assertSame(issuance, PromoVoucherApplyWindow.preferUsage(null, issuance));
        assertNull(PromoVoucherApplyWindow.preferUsage(null, null));
    }

    @Test
    void applyFromBodyUsesUsageAndSyncsIssuance() {
        PromoVoucherCodeEntity voucher = new PromoVoucherCodeEntity();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("usageStartsAt", "2026-12-01T00:00:00Z");
        body.put("usageEndsAt", "2026-12-31T23:59:59Z");

        PromoVoucherApplyWindow.applyFromBody(voucher, body);

        assertEquals(at("2026-12-01T00:00:00Z"), voucher.getUsageStartsAt());
        assertEquals(at("2026-12-31T23:59:59Z"), voucher.getUsageEndsAt());
        assertEquals(voucher.getUsageStartsAt(), voucher.getIssuanceStartsAt());
        assertEquals(voucher.getUsageEndsAt(), voucher.getIssuanceEndsAt());
    }

    @Test
    void applyFromBodyAcceptsLegacyIssuanceKeys() {
        PromoVoucherCodeEntity voucher = new PromoVoucherCodeEntity();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("issuanceStartsAt", "2026-12-05T08:00:00Z");
        body.put("issuanceEndsAt", "2026-12-20T08:00:00Z");

        PromoVoucherApplyWindow.applyFromBody(voucher, body);

        assertEquals(at("2026-12-05T08:00:00Z"), voucher.getUsageStartsAt());
        assertEquals(at("2026-12-20T08:00:00Z"), voucher.getUsageEndsAt());
        assertEquals(voucher.getUsageStartsAt(), voucher.getIssuanceStartsAt());
        assertEquals(voucher.getUsageEndsAt(), voucher.getIssuanceEndsAt());
    }

    @Test
    void applyFromBodyPrefersUsageWhenBothPresent() {
        PromoVoucherCodeEntity voucher = new PromoVoucherCodeEntity();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("usageStartsAt", "2026-12-10T00:00:00Z");
        body.put("issuanceStartsAt", "2026-12-01T00:00:00Z");
        body.put("usageEndsAt", "2026-12-15T00:00:00Z");
        body.put("issuanceEndsAt", "2026-12-02T00:00:00Z");

        PromoVoucherApplyWindow.applyFromBody(voucher, body);

        assertEquals(at("2026-12-10T00:00:00Z"), voucher.getIssuanceStartsAt());
        assertEquals(at("2026-12-15T00:00:00Z"), voucher.getIssuanceEndsAt());
    }

    @Test
    void applyFromBodyRejectsEndBeforeStart() {
        PromoVoucherCodeEntity voucher = new PromoVoucherCodeEntity();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("usageStartsAt", "2026-12-31T00:00:00Z");
        body.put("usageEndsAt", "2026-12-01T00:00:00Z");

        BusinessException ex = assertThrows(BusinessException.class, () -> PromoVoucherApplyWindow.applyFromBody(voucher, body));
        assertTrue(ex.getMessage().contains("Thời gian kết thúc"));
    }
}
