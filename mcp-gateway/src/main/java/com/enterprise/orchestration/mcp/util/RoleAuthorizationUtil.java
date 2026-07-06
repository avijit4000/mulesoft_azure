package com.enterprise.orchestration.mcp.util;

import java.util.List;
import java.util.Arrays;

/**
 * Role-Based Authorization Utility
 * Provides methods to check user roles and scopes for access control.
 */
public class RoleAuthorizationUtil {

    // Baseline scopes
    public static final String AGENT_FABRIC_READ = "AgentFabric.Read";

    // Salesforce roles
    public static final String SALESFORCE_READ = "Salesforce.Read";
    public static final String SALESFORCE_WRITE = "Salesforce.Write";

    // SAP roles
    public static final String SAP_READ = "SAP.Read";
    public static final String SAP_WRITE = "SAP.Write";

    // FAD roles
    public static final String FAD_READ = "FAD.Read";

    // Salsify roles
    public static final String SALSIFY_READ = "Salsify.Read";
    public static final String SALSIFY_WRITE = "Salsify.Write";

    /**
     * Checks if user has required baseline scope
     * @param userScopes User's scopes
     * @return true if user has AgentFabric.Read scope
     */
    public static boolean hasBaselineScope(List<String> userScopes) {
        return hasScope(userScopes, AGENT_FABRIC_READ);
    }

    /**
     * Checks if user can access Salesforce
     * @param userRoles User's roles
     * @return true if user has Salesforce.Read or Salesforce.Write role
     */
    public static boolean canAccessSalesforce(List<String> userRoles) {
        return hasAnyRole(userRoles, Arrays.asList(SALESFORCE_READ, SALESFORCE_WRITE));
    }

    /**
     * Checks if user can write to Salesforce
     * @param userRoles User's roles
     * @return true if user has Salesforce.Write role
     */
    public static boolean canWriteSalesforce(List<String> userRoles) {
        return hasRole(userRoles, SALESFORCE_WRITE);
    }

    /**
     * Checks if user can access SAP
     * @param userRoles User's roles
     * @return true if user has SAP.Read or SAP.Write role
     */
    public static boolean canAccessSap(List<String> userRoles) {
        return hasAnyRole(userRoles, Arrays.asList(SAP_READ, SAP_WRITE));
    }

    /**
     * Checks if user can write to SAP
     * @param userRoles User's roles
     * @return true if user has SAP.Write role
     */
    public static boolean canWriteSap(List<String> userRoles) {
        return hasRole(userRoles, SAP_WRITE);
    }

    /**
     * Checks if user can access FAD
     * @param userRoles User's roles
     * @return true if user has FAD.Read role
     */
    public static boolean canAccessFad(List<String> userRoles) {
        return hasRole(userRoles, FAD_READ);
    }

    /**
     * Checks if user can access Salsify
     * @param userRoles User's roles
     * @return true if user has Salsify.Read or Salsify.Write role
     */
    public static boolean canAccessSalsify(List<String> userRoles) {
        return hasAnyRole(userRoles, Arrays.asList(SALSIFY_READ, SALSIFY_WRITE));
    }

    /**
     * Checks if user can write to Salsify
     * @param userRoles User's roles
     * @return true if user has Salsify.Write role
     */
    public static boolean canWriteSalsify(List<String> userRoles) {
        return hasRole(userRoles, SALSIFY_WRITE);
    }

    /**
     * Determines MCP target based on tool name
     * @param toolName Name of the MCP tool
     * @return MCP target (salesforce, sap, fad, salsify, or unknown)
     */
    public static String resolveMcpTarget(String toolName) {
        if (toolName == null) {
            return "unknown";
        }

        String lowerToolName = toolName.toLowerCase();
        
        if (lowerToolName.startsWith("salesforce")) {
            return "salesforce";
        } else if (lowerToolName.startsWith("sap")) {
            return "sap";
        } else if (lowerToolName.startsWith("fad")) {
            return "fad";
        } else if (lowerToolName.startsWith("salsify")) {
            return "salsify";
        } else {
            return "unknown";
        }
    }

    /**
     * Checks if user has a specific role
     * @param userRoles User's roles
     * @param role Role to check
     * @return true if user has the role
     */
    public static boolean hasRole(List<String> userRoles, String role) {
        if (userRoles == null || role == null) {
            return false;
        }
        return userRoles.contains(role);
    }

    /**
     * Checks if user has any of the specified roles
     * @param userRoles User's roles
     * @param roles List of roles to check
     * @return true if user has any of the roles
     */
    public static boolean hasAnyRole(List<String> userRoles, List<String> roles) {
        if (userRoles == null || roles == null) {
            return false;
        }
        return userRoles.stream().anyMatch(roles::contains);
    }

    /**
     * Checks if user has all of the specified roles
     * @param userRoles User's roles
     * @param roles List of roles to check
     * @return true if user has all of the roles
     */
    public static boolean hasAllRoles(List<String> userRoles, List<String> roles) {
        if (userRoles == null || roles == null) {
            return false;
        }
        return roles.stream().allMatch(userRoles::contains);
    }

    /**
     * Checks if user has a specific scope
     * @param userScopes User's scopes
     * @param scope Scope to check
     * @return true if user has the scope
     */
    public static boolean hasScope(List<String> userScopes, String scope) {
        if (userScopes == null || scope == null) {
            return false;
        }
        return userScopes.contains(scope);
    }

    /**
     * Checks if user has any of the specified scopes
     * @param userScopes User's scopes
     * @param scopes List of scopes to check
     * @return true if user has any of the scopes
     */
    public static boolean hasAnyScope(List<String> userScopes, List<String> scopes) {
        if (userScopes == null || scopes == null) {
            return false;
        }
        return userScopes.stream().anyMatch(scopes::contains);
    }
}
