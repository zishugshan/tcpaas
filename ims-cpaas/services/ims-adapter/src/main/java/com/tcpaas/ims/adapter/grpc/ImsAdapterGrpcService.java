package com.tcpaas.ims.adapter.grpc;

import com.tcpaas.ims.adapter.ims.*;
import com.tcpaas.ims.adapter.service.*;
import com.tcpaas.ims.adapter.model.*;
import com.tcpaas.ims.adapter.sip.*;
import com.tcpaas.ims.adapter.diameter.DiameterNodeManager;
import io.grpc.Context;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sip.ClientTransaction;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImsAdapterGrpcService extends ImsAdapterGrpc.ImsAdapterImplBase {

    private final String[] SMS_METHODS = {"MESSAGE"};
    private final java.util.concurrent.ScheduledExecutorService smsTimer =
            java.util.concurrent.Executors.newScheduledThreadPool(2, r -> {
                Thread t = new Thread(r, "sms-timer");
                t.setDaemon(true);
                return t;
            });

    private final SipRequestBuilder sipRequestBuilder;
    private final ImsRegistrationHandler registrationHandler;
    private final ImsCallControl callControl;
    private final ImsSubscriberManager subscriberManager;
    private final ImsCharging chargingService;
    private final ImsEmergencyHandler emergencyHandler;
    private final SipRoutingService sipRoutingService;
    private final SipSessionManager sipSessionManager;
    private final MediaRelayService mediaRelayService;
    private final HealthCheckService healthCheckService;
    private final NumberTranslationService numberTranslationService;
    private final ImsServiceProfileService profileService;
    private final SipProviderManager sipProviderManager;
    private final DiameterNodeManager diameterNodeManager;

    @Value("${ims.home-domain:ims.mnc034.mcc404.3gppnetwork.org}")
    private String homeDomain;

    // ==================== SIP Endpoint Management ====================

    @Override
    public void registerSipEndpoint(RegisterSipEndpointRequest request,
                                     StreamObserver<RegisterSipEndpointResponse> responseObserver) {
        try {
            ImsRegistration registration = registrationHandler.registerSubscriber(
                    request.getSipUri(), request.getAuthUsername(),
                    homeDomain, "SIP-Digest",
                    request.getAuthPassword(), request.getContact(),
                    request.getExpires());

            RegisterSipEndpointResponse response = RegisterSipEndpointResponse.newBuilder()
                    .setSuccess(true)
                    .setCallId(registration.getRegistrationId())
                    .setExpires(registration.getExpires())
                    .setServer("TCPaaS-IMS-Adapter/1.0")
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            log.error("gRPC registerSipEndpoint failed: {}", e.getMessage());
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Registration failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void deregisterSipEndpoint(DeregisterSipEndpointRequest request,
                                       StreamObserver<DeregisterSipEndpointResponse> responseObserver) {
        try {
            registrationHandler.deregisterSubscriber(request.getSipUri(), request.getAuthUsername());
            responseObserver.onNext(DeregisterSipEndpointResponse.newBuilder()
                    .setSuccess(true).build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Deregistration failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void queryRegistration(QueryRegistrationRequest request,
                                   StreamObserver<QueryRegistrationResponse> responseObserver) {
        try {
            Optional<ImsRegistration> reg = registrationHandler.getRegistration(request.getSipUri());
            if (reg.isPresent() && reg.get().isRegistered()) {
                ImsRegistration r = reg.get();
                responseObserver.onNext(QueryRegistrationResponse.newBuilder()
                        .setRegistered(true)
                        .setSipUri(r.getPublicIdentity())
                        .setContact(r.getContact() != null ? r.getContact() : "")
                        .setExpires((int) r.remainingLifetime() / 1000)
                        .setCseq(r.getCseq())
                        .addAllServiceRoutes(r.getServiceRoutes())
                        .build());
            } else {
                responseObserver.onNext(QueryRegistrationResponse.newBuilder()
                        .setRegistered(false)
                        .setSipUri(request.getSipUri())
                        .build());
            }
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Query failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    // ==================== SIP Session Control ====================

    @Override
    public void createSipSession(CreateSipSessionRequest request,
                                  StreamObserver<CreateSipSessionResponse> responseObserver) {
        try {
            SipSession session = callControl.createCall(
                    request.getFromUri(), request.getToUri(),
                    request.getFromDisplay(), request.getToDisplay(),
                    request.getSdpBody());

            CreateSipSessionResponse response = CreateSipSessionResponse.newBuilder()
                    .setSuccess(true)
                    .setSessionId(session.getSessionId())
                    .setCallId(session.getCallId())
                    .setSdpAnswer(session.getSdpOffer())
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Call creation failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void terminateSipSession(TerminateSipSessionRequest request,
                                     StreamObserver<TerminateSipSessionResponse> responseObserver) {
        try {
            callControl.hangupCall(request.getSessionId());
            responseObserver.onNext(TerminateSipSessionResponse.newBuilder()
                    .setSuccess(true).build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Termination failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void modifySipSession(ModifySipSessionRequest request,
                                  StreamObserver<ModifySipSessionResponse> responseObserver) {
        try {
            callControl.modifySession(request.getSessionId(), request.getSdpBody());
            responseObserver.onNext(ModifySipSessionResponse.newBuilder()
                    .setSuccess(true).build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Modification failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void getSipSession(GetSipSessionRequest request,
                               StreamObserver<SipSessionInfo> responseObserver) {
        try {
            SipSession session = callControl.getSession(request.getSessionId());
            if (session != null) {
                SipSessionInfo info = SipSessionInfo.newBuilder()
                        .setSessionId(session.getSessionId())
                        .setCallId(session.getCallId())
                        .setFromUri(session.getFromUri())
                        .setToUri(session.getToUri())
                        .setState(session.getState().name())
                        .setSdpBody(session.getSdpOffer() != null ? session.getSdpOffer() : "")
                        .setContact(session.getContact() != null ? session.getContact() : "")
                        .setCreatedAt(session.getCreatedTimestamp())
                        .setLastActivity(session.getLastActivityTimestamp())
                        .build();
                responseObserver.onNext(info);
            } else {
                responseObserver.onNext(SipSessionInfo.newBuilder()
                        .setSessionId(request.getSessionId())
                        .setState("NOT_FOUND")
                        .build());
            }
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription("Session not found: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void listSipSessions(ListSipSessionsRequest request,
                                 StreamObserver<ListSipSessionsResponse> responseObserver) {
        try {
            List<SipSession> sessions = sipSessionManager.listSessions();
            ListSipSessionsResponse.Builder builder = ListSipSessionsResponse.newBuilder()
                    .setTotalCount(sessions.size());

            for (SipSession session : sessions) {
                SipSessionInfo info = SipSessionInfo.newBuilder()
                        .setSessionId(session.getSessionId())
                        .setCallId(session.getCallId())
                        .setFromUri(session.getFromUri() != null ? session.getFromUri() : "")
                        .setToUri(session.getToUri() != null ? session.getToUri() : "")
                        .setState(session.getState().name())
                        .setCreatedAt(session.getCreatedTimestamp())
                        .setLastActivity(session.getLastActivityTimestamp())
                        .build();
                builder.addSessions(info);
            }
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("List failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    // ==================== SMS Operations ====================

    @Override
    public void sendSms(SendSmsRequest request,
                         StreamObserver<SendSmsResponse> responseObserver) {
        try {
            String fromUri = "sip:" + request.getFrom() + "@" + homeDomain;
            String toUri = "sip:" + request.getTo() + "@" + homeDomain;
            String body = request.getBody();
            String contentType = "text/plain; charset=UTF-8";
            String callId = SipHeaderUtils.buildCallId();
            String branchId = SipHeaderUtils.buildBranchId();
            int cseq = 1;

            List<String> routes = new ArrayList<>();

            javax.sip.message.Request sipRequest = sipRequestBuilder.buildMessage(
                    fromUri, toUri, body, request.getFromDisplay(),
                    contentType, callId, branchId, cseq, routes);

            CompletableFuture<com.tcpaas.ims.adapter.model.SipMessage> future = new CompletableFuture<>();
            SipTransaction tx = SipTransaction.createClient("MESSAGE", 30000);
            tx.setCallId(callId);
            tx.setCseq(String.valueOf(cseq));
            tx.setFuture(future);
            tx.setRequest(com.tcpaas.ims.adapter.model.SipMessage.builder()
                    .method("MESSAGE").callId(callId).build());
            sipSessionManager.registerTransaction(tx);

            ClientTransaction clientTx = sipProviderManager.sendRequest(sipRequest, "UDP");
            log.info("Sent SIP MESSAGE: callId={} from={} to={}", callId, fromUri, toUri);

            com.tcpaas.ims.adapter.model.SipMessage response = future.get(30, TimeUnit.SECONDS);

            boolean success = response.getStatusCode() >= 200 && response.getStatusCode() < 300;
            String messageId = success ? UUID.randomUUID().toString() : "";
            String errorMsg = success ? null : response.getStatusCode() + " " + response.getReasonPhrase();

            responseObserver.onNext(SendSmsResponse.newBuilder()
                    .setSuccess(success)
                    .setMessageId(messageId)
                    .setStatusCode(response.getStatusCode())
                    .setReasonPhrase(response.getReasonPhrase())
                    .setErrorMessage(errorMsg != null ? errorMsg : "")
                    .build());
            responseObserver.onCompleted();
        } catch (java.util.concurrent.TimeoutException e) {
            log.error("SMS send timeout: {}", e.getMessage());
            responseObserver.onNext(SendSmsResponse.newBuilder()
                    .setSuccess(false)
                    .setStatusCode(408)
                    .setReasonPhrase("Request Timeout")
                    .setErrorMessage("SIP MESSAGE timed out")
                    .build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            log.error("SMS send failed: {}", e.getMessage());
            responseObserver.onNext(SendSmsResponse.newBuilder()
                    .setSuccess(false)
                    .setStatusCode(500)
                    .setReasonPhrase("Internal Server Error")
                    .setErrorMessage("SMS delivery failed: " + e.getMessage())
                    .build());
            responseObserver.onCompleted();
        }
    }

    // ==================== IMS Subscriber Management ====================

    @Override
    public void registerImsSubscriber(RegisterImsSubscriberRequest request,
                                       StreamObserver<RegisterImsSubscriberResponse> responseObserver) {
        try {
            ImsRegistration registration = registrationHandler.registerSubscriber(
                    request.getPublicIdentity(), request.getPrivateIdentity(),
                    request.getRealm(), request.getAuthenticationScheme(),
                    request.getSipPassword(), null, 3600);

            RegisterImsSubscriberResponse response = RegisterImsSubscriberResponse.newBuilder()
                    .setSuccess(true)
                    .setSubscriberId(registration.getRegistrationId())
                    .setScscfName(registration.getScscfName() != null ? registration.getScscfName() : "")
                    .setExpires(registration.getExpires())
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Subscriber registration failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void deregisterImsSubscriber(DeregisterImsSubscriberRequest request,
                                         StreamObserver<DeregisterImsSubscriberResponse> responseObserver) {
        try {
            registrationHandler.deregisterSubscriber(
                    request.getPublicIdentity(), request.getPrivateIdentity());
            responseObserver.onNext(DeregisterImsSubscriberResponse.newBuilder()
                    .setSuccess(true).build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Deregistration failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void getImsSubscriberStatus(GetImsSubscriberStatusRequest request,
                                        StreamObserver<ImsSubscriberStatus> responseObserver) {
        try {
            Optional<ImsRegistration> reg = registrationHandler.getRegistration(
                    request.getPublicIdentity());
            if (reg.isPresent()) {
                ImsRegistration r = reg.get();
                ImsSubscriberStatus status = ImsSubscriberStatus.newBuilder()
                        .setRegistered(r.isRegistered())
                        .setPublicIdentity(r.getPublicIdentity())
                        .setPrivateIdentity(r.getPrivateIdentity() != null ? r.getPrivateIdentity() : "")
                        .setScscfName(r.getScscfName() != null ? r.getScscfName() : "")
                        .setRegistrationState(r.getState().name())
                        .setExpires((int) (r.remainingLifetime() / 1000))
                        .setContact(r.getContact() != null ? r.getContact() : "")
                        .setLastRegistered(r.getLastModifiedTimestamp())
                        .build();
                responseObserver.onNext(status);
            } else {
                responseObserver.onNext(ImsSubscriberStatus.newBuilder()
                        .setPublicIdentity(request.getPublicIdentity())
                        .setRegistered(false)
                        .build());
            }
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Status query failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    // ==================== Diameter Operations ====================

    @Override
    public void sendDiameterRequest(DiameterRequest request,
                                     StreamObserver<DiameterResponse> responseObserver) {
        try {
            com.tcpaas.ims.adapter.model.DiameterMessage msg =
                    com.tcpaas.ims.adapter.model.DiameterMessage.builder()
                            .commandCode(request.getCommandCode())
                            .applicationId(request.getApplicationId())
                            .request(request.getIsRequest())
                            .destinationHost(request.getDestinationHost())
                            .destinationRealm(request.getDestinationRealm())
                            .build();

            for (DiameterAvpProto avpProto : request.getAvpsList()) {
                msg.getAvps().add(DiameterAvp.createOctetString(
                        avpProto.getCode(), avpProto.getValue().toByteArray(), avpProto.getMandatory()));
            }

            String peerId = "peer-" + msg.getDestinationHost() + "-3868";
            java.util.concurrent.CompletableFuture<com.tcpaas.ims.adapter.model.DiameterMessage> future =
                    diameterNodeManager.sendRequest(msg, msg.getDestinationHost(), 3868);
            com.tcpaas.ims.adapter.model.DiameterMessage response = future.get(10, TimeUnit.SECONDS);

            DiameterResponse.Builder respBuilder = DiameterResponse.newBuilder()
                    .setCommandCode((int) response.getCommandCode())
                    .setResultCode((int) response.getResultCode());

            if (!response.isSuccess()) {
                respBuilder.setErrorMessage("Diameter error: " + response.getResultCode());
            }

            responseObserver.onNext(respBuilder.build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Diameter request failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void diameterMultimediaAuth(DiameterMultimediaAuthRequest request,
                                        StreamObserver<DiameterMultimediaAuthResponse> responseObserver) {
        try {
            ImsRegistration registration = registrationHandler.registerSubscriber(
                    request.getPublicIdentity(), request.getPrivateIdentity(),
                    homeDomain, request.getAuthProtocol(),
                    null, null, 3600);

            DiameterMultimediaAuthResponse response = DiameterMultimediaAuthResponse.newBuilder()
                    .setResultCode(2001)
                    .setServerName(registration.getScscfName() != null ? registration.getScscfName() : "")
                    .addAllSipAuthDataItems(registration.getAuthenticationVectors() != null ?
                            List.of(registration.getAuthenticationVectors()) : List.of())
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("MAR failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void diameterUpdateLocation(DiameterUpdateLocationRequest request,
                                        StreamObserver<DiameterUpdateLocationResponse> responseObserver) {
        try {
            ImsRegistration registration = registrationHandler.registerSubscriber(
                    request.getPublicIdentity(), request.getPrivateIdentity(),
                    homeDomain, "SIP-Digest", null, null, 3600);

            DiameterUpdateLocationResponse response = DiameterUpdateLocationResponse.newBuilder()
                    .setResultCode(2001)
                    .addAllUserData(List.of("<?xml version=\"1.0\"?>"))
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("ULR failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void diameterCancelLocation(DiameterCancelLocationRequest request,
                                        StreamObserver<DiameterCancelLocationResponse> responseObserver) {
        try {
            String publicId = request.getPublicIdentity();
            registrationHandler.deregisterSubscriber(publicId, publicId);

            responseObserver.onNext(DiameterCancelLocationResponse.newBuilder()
                    .setResultCode(2001).build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("CLR failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void diameterInsertSubscriberData(DiameterInsertSubscriberDataRequest request,
                                              StreamObserver<DiameterInsertSubscriberDataResponse> responseObserver) {
        try {
            responseObserver.onNext(DiameterInsertSubscriberDataResponse.newBuilder()
                    .setResultCode(2001).build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("IDR failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void diameterDeleteSubscriberData(DiameterDeleteSubscriberDataRequest request,
                                              StreamObserver<DiameterDeleteSubscriberDataResponse> responseObserver) {
        try {
            responseObserver.onNext(DiameterDeleteSubscriberDataResponse.newBuilder()
                    .setResultCode(2001).build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("DDR failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void diameterAuth(DiameterAuthRequest request,
                              StreamObserver<DiameterAuthResponse> responseObserver) {
        try {
            responseObserver.onNext(DiameterAuthResponse.newBuilder()
                    .setResultCode(2001)
                    .setSessionId(request.getSessionId())
                    .build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Auth failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    // ==================== Media Operations ====================

    @Override
    public void createMediaSession(CreateMediaSessionRequest request,
                                    StreamObserver<CreateMediaSessionResponse> responseObserver) {
        try {
            MediaSession session = mediaRelayService.createMediaSession(
                    request.getSdpOffer(), request.getCodecsList(), request.getSrtpEnabled());

            String sdpAnswer = session.getSdpAnswer() != null ? session.getSdpAnswer() : "";

            CreateMediaSessionResponse response = CreateMediaSessionResponse.newBuilder()
                    .setSuccess(true)
                    .setMediaSessionId(session.getMediaSessionId())
                    .setSdpAnswer(sdpAnswer)
                    .addAllSelectedCodecs(session.getNegotiatedCodecs())
                    .setRtpPort(session.getLocalRtpPort())
                    .setRtcpPort(session.getLocalRtcpPort())
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Media session creation failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void destroyMediaSession(DestroyMediaSessionRequest request,
                                     StreamObserver<DestroyMediaSessionResponse> responseObserver) {
        try {
            mediaRelayService.destroyMediaSession(request.getMediaSessionId());
            responseObserver.onNext(DestroyMediaSessionResponse.newBuilder()
                    .setSuccess(true).build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Media session destruction failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void bridgeMediaSessions(BridgeMediaSessionsRequest request,
                                     StreamObserver<BridgeMediaSessionsResponse> responseObserver) {
        try {
            RtpRelay relay = mediaRelayService.bridgeMediaSessions(
                    request.getMediaSessionAId(), request.getMediaSessionBId());
            responseObserver.onNext(BridgeMediaSessionsResponse.newBuilder()
                    .setSuccess(true)
                    .setBridgeId(relay.getRelayId())
                    .build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Bridge failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void playMedia(PlayMediaRequest request,
                           StreamObserver<PlayMediaResponse> responseObserver) {
        try {
            String playJobId = mediaRelayService.playMedia(
                    request.getMediaSessionId(), request.getMediaUrl(), request.getRepeatCount());
            responseObserver.onNext(PlayMediaResponse.newBuilder()
                    .setSuccess(true)
                    .setPlayJobId(playJobId)
                    .build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Play media failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void stopMedia(StopMediaRequest request,
                           StreamObserver<StopMediaResponse> responseObserver) {
        try {
            mediaRelayService.stopMedia(request.getMediaSessionId(), request.getPlayJobId());
            responseObserver.onNext(StopMediaResponse.newBuilder()
                    .setSuccess(true).build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Stop media failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void allocateRtpPort(AllocateRtpPortRequest request,
                                 StreamObserver<AllocateRtpPortResponse> responseObserver) {
        try {
            int[] ports = mediaRelayService.allocateRtpPorts();
            responseObserver.onNext(AllocateRtpPortResponse.newBuilder()
                    .setSuccess(true)
                    .setRtpPort(ports[0])
                    .setRtcpPort(ports[1])
                    .build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Port allocation failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void releaseRtpPort(ReleaseRtpPortRequest request,
                                StreamObserver<ReleaseRtpPortResponse> responseObserver) {
        try {
            mediaRelayService.releaseRtpPort(request.getRtpPort());
            responseObserver.onNext(ReleaseRtpPortResponse.newBuilder()
                    .setSuccess(true).build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Port release failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void createRtpRelay(CreateRtpRelayRequest request,
                                StreamObserver<CreateRtpRelayResponse> responseObserver) {
        try {
            RtpRelay relay = mediaRelayService.createRtpRelay(
                    request.getSourceSdp(), request.getDestinationSdp(),
                    request.getSrtpEnabled(), request.getRelayType());
            responseObserver.onNext(CreateRtpRelayResponse.newBuilder()
                    .setSuccess(true)
                    .setRelayId(relay.getRelayId())
                    .setLocalSdp(relay.getLocalSdp() != null ? relay.getLocalSdp() : "")
                    .build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("RTP relay creation failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void destroyRtpRelay(DestroyRtpRelayRequest request,
                                 StreamObserver<DestroyRtpRelayResponse> responseObserver) {
        try {
            mediaRelayService.destroyRtpRelay(request.getRelayId());
            responseObserver.onNext(DestroyRtpRelayResponse.newBuilder()
                    .setSuccess(true).build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("RTP relay destruction failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    // ==================== Number Translation ====================

    @Override
    public void enumLookup(EnumLookupRequest request,
                            StreamObserver<EnumLookupResponse> responseObserver) {
        try {
            Optional<String> result = numberTranslationService.enumLookup(request.getPhoneNumber());
            EnumLookupResponse.Builder builder = EnumLookupResponse.newBuilder()
                    .setFound(result.isPresent());
            result.ifPresent(uri -> builder.setSipUri(uri));
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("ENUM lookup failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void numberAnalysis(NumberAnalysisRequest request,
                                StreamObserver<NumberAnalysisResponse> responseObserver) {
        try {
            String type = numberTranslationService.analyzeNumber(
                    request.getPhoneNumber(), request.getCountryCode());
            String normalized = numberTranslationService.formatE164(request.getPhoneNumber());

            responseObserver.onNext(NumberAnalysisResponse.newBuilder()
                    .setPhoneNumber(normalized != null ? normalized : request.getPhoneNumber())
                    .setCountryCode(request.getCountryCode())
                    .setNumberType(type)
                    .build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Number analysis failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    // ==================== Network Status ====================

    @Override
    public void getImsNetworkStatus(GetImsNetworkStatusRequest request,
                                     StreamObserver<GetImsNetworkStatusResponse> responseObserver) {
        try {
            List<NetworkNode> nodes = sipRoutingService.getAllNodes();
            GetImsNetworkStatusResponse.Builder builder = GetImsNetworkStatusResponse.newBuilder()
                    .setOverallHealth(nodes.stream().allMatch(NetworkNode::isReachable));

            for (NetworkNode node : nodes) {
                builder.addNodes(NodeStatus.newBuilder()
                        .setNodeId(node.getNodeId())
                        .setNodeType(node.getType().name())
                        .setHost(node.getHost())
                        .setPort(node.getPort())
                        .setReachable(node.isReachable())
                        .setLatencyMs((int) node.getLatencyMs())
                        .setStatus(node.getStatus().name())
                        .setLastSeen(node.getLastSeenTimestamp())
                        .build());
            }
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Network status failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void getImsNodeStatus(GetImsNodeStatusRequest request,
                                  StreamObserver<GetImsNodeStatusResponse> responseObserver) {
        try {
            Map<String, Object> health = healthCheckService.getNodeHealth(request.getNodeId());
            if (health.containsKey("error")) {
                responseObserver.onError(Status.NOT_FOUND
                        .withDescription((String) health.get("error"))
                        .asRuntimeException());
                return;
            }

            GetImsNodeStatusResponse.Builder builder = GetImsNodeStatusResponse.newBuilder()
                    .setNodeId((String) health.get("nodeId"))
                    .setNodeType((String) health.get("type"))
                    .setHost((String) health.get("host"))
                    .setPort((Integer) health.get("port"))
                    .setReachable((Boolean) health.get("reachable"))
                    .setStatus((String) health.get("status"))
                    .setActiveSessions((Integer) health.getOrDefault("activeSessions", 0))
                    .setLatencyMs((Integer) health.getOrDefault("latencyMs", 0))
                    .setUptimeMs(0);

            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Node status failed: " + e.getMessage())
                    .asRuntimeException());
        }
    }
}
