package com.moneymind.document.service;

import com.moneymind.apiserver.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Stores uploaded files on local disk, one folder per user:
 * {@code <base>/<userId>/<storedName>}. The {@code storedName} is always a
 * server-generated random value (never a client-supplied filename), and every
 * resolved path is verified to stay inside the user's folder, so a malicious
 * filename cannot traverse out of the upload root.
 */
@Service
public class DocumentStorageService {

    private final Path root;

    public DocumentStorageService(@Value("${app.documents.dir:./data/uploads}") String dir) {
        this.root = Paths.get(dir).toAbsolutePath().normalize();
    }

    public void store(Long userId, String storedName, MultipartFile file) {
        Path target = resolve(userId, storedName);
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
        } catch (IOException e) {
            throw new BusinessException("Failed to store the uploaded file", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public byte[] read(Long userId, String storedName) {
        Path source = resolve(userId, storedName);
        try {
            return Files.readAllBytes(source);
        } catch (IOException e) {
            throw new BusinessException("Stored file is missing or unreadable", HttpStatus.NOT_FOUND);
        }
    }

    public void delete(Long userId, String storedName) {
        try {
            Files.deleteIfExists(resolve(userId, storedName));
        } catch (IOException e) {
            // Metadata removal is the source of truth; a leftover file is non-fatal.
        }
    }

    /** Resolve and validate that the path stays within this user's folder under the root. */
    private Path resolve(Long userId, String storedName) {
        Path userDir = root.resolve(String.valueOf(userId)).normalize();
        Path target = userDir.resolve(storedName).normalize();
        if (!target.startsWith(userDir)) {
            throw new BusinessException("Invalid file path", HttpStatus.BAD_REQUEST);
        }
        return target;
    }
}
