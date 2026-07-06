package com.tcpaas.voice.service;

import com.tcpaas.voice.dto.CallQueueRequest;
import com.tcpaas.voice.dto.CallQueueResponse;
import com.tcpaas.voice.exception.CallQueueNotFoundException;
import com.tcpaas.voice.mapper.VoiceMapper;
import com.tcpaas.voice.model.CallQueue;
import com.tcpaas.voice.model.VoiceCall;
import com.tcpaas.voice.model.VoiceCallStatus;
import com.tcpaas.voice.repository.CallQueueRepository;
import com.tcpaas.voice.repository.VoiceCallRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CallQueueService {

    private final CallQueueRepository queueRepository;
    private final VoiceCallRepository callRepository;
    private final VoiceMapper voiceMapper;

    private final Map<String, Queue<QueuedCall>> activeQueues = new HashMap<>();
    private final Map<String, Object> queueLocks = new HashMap<>();

    @Transactional
    public CallQueueResponse createQueue(CallQueueRequest request, String tenantId, String orgId, String projectId) {
        CallQueue queue = voiceMapper.toCallQueue(request);
        queue.setTenantId(tenantId);
        queue.setOrgId(orgId);
        queue.setProjectId(projectId);

        if (request.getAgentIds() != null) {
            try {
                queue.setAgentIds(new com.fasterxml.jackson.databind.ObjectMapper()
                        .writeValueAsString(request.getAgentIds()));
            } catch (Exception e) {
                log.warn("Failed to serialize agent IDs", e);
            }
        }
        if (request.getSkills() != null) {
            try {
                queue.setSkills(new com.fasterxml.jackson.databind.ObjectMapper()
                        .writeValueAsString(request.getSkills()));
            } catch (Exception e) {
                log.warn("Failed to serialize skills", e);
            }
        }

        queue = queueRepository.save(queue);
        log.info("Call queue created: queueId={}, name={}, strategy={}",
                queue.getQueueId(), request.getName(), request.getStrategy());
        return voiceMapper.toCallQueueResponse(queue);
    }

    public CallQueueResponse getQueue(String queueId) {
        CallQueue queue = queueRepository.findByQueueId(queueId)
                .orElseThrow(() -> new CallQueueNotFoundException(queueId));
        return voiceMapper.toCallQueueResponse(queue);
    }

    public List<CallQueueResponse> getAllQueues(String tenantId) {
        return voiceMapper.toCallQueueResponseList(queueRepository.findByTenantId(tenantId));
    }

    @Transactional
    public CallQueueResponse updateQueue(String queueId, CallQueueRequest request) {
        CallQueue queue = queueRepository.findByQueueId(queueId)
                .orElseThrow(() -> new CallQueueNotFoundException(queueId));

        if (request.getName() != null) queue.setName(request.getName());
        if (request.getDescription() != null) queue.setDescription(request.getDescription());
        if (request.getStrategy() != null) queue.setStrategy(request.getStrategy());
        if (request.getMaxWaitTimeSeconds() != null)
            queue.setMaxWaitTimeSeconds(request.getMaxWaitTimeSeconds());
        if (request.getMaxQueueSize() != null) queue.setMaxQueueSize(request.getMaxQueueSize());
        if (request.getMusicOnHoldUrl() != null) queue.setMusicOnHoldUrl(request.getMusicOnHoldUrl());
        if (request.getEnabled() != null) queue.setEnabled(request.getEnabled());
        if (request.getWrapUpTime() != null) queue.setWrapUpTime(request.getWrapUpTime());

        queue = queueRepository.save(queue);
        return voiceMapper.toCallQueueResponse(queue);
    }

    @Transactional
    public void deleteQueue(String queueId) {
        CallQueue queue = queueRepository.findByQueueId(queueId)
                .orElseThrow(() -> new CallQueueNotFoundException(queueId));
        queueRepository.delete(queue);
        activeQueues.remove(queueId);
        log.info("Call queue deleted: queueId={}", queueId);
    }

    @Transactional
    public void enqueueCall(String callId, String queueId) {
        CallQueue queue = queueRepository.findByQueueId(queueId)
                .orElseThrow(() -> new CallQueueNotFoundException(queueId));

        VoiceCall voiceCall = callRepository.findByCallId(callId)
                .orElseThrow(() -> new RuntimeException("Call not found: " + callId));

        if (!queue.getEnabled()) {
            throw new IllegalStateException("Queue " + queueId + " is disabled");
        }

        long queueSize = getQueueSize(queueId);
        if (queue.getMaxQueueSize() != null && queueSize >= queue.getMaxQueueSize()) {
            voiceCall.setStatus(VoiceCallStatus.FAILED);
            voiceCall.setErrorMessage("Queue full");
            callRepository.save(voiceCall);
            throw new IllegalStateException("Queue " + queueId + " is full");
        }

        voiceCall.setQueueId(queueId);
        voiceCall.setStatus(VoiceCallStatus.QUEUED);
        callRepository.save(voiceCall);

        QueuedCall queuedCall = new QueuedCall(callId, queueId, voiceCall.getFromNumber(),
                voiceCall.getToNumber(), System.currentTimeMillis(), 0);

        synchronized (getQueueLock(queueId)) {
            Queue<QueuedCall> queueInstance = activeQueues.computeIfAbsent(queueId,
                    k -> createQueueInstance(queue.getStrategy()));
            queueInstance.offer(queuedCall);
        }

        log.info("Call {} enqueued to queue {} (position {})", callId, queueId, queueSize + 1);
    }

    @Transactional
    public String dequeueCall(String queueId) {
        synchronized (getQueueLock(queueId)) {
            Queue<QueuedCall> queueInstance = activeQueues.get(queueId);
            if (queueInstance == null || queueInstance.isEmpty()) return null;

            QueuedCall queuedCall = queueInstance.poll();
            if (queuedCall == null) return null;

            long waitTime = System.currentTimeMillis() - queuedCall.getEnqueuedAt();
            log.info("Call {} dequeued from queue {} after {}ms wait",
                    queuedCall.getCallId(), queueId, waitTime);

            return queuedCall.getCallId();
        }
    }

    public List<String> getQueuedCallIds(String queueId) {
        synchronized (getQueueLock(queueId)) {
            Queue<QueuedCall> queueInstance = activeQueues.get(queueId);
            if (queueInstance == null) return List.of();
            return queueInstance.stream().map(QueuedCall::getCallId).collect(Collectors.toList());
        }
    }

    public long getQueueSize(String queueId) {
        synchronized (getQueueLock(queueId)) {
            Queue<QueuedCall> queueInstance = activeQueues.get(queueId);
            return queueInstance == null ? 0 : queueInstance.size();
        }
    }

    public long getQueueWaitTime(String queueId) {
        synchronized (getQueueLock(queueId)) {
            Queue<QueuedCall> queueInstance = activeQueues.get(queueId);
            if (queueInstance == null || queueInstance.isEmpty()) return 0;
            QueuedCall oldest = queueInstance.peek();
            if (oldest == null) return 0;
            return System.currentTimeMillis() - oldest.getEnqueuedAt();
        }
    }

    @Transactional
    public void removeFromQueue(String callId, String queueId) {
        synchronized (getQueueLock(queueId)) {
            Queue<QueuedCall> queueInstance = activeQueues.get(queueId);
            if (queueInstance == null) return;
            queueInstance.removeIf(qc -> qc.getCallId().equals(callId));
        }
    }

    private Queue<QueuedCall> createQueueInstance(String strategy) {
        return switch (strategy != null ? strategy.toUpperCase() : "FIFO") {
            case "PRIORITY" -> new PriorityBlockingQueue<>(
                    100, Comparator.comparingInt(QueuedCall::getPriority).reversed()
                            .thenComparingLong(QueuedCall::getEnqueuedAt));
            case "LIFO" -> new java.util.ArrayDeque<>();
            default -> new ConcurrentLinkedQueue<>();
        };
    }

    private Object getQueueLock(String queueId) {
        return queueLocks.computeIfAbsent(queueId, k -> new Object());
    }

    public CallQueue getQueueEntity(String queueId) {
        return queueRepository.findByQueueId(queueId)
                .orElseThrow(() -> new CallQueueNotFoundException(queueId));
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    public static class QueuedCall {
        private final String callId;
        private final String queueId;
        private final String from;
        private final String to;
        private final long enqueuedAt;
        private final int priority;
    }
}
