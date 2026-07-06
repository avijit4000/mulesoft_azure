# Deployment Guide

## Prerequisites

- Java 11 or higher
- Apache Maven 3.6.0 or higher
- Mule Runtime 4.8.0 or higher
- Docker (optional, for containerization)
- Azure AD tenant with configured app registrations
- Database (MySQL, PostgreSQL, or similar) for RBAC and audit logging

---

## Environment Preparation

### 1. Azure AD Configuration

#### Create Azure AD App Registrations

**MCP Gateway App:**
- Name: `mulesoft-mcp-gateway-dev`
- Supported account types: Accounts in this organizational directory only
- Redirect URI: `https://mcp-gateway-dev.internal.example.com:8082/mcp`

**Generate Credentials:**
1. Go to Certificates & secrets
2. Create a new client secret (valid for 2 years)
3. Save the client secret value (use in Anypoint Secrets Manager)

**Configure API Permissions:**
1. Add permission: Microsoft Graph > User.Read
2. Grant admin consent

**Register Scopes:**
1. Go to "Expose an API"
2. Add Scope: `AgentFabric.Read`
   - Description: "Access MCP Gateway"
   - Admin consent required: Yes

**Assign Roles (Azure AD):**
Use Azure AD admin center to assign users to roles:
- Salesforce.Read, Salesforce.Write
- SAP.Read, SAP.Write
- FAD.Read
- Salsify.Read, Salsify.Write

### 2. Database Setup

**Create Database:**
```bash
mysql -u root -p
CREATE DATABASE mulesoft_mcp_gateway;
CREATE USER 'mcp_user'@'localhost' IDENTIFIED BY 'SecurePassword123!';
GRANT ALL PRIVILEGES ON mulesoft_mcp_gateway.* TO 'mcp_user'@'localhost';
FLUSH PRIVILEGES;
```

**Initialize Schema:**
```bash
mysql -u mcp_user -p mulesoft_mcp_gateway < DATABASE_SCHEMA.sql
```

### 3. Keystore Generation (Self-signed for DEV)

```bash
keytool -genkey -alias mcp-gateway \
  -keyalg RSA -keysize 2048 \
  -keystore keystore-dev.jks \
  -keypass changeit \
  -storepass changeit \
  -validity 365 \
  -dname "CN=mcp-gateway-dev, OU=MuleSoft, O=Enterprise, C=US"
```

Copy keystore to: `mcp-gateway/src/main/resources/keystore-dev.jks`

---

## Configuration

### 1. Environment-Specific Properties

**config-dev.yaml:**
```yaml
http:
  port: "8082"

tls:
  keystore:
    path: "keystore-dev.jks"
    password: "changeit"
    keyPassword: "changeit"

azure:
  ad:
    tenantId: "YOUR_TENANT_ID"
    clientId: "YOUR_CLIENT_ID"
    audience: "api://YOUR_CLIENT_ID"
    issuer: "https://login.microsoftonline.com/YOUR_TENANT_ID/v2.0"
    jwksUri: "https://login.microsoftonline.com/YOUR_TENANT_ID/discovery/v2.0/keys"
    scope: "AgentFabric.Read"

salesforce:
  mcp:
    host: "localhost"
    port: "9001"
    path: "/mcp"

sap:
  mcp:
    host: "localhost"
    port: "9002"
    path: "/mcp"

fad:
  mcp:
    host: "localhost"
    port: "9003"
    path: "/mcp"

salsify:
  mcp:
    host: "localhost"
    port: "9004"
    path: "/mcp"

logging:
  level: "DEBUG"
```

**config-sit.yaml, config-uat.yaml, config-prod.yaml:**
- Use HTTPS certificates from CA
- Use production Azure AD tenant
- Use production database endpoints
- Use Anypoint Secrets Manager for sensitive values

### 2. Secrets Management (Anypoint)

Create the following secrets in Anypoint Secrets Manager:

```
# Salesforce OAuth credentials
salesforce.oauth.clientId
salesforce.oauth.clientSecret
salesforce.oauth.tokenUrl

# SAP credentials
sap.basicauth.username
sap.basicauth.password

# FAD API credentials
fad.api.key

# Salsify API credentials
salsify.api.token

# Database credentials
db.username
db.password

# Azure AD client secret
azure.ad.clientSecret
```

### 3. Reference Secrets in Configuration

Update `config-prod.yaml`:
```yaml
salesforce:
  oauth:
    clientId: "${salesforce.oauth.clientId}"
    clientSecret: "${salesforce.oauth.clientSecret}"

db:
  username: "${db.username}"
  password: "${db.password}"
```

---

## Build & Deployment

### 1. Maven Build

```bash
cd mcp-gateway
mvn clean install

# Or with profile for specific environment
mvn clean install -P dev
mvn clean install -P sit
mvn clean install -P uat
mvn clean install -P prod
```

### 2. Deploy to CloudHub 2.0

```bash
# Using Mule CLI
mule deploy start \
  --app-name=mcp-gateway-dev \
  --environment=Development \
  --target=CloudHub \
  --artifact=target/mcp-gateway-1.0.0-mule-application.jar \
  --deployment-timeout=600
```

### 3. Deploy to Runtime Fabric

```bash
# Create runtime fabric target
mule fabric:target create \
  --name rf-prod \
  --kubernetes-cluster-url=https://k8s-cluster.example.com \
  --agent-token=<your-agent-token>

# Deploy to Runtime Fabric
mule deploy start \
  --app-name=mcp-gateway-prod \
  --environment=Production \
  --target=rf-prod \
  --artifact=target/mcp-gateway-1.0.0-mule-application.jar \
  --replicas=3 \
  --memory=2GB
```

### 4. Docker Deployment (Optional)

Create `Dockerfile`:
```dockerfile
FROM mulesoft/mule:4.8.0-java11

COPY target/mcp-gateway-1.0.0-mule-application.jar $MULE_HOME/apps/
COPY src/main/resources/config-prod.yaml $MULE_HOME/apps/

ENV MULE_ENV=prod

EXPOSE 8082 9001 9002 9003 9004

CMD ["mule", "-M", "-Dmule.env=prod"]
```

Build and run:
```bash
docker build -t mulesoft/mcp-gateway:1.0.0 .
docker run -p 8082:8082 -p 9001:9001 -p 9002:9002 -p 9003:9003 -p 9004:9004 \
  -e MULE_ENV=dev \
  mulesoft/mcp-gateway:1.0.0
```

---

## Testing

### 1. Health Check

```bash
curl -k https://mcp-gateway-dev.internal.example.com:8082/mcp \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -X POST \
  -d '{"method": "salesforce-query", "params": {"name": "salesforce-query", "arguments": {"query": "SELECT Id, Name FROM Account LIMIT 1"}}}'
```

### 2. Local Testing with Mock Servers

Start MCP servers on local machine:
```bash
# Terminal 1: Salesforce MCP
java -jar target/mcp-gateway-1.0.0-mule-application.jar \
  -Dmule.env=dev \
  -Dmule.port=9001

# Terminal 2: SAP MCP
java -jar target/mcp-gateway-1.0.0-mule-application.jar \
  -Dmule.env=dev \
  -Dmule.port=9002

# ... etc for FAD and Salsify
```

### 3. Unit Tests

```bash
mvn test
```

### 4. Integration Tests

```bash
mvn verify
```

---

## Monitoring & Logging

### 1. Configure Logging

Update `config-dev.yaml`:
```yaml
logging:
  level: "INFO"
  pattern: "[%d{HH:mm:ss}] [%thread] %-5level %logger{36} - %msg%n"
  appenders:
    - type: file
      path: "logs/mcp-gateway.log"
      maxSize: "100MB"
      maxBackups: 10
```

### 2. Monitoring with Anypoint Monitoring

- Enable Anypoint Monitoring in CloudHub 2.0
- Configure custom metrics:
  - Request count by tool
  - Response time by MCP server
  - Authorization failures (403s)
  - Authentication failures (401s)

### 3. Alerting

Set up alerts in Anypoint Monitoring:
- Alert when error rate > 5%
- Alert when response time > 5 seconds
- Alert when authorization failures > 10/minute
- Alert when upstream connectivity fails

---

## Troubleshooting

### JWT Validation Failures

**Issue:** 401 Unauthorized - Invalid JWT
**Solution:**
1. Verify JWT signature against Azure AD JWKS endpoint
2. Check token expiration
3. Verify audience and issuer claims match configuration

```bash
# Decode JWT (use https://jwt.io)
# Check claims: aud, iss, exp, scp
```

### Authorization Failures

**Issue:** 403 Forbidden - Insufficient roles
**Solution:**
1. Verify user has required roles in Azure AD
2. Check role-to-scope mapping in access rules
3. Verify baseline scope: AgentFabric.Read

```bash
# Check user roles in Azure AD
az ad user get-member-objects --id <user-id>
```

### MCP Server Connectivity

**Issue:** 502 Bad Gateway - Upstream unreachable
**Solution:**
1. Verify MCP server is running
2. Check network connectivity
3. Verify firewall rules
4. Check TLS certificates

```bash
# Test connectivity
curl -k https://<mcp-server>:9001/mcp
```

### Performance Issues

**Issue:** Slow response times
**Solution:**
1. Check database query performance
2. Monitor JWT validation latency
3. Check network latency to MCP servers
4. Profile DataWeave transformations

```bash
# Enable debug logging
export MULE_LOG_LEVEL=DEBUG
```

---

## Rollback & Recovery

### Rollback to Previous Version

```bash
# CloudHub 2.0
mule deploy update \
  --app-name=mcp-gateway-dev \
  --artifact=target/mcp-gateway-0.9.0-mule-application.jar

# Runtime Fabric
kubectl rollout undo deployment/mcp-gateway-prod
```

### Database Backup & Restore

```bash
# Backup
mysqldump -u mcp_user -p mulesoft_mcp_gateway > backup-$(date +%Y%m%d).sql

# Restore
mysql -u mcp_user -p mulesoft_mcp_gateway < backup-20240702.sql
```

---

## Post-Deployment Checklist

- [ ] All configuration files updated for environment
- [ ] Database initialized and populated with initial data
- [ ] Azure AD configured with correct scopes and roles
- [ ] SSL/TLS certificates installed and validated
- [ ] Keystore properly configured
- [ ] MCP servers running and accessible
- [ ] Health checks passing
- [ ] Logging configured and accessible
- [ ] Monitoring alerts configured
- [ ] Security audit completed
- [ ] Load testing completed
- [ ] Documentation updated
- [ ] Runbook created for operations team

---

