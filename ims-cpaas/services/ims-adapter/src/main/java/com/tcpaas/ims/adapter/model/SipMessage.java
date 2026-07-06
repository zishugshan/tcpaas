package com.tcpaas.ims.adapter.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SipMessage {
    private String sipVersion;
    private String method;
    private int statusCode;
    private String reasonPhrase;
    private String requestUri;
    private String callId;
    private String fromHeader;
    private String fromTag;
    private String toHeader;
    private String toTag;
    private String cSeq;
    private String contact;
    private String userAgent;
    private String contentLength;
    private String contentType;
    private String body;
    private int expires;
    private int maxForwards;
    private String via;
    private String route;
    private String recordRoute;
    private String authorization;
    private String proxyAuthorization;
    private String wwwAuthenticate;
    private String proxyAuthenticate;
    private String supported;
    private String require;
    private String allow;
    private String date;
    private String timestamp;
    @Builder.Default
    private Map<String, String> customHeaders = new HashMap<>();
    private boolean isRequest;
    private long createdAt;

    public boolean isRequest() { return isRequest; }
}
