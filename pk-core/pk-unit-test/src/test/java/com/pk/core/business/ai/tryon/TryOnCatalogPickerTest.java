package com.pk.core.business.ai.tryon;

import com.pk.core.business.ai.AiCandidate;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TryOnCatalogPickerTest {

    private static AiCandidate product(long id, String name, String category) {
        return new AiCandidate(id, 1L, category, name, "slug-" + id, null, null, null,
                id, "SKU-" + id, BigDecimal.valueOf(100_000), 5, null);
    }

    @Test
    void matchingRegionsKeepsAllRingsWithoutHardCap() {
        List<AiCandidate> catalog = List.of(
                product(1, "Dây chuyền Hoa", "Dây chuyền"),
                product(2, "Nhẫn bạc Orbit", "Nhẫn"),
                product(3, "Bông tai Sao", "Hoa tai"),
                product(4, "Nhẫn Polaris", "Nhẫn"),
                product(5, "Lắc tay Basic", "Lắc tay"));

        List<AiCandidate> rings = TryOnCatalogPicker.matchingRegions(catalog, List.of(TryOnBodyRegion.FINGER));

        // finger keywords: nhẫn/ring/charm — không gồm lắc thuần.
        assertEquals(2, rings.size());
        assertTrue(rings.stream().allMatch(c -> c.name().toLowerCase().contains("nhẫn")
                || c.categoryName().toLowerCase().contains("nhẫn")));
    }

    @Test
    void pickReturnsOneRingForFingerWhenMaxIsOne() {
        List<AiCandidate> rings = List.of(
                product(10, "Nhẫn A", "Nhẫn"),
                product(11, "Nhẫn B", "Nhẫn"),
                product(12, "Nhẫn C", "Nhẫn"));

        List<TryOnCatalogPicker.Picked> picks = TryOnCatalogPicker.pick(
                rings, List.of(TryOnBodyRegion.FINGER), List.of("minimal"), 1);

        assertEquals(1, picks.size());
        assertEquals(TryOnBodyRegion.FINGER, picks.get(0).region());
        assertTrue(picks.get(0).product().name().startsWith("Nhẫn"));
    }

    @Test
    void pickByIdsKeepsAdvisedOrderAndSkipsUnknown() {
        List<AiCandidate> rings = List.of(
                product(10, "Nhẫn A", "Nhẫn"),
                product(11, "Nhẫn B", "Nhẫn"),
                product(12, "Nhẫn C", "Nhẫn"));

        List<TryOnCatalogPicker.Picked> picks = TryOnCatalogPicker.pickByIds(
                rings, List.of(12L, 99L, 10L), List.of(TryOnBodyRegion.FINGER), List.of("minimal"), 2);

        assertEquals(2, picks.size());
        assertEquals(12L, picks.get(0).product().productId());
        assertEquals(10L, picks.get(1).product().productId());
    }
}
