package com.enterprise.hrm.security;

import com.enterprise.hrm.repository.RevokedTokenRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final HrmUserDetailsService userDetailsService;
    private final RevokedTokenRepository revokedTokenRepository;
    private final String cookieName;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            HrmUserDetailsService userDetailsService,
            RevokedTokenRepository revokedTokenRepository,
            @Value("${app.jwt.cookie-name}") String cookieName) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.revokedTokenRepository = revokedTokenRepository;
        this.cookieName = cookieName;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String token = extractToken(request);
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                Claims claims = jwtService.parseClaims(token);
                String jti = claims.getId();
                String email = claims.getSubject();
                Long tokenVersion = claims.get("tokenVersion", Long.class);

                if (jti != null && !revokedTokenRepository.existsByJti(jti) && email != null) {
                    HrmUserDetails userDetails = (HrmUserDetails) userDetailsService.loadUserByUsername(email);
                    if (userDetails.isEnabled()
                            && userDetails.isAccountNonLocked()
                            && tokenVersion != null
                            && tokenVersion.equals(userDetails.getTokenVersion())) {
                        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                                userDetails, null, userDetails.getAuthorities());
                        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    }
                }
            } catch (Exception ignored) {
                // Invalid or expired JWT - leave SecurityContext unauthenticated
            }
        }

        filterChain.doFilter(request, response);
    }

    public String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (cookieName.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }
}
