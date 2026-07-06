package com.tcpaas.ims.adapter.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.*;

@Slf4j
@Configuration
public class DiameterStackConfig {

    @Value("${diameter.stack.local.origin-host:ims-adapter.tcpaas.ims.com}")
    private String originHost;

    @Value("${diameter.stack.local.origin-realm:tcpaas.ims.com}")
    private String originRealm;

    @Value("${diameter.stack.local.vendor-id:10415}")
    private int vendorId;

    @Value("${diameter.stack.local.product-name:TCPaaS-IMS-Adapter}")
    private String productName;

    @Value("${diameter.stack.local.auth-application-id:16777216}")
    private long authApplicationId;

    @Value("${diameter.stack.local.acct-application-id:16777217}")
    private long acctApplicationId;

    @Value("${diameter.stack.local.vendor-specific-application-id:10415}")
    private long vendorSpecificApplicationId;

    @Value("${diameter.stack.thread-pool.core-size:8}")
    private int corePoolSize;

    @Value("${diameter.stack.thread-pool.max-size:32}")
    private int maxPoolSize;

    @Value("${diameter.stack.timeouts.connection:5000}")
    private int connectionTimeout;

    @Value("${diameter.stack.timeouts.request:10000}")
    private int requestTimeout;

    @Value("${diameter.stack.timeouts.answer:10000}")
    private int answerTimeout;

    @Value("${diameter.stack.timeouts.watchdog-interval:30000}")
    private int watchdogInterval;

    @Bean(name = "diameterThreadPool")
    public ExecutorService diameterThreadPool() {
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                corePoolSize, maxPoolSize, 60L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(5000),
                new ThreadPoolExecutor.CallerRunsPolicy());
        executor.allowCoreThreadTimeOut(true);
        return executor;
    }

    @Bean(name = "diameterScheduler")
    public ScheduledExecutorService diameterScheduler() {
        return Executors.newScheduledThreadPool(corePoolSize, r -> {
            Thread t = new Thread(r, "diameter-scheduler");
            t.setDaemon(true);
            return t;
        });
    }

    public String getOriginHost() { return originHost; }
    public String getOriginRealm() { return originRealm; }
    public int getVendorId() { return vendorId; }
    public String getProductName() { return productName; }
    public long getAuthApplicationId() { return authApplicationId; }
    public long getAcctApplicationId() { return acctApplicationId; }
    public long getVendorSpecificApplicationId() { return vendorSpecificApplicationId; }
    public int getConnectionTimeout() { return connectionTimeout; }
    public int getRequestTimeout() { return requestTimeout; }
    public int getAnswerTimeout() { return answerTimeout; }
    public int getWatchdogInterval() { return watchdogInterval; }
}
