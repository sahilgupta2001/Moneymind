package com.moneymind.vault.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.vault.dto.VaultDocumentResponse;
import com.moneymind.vault.entity.VaultDocType;
import com.moneymind.vault.service.VaultService;
import com.moneymind.vault.service.VaultService.DownloadedFile;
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
@RequestMapping("/vault")
@RequiredArgsConstructor
public class VaultController {

    private final VaultService vaultService;

    @GetMapping
    public ResponseEntity<List<VaultDocumentResponse>> list(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(vaultService.list(user.getId()));
    }

    @PostMapping
    public ResponseEntity<VaultDocumentResponse> upload(
            @AuthenticationPrincipal User user,
            @RequestParam("docType") VaultDocType docType,
            @RequestParam(value = "label", required = false) String label,
            @RequestParam(value = "financialYear", required = false) String financialYear,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(vaultService.upload(user.getId(), docType, label, financialYear, file));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@AuthenticationPrincipal User user, @PathVariable Long id) {
        DownloadedFile f = vaultService.download(user.getId(), id);
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(f.originalName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(f.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(f.content());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        vaultService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
