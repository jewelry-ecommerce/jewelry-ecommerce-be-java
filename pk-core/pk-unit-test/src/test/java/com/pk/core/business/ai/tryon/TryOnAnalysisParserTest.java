package com.pk.core.business.ai.tryon;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TryOnAnalysisParserTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void parseAnalysisReadsAudienceAndHandNote() {
        String json = """
                {"regions":["finger"],"styles":["minimal"],"audienceHint":"feminine",
                "handOrBodyNote":"Bàn tay nữ, ngón mảnh","rejectReason":null}
                """;
        TryOnAnalysis analysis = TryOnAnalysisParser.parseAnalysis(mapper, json);
        assertTrue(analysis.usable());
        assertEquals(List.of("finger"), analysis.regions());
        assertEquals(TryOnAnalysis.AUDIENCE_FEMININE, analysis.audienceHint());
        assertEquals("Bàn tay nữ, ngón mảnh", analysis.handOrBodyNote());
        assertNull(analysis.rejectReason());
    }

    @Test
    void parseAnalysisNormalizesUnknownAudience() {
        String json = "{\"regions\":[\"finger\"],\"styles\":[\"everyday\"],\"audienceHint\":\"boyish\"}";
        TryOnAnalysis analysis = TryOnAnalysisParser.parseAnalysis(mapper, json);
        assertEquals(TryOnAnalysis.AUDIENCE_UNKNOWN, analysis.audienceHint());
    }

    @Test
    void parseAnalysisRejectsWhenNoRegion() {
        String json = "{\"regions\":[],\"styles\":[],\"audienceHint\":\"masculine\",\"rejectReason\":\"Không thấy tay\"}";
        TryOnAnalysis analysis = TryOnAnalysisParser.parseAnalysis(mapper, json);
        assertTrue(!analysis.usable());
        assertEquals("Không thấy tay", analysis.rejectReason());
    }

    @Test
    void parseProductIdsKeepsOrderAndCap() {
        String json = "{\"productIds\":[10,20,10,30,40]}";
        assertEquals(List.of(10L, 20L), TryOnAnalysisParser.parseProductIds(mapper, json, 2));
    }
}
