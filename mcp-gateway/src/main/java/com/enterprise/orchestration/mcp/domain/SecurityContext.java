package com.enterprise.orchestration.mcp.domain;

import java.util.List;

/**
 * Security Context DTO
 * Contains user identity and authorization information extracted from JWT
 */
public class SecurityContext {
    private String oid;              // Azure AD Object ID
    private String subject;          // JWT Subject claim
    private String email;            // User email (preferred_username or upn)
    private String name;             // User full name
    private String tenantId;         // Azure AD Tenant ID
    private List<String> roles;      // User roles
    private List<String> scopes;     // User scopes

    // Constructors
    public SecurityContext() {
    }

    public SecurityContext(String oid, String subject, String email, String name, 
                          String tenantId, List<String> roles, List<String> scopes) {
        this.oid = oid;
        this.subject = subject;
        this.email = email;
        this.name = name;
        this.tenantId = tenantId;
        this.roles = roles;
        this.scopes = scopes;
    }

    // Getters and Setters
    public String getOid() {
        return oid;
    }

    public void setOid(String oid) {
        this.oid = oid;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public List<String> getRoles() {
        return roles;
    }

    public void setRoles(List<String> roles) {
        this.roles = roles;
    }

    public List<String> getScopes() {
        return scopes;
    }

    public void setScopes(List<String> scopes) {
        this.scopes = scopes;
    }

    @Override
    public String toString() {
        return "SecurityContext{" +
                "oid='" + oid + '\'' +
                ", subject='" + subject + '\'' +
                ", email='" + email + '\'' +
                ", name='" + name + '\'' +
                ", tenantId='" + tenantId + '\'' +
                ", roles=" + roles +
                ", scopes=" + scopes +
                '}';
    }
}
