package com.imscpaas.gateway.model;

public class ApiKeyInfo {

    private boolean valid;
    private String tenantId;
    private String projectId;
    private String userId;
    private String keyType;
    private long rateLimit;

    public ApiKeyInfo() {
    }

    public ApiKeyInfo(boolean valid, String tenantId, String projectId, String userId, String keyType, long rateLimit) {
        this.valid = valid;
        this.tenantId = tenantId;
        this.projectId = projectId;
        this.userId = userId;
        this.keyType = keyType;
        this.rateLimit = rateLimit;
    }

    public static ApiKeyInfo invalid() {
        return new ApiKeyInfo(false, null, null, null, null, 0);
    }

    public static ApiKeyInfo valid(String tenantId, String projectId, String userId, String keyType, long rateLimit) {
        return new ApiKeyInfo(true, tenantId, projectId, userId, keyType, rateLimit);
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getKeyType() {
        return keyType;
    }

    public void setKeyType(String keyType) {
        this.keyType = keyType;
    }

    public long getRateLimit() {
        return rateLimit;
    }

    public void setRateLimit(long rateLimit) {
        this.rateLimit = rateLimit;
    }
}
