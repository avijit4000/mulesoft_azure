package com.enterprise.orchestration.mcp.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("JWT Validator Tests")
class JwtValidatorTest {

    @Test
    @DisplayName("Should extract JWT from valid Authorization header")
    void testExtractJwtFromValidHeader() {
        String authHeader = "Bearer eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...";
        
        String jwt = JwtValidator.extractJwtFromHeader(authHeader);
        
        assertEquals("eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...", jwt);
    }

    @Test
    @DisplayName("Should throw exception for missing Authorization header")
    void testExtractJwtFromMissingHeader() {
        assertThrows(IllegalArgumentException.class, () -> {
            JwtValidator.extractJwtFromHeader(null);
        });

        assertThrows(IllegalArgumentException.class, () -> {
            JwtValidator.extractJwtFromHeader("");
        });
    }

    @Test
    @DisplayName("Should throw exception for Authorization header without Bearer prefix")
    void testExtractJwtFromInvalidHeader() {
        assertThrows(IllegalArgumentException.class, () -> {
            JwtValidator.extractJwtFromHeader("token123");
        });
    }

    @Test
    @DisplayName("Should validate required scope is present")
    void testHasRequiredScope() {
        List<String> scopes = Arrays.asList("AgentFabric.Read", "Salesforce.Read");
        
        assertTrue(JwtValidator.hasRequiredScope(scopes, "AgentFabric.Read"));
        assertFalse(JwtValidator.hasRequiredScope(scopes, "FAD.Read"));
    }

    @Test
    @DisplayName("Should validate any required scope is present")
    void testHasAnyRequiredScope() {
        List<String> userScopes = Arrays.asList("Salesforce.Read", "SAP.Read");
        List<String> requiredScopes = Arrays.asList("Salesforce.Read", "Salesforce.Write");
        
        assertTrue(JwtValidator.hasAnyRequiredScope(userScopes, requiredScopes));
    }

    @Test
    @DisplayName("Should return false when no required scope is present")
    void testHasAnyRequiredScopeNotFound() {
        List<String> userScopes = Arrays.asList("Salesforce.Read", "SAP.Read");
        List<String> requiredScopes = Arrays.asList("FAD.Read", "Salsify.Read");
        
        assertFalse(JwtValidator.hasAnyRequiredScope(userScopes, requiredScopes));
    }

}

@DisplayName("Role Authorization Utility Tests")
class RoleAuthorizationUtilTest {

    @Test
    @DisplayName("Should verify user has baseline scope")
    void testHasBaselineScope() {
        List<String> scopes = Arrays.asList("AgentFabric.Read", "Other.Scope");
        
        assertTrue(RoleAuthorizationUtil.hasBaselineScope(scopes));
    }

    @Test
    @DisplayName("Should verify user can access Salesforce")
    void testCanAccessSalesforce() {
        List<String> rolesWithRead = Arrays.asList("Salesforce.Read", "Other");
        List<String> rolesWithWrite = Arrays.asList("Salesforce.Write");
        List<String> rolesWithoutAccess = Arrays.asList("SAP.Read");
        
        assertTrue(RoleAuthorizationUtil.canAccessSalesforce(rolesWithRead));
        assertTrue(RoleAuthorizationUtil.canAccessSalesforce(rolesWithWrite));
        assertFalse(RoleAuthorizationUtil.canAccessSalesforce(rolesWithoutAccess));
    }

    @Test
    @DisplayName("Should verify user can write to Salesforce")
    void testCanWriteSalesforce() {
        List<String> rolesWithWrite = Arrays.asList("Salesforce.Write");
        List<String> rolesReadOnly = Arrays.asList("Salesforce.Read");
        
        assertTrue(RoleAuthorizationUtil.canWriteSalesforce(rolesWithWrite));
        assertFalse(RoleAuthorizationUtil.canWriteSalesforce(rolesReadOnly));
    }

    @Test
    @DisplayName("Should resolve MCP target from tool name")
    void testResolveMcpTarget() {
        assertEquals("salesforce", RoleAuthorizationUtil.resolveMcpTarget("salesforce-query"));
        assertEquals("sap", RoleAuthorizationUtil.resolveMcpTarget("sap-create-order"));
        assertEquals("fad", RoleAuthorizationUtil.resolveMcpTarget("fad-get-analytics"));
        assertEquals("salsify", RoleAuthorizationUtil.resolveMcpTarget("salsify-update-product"));
        assertEquals("unknown", RoleAuthorizationUtil.resolveMcpTarget("unknown-tool"));
    }

    @Test
    @DisplayName("Should check if user has specific role")
    void testHasRole() {
        List<String> roles = Arrays.asList("Salesforce.Read", "SAP.Write", "FAD.Read");
        
        assertTrue(RoleAuthorizationUtil.hasRole(roles, "Salesforce.Read"));
        assertTrue(RoleAuthorizationUtil.hasRole(roles, "SAP.Write"));
        assertFalse(RoleAuthorizationUtil.hasRole(roles, "Salsify.Write"));
    }

    @Test
    @DisplayName("Should check if user has any of the required roles")
    void testHasAnyRole() {
        List<String> userRoles = Arrays.asList("Salesforce.Read", "FAD.Read");
        List<String> requiredRoles = Arrays.asList("Salesforce.Read", "Salesforce.Write");
        
        assertTrue(RoleAuthorizationUtil.hasAnyRole(userRoles, requiredRoles));
    }

    @Test
    @DisplayName("Should check if user has all required roles")
    void testHasAllRoles() {
        List<String> userRoles = Arrays.asList("Salesforce.Read", "Salesforce.Write", "SAP.Read");
        List<String> requiredRoles = Arrays.asList("Salesforce.Read", "Salesforce.Write");
        List<String> missingRoles = Arrays.asList("Salesforce.Write", "FAD.Read");
        
        assertTrue(RoleAuthorizationUtil.hasAllRoles(userRoles, requiredRoles));
        assertFalse(RoleAuthorizationUtil.hasAllRoles(userRoles, missingRoles));
    }

}
