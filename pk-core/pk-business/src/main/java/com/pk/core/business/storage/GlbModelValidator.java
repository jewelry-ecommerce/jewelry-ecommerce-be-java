package com.pk.core.business.storage;

import com.pk.core.common.exception.BusinessException;
import com.pk.core.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/** Kiểm tra file .glb (binary glTF) trước khi gắn model3dUrl. */
@Component
public class GlbModelValidator {

    private static final byte[] GLB_MAGIC = new byte[]{'g', 'l', 'T', 'F'};
    private final long maxBytes;

    public GlbModelValidator(@Value("${app.upload.max-bytes:10485760}") long maxBytes) {
        this.maxBytes = maxBytes;
    }

    public void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw invalid("Chưa chọn file GLB (field `file`)");
        }
        if (file.getSize() > maxBytes) {
            throw invalid("File GLB quá lớn (tối đa " + maxBytes / 1024 / 1024 + "MB)");
        }
        String name = UploadMediaValidator.originalName(file);
        if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".glb")) {
            throw invalid("Chỉ chấp nhận file .glb");
        }
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(GLB_MAGIC.length);
            if (!startsWithGlbMagic(header)) {
                throw invalid("Nội dung không phải binary glTF (.glb)");
            }
        } catch (IOException failure) {
            throw invalid("Không đọc được file GLB");
        }
    }

    private static boolean startsWithGlbMagic(byte[] header) {
        if (header == null || header.length < GLB_MAGIC.length) {
            return false;
        }
        for (int i = 0; i < GLB_MAGIC.length; i++) {
            if (header[i] != GLB_MAGIC[i]) {
                return false;
            }
        }
        return true;
    }

    private static BusinessException invalid(String message) {
        return BusinessException.badRequest(ErrorCode.VALIDATION_FAILED, message);
    }
}
