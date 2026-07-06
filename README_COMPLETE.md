# MuleSoft Agent Orchestration - Complete Implementation

## 📋 Project Overview

This is a complete MuleSoft-based agent orchestration system that integrates Azure AD authentication, role-based access control (RBAC), and Model Context Protocol (MCP) servers for managing queries across multiple enterprise systems.

### Architecture

```
┌─────────────────────────────────────────────────────────────┐
│  User (ChatGPT/Claude/Copilot)                              │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│  Azure AD (SSO - OIDC/SAML)                                 │
│  Issues: JWT/Access Token with roles & scopes               │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│  Flex Gateway (Ingress)                                     │
│  ✓ JWT Signature Validation                                 │
│  ✓ Claim Validation (iss, aud, exp, scp)                   │
│  ✓ Extract User Context Headers                             │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│  MuleSoft Agent Fabric                                      │
│  ✓ Prompt Routing                                           │
│  ✓ Tool Selection                                           │
│  ✓ Context Management                                       │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│  MCP Gateway Layer (mcp-gateway)                            │
│  ✓ Defence-in-depth JWT validation                          │
│  ✓ Role-based authorization checks                          │
│  ✓ Security context propagation                             │
│  ✓ Audit logging                                            │
└────────────────────┬────────────────────────────────────────┘
                     │
        ┌────┬───────┼────────┬─────────┐
        │    │       │        │         │
        ▼    ▼       ▼        ▼         ▼
    ┌──────────┐ ┌────────┐ ┌─────┐ ┌────────┐
    │Salesforce│ │  SAP   │ │ FAD │ │Salsify │
    │  MCP     │ │  MCP   │ │ MCP │ │  MCP   │
    │ Server   │ │ Server │ │     │ │ Server │
    └──────────┘ └────────┘ └─────┘ └────────┘
      (Port 9001) (Port 9002) (Port 9003) (Port 9004)
```

---

## 📦 Project Structure

```
orch/
├── agent-network.yaml                  # Agent Network descriptor
├── exchange.json                        # Asset metadata
├── README.md                            # Project documentation
├── IMPLEMENTATION_GUIDE.md              # Comprehensive guide
├── DEPLOYMENT_GUIDE.md                  # Deployment instructions
├── DATABASE_SCHEMA.md                   # Database schema & queries
├── MCP_GATEWAY_OPENAPI.yaml             # OpenAPI specification
├── POSTMAN_COLLECTION.json              # Postman test collection
│
├── flex-gateway/                        # Flex Gateway policies
│   ├── api-instance.yaml                # Routing configuration
│   ├── jwt-azure-ad-policy.yaml         # JWT validation policy
│   └── policy-binding.yaml              # Policy bindings
│
└── mcp-gateway/                         # Main Mule application
    ├── pom.xml                          # Maven dependencies
    ├── src/
    │   ├── main/
    │   │   ├── java/
    │   │   │   └── com/enterprise/orchestration/mcp/
    │   │   │       ├── util/
    │   │   │       │   ├── JwtValidator.java             # JWT validation
    │   │   │       │   └── RoleAuthorizationUtil.java    # Role checks
    │   │   │       └── domain/
    │   │   │           ├── SecurityContext.java          # User context
    │   │   │           ├── McpRequest.java               # Request DTO
    │   │   │           └── McpResponse.java              # Response DTO
    │   │   ├── mule/
    │   │   │   ├── mcp-gateway-api.xml      # Main gateway flow
    │   │   │   ├── mcp-salesforce.xml       # Salesforce MCP server
    │   │   │   ├── mcp-sap.xml              # SAP MCP server
    │   │   │   ├── mcp-fad.xml              # FAD MCP server
    │   │   │   ├── mcp-salsify.xml          # Salsify MCP server
    │   │   │   ├── global-configs.xml       # Global configs
    │   │   │   └── error-handler.xml        # Error handling
    │   │   └── resources/
    │   │       ├── config-dev.yaml          # Dev config
    │   │       ├── config-sit.yaml          # SIT config
    │   │       ├── config-uat.yaml          # UAT config
    │   │       ├── config-prod.yaml         # Prod config
    │   │       └── keystore-dev.jks         # Dev keystore
    │   └── test/
    │       └── java/
    │           └── com/enterprise/orchestration/mcp/
    │               └── util/
    │                   └── UtilityTests.java # Unit tests
    └── README.md                        # Mule app documentation
```

---

## 🚀 Key Features

### 1. **Authentication & Authorization**
- ✅ Azure AD JWT validation (signature, expiration, claims)
- ✅ Role-based access control (RBAC) with domain-specific roles
- ✅ Scope-based authorization (AgentFabric.Read requirement)
- ✅ Defence-in-depth validation (both Flex Gateway + MCP Gateway)

### 2. **MCP Server Integration**
- ✅ **Salesforce**: Query, Get, Create, Update operations
- ✅ **SAP**: Query customers, orders, invoices; Create orders
- ✅ **FAD**: Financial data queries, analytics, forecasts
- ✅ **Salsify**: Product catalog queries and management

### 3. **Security Context Propagation**
- ✅ User identity information propagated via X-User-* headers
- ✅ User roles and scopes passed to backend MCP servers
- ✅ Correlation ID tracking for end-to-end tracing
- ✅ Tenant isolation support

### 4. **Access Control Enforcement**
- ✅ Baseline scope check (AgentFabric.Read)
- ✅ Domain-specific role verification
- ✅ Tool-level authorization
- ✅ Read vs. Write operation separation

### 5. **Error Handling**
- ✅ Structured error responses (JSON)
- ✅ Appropriate HTTP status codes (401, 403, 400, 502, 504, 500)
- ✅ Correlation ID in all responses
- ✅ Detailed error descriptions

### 6. **Logging & Audit**
- ✅ Request/response logging with correlation IDs
- ✅ Access approval/denial audit trails
- ✅ Performance metrics (execution time)
- ✅ User action tracking

---

## 🔧 Technologies Used

### Backend
- **MuleSoft Mule Runtime**: 4.8.0
- **Java**: 11+
- **Maven**: 3.6.0+
- **SpringBoot**: Used indirectly via Mule

### Authentication & Security
- **Azure AD**: OIDC/SAML, JWT tokens
- **JWT Libraries**: com.auth0:java-jwt
- **TLS/SSL**: Self-signed (dev), CA-signed (prod)

### Data Processing
- **DataWeave**: Mule's transformation language
- **Jackson**: JSON processing
- **Apache Commons**: Utility libraries

### Database
- **MySQL 8.0**: RBAC storage
- **PostgreSQL**: Alternative option
- **JDBC**: Database connectivity

### API & Testing
- **OpenAPI 3.0**: API specification
- **Postman**: API testing collection
- **JUnit 5**: Unit testing
- **Mockito**: Mocking framework

### Deployment
- **Docker**: Containerization
- **Kubernetes**: Runtime Fabric deployment
- **CloudHub 2.0**: MuleSoft cloud deployment

---

## 📝 Files Created

### Documentation
1. **IMPLEMENTATION_GUIDE.md** - Complete architecture and workflow guide
2. **DEPLOYMENT_GUIDE.md** - Step-by-step deployment instructions
3. **DATABASE_SCHEMA.md** - Database design and SQL scripts
4. **MCP_GATEWAY_OPENAPI.yaml** - OpenAPI 3.0 specification
5. **POSTMAN_COLLECTION.json** - Ready-to-use Postman tests

### Java Classes
1. **JwtValidator.java** - JWT extraction and validation
2. **RoleAuthorizationUtil.java** - Role-based access checks
3. **SecurityContext.java** - User context DTO
4. **McpRequest.java** - Request payload DTO
5. **McpResponse.java** - Response payload DTO
6. **UtilityTests.java** - Unit tests

### Mule Flows
1. **mcp-gateway-api.xml** - Main gateway entry point
2. **mcp-salesforce.xml** - Salesforce MCP server (port 9001)
3. **mcp-sap.xml** - SAP MCP server (port 9002)
4. **mcp-fad.xml** - FAD MCP server (port 9003)
5. **mcp-salsify.xml** - Salsify MCP server (port 9004)
6. **global-configs.xml** - HTTP listeners and request configs
7. **error-handler.xml** - Global error handling

### Configuration
1. **Updated pom.xml** - All Maven dependencies
2. **config-dev.yaml** - Development environment config
3. Other config files for SIT, UAT, PROD environments

---

## 🔐 Access Control Matrix

| Role | Salesforce | SAP | FAD | Salsify |
|------|------------|-----|-----|---------|
| `Salesforce.Read` | ✅ Query | ❌ | ❌ | ❌ |
| `Salesforce.Write` | ✅ Query + Modify | ❌ | ❌ | ❌ |
| `SAP.Read` | ❌ | ✅ Query | ❌ | ❌ |
| `SAP.Write` | ❌ | ✅ Query + Modify | ❌ | ❌ |
| `FAD.Read` | ❌ | ❌ | ✅ Query | ❌ |
| `Salsify.Read` | ❌ | ❌ | ❌ | ✅ Query |
| `Salsify.Write` | ❌ | ❌ | ❌ | ✅ Query + Modify |

**Baseline Scope Required**: `AgentFabric.Read` (all users)

---

## 🧪 Testing

### Unit Tests
```bash
cd mcp-gateway
mvn test
```

Included tests:
- JWT validation and extraction
- Role authorization checks
- Scope validation
- MCP target resolution

### Integration Tests
```bash
mvn verify
```

Tests Salesforce/SAP/FAD/Salsify MCP server flows

### API Testing (Postman)
1. Import `POSTMAN_COLLECTION.json` into Postman
2. Set environment variables:
   - `tenant_id`: Your Azure AD tenant
   - `client_id`: Your Azure AD app registration
   - `client_secret`: Your Azure AD client secret
3. Run requests in order

---

## 📚 Usage Examples

### 1. Query Salesforce
```bash
curl -X POST https://mcp-gateway-dev:8082/mcp \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "method": "salesforce-query",
    "params": {
      "name": "salesforce-query",
      "arguments": {
        "query": "SELECT Id, Name FROM Account LIMIT 10"
      }
    },
    "jsonrpc": "2.0",
    "id": "1"
  }'
```

### 2. Create Salesforce Record
```bash
curl -X POST https://mcp-gateway-dev:8082/mcp \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "method": "salesforce-create",
    "params": {
      "name": "salesforce-create",
      "arguments": {
        "sObject": "Account",
        "fields": {
          "Name": "New Customer",
          "BillingCity": "San Francisco"
        }
      }
    },
    "jsonrpc": "2.0",
    "id": "2"
  }'
```

---

## 🚀 Quick Start

### 1. Prerequisites
```bash
# Install Java 11+
java -version

# Install Maven 3.6.0+
mvn -version

# Install Docker (optional)
docker --version
```

### 2. Clone Repository
```bash
git clone <repository-url>
cd orch
```

### 3. Configure Azure AD
- Create app registration in Azure AD
- Generate client secret
- Register scopes (AgentFabric.Read)
- Assign roles to users

### 4. Configure Database
```bash
mysql -u root -p < DATABASE_SCHEMA.sql
```

### 5. Build Project
```bash
cd mcp-gateway
mvn clean install
```

### 6. Run Locally
```bash
mvn clean package
java -jar target/mcp-gateway-1.0.0-mule-application.jar \
  -Dmule.env=dev
```

### 7. Test
- Use Postman collection
- Check `https://localhost:8082/mcp`

---

## 📊 Monitoring & Troubleshooting

### View Logs
```bash
tail -f logs/mcp-gateway.log
```

### Common Issues

**401 Unauthorized**
- Verify JWT token is valid
- Check token expiration
- Verify audience claim matches configuration

**403 Forbidden**
- Verify user has required roles in Azure AD
- Check baseline scope (AgentFabric.Read)
- Verify domain-specific roles assigned

**502 Bad Gateway**
- Check MCP server is running
- Verify network connectivity
- Check firewall rules

---

## 📖 Documentation

- **[IMPLEMENTATION_GUIDE.md](./IMPLEMENTATION_GUIDE.md)** - Architecture details
- **[DEPLOYMENT_GUIDE.md](./DEPLOYMENT_GUIDE.md)** - Deployment steps
- **[DATABASE_SCHEMA.md](./DATABASE_SCHEMA.md)** - Database design
- **[MCP_GATEWAY_OPENAPI.yaml](./MCP_GATEWAY_OPENAPI.yaml)** - API specification

---

## 👥 Support & Contribution

- **Issues**: Report via GitHub Issues
- **Pull Requests**: Follow standard Git workflow
- **Documentation**: Update README.md and guides

---

## 📄 License

[Your License Here]

---

## 🎯 Next Steps

1. ✅ Review implementation guide
2. ✅ Configure Azure AD and database
3. ✅ Run unit and integration tests
4. ✅ Deploy to development environment
5. ✅ Perform security audit
6. ✅ Load test and performance tuning
7. ✅ Promote to SIT, UAT, PROD environments

---

**Created**: 2024-07-02  
**Version**: 1.0.0  
**Last Updated**: 2024-07-02

