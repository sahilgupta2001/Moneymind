package com.moneymind.document.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.document.dto.DocumentResponse;
import com.moneymind.document.service.DocumentService;
import com.moneymind.document.service.DocumentService.DownloadedFile;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @GetMapping("/transactions/{txnId}/documents")
    public ResponseEntity<List<DocumentResponse>> list(
            @AuthenticationPrincipal User user, @PathVariable Long txnId) {
        return ResponseEntity.ok(documentService.list(user.getId(), txnId));
    }

    @PostMapping("/transactions/{txnId}/documents")
    public ResponseEntity<DocumentResponse> upload(
            @AuthenticationPrincipal User user,
            @PathVariable Long txnId,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentService.upload(user.getId(), txnId, file));
    }

    @GetMapping("/documents/{id}")
    public ResponseEntity<byte[]> download(@AuthenticationPrincipal User user, @PathVariable Long id) {
        DownloadedFile f = documentService.download(user.getId(), id);
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(f.originalName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(f.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(f.content());
    }

    @DeleteMapping("/documents/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        documentService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
