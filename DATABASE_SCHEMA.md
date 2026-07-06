# Database Schema for RBAC and Audit Logging

## 1. Users Table
```sql
CREATE TABLE users (
    user_id VARCHAR(36) PRIMARY KEY,  -- Azure AD OID
    user_email VARCHAR(255) NOT NULL UNIQUE,
    user_name VARCHAR(255),
    tenant_id VARCHAR(36),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_active BOOLEAN DEFAULT TRUE,
    INDEX idx_email (user_email),
    INDEX idx_tenant (tenant_id)
);
```

## 2. Roles Table
```sql
CREATE TABLE roles (
    role_id VARCHAR(100) PRIMARY KEY,
    role_name VARCHAR(255) NOT NULL,
    description TEXT,
    domain VARCHAR(50),  -- salesforce, sap, fad, salsify
    permission_level VARCHAR(20),  -- Read, Write
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_domain (domain)
);
```

## 3. User Roles Junction Table
```sql
CREATE TABLE user_roles (
    user_id VARCHAR(36),
    role_id VARCHAR(100),
    assigned_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    assigned_by VARCHAR(255),
    PRIMARY KEY (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    FOREIGN KEY (role_id) REFERENCES roles(role_id) ON DELETE CASCADE,
    INDEX idx_user (user_id)
);
```

## 4. Scopes Table
```sql
CREATE TABLE scopes (
    scope_id VARCHAR(100) PRIMARY KEY,
    scope_name VARCHAR(255) NOT NULL,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

## 5. User Scopes Junction Table
```sql
CREATE TABLE user_scopes (
    user_id VARCHAR(36),
    scope_id VARCHAR(100),
    assigned_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, scope_id),
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    FOREIGN KEY (scope_id) REFERENCES scopes(scope_id) ON DELETE CASCADE,
    INDEX idx_user (user_id)
);
```

## 6. MCP Tools Registry
```sql
CREATE TABLE mcp_tools (
    tool_id VARCHAR(255) PRIMARY KEY,
    tool_name VARCHAR(255) NOT NULL,
    mcp_server VARCHAR(50),  -- salesforce, sap, fad, salsify
    domain VARCHAR(50),
    description TEXT,
    requires_write BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_active BOOLEAN DEFAULT TRUE,
    INDEX idx_server (mcp_server),
    INDEX idx_domain (domain)
);
```

## 7. Access Approval Rules
```sql
CREATE TABLE access_rules (
    rule_id VARCHAR(36) PRIMARY KEY,
    tool_id VARCHAR(255),
    required_role VARCHAR(100),
    domain VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_active BOOLEAN DEFAULT TRUE,
    FOREIGN KEY (tool_id) REFERENCES mcp_tools(tool_id),
    INDEX idx_tool (tool_id),
    INDEX idx_role (required_role),
    INDEX idx_domain (domain)
);
```

## 8. Audit Log Table
```sql
CREATE TABLE audit_logs (
    log_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    correlation_id VARCHAR(255) NOT NULL,
    user_id VARCHAR(36),
    user_email VARCHAR(255),
    tool_name VARCHAR(255),
    mcp_server VARCHAR(50),
    action_type VARCHAR(50),  -- QUERY, CREATE, UPDATE, DELETE, DENIED
    access_status VARCHAR(20),  -- APPROVED, DENIED
    reason VARCHAR(500),  -- If denied
    execution_time_ms INT,
    request_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    response_status_code INT,
    error_message TEXT,
    user_roles JSON,
    tenant_id VARCHAR(36),
    INDEX idx_user (user_id),
    INDEX idx_email (user_email),
    INDEX idx_tool (tool_name),
    INDEX idx_server (mcp_server),
    INDEX idx_status (access_status),
    INDEX idx_timestamp (request_timestamp),
    INDEX idx_correlation (correlation_id)
);
```

## 9. Sample Data Insertions

### Insert Roles
```sql
INSERT INTO roles (role_id, role_name, description, domain, permission_level) VALUES
('Salesforce.Read', 'Salesforce Read', 'Read-only access to Salesforce', 'salesforce', 'Read'),
('Salesforce.Write', 'Salesforce Write', 'Full access to Salesforce', 'salesforce', 'Write'),
('SAP.Read', 'SAP Read', 'Read-only access to SAP', 'sap', 'Read'),
('SAP.Write', 'SAP Write', 'Full access to SAP', 'sap', 'Write'),
('FAD.Read', 'FAD Read', 'Read-only access to Financial Data', 'fad', 'Read'),
('Salsify.Read', 'Salsify Read', 'Read-only access to Salsify', 'salsify', 'Read'),
('Salsify.Write', 'Salsify Write', 'Full access to Salsify', 'salsify', 'Write');
```

### Insert Scopes
```sql
INSERT INTO scopes (scope_id, scope_name, description) VALUES
('AgentFabric.Read', 'Agent Fabric Read', 'Required baseline scope for all MCP Gateway calls');
```

### Insert MCP Tools
```sql
INSERT INTO mcp_tools (tool_id, tool_name, mcp_server, domain, requires_write) VALUES
('sf-query', 'salesforce-query', 'salesforce', 'salesforce', FALSE),
('sf-get', 'salesforce-get', 'salesforce', 'salesforce', FALSE),
('sf-create', 'salesforce-create', 'salesforce', 'salesforce', TRUE),
('sf-update', 'salesforce-update', 'salesforce', 'salesforce', TRUE),
('sap-query-customers', 'sap-query-customers', 'sap', 'sap', FALSE),
('sap-query-orders', 'sap-query-orders', 'sap', 'sap', FALSE),
('sap-query-invoices', 'sap-query-invoices', 'sap', 'sap', FALSE),
('sap-create-order', 'sap-create-order', 'sap', 'sap', TRUE),
('fad-query-financial', 'fad-query-financial', 'fad', 'fad', FALSE),
('fad-get-analytics', 'fad-get-analytics', 'fad', 'fad', FALSE),
('fad-get-forecasts', 'fad-get-forecasts', 'fad', 'fad', FALSE),
('salsify-query', 'salsify-query-products', 'salsify', 'salsify', FALSE),
('salsify-details', 'salsify-get-product-details', 'salsify', 'salsify', FALSE),
('salsify-update', 'salsify-update-product', 'salsify', 'salsify', TRUE),
('salsify-assets', 'salsify-get-assets', 'salsify', 'salsify', FALSE);
```

### Insert Access Rules
```sql
INSERT INTO access_rules (rule_id, tool_id, required_role, domain) VALUES
('rule-sf-1', 'sf-query', 'Salesforce.Read', 'salesforce'),
('rule-sf-2', 'sf-get', 'Salesforce.Read', 'salesforce'),
('rule-sf-3', 'sf-create', 'Salesforce.Write', 'salesforce'),
('rule-sf-4', 'sf-update', 'Salesforce.Write', 'salesforce'),
('rule-sap-1', 'sap-query-customers', 'SAP.Read', 'sap'),
('rule-sap-2', 'sap-query-orders', 'SAP.Read', 'sap'),
('rule-sap-3', 'sap-query-invoices', 'SAP.Read', 'sap'),
('rule-sap-4', 'sap-create-order', 'SAP.Write', 'sap'),
('rule-fad-1', 'fad-query-financial', 'FAD.Read', 'fad'),
('rule-fad-2', 'fad-get-analytics', 'FAD.Read', 'fad'),
('rule-fad-3', 'fad-get-forecasts', 'FAD.Read', 'fad'),
('rule-sal-1', 'salsify-query', 'Salsify.Read', 'salsify'),
('rule-sal-2', 'salsify-details', 'Salsify.Read', 'salsify'),
('rule-sal-3', 'salsify-update', 'Salsify.Write', 'salsify'),
('rule-sal-4', 'salsify-assets', 'Salsify.Read', 'salsify');
```

## 10. SQL Queries for Common Operations

### Get User Roles
```sql
SELECT r.role_id, r.role_name, r.domain, r.permission_level
FROM user_roles ur
JOIN roles r ON ur.role_id = r.role_id
WHERE ur.user_id = ? AND r.is_active = TRUE;
```

### Get User Scopes
```sql
SELECT s.scope_id, s.scope_name
FROM user_scopes us
JOIN scopes s ON us.scope_id = s.scope_id
WHERE us.user_id = ?;
```

### Check Access for Tool
```sql
SELECT ar.rule_id, ar.required_role
FROM access_rules ar
WHERE ar.tool_id = ? AND ar.is_active = TRUE;
```

### Log Access Attempt
```sql
INSERT INTO audit_logs (
    correlation_id, user_id, user_email, tool_name, mcp_server,
    action_type, access_status, reason, execution_time_ms,
    response_status_code, error_message, user_roles, tenant_id
) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
```

### Get Recent Denied Accesses
```sql
SELECT *
FROM audit_logs
WHERE access_status = 'DENIED'
AND request_timestamp >= NOW() - INTERVAL '24 HOUR'
ORDER BY request_timestamp DESC;
```

---

