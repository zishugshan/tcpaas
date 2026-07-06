package com.tcpaas.ims.adapter.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

import javax.sip.*;
import javax.sip.address.AddressFactory;
import javax.sip.header.HeaderFactory;
import javax.sip.message.MessageFactory;
import java.io.FileInputStream;
import java.security.KeyStore;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Slf4j
@Configuration
public class SipStackConfig {

    @Value("${sip.stack.transport.udp.port:5060}")
    private int udpPort;

    @Value("${sip.stack.transport.tcp.port:5062}")
    private int tcpPort;

    @Value("${sip.stack.transport.tls.port:5061}")
    private int tlsPort;

    @Value("${sip.stack.thread-pool.core-size:16}")
    private int corePoolSize;

    @Value("${sip.stack.thread-pool.max-size:64}")
    private int maxPoolSize;

    @Value("${sip.stack.thread-pool.queue-capacity:10000}")
    private int queueCapacity;

    @Value("${sip.stack.thread-pool.keep-alive-seconds:60}")
    private int keepAliveSeconds;

    @Value("${sip.stack.outbound-proxy:#{null}}")
    private String outboundProxy;

    @Value("${ims.pcscf.url:#{null}}")
    private String pcscfUrl;

    @Value("${sip.stack.timeouts.timer-t1:500}")
    private int timerT1;

    @Value("${sip.stack.timeouts.timer-t2:4000}")
    private int timerT2;

    @Value("${sip.stack.timeouts.timer-t4:5000}")
    private int timerT4;

    @Value("${sip.stack.timeouts.timer-td:32000}")
    private int timerTd;

    @Bean(name = "sipThreadPool")
    public ExecutorService sipThreadPool() {
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                corePoolSize, maxPoolSize, keepAliveSeconds, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(queueCapacity),
                new ThreadPoolExecutor.CallerRunsPolicy());
        executor.allowCoreThreadTimeOut(true);
        return executor;
    }

    @Bean
    public SipStack sipStack(SipFactory sipFactory) throws PeerUnavailableException {
        Properties properties = new Properties();
        properties.setProperty("javax.sip.STACK_NAME", "tcpaas-ims-adapter");
        properties.setProperty("javax.sip.IP_ADDRESS", "0.0.0.0");
        properties.setProperty("javax.sip.RETRANSMISSION_FILTER", "true");
        properties.setProperty("javax.sip.AUTOMATIC_DIALOG_SUPPORT", "off");
        properties.setProperty("javax.sip.CANCEL_CLIENT_TRANSACTION_CHECKED", "true");
        properties.setProperty("gov.nist.javax.sip.TRACE_LEVEL", "32");
        properties.setProperty("gov.nist.javax.sip.DEBUG_LOG", "logs/sip-debug.log");
        properties.setProperty("gov.nist.javax.sip.SERVER_LOG", "logs/sip-server.log");
        properties.setProperty("gov.nist.javax.sip.LOG_MESSAGE_CONTENT", "true");
        properties.setProperty("gov.nist.javax.sip.CACHE_SIP_MESSAGES", "true");
        properties.setProperty("gov.nist.javax.sip.READ_TIMEOUT", String.valueOf(timerT1));
        properties.setProperty("gov.nist.javax.sip.THREAD_POOL_SIZE", String.valueOf(maxPoolSize));
        properties.setProperty("gov.nist.javax.sip.MAX_CONNECTIONS", String.valueOf(queueCapacity));
        properties.setProperty("gov.nist.javax.sip.MAX_SERVER_TRANSACTIONS", String.valueOf(50000));
        properties.setProperty("gov.nist.javax.sip.DELIVER_UNSOLICITED_NOTIFY", "true");
        properties.setProperty("gov.nist.javax.sip.MAX_MESSAGE_SIZE", "1048576");
        properties.setProperty("gov.nist.javax.sip.CONGESTION_CONTROL_ENABLED", "true");
        properties.setProperty("gov.nist.javax.sip.PASS_INVITE_NON_2XX_ACK_TO_LISTENER", "true");
        properties.setProperty("gov.nist.javax.sip.REACHABILITY_CHECK_ENABLED", "true");

        if (outboundProxy != null && !outboundProxy.isEmpty()) {
            properties.setProperty("javax.sip.OUTBOUND_PROXY", outboundProxy);
            log.info("SIP outbound proxy set to: {}", outboundProxy);
        } else if (pcscfUrl != null && !pcscfUrl.isEmpty()) {
            properties.setProperty("javax.sip.OUTBOUND_PROXY", pcscfUrl);
            log.info("SIP outbound proxy (from ims.pcscf.url) set to: {}", pcscfUrl);
        }

        properties.setProperty("javax.sip.TIMER_T1", String.valueOf(timerT1));
        properties.setProperty("javax.sip.TIMER_T2", String.valueOf(timerT2));
        properties.setProperty("javax.sip.TIMER_T4", String.valueOf(timerT4));
        properties.setProperty("javax.sip.TIMER_D", String.valueOf(timerTd));

        return sipFactory.createSipStack(properties);
    }

    @Bean
    public SipFactory sipFactory() {
        return SipFactory.getInstance();
    }

    @Bean
    public AddressFactory addressFactory(SipFactory sipFactory) throws PeerUnavailableException {
        return sipFactory.createAddressFactory();
    }

    @Bean
    public HeaderFactory headerFactory(SipFactory sipFactory) throws PeerUnavailableException {
        return sipFactory.createHeaderFactory();
    }

    @Bean
    public MessageFactory messageFactory(SipFactory sipFactory) throws PeerUnavailableException {
        return sipFactory.createMessageFactory();
    }
}
