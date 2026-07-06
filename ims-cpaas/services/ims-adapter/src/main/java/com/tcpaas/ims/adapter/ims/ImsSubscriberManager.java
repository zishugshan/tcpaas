package com.tcpaas.ims.adapter.ims;

import com.tcpaas.ims.adapter.model.ImsSubscriber;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class ImsSubscriberManager {

    private final ConcurrentHashMap<String, ImsSubscriber> subscribers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> identityToSubscriberMap = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        log.info("IMS Subscriber Manager initialized");
    }

    public ImsSubscriber registerSubscriber(String publicIdentity, String privateIdentity) {
        ImsSubscriber subscriber = ImsSubscriber.create(publicIdentity, privateIdentity);
        subscriber.setRegistered(true);
        subscriber.setState(ImsSubscriber.SubscriberState.ACTIVE);

        subscribers.put(subscriber.getSubscriberId(), subscriber);
        identityToSubscriberMap.put(publicIdentity, subscriber.getSubscriberId());

        log.info("Registered subscriber: {} (IMPU={}, IMPI={})",
                subscriber.getSubscriberId(), publicIdentity, privateIdentity);
        return subscriber;
    }

    public Optional<ImsSubscriber> getSubscriber(String subscriberId) {
        return Optional.ofNullable(subscribers.get(subscriberId));
    }

    public Optional<ImsSubscriber> findSubscriberByIdentity(String publicIdentity) {
        String subscriberId = identityToSubscriberMap.get(publicIdentity);
        if (subscriberId != null) {
            return Optional.ofNullable(subscribers.get(subscriberId));
        }
        return subscribers.values().stream()
                .filter(s -> s.getPublicIdentity().equals(publicIdentity))
                .findFirst();
    }

    public void deregisterSubscriber(String subscriberId) {
        ImsSubscriber subscriber = subscribers.remove(subscriberId);
        if (subscriber != null) {
            identityToSubscriberMap.remove(subscriber.getPublicIdentity());
            subscriber.setRegistered(false);
            subscriber.setState(ImsSubscriber.SubscriberState.DEREGISTERED);
            log.info("Deregistered subscriber: {}", subscriberId);
        }
    }

    public void updateSubscriber(ImsSubscriber subscriber) {
        subscribers.put(subscriber.getSubscriberId(), subscriber);
        identityToSubscriberMap.put(subscriber.getPublicIdentity(), subscriber.getSubscriberId());
    }

    public void setSubscriberBarring(String publicIdentity, boolean barred) {
        findSubscriberByIdentity(publicIdentity).ifPresent(sub -> {
            sub.setBarred(barred);
            sub.setState(barred ? ImsSubscriber.SubscriberState.BARRED : ImsSubscriber.SubscriberState.ACTIVE);
            updateSubscriber(sub);
            log.info("Subscriber {} barring set to {}", publicIdentity, barred);
        });
    }

    public List<ImsSubscriber> getAllSubscribers() {
        return new ArrayList<>(subscribers.values());
    }

    public List<ImsSubscriber> getSubscribersByState(ImsSubscriber.SubscriberState state) {
        return subscribers.values().stream()
                .filter(s -> s.getState() == state)
                .toList();
    }

    public int getActiveSubscriberCount() {
        return (int) subscribers.values().stream()
                .filter(ImsSubscriber::isRegistered)
                .count();
    }

    public void clear() {
        subscribers.clear();
        identityToSubscriberMap.clear();
        log.info("Subscriber cache cleared");
    }
}
