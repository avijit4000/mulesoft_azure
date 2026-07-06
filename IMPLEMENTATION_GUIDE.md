# MuleSoft Agent Orchestration - Implementation Guide

## Architecture Overview

```
User (ChatGPT/Claude/Copilot)
  ↓
Azure AD (SSO → JWT/Access Token)
  ↓
Flex Gateway (JWT Validation Policy)
  ↓
Agent Fabric (Orchestration + Prompt Routing)
  ↓
MCP Gateway (Authorization + Security Context)
  ↓
MCP Servers (Salesforce, SAP, FAD, Salsify)
```

## Authentication & Authorization Flow

### 1. **User Authentication**
- User logs in via Azure AD (SSO - OIDC/SAML)
- Azure AD issues JWT token with claims:
  - `oid`: Object ID
  - `sub`: Subject
  - `preferred_username` or `upn`: Email
  - `name`: Full name
  - `roles`: Array of user roles
  - `scp`: Space-separated scopes
  - `tid`: Tenant ID
  - `exp`: Expiration time
  - `iat`: Issued at
  - `iss`: Issuer
  - `aud`: Audience

### 2. **Token Validation (Flex Gateway)**
- Flex Gateway validates JWT signature via Azure AD JWKS endpoint
- Validates claims: `iss`, `aud`, `exp`, `scp`
- Extracts user claims → `X-User-*` headers
- Forwards request to Agent Fabric

### 3. **Agent Fabric Processing**
- Agent receives question from LLM client
- Routes question to appropriate MCP tool
- Calls MCP Gateway with Bearer token + tool parameters

### 4. **MCP Gateway Authorization (mcp-gateway)**
- **Defence-in-depth JWT validation**: Decode and verify JWT locally
- **Extract Security Context**: User identity, roles, scopes
- **Access Approval Check**:
  - Verify baseline scope: `AgentFabric.Read`
  - Domain-specific role check:
    - Salesforce tools → `Salesforce.Read` or `Salesforce.Write`
    - SAP tools → `SAP.Read` or `SAP.Write`
    - FAD tools → `FAD.Read`
    - Salsify tools → `Salsify.Read` or `Salsify.Write`
- **If Access Denied**: Return HTTP 403 with error message
- **If Access Granted**: Add security context headers and route to MCP Server

### 5. **MCP Server Processing**
- Receives request with security context headers
- Executes tool operation (query data, create record, etc.)
- Returns structured response

### 6. **Response Flow**
- MCP Server response → MCP Gateway → Agent Fabric → LLM Client → User

---

## Role-Based Access Control (RBAC)

### Roles Defined in Azure AD

| Role | Permission | Domain | Description |
|------|-----------|--------|-------------|
| `Salesforce.Read` | Query only | Salesforce | Read-only access to Salesforce CRM |
| `Salesforce.Write` | Query + Create/Update | Salesforce | Full access to Salesforce CRM |
| `SAP.Read` | Query only | SAP | Read-only access to SAP ERP |
| `SAP.Write` | Query + Create/Update | SAP | Full access to SAP ERP |
| `FAD.Read` | Query only | FAD | Read-only access to Financial/Analytical Data |
| `Salsify.Read` | Query only | Salsify | Read-only access to Salsify Product Data |
| `Salsify.Write` | Query + Create/Update | Salsify | Full access to Salsify Product Data |

### Baseline Scopes

- `AgentFabric.Read`: Required for all MCP Gateway calls

---

## MCP Servers Implementation

### 1. **Salesforce MCP Server**
- **Port**: 9001
- **Tools**:
  - `salesforce-query`: Query Salesforce using SOQL
  - `salesforce-create`: Create records
  - `salesforce-update`: Update records
  - `salesforce-get`: Retrieve specific record
- **Auth**: OAuth 2.0 (Connected App)

### 2. **SAP MCP Server**
- **Port**: 9002
- **Tools**:
  - `sap-query-customers`: Query customer data
  - `sap-query-orders`: Query orders
  - `sap-query-invoices`: Query invoices
  - `sap-create-order`: Create purchase order
- **Auth**: Basic Auth or OAuth 2.0

### 3. **FAD (Financial/Analytical Data) MCP Server**
- **Port**: 9003
- **Tools**:
  - `fad-query-financial`: Query financial data
  - `fad-get-analytics`: Get analytics/reports
  - `fad-get-forecasts`: Get financial forecasts
- **Auth**: API Key or OAuth 2.0

### 4. **Salsify MCP Server**
- **Port**: 9004
- **Tools**:
  - `salsify-query-products`: Query product catalog
  - `salsify-get-product-details`: Get specific product
  - `salsify-update-product`: Update product attributes
  - `salsify-get-assets`: Get product assets/media
- **Auth**: API Token

---

## Error Handling & Responses

### MCP Gateway Error Responses

| HTTP Status | Error Code | Description | Example |
|------------|-----------|-------------|---------|
| 401 | `unauthorized` | Missing/expired JWT | Authorization header missing |
| 403 | `forbidden` | Insufficient roles/scopes | User not authorised for Salesforce data |
| 400 | `bad_request` | Invalid request | Cannot resolve MCP target |
| 502 | `bad_gateway` | Upstream unreachable | MCP server connection failed |
| 504 | `gateway_timeout` | Upstream timeout | MCP server did not respond |
| 500 | `internal_server_error` | Server error | DataWeave transformation error |

### MCP Server Response Format

```json
{
  "success": true,
  "data": {
    // Tool-specific response data
  },
  "meta": {
    "executionTimeMs": 1234,
    "recordsReturned": 42,
    "user": "user@example.com",
    "timestamp": "2024-07-02T10:30:00Z"
  }
}
```

### MCP Server Error Response

```json
{
  "success": false,
  "error": {
    "code": "UNAUTHORIZED_ACCESS",
    "message": "User does not have permission to access this data",
    "user": "user@example.com"
  },
  "meta": {
    "timestamp": "2024-07-02T10:30:00Z"
  }
}
```

---

## Deployment Architecture

### Dev Environment
- HTTP (self-signed certificates)
- Azure AD: Test tenant configuration
- MCP Servers: Internal hostnames

### SIT/UAT/PROD Environment
- HTTPS (CA-signed certificates)
- Azure AD: Production tenant configuration
- MCP Servers: Production endpoints
- Secrets: Stored in Anypoint Secrets Manager

### Configuration Files
- `config-dev.yaml`: Development environment
- `config-sit.yaml`: System Integration Testing
- `config-uat.yaml`: User Acceptance Testing
- `config-prod.yaml`: Production (never commit credentials)

---

## Security Best Practices

1. **JWT Validation**:
   - Always validate JWT signature (Flex Gateway + MCP Gateway)
   - Check token expiration
   - Verify audience claim

2. **Headers Propagation**:
   - All outbound calls to MCP servers include user context headers
   - Headers: `X-User-OID`, `X-User-Email`, `X-User-Roles`, `X-Correlation-ID`

3. **Role-Based Access Control**:
   - Check user roles before accessing each domain
   - Deny by default (principle of least privilege)
   - Audit all access attempts

4. **Logging & Monitoring**:
   - Log all access attempts (successful and denied)
   - Include correlation ID for tracing
   - Monitor error rates and latency
   - Alert on unauthorized access attempts

5. **Secrets Management**:
   - Never commit credentials to source control
   - Use Anypoint Secrets Manager for API keys, passwords
   - Rotate credentials regularly

---

## Testing Strategy

### Unit Tests
- JWT validation logic
- Role-based access control rules
- MCP tool target resolution
- DataWeave transformations

### Integration Tests
- End-to-end flow with mock Azure AD
- MCP Gateway → MCP Server communication
- Error handling scenarios
- Authorization denial scenarios

### Security Tests
- Expired token rejection
- Invalid signature rejection
- Role verification
- Scope verification

---

## Monitoring & Observability

### Metrics to Track
- Request count by tool
- Average response time by MCP server
- Authorization failures (403s)
- Authentication failures (401s)
- Upstream connectivity failures (502s)

### Logs to Monitor
- All authentication attempts
- All authorization checks
- All MCP requests/responses
- All errors with correlation IDs

### Alerts to Set Up
- High rate of 401/403 errors
- MCP server unreachable
- Average response time exceeds threshold
- Error rate exceeds threshold

---

## File Structure

```
orch/
├── mcp-gateway/
│   ├── pom.xml                          # Maven dependencies
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── com/enterprise/mcp/
│   │   │   │       ├── util/
│   │   │   │       │   ├── JwtValidator.java
│   │   │   │       │   └── RoleAuthorizationUtil.java
│   │   │   │       ├── domain/
│   │   │   │       │   ├── McpRequest.java
│   │   │   │       │   ├── McpResponse.java
│   │   │   │       │   └── SecurityContext.java
│   │   │   │       └── connector/
│   │   │   │           ├── SalesforceConnector.java
│   │   │   │           ├── SapConnector.java
│   │   │   │           ├── FadConnector.java
│   │   │   │           └── SalsifyConnector.java
│   │   │   ├── mule/
│   │   │   │   ├── mcp-gateway-api.xml  # Main gateway flow
│   │   │   │   ├── global-configs.xml   # Global HTTP configs
│   │   │   │   ├── error-handler.xml    # Error handling
│   │   │   │   ├── mcp-salesforce.xml   # Salesforce MCP server
│   │   │   │   ├── mcp-sap.xml          # SAP MCP server
│   │   │   │   ├── mcp-fad.xml          # FAD MCP server
│   │   │   │   └── mcp-salsify.xml      # Salsify MCP server
│   │   │   └── resources/
│   │   │       ├── config-dev.yaml
│   │   │       ├── config-sit.yaml
│   │   │       ├── config-uat.yaml
│   │   │       └── config-prod.yaml
│   │   └── test/
│   │       └── java/
│   │           └── com/enterprise/mcp/
│   │               ├── JwtValidatorTest.java
│   │               ├── RoleAuthorizationUtilTest.java
│   │               └── McpGatewayIntegrationTest.java
│   └── README.md
├── flex-gateway/
│   ├── api-instance.yaml
│   ├── policy-binding.yaml
│   └── jwt-azure-ad-policy.yaml
├── agent-network.yaml
├── exchange.json
└── IMPLEMENTATION_GUIDE.md
```

---

## Next Steps

1. **Implement Java Utilities** (JwtValidator, RoleAuthorizationUtil)
2. **Create MCP Server Flows** (Salesforce, SAP, FAD, Salsify)
3. **Set Up Database** for RBAC and audit logging
4. **Write Unit & Integration Tests**
5. **Configure CI/CD Pipeline**
6. **Deploy to Dev Environment**
7. **Load Test & Performance Tuning**
8. **Security Audit & Penetration Testing**
9. **Documentation & Knowledge Transfer**
10. **Promote to Higher Environments** (SIT → UAT → PROD)

---

