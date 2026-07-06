package com.enterprise.orchestration.mcp.domain;

import java.util.Map;

/**
 * MCP Response DTO
 * Represents a Model Context Protocol response
 */
public class McpResponse {
    private boolean success;
    private Object data;
    private ErrorDetail error;
    private ResponseMeta meta;

    // Inner class for error details
    public static class ErrorDetail {
        private String code;
        private String message;
        private String user;

        public ErrorDetail() {
        }

        public ErrorDetail(String code, String message, String user) {
            this.code = code;
            this.message = message;
            this.user = user;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public String getUser() {
            return user;
        }

        public void setUser(String user) {
            this.user = user;
        }
    }

    // Inner class for response metadata
    public static class ResponseMeta {
        private Long executionTimeMs;
        private Integer recordsReturned;
        private String user;
        private String timestamp;
        private String correlationId;

        public ResponseMeta() {
        }

        public ResponseMeta(Long executionTimeMs, Integer recordsReturned, 
                          String user, String timestamp, String correlationId) {
            this.executionTimeMs = executionTimeMs;
            this.recordsReturned = recordsReturned;
            this.user = user;
            this.timestamp = timestamp;
            this.correlationId = correlationId;
        }

        public Long getExecutionTimeMs() {
            return executionTimeMs;
        }

        public void setExecutionTimeMs(Long executionTimeMs) {
            this.executionTimeMs = executionTimeMs;
        }

        public Integer getRecordsReturned() {
            return recordsReturned;
        }

        public void setRecordsReturned(Integer recordsReturned) {
            this.recordsReturned = recordsReturned;
        }

        public String getUser() {
            return user;
        }

        public void setUser(String user) {
            this.user = user;
        }

        public String getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(String timestamp) {
            this.timestamp = timestamp;
        }

        public String getCorrelationId() {
            return correlationId;
        }

        public void setCorrelationId(String correlationId) {
            this.correlationId = correlationId;
        }
    }

    // Constructors
    public McpResponse() {
    }

    public McpResponse(boolean success, Object data, ErrorDetail error, ResponseMeta meta) {
        this.success = success;
        this.data = data;
        this.error = error;
        this.meta = meta;
    }

    // Getters and Setters
    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }

    public ErrorDetail getError() {
        return error;
    }

    public void setError(ErrorDetail error) {
        this.error = error;
    }

    public ResponseMeta getMeta() {
        return meta;
    }

    public void setMeta(ResponseMeta meta) {
        this.meta = meta;
    }
}
