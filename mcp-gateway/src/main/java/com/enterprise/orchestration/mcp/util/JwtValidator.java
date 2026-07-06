package com.enterprise.orchestration.mcp.util;

import java.util.Base64;
import java.util.Map;
import java.util.HashMap;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;

/**
 * JWT Validator Utility
 * Validates Azure AD JWT tokens and extracts claims for security context propagation.
 * 
 * Note: Flex Gateway already validates the JWT signature upstream.
 * This utility provides defence-in-depth validation and claim extraction.
 */
public class JwtValidator {

    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String JWT_DELIMITER = "\\.";
    private static final int JWT_PARTS = 3;
    private static final int PAYLOAD_INDEX = 1;

    /**
     * Extracts JWT token from Authorization header
     * @param authHeader Authorization header value
     * @return JWT token without "Bearer " prefix
     * @throws IllegalArgumentException if header is invalid
     */
    public static String extractJwtFromHeader(String authHeader) throws IllegalArgumentException {
        if (authHeader == null || authHeader.trim().isEmpty()) {
            throw new IllegalArgumentException("Authorization header is missing");
        }

        if (!authHeader.startsWith(BEARER_PREFIX)) {
            throw new IllegalArgumentException("Authorization header must start with 'Bearer '");
        }

        return authHeader.substring(BEARER_PREFIX.length()).trim();
    }

    /**
     * Decodes JWT payload without verifying signature
     * (Flex Gateway has already verified the signature upstream)
     * @param jwt JWT token
     * @return Map of claims
     * @throws IllegalArgumentException if JWT format is invalid
     */
    public static Map<String, Object> decodeJwtPayload(String jwt) throws IllegalArgumentException {
        try {
            String[] parts = jwt.split(JWT_DELIMITER);
            if (parts.length != JWT_PARTS) {
                throw new IllegalArgumentException("Invalid JWT format: expected 3 parts, got " + parts.length);
            }

            String payload = parts[PAYLOAD_INDEX];
            
            // Add padding if needed (JWT uses Base64url without padding)
            int padding = 4 - (payload.length() % 4);
            if (padding != 4) {
                payload += "=".repeat(padding);
            }

            byte[] decodedPayload = Base64.getUrlDecoder().decode(payload);
            String payloadJson = new String(decodedPayload, "UTF-8");

            @SuppressWarnings("unchecked")
            Map<String, Object> claims = objectMapper.readValue(payloadJson, Map.class);
            return claims;

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to decode JWT payload: " + e.getMessage(), e);
        }
    }

    /**
     * Extracts security context from JWT claims
     * @param claims JWT claims map
     * @return SecurityContext object
     */
    public static SecurityContext extractSecurityContext(Map<String, Object> claims) {
        SecurityContext context = new SecurityContext();
        
        context.setOid((String) claims.get("oid"));
        context.setSubject((String) claims.get("sub"));
        context.setEmail((String) claims.getOrDefault("preferred_username", 
                                    claims.get("upn")));
        context.setName((String) claims.get("name"));
        context.setTenantId((String) claims.get("tid"));
        
        // Parse roles (usually an array)
        Object rolesObj = claims.get("roles");
        if (rolesObj instanceof java.util.List) {
            context.setRoles((java.util.List<String>) rolesObj);
        } else {
            context.setRoles(new java.util.ArrayList<>());
        }
        
        // Parse scopes (space-separated string)
        String scopes = (String) claims.get("scp");
        if (scopes != null && !scopes.trim().isEmpty()) {
            context.setScopes(java.util.Arrays.asList(scopes.split(" ")));
        } else {
            context.setScopes(new java.util.ArrayList<>());
        }
        
        return context;
    }

    /**
     * Validates JWT claims
     * @param claims JWT claims map
     * @param expectedAudience Expected audience claim
     * @param expectedIssuer Expected issuer claim
     * @throws IllegalArgumentException if claims are invalid
     */
    public static void validateJwtClaims(Map<String, Object> claims, 
                                        String expectedAudience, 
                                        String expectedIssuer) throws IllegalArgumentException {
        // Check expiration
        Long exp = (Long) claims.get("exp");
        if (exp != null) {
            long currentTime = System.currentTimeMillis() / 1000;
            if (currentTime > exp) {
                throw new IllegalArgumentException("JWT token has expired");
            }
        } else {
            throw new IllegalArgumentException("JWT token missing 'exp' claim");
        }

        // Check audience
        if (expectedAudience != null) {
            Object aud = claims.get("aud");
            if (aud == null || !aud.toString().equals(expectedAudience)) {
                throw new IllegalArgumentException("JWT audience claim does not match");
            }
        }

        // Check issuer
        if (expectedIssuer != null) {
            String iss = (String) claims.get("iss");
            if (iss == null || !iss.equals(expectedIssuer)) {
                throw new IllegalArgumentException("JWT issuer claim does not match");
            }
        }
    }

    /**
     * Validates that required scope is present
     * @param scopes List of user scopes
     * @param requiredScope Required scope
     * @return true if scope is present
     */
    public static boolean hasRequiredScope(java.util.List<String> scopes, String requiredScope) {
        if (scopes == null) {
            return false;
        }
        return scopes.contains(requiredScope);
    }

    /**
     * Validates that at least one required scope is present
     * @param scopes List of user scopes
     * @param requiredScopes List of required scopes
     * @return true if any required scope is present
     */
    public static boolean hasAnyRequiredScope(java.util.List<String> scopes, 
                                              java.util.List<String> requiredScopes) {
        if (scopes == null || requiredScopes == null) {
            return false;
        }
        return scopes.stream().anyMatch(requiredScopes::contains);
    }
}
