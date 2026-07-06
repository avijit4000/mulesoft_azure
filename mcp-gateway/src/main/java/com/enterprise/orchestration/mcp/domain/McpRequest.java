package com.enterprise.orchestration.mcp.domain;

/**
 * MCP Request DTO
 * Represents a Model Context Protocol request
 */
public class McpRequest {
    private String method;           // MCP method/tool name
    private McpParams params;        // Request parameters
    private String jsonrpc;          // JSON-RPC version
    private String id;               // Request ID for correlation

    // Inner class for params
    public static class McpParams {
        private String name;         // Tool name
        private Object arguments;    // Tool arguments

        public McpParams() {
        }

        public McpParams(String name, Object arguments) {
            this.name = name;
            this.arguments = arguments;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Object getArguments() {
            return arguments;
        }

        public void setArguments(Object arguments) {
            this.arguments = arguments;
        }
    }

    // Constructors
    public McpRequest() {
    }

    public McpRequest(String method, McpParams params, String jsonrpc, String id) {
        this.method = method;
        this.params = params;
        this.jsonrpc = jsonrpc;
        this.id = id;
    }

    // Getters and Setters
    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public McpParams getParams() {
        return params;
    }

    public void setParams(McpParams params) {
        this.params = params;
    }

    public String getJsonrpc() {
        return jsonrpc;
    }

    public void setJsonrpc(String jsonrpc) {
        this.jsonrpc = jsonrpc;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }
}
