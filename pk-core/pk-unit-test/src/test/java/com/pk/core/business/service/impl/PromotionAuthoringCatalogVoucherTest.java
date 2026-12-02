package com.pk.core.business.service.impl;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PromotionAuthoringCatalogVoucherTest {

    @Test
    @SuppressWarnings("unchecked")
    void voucherCollectionSchemaExposesSingleApplyWindow() {
        Map<String, Object> schema = PromotionAuthoringCatalog.voucherCollectionSchema();
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");

        assertEquals(Set.of("imageUrl", "usageStartsAt", "usageEndsAt"), properties.keySet());
        assertFalse(properties.containsKey("issuanceStartsAt"));
        assertFalse(properties.containsKey("issuanceEndsAt"));

        Map<String, Object> start = (Map<String, Object>) properties.get("usageStartsAt");
        Map<String, Object> end = (Map<String, Object>) properties.get("usageEndsAt");
        assertEquals("Bắt đầu áp dụng", start.get("title"));
        assertEquals("Kết thúc áp dụng", end.get("title"));
        assertEquals("date-time", start.get("format"));
        assertEquals("date-time", end.get("format"));
    }

    @Test
    void voucherCollectionUiSchemaKeepsImageUploadWidget() {
        Map<String, Object> ui = PromotionAuthoringCatalog.voucherCollectionUiSchema();
        assertTrue(ui.containsKey("imageUrl"));
        @SuppressWarnings("unchecked")
        Map<String, Object> image = (Map<String, Object>) ui.get("imageUrl");
        assertEquals("image-upload", image.get("widget"));
    }
}
