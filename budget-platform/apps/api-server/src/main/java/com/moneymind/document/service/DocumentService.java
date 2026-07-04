package com.moneymind.document.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.document.dto.DocumentResponse;
import com.moneymind.document.entity.Document;
import com.moneymind.document.repository.DocumentRepository;
import com.moneymind.transaction.repository.TransactionRepository;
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
public class DocumentService {

    /** Allowed upload content types mapped to the file extension we store them under. */
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/png", ".png",
            "image/jpeg", ".jpg",
            "image/webp", ".webp",
            "application/pdf", ".pdf");

    /** Hard cap so the disk can't be filled by attaching endless files to one transaction. */
    private static final int MAX_PER_TRANSACTION = 10;

    private final DocumentRepository documentRepository;
    private final TransactionRepository transactionRepository;
    private final DocumentStorageService storage;

    @Transactional(readOnly = true)
    public List<DocumentResponse> list(Long userId, Long transactionId) {
        requireOwnedTransaction(userId, transactionId);
        return documentRepository.findByUserIdAndTransactionIdOrderByCreatedAtAsc(userId, transactionId).stream()
                .map(DocumentResponse::from)
                .toList();
    }

    @Transactional
    public DocumentResponse upload(Long userId, Long transactionId, MultipartFile file) {
        requireOwnedTransaction(userId, transactionId);

        if (file == null || file.isEmpty()) {
            throw new BusinessException("No file was uploaded", HttpStatus.BAD_REQUEST);
        }
        String contentType = file.getContentType();
        String extension = ALLOWED_TYPES.get(contentType);
        if (extension == null) {
            throw new BusinessException(
                    "Unsupported file type. Allowed: PNG, JPEG, WebP, PDF.", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
        if (documentRepository.countByUserIdAndTransactionId(userId, transactionId) >= MAX_PER_TRANSACTION) {
            throw new BusinessException(
                    "This transaction already has the maximum number of receipts (" + MAX_PER_TRANSACTION + ")",
                    HttpStatus.CONFLICT);
        }

        String storedName = UUID.randomUUID() + extension;
        storage.store(userId, storedName, file);

        Document doc = Document.builder()
                .userId(userId)
                .transactionId(transactionId)
                .originalName(sanitizeName(file.getOriginalFilename()))
                .storedName(storedName)
                .contentType(contentType)
                .sizeBytes(file.getSize())
                .build();
        return DocumentResponse.from(documentRepository.save(doc));
    }

    @Transactional(readOnly = true)
    public DownloadedFile download(Long userId, Long documentId) {
        Document doc = documentRepository.findByIdAndUserId(documentId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", documentId));
        byte[] content = storage.read(userId, doc.getStoredName());
        return new DownloadedFile(content, doc.getContentType(), doc.getOriginalName());
    }

    @Transactional
    public void delete(Long userId, Long documentId) {
        Document doc = documentRepository.findByIdAndUserId(documentId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", documentId));
        documentRepository.delete(doc);
        storage.delete(userId, doc.getStoredName());
    }

    /** Removes every receipt for a transaction (DB rows + files). Called when a transaction is deleted. */
    @Transactional
    public void deleteAllForTransaction(Long userId, Long transactionId) {
        List<Document> docs = documentRepository.findByUserIdAndTransactionIdOrderByCreatedAtAsc(userId, transactionId);
        if (docs.isEmpty()) {
            return;
        }
        documentRepository.deleteAll(docs);
        docs.forEach(d -> storage.delete(userId, d.getStoredName()));
    }

    private void requireOwnedTransaction(Long userId, Long transactionId) {
        if (transactionRepository.findByIdAndUserId(transactionId, userId).isEmpty()) {
            throw new ResourceNotFoundException("Transaction", transactionId);
        }
    }

    /** Strip path separators and control characters so the stored name is safe to echo in headers. */
    private static String sanitizeName(String name) {
        if (name == null || name.isBlank()) {
            return "receipt";
        }
        String cleaned = name.replaceAll("[\\\\/\\r\\n\"]", "_").trim();
        return cleaned.length() > 200 ? cleaned.substring(0, 200) : cleaned;
    }

    public record DownloadedFile(byte[] content, String contentType, String originalName) {}
}
