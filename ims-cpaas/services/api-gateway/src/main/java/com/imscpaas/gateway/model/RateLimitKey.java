package com.imscpaas.gateway.model;

import java.util.Objects;

public class RateLimitKey {

    private String tenantId;
    private String apiKey;
    private String path;
    private String method;
    private String clientIp;

    public RateLimitKey() {
    }

    public RateLimitKey(String tenantId, String apiKey, String path, String method, String clientIp) {
        this.tenantId = tenantId;
        this.apiKey = apiKey;
        this.path = path;
        this.method = method;
        this.clientIp = clientIp;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getClientIp() {
        return clientIp;
    }

    public void setClientIp(String clientIp) {
        this.clientIp = clientIp;
    }

    public String toCompositeKey() {
        return String.join(":",
                tenantId != null ? tenantId : "default",
                apiKey != null ? apiKey : "anonymous",
                method != null ? method : "ANY",
                path != null ? path : "/"
        );
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RateLimitKey that = (RateLimitKey) o;
        return Objects.equals(tenantId, that.tenantId)
                && Objects.equals(apiKey, that.apiKey)
                && Objects.equals(path, that.path)
                && Objects.equals(method, that.method)
                && Objects.equals(clientIp, that.clientIp);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tenantId, apiKey, path, method, clientIp);
    }

    @Override
    public String toString() {
        return "RateLimitKey{" +
                "tenantId='" + tenantId + '\'' +
                ", apiKey='" + apiKey + '\'' +
                ", path='" + path + '\'' +
                ", method='" + method + '\'' +
                ", clientIp='" + clientIp + '\'' +
                '}';
    }
}
