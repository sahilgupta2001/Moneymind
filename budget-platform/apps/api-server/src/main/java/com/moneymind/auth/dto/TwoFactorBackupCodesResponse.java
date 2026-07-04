package com.moneymind.auth.dto;

import java.util.List;

/**
 * Plaintext recovery codes, returned exactly once (on enable or regeneration). The server
 * keeps only hashes, so these can never be retrieved again — the client must show them to the
 * user to save.
 */
public record TwoFactorBackupCodesResponse(List<String> backupCodes) {}
