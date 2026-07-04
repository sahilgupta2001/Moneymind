package com.moneymind.vault.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.document.service.DocumentStorageService;
import com.moneymind.vault.dto.VaultDocumentResponse;
import com.moneymind.vault.entity.VaultDocType;
import com.moneymind.vault.entity.VaultDocument;
import com.moneymind.vault.repository.VaultDocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VaultService {

    /** Allowed upload content types mapped to the file extension we store them under. */
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/png", ".png",
            "image/jpeg", ".jpg",
            "image/webp", ".webp",
            "application/pdf", ".pdf");

    /** Hard cap so the disk can't be filled by one account. */
    private static final int MAX_PER_USER = 500;

    private final VaultDocumentRepository repository;
    private final DocumentStorageService storage;

    @Transactional(readOnly = true)
    public List<VaultDocumentResponse> list(Long userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(VaultDocumentResponse::from)
                .toList();
    }

    @Transactional
    public VaultDocumentResponse upload(Long userId, VaultDocType docType, String label, String financialYear, MultipartFile file) {
        if (docType == null) {
            throw new BusinessException("A document type is required", HttpStatus.BAD_REQUEST);
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException("No file was uploaded", HttpStatus.BAD_REQUEST);
        }
        String contentType = file.getContentType();
        String extension = ALLOWED_TYPES.get(contentType);
        if (extension == null) {
            throw new BusinessException(
                    "Unsupported file type. Allowed: PNG, JPEG, WebP, PDF.", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
        if (repository.countByUserId(userId) >= MAX_PER_USER) {
            throw new BusinessException("Document vault is full (" + MAX_PER_USER + " files).", HttpStatus.CONFLICT);
        }

        String storedName = UUID.randomUUID() + extension;
        storage.store(userId, storedName, file);

        VaultDocument doc = VaultDocument.builder()
                .userId(userId)
                .docType(docType)
                .label(trim(label, 200))
                .financialYear(trim(financialYear, 9))
                .originalName(sanitizeName(file.getOriginalFilename()))
                .storedName(storedName)
                .contentType(contentType)
                .sizeBytes(file.getSize())
                .build();
        return VaultDocumentResponse.from(repository.save(doc));
    }

    @Transactional(readOnly = true)
    public DownloadedFile download(Long userId, Long id) {
        VaultDocument doc = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", id));
        byte[] content = storage.read(userId, doc.getStoredName());
        return new DownloadedFile(content, doc.getContentType(), doc.getOriginalName());
    }

    @Transactional
    public void delete(Long userId, Long id) {
        VaultDocument doc = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", id));
        repository.delete(doc);
        storage.delete(userId, doc.getStoredName());
    }

    private static String sanitizeName(String name) {
        if (name == null || name.isBlank()) {
            return "document";
        }
        String cleaned = name.replaceAll("[\\\\/\\r\\n\"]", "_").trim();
        return cleaned.length() > 200 ? cleaned.substring(0, 200) : cleaned;
    }

    private static String trim(String s, int max) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        if (t.isEmpty()) {
            return null;
        }
        return t.length() > max ? t.substring(0, max) : t;
    }

    public record DownloadedFile(byte[] content, String contentType, String originalName) {}
}
