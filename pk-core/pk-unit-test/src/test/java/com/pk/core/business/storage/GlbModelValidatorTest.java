package com.pk.core.business.storage;

import com.pk.core.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GlbModelValidatorTest {

    private final GlbModelValidator validator = new GlbModelValidator(1_048_576L);

    @Test
    void acceptsBinaryGlb() {
        byte[] body = new byte[]{'g', 'l', 'T', 'F', 2, 0, 0, 0};
        MockMultipartFile file = new MockMultipartFile("file", "ring.glb", "model/gltf-binary", body);
        assertDoesNotThrow(() -> validator.validate(file));
    }

    @Test
    void rejectsNonGlbExtension() {
        byte[] body = new byte[]{'g', 'l', 'T', 'F'};
        MockMultipartFile file = new MockMultipartFile("file", "ring.bin", "application/octet-stream", body);
        assertThrows(BusinessException.class, () -> validator.validate(file));
    }

    @Test
    void rejectsWrongMagic() {
        byte[] body = new byte[]{'P', 'K', 3, 4};
        MockMultipartFile file = new MockMultipartFile("file", "ring.glb", "model/gltf-binary", body);
        assertThrows(BusinessException.class, () -> validator.validate(file));
    }
}
