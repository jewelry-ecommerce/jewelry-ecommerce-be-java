package com.pk.core.test.business;

import com.pk.core.business.shipping.LocationCodeCodec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LocationCodeCodecTest {

    @Test
    void encodesAndParsesProvinceWardCodes() {
        assertEquals("202:1003580", LocationCodeCodec.encode(202L, 1_003_580L));
        assertEquals(202L, LocationCodeCodec.provinceCode("202:1003580"));
        assertEquals(1_003_580L, LocationCodeCodec.wardCode("202:1003580"));
        assertNull(LocationCodeCodec.wardCode("free-text"));
        assertEquals("", LocationCodeCodec.encode(null, 1L));
    }
}
