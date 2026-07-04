package com.moneymind.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Subset of fields returned by https://oauth2.googleapis.com/tokeninfo */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GoogleTokenInfo(
        String sub,
        String email,
        String name,
        String aud,
        @JsonProperty("email_verified") String emailVerified
) {}
