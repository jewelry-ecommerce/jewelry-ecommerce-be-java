package com.pk.core.business.service.impl;

import com.pk.core.business.service.ImportExportFileStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;

/** File import/export nằm dưới `private/import-export/` của {@link UploadStorage} (không được phục vụ công khai). */
@Service
@RequiredArgsConstructor
public class LocalImportExportFileStore implements ImportExportFileStore {

    private final UploadStorage storage;

    @Override
    public String saveFile(byte[] content, String extension) {
        String ext = extension == null || extension.isBlank() ? "bin" : extension.replace(".", "").toLowerCase();
        try {
            return storage.save(UploadStorage.Folder.IMPORT_EXPORT, ext, content);
        } catch (IOException ex) {
            throw new IllegalStateException("Không ghi được file import/export", ex);
        }
    }

    @Override
    public byte[] readFile(String key) throws IOException {
        return storage.read(key);
    }
}
