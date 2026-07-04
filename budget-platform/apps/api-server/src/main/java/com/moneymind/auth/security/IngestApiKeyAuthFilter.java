package com.moneymind.auth.security;

import com.moneymind.auth.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Authenticates non-browser callers (the Smart Import webhook) via a long-lived per-user
 * {@code X-API-Key} header. Runs alongside the JWT filter; only acts when a key is present and
 * no JWT has already authenticated the request. Mirrors {@link JwtAuthenticationFilter}'s
 * SecurityContext setup so {@code @AuthenticationPrincipal User} works for API-key requests too.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IngestApiKeyAuthFilter extends OncePerRequestFilter {

    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        String key = request.getHeader("X-API-Key");
        if (key != null && !key.isBlank()
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                userRepository.findByIngestApiKey(key).ifPresent(user -> {
                    var auth = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                });
            } catch (Exception e) {
                log.debug("Could not authenticate via API key: {}", e.getMessage());
            }
        }
        filterChain.doFilter(request, response);
    }
}
