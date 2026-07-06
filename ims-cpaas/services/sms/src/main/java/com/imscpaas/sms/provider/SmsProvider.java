package com.imscpaas.sms.provider;

public interface SmsProvider {

    String sendMessage(String from, String to, String body, int segmentCount, String encoding);

    boolean isAvailable();

    String getProviderName();

    void healthCheck();
}
