package com.tcpaas.ims.adapter.sip;

import com.tcpaas.ims.adapter.model.SipMessage;
import com.tcpaas.ims.adapter.model.SipSession;
import com.tcpaas.ims.adapter.model.SipTransaction;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.sip.Dialog;
import javax.sip.ResponseEvent;
import javax.sip.header.*;
import javax.sip.message.Response;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class SipResponseHandler {

    private final SipSessionManager sessionManager;

    public SipMessage handleResponse(ResponseEvent responseEvent) {
        Response response = responseEvent.getResponse();
        Dialog dialog = responseEvent.getDialog();

        SipMessage sipMessage = parseResponse(response);

        String callId = SipHeaderUtils.extractCallId(response);
        SipSession session = sessionManager.getSessionByCallId(callId);

        if (session != null) {
            session.touch();
            updateSessionState(session, response.getStatusCode());
            sessionManager.updateSession(session);
        }

        SipTransaction tx = sessionManager.getTransaction(
                SipHeaderUtils.extractCallId(response),
                SipHeaderUtils.extractCSeq(response));
        if (tx != null) {
            tx.setResponse(sipMessage);
            tx.setState(resolveTransactionState(response.getStatusCode()));
            if (isFinalResponse(response.getStatusCode()) && tx.getFuture() != null) {
                tx.getFuture().complete(sipMessage);
            }
            sessionManager.removeTransaction(tx.getTransactionId());
        }

        log.trace("Handled SIP response: {} {} for call {}",
                response.getStatusCode(), response.getReasonPhrase(), callId);

        return sipMessage;
    }

    public SipMessage handleTimeout(String callId, String method) {
        SipMessage timeoutMsg = SipMessage.builder()
                .statusCode(408)
                .reasonPhrase("Request Timeout")
                .method(method)
                .callId(callId)
                .isRequest(false)
                .timestamp(String.valueOf(System.currentTimeMillis()))
                .build();

        SipTransaction tx = sessionManager.getTransaction(callId, null);
        if (tx != null && tx.getFuture() != null) {
            tx.getFuture().complete(timeoutMsg);
            sessionManager.removeTransaction(tx.getTransactionId());
        }

        SipSession session = sessionManager.getSessionByCallId(callId);
        if (session != null) {
            session.setState(SipSession.SessionState.TERMINATED);
            sessionManager.updateSession(session);
        }

        return timeoutMsg;
    }

    public SipMessage handleError(String callId, String method, String errorMessage) {
        SipMessage errorMsg = SipMessage.builder()
                .statusCode(503)
                .reasonPhrase("Service Unavailable")
                .method(method)
                .callId(callId)
                .isRequest(false)
                .timestamp(String.valueOf(System.currentTimeMillis()))
                .build();

        SipTransaction tx = sessionManager.getTransaction(callId, null);
        if (tx != null && tx.getFuture() != null) {
            tx.getFuture().complete(errorMsg);
            sessionManager.removeTransaction(tx.getTransactionId());
        }
        return errorMsg;
    }

    private SipMessage parseResponse(Response response) {
        SipMessage.SipMessageBuilder builder = SipMessage.builder()
                .sipVersion("SIP/2.0")
                .statusCode(response.getStatusCode())
                .reasonPhrase(response.getReasonPhrase())
                .isRequest(false)
                .createdAt(System.currentTimeMillis())
                .customHeaders(new HashMap<>());

        CallIdHeader callId = (CallIdHeader) response.getHeader(CallIdHeader.NAME);
        if (callId != null) builder.callId(callId.getCallId());

        FromHeader from = (FromHeader) response.getHeader(FromHeader.NAME);
        if (from != null) {
            builder.fromHeader(from.getAddress().toString());
            builder.fromTag(from.getTag());
        }

        ToHeader to = (ToHeader) response.getHeader(ToHeader.NAME);
        if (to != null) {
            builder.toHeader(to.getAddress().toString());
            builder.toTag(to.getTag());
        }

        CSeqHeader cseq = (CSeqHeader) response.getHeader(CSeqHeader.NAME);
        if (cseq != null) {
            builder.cSeq(String.valueOf(cseq.getSeqNumber()));
            builder.method(cseq.getMethod());
        }

        ContactHeader contact = (ContactHeader) response.getHeader(ContactHeader.NAME);
        if (contact != null) builder.contact(contact.getAddress().toString());

        ContentTypeHeader ct = (ContentTypeHeader) response.getHeader(ContentTypeHeader.NAME);
        if (ct != null) builder.contentType(ct.getContentType());

        if (response.getRawContent() != null) {
            builder.body(new String(response.getRawContent()));
            builder.contentLength(String.valueOf(response.getRawContent().length));
        }

        return builder.build();
    }

    private void updateSessionState(SipSession session, int statusCode) {
        if (statusCode >= 100 && statusCode < 200) {
            session.setState(SipSession.SessionState.PROCEEDING);
        } else if (statusCode >= 200 && statusCode < 300) {
            if (session.getState() == SipSession.SessionState.INITIATING) {
                session.setState(SipSession.SessionState.CONFIRMED);
            }
        } else if (statusCode >= 300 && statusCode < 400) {
            session.setState(SipSession.SessionState.PROCEEDING);
        } else {
            session.setState(SipSession.SessionState.TERMINATED);
        }
    }

    private SipTransaction.TransactionState resolveTransactionState(int statusCode) {
        if (statusCode >= 100 && statusCode < 200) return SipTransaction.TransactionState.PROCEEDING;
        if (statusCode >= 200 && statusCode < 300) return SipTransaction.TransactionState.COMPLETED;
        if (statusCode >= 300 && statusCode < 700) return SipTransaction.TransactionState.TERMINATED;
        return SipTransaction.TransactionState.TRYING;
    }

    private boolean isFinalResponse(int statusCode) {
        return statusCode >= 200;
    }
}
