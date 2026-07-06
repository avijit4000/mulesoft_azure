# LLM Orchestration Agent Fabric — Azure AD + MCP Gateway

## Architecture Overview

```
User
 │
 ▼
Azure AD (SSO — OIDC / SAML)
 │  Issues JWT / Access Token
 ▼
LLM Client  (ChatGPT / Claude / Copilot)
 │  Sends every question with: Authorization: Bearer <JWT>
 ▼
Flex Gateway  (Ingress — JWT Validation Policy)
 │  ✓ Verifies RS256 signature via Azure AD JWKS
 │  ✓ Validates iss, aud, exp, scp claims
 │  ✓ Extracts claims → X-User-* headers
 ▼
MuleSoft Agent Fabric  (Agent Network Broker)
 │  ✓ Agent Orchestration
 │  ✓ Prompt Routing
 │  ✓ Policy Enforcement
 │  ✓ Security Context Propagation
 ▼
MCP Gateway Layer  (mcp-gateway Mule App)
 │  ✓ Defence-in-depth JWT decode
 │  ✓ Data-access approval (role/scope check per domain)
 │  ✓ Injects X-User-* headers on all outbound calls
 ├──► Salesforce MCP Server   (CRM data)
 ├──► SAP MCP Server          (ERP data)
 ├──► FAD MCP Server          (Financial / analytical data)
 └──► Salsify MCP Server      (Product information)
```

---

## Repository Structure

```
orch/
├── agent-network.yaml              # Agent Network descriptor (broker + MCP servers + LLM)
├── exchange.json                   # Asset metadata + all property variable definitions
│
├── flex-gateway/
│   ├── api-instance.yaml           # Flex Gateway ApiInstance — routes traffic to Agent Fabric
│   └── policy-binding.yaml         # JWT Validation policy binding (Azure AD JWKS)
│
├── mcp-gateway/                    # Mule application — MCP Gateway Layer
│   ├── pom.xml
│   └── src/
│       └── main/
│           ├── mule/
│           │   ├── global-configs.xml     # HTTP listener + backend request configs
│           │   ├── mcp-gateway-api.xml    # Main flow + JWT sub-flow + approval + router
│           │   └── error-handler.xml      # Global error handler (401/403/400/502/504/500)
│           └── resources/
│               └── config-dev.yaml        # DEV environment properties (template)
└── README.md
```

---

## Step-by-Step Setup

### 1. Azure AD — Register the Application

1. In the [Azure Portal](https://portal.azure.com), go to **Azure Active Directory → App registrations → New registration**.
2. Set the **Redirect URI** to your LLM client's OAuth2 callback (e.g., `https://chatgpt.example.com/auth/callback`).
3. Under **Expose an API**:
   - Set the **Application ID URI** to `api://<clientId>`.
   - Add the scope **`AgentFabric.Read`**.
4. Under **App roles**, create the following roles and assign them to Azure AD groups / users:
   | Role              | Who needs it                        |
   |-------------------|-------------------------------------|
   | `Salesforce.Read` | Users allowed to query Salesforce   |
   | `Salesforce.Write`| Users allowed to update Salesforce  |
   | `SAP.Read`        | Users allowed to query SAP ERP      |
   | `SAP.Write`       | Users allowed to update SAP ERP     |
   | `FAD.Read`        | Users allowed to read financial data|
   | `Salsify.Read`    | Users allowed to query Salsify PIM  |
   | `Salsify.Write`   | Users allowed to update Salsify PIM |
5. Note down:
   - **Tenant ID** (`tid` claim in the JWT)
   - **Client ID** (`appId`)
   - **JWKS URI**: `https://login.microsoftonline.com/<tenantId>/discovery/v2.0/keys`
   - **Issuer**: `https://login.microsoftonline.com/<tenantId>/v2.0`

---

### 2. Configure Environment Properties

Copy `mcp-gateway/src/main/resources/config-dev.yaml` for each environment:

```bash
cp config-dev.yaml config-sit.yaml
cp config-dev.yaml config-uat.yaml
cp config-dev.yaml config-prod.yaml
```

Fill in all `YOUR-*` placeholder values. For production, use **Anypoint Secrets Manager** or the **Mule Secure Properties** module for any secret values.

Pass the active environment at startup:

```bash
# CloudHub 2.0 / Runtime Manager — set application property:
mule.env=prod
```

---

### 3. Deploy Flex Gateway

Apply the policy files against a **connected** or **local** Flex Gateway instance:

```bash
# Connected mode (via Anypoint API Manager):
anypoint-cli api-mgr policy apply \
  --apiId <your-api-id> \
  --policyId jwt-validation \
  --config flex-gateway/policy-binding.yaml

# Local mode (kubectl):
kubectl apply -f flex-gateway/api-instance.yaml
kubectl apply -f flex-gateway/policy-binding.yaml
```

Replace `AZURE_AD_JWKS_URI`, `AZURE_AD_ISSUER`, and `AZURE_AD_AUDIENCE` in  
`flex-gateway/policy-binding.yaml` with your real Azure AD values before applying.

---

### 4. Build and Deploy the MCP Gateway Mule Application

```bash
cd mcp-gateway
mvn clean package -DskipTests

# Deploy to CloudHub 2.0 via Anypoint CLI
anypoint-cli runtime-mgr cloudhub2 deploy \
  --applicationName mcp-gateway \
  --artifact target/mcp-gateway-1.0.0-mule-application.jar \
  --environment <env-name> \
  --muleVersion 4.8.0 \
  --property mule.env=prod
```

---

### 5. Publish and Deploy the Agent Network

```bash
# Publish to Anypoint Exchange
anypoint-cli exchange asset upload \
  --organization <orgId> \
  --classifier agent-network \
  --version 1.0.0 \
  agent-network.yaml

# Deploy via Anypoint Code Builder (ACB)
# → Open agent-network.yaml in ACB
# → Click Deploy Agent Network
# → Fill in the runtime variables from exchange.json
```

---

## Security Flow — Token Lifecycle per Request

```
1.  User → Azure AD:  GET /oauth2/v2.0/authorize?scope=AgentFabric.Read
2.  Azure AD → User:  302 redirect with authorization code
3.  LLM Client → Azure AD:  POST /oauth2/v2.0/token  (code exchange)
4.  Azure AD → LLM Client:  { access_token: "<JWT>", expires_in: 3600 }

5.  LLM Client → Flex GW:   POST /agent-fabric
                             Authorization: Bearer <JWT>
                             { "message": "Show top 10 Salesforce opportunities" }

6.  Flex GW:  Validates JWT signature (JWKS), iss, aud, exp, scp
              → Injects X-User-OID, X-User-Email, X-User-Roles, X-User-Scopes

7.  Agent Fabric:  Receives validated request + X-User-* headers
                   Analyses intent → resolves tool: salesforce-query-opportunities
                   Calls MCP Gateway POST /mcp

8.  MCP Gateway (mcp-gateway-api.xml):
     a. jwt-validation-sub-flow:      Decodes JWT claims → stores as flow vars
     b. data-access-approval-sub-flow: Checks userRoles contains 'Salesforce.Read'
     c. mcp-router-sub-flow:          Appends X-User-* headers → POST salesforce-mcp/mcp

9.  Salesforce MCP Server:  Executes SOQL with user context
                             Returns structured data

10. Agent Fabric → LLM Client:  Formats + returns response
11. LLM Client → User:          Displays answer
```

---

## Error Responses

| HTTP Status | Error Type           | Cause                                              |
|-------------|----------------------|----------------------------------------------------|
| 401         | `unauthorized`       | Missing, expired, or malformed JWT                 |
| 403         | `forbidden`          | JWT valid but missing required role/scope          |
| 400         | `bad_request`        | MCP tool name cannot be mapped to a backend server |
| 502         | `bad_gateway`        | Backend MCP server unreachable                     |
| 504         | `gateway_timeout`    | Backend MCP server timed out                       |
| 500         | `internal_server_error` | Unexpected DataWeave or runtime error           |

---

## Azure AD Roles → Data Domain Mapping

| Azure AD App Role   | Allowed MCP Target | Data Accessed          |
|---------------------|--------------------|------------------------|
| `Salesforce.Read`   | `salesforce-mcp`   | CRM — read only        |
| `Salesforce.Write`  | `salesforce-mcp`   | CRM — read + write     |
| `SAP.Read`          | `sap-mcp`          | ERP — read only        |
| `SAP.Write`         | `sap-mcp`          | ERP — read + write     |
| `FAD.Read`          | `fad-mcp`          | Financial data         |
| `Salsify.Read`      | `salsify-mcp`      | Product info — read    |
| `Salsify.Write`     | `salsify-mcp`      | Product info — write   |

Baseline scope **`AgentFabric.Read`** (from Azure AD `scp` claim) is required for **all** calls.

---

## References

- [MuleSoft Agent Network docs](https://docs.mulesoft.com/general/)
- [Flex Gateway JWT Validation Policy](https://docs.mulesoft.com/gateway/latest/policies-included-jwt-validation)
- [Azure AD OIDC / OAuth2 Token Reference](https://learn.microsoft.com/en-us/azure/active-directory/develop/id-tokens)
- [Anypoint Secrets Manager](https://docs.mulesoft.com/anypoint-security/secrets-manager)
- [DataWeave 2.0 Reference](https://docs.mulesoft.com/dataweave/latest/)