package com.tcpaas.ims.adapter.diameter;

import com.tcpaas.ims.adapter.model.DiameterAvp;
import com.tcpaas.ims.adapter.model.DiameterMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiameterMessageParser {

    public DiameterMessage parseResponse(byte[] data) {
        return parseMessage(data, false);
    }

    public DiameterMessage parseRequest(byte[] data) {
        return parseMessage(data, true);
    }

    private DiameterMessage parseMessage(byte[] data, boolean expectedRequest) {
        if (data == null || data.length < 20) {
            log.warn("Invalid Diameter message: too short ({} bytes)", data != null ? data.length : 0);
            return null;
        }

        ByteBuffer buffer = ByteBuffer.wrap(data);

        int versionFlags = buffer.get() & 0xFF;
        int version = (versionFlags >> 4) & 0x0F;
        boolean request = (versionFlags & 0x80) != 0;
        boolean proxiable = (versionFlags & 0x40) != 0;
        boolean error = (versionFlags & 0x20) != 0;
        boolean retransmitted = (versionFlags & 0x10) != 0;

        int msgLength = ((buffer.get() & 0xFF) << 16) |
                        ((buffer.get() & 0xFF) << 8) |
                        (buffer.get() & 0xFF);

        long commandCode = ((buffer.get() & 0xFFL) << 16) |
                           ((buffer.get() & 0xFFL) << 8) |
                           (buffer.get() & 0xFFL);

        long applicationId = buffer.getInt() & 0xFFFFFFFFL;
        long hopByHopId = buffer.getInt() & 0xFFFFFFFFL;
        long endToEndId = buffer.getInt() & 0xFFFFFFFFL;

        int avpDataLength = Math.min(msgLength - 20, buffer.remaining());
        if (avpDataLength <= 0) {
            return DiameterMessage.builder()
                    .version(version).request(request).proxiable(proxiable)
                    .error(error).retransmitted(retransmitted)
                    .messageLength(msgLength).commandCode(commandCode)
                    .applicationId(applicationId).hopByHopId(hopByHopId)
                    .endToEndId(endToEndId)
                    .avps(List.of())
                    .build();
        }

        DiameterMessage message = DiameterMessage.builder()
                .version(version).request(request).proxiable(proxiable)
                .error(error).retransmitted(retransmitted)
                .messageLength(msgLength).commandCode(commandCode)
                .applicationId(applicationId).hopByHopId(hopByHopId)
                .endToEndId(endToEndId)
                .build();

        parseAvps(buffer, message);
        extractSessionInfo(message);

        return message;
    }

    public long extractResultCode(DiameterMessage message) {
        return message.getAvps().stream()
                .filter(avp -> avp.getCode() == 268)
                .findFirst()
                .map(DiameterAvp::getUnsigned32Value)
                .orElse(0L);
    }

    public String extractSessionId(DiameterMessage message) {
        return message.getAvps().stream()
                .filter(avp -> avp.getCode() == 263)
                .findFirst()
                .map(DiameterAvp::getUtf8Value)
                .orElse(null);
    }

    public String extractOriginHost(DiameterMessage message) {
        return message.getAvps().stream()
                .filter(avp -> avp.getCode() == 264)
                .findFirst()
                .map(DiameterAvp::getUtf8Value)
                .orElse(null);
    }

    public String extractOriginRealm(DiameterMessage message) {
        return message.getAvps().stream()
                .filter(avp -> avp.getCode() == 296)
                .findFirst()
                .map(DiameterAvp::getUtf8Value)
                .orElse(null);
    }

    public String extractSipAuthDataItem(DiameterMessage message) {
        for (DiameterAvp avp : message.getAvps()) {
            if (avp.getCode() == 612 && avp.getGroupedAvps() != null) {
                for (DiameterAvp grouped : avp.getGroupedAvps()) {
                    if (grouped.getCode() == 613) {
                        return grouped.getUtf8Value();
                    }
                }
            }
        }
        return null;
    }

    public String extractUserData(DiameterMessage message) {
        return message.getAvps().stream()
                .filter(avp -> avp.getCode() == 703 || avp.getCode() == 702)
                .findFirst()
                .map(DiameterAvp::getUtf8Value)
                .orElse(null);
    }

    public boolean isSuccessResponse(DiameterMessage message) {
        long resultCode = extractResultCode(message);
        return resultCode >= 2001 && resultCode < 3000;
    }

    public boolean isDiameterRedirect(DiameterMessage message) {
        long resultCode = extractResultCode(message);
        return resultCode == 3006;
    }

    private void parseAvps(ByteBuffer buffer, DiameterMessage message) {
        while (buffer.remaining() >= 8) {
            int codeAndFlags = buffer.getInt();
            int avpLength = buffer.getInt();

            if (avpLength < 8 || avpLength > buffer.remaining() + 8) break;

            int avpCode = codeAndFlags & 0x00FFFFFF;
            int flags = (codeAndFlags >> 24) & 0xFF;
            boolean vendorSpecific = (flags & 0x80) != 0;
            boolean mandatory = (flags & 0x40) != 0;
            int headerSize = vendorSpecific ? 12 : 8;

            long vendorId = 0;
            if (vendorSpecific) {
                vendorId = buffer.getInt() & 0xFFFFFFFFL;
            }

            int valueLength = avpLength - headerSize;
            if (valueLength < 0) break;

            byte[] value = new byte[valueLength];
            buffer.get(value);

            int padding = (4 - (valueLength % 4)) % 4;
            if (padding > 0 && buffer.remaining() >= padding) {
                buffer.position(buffer.position() + padding);
            }

            DiameterAvp avp = DiameterAvp.builder()
                    .code(avpCode)
                    .mandatory(mandatory)
                    .vendorSpecific(vendorSpecific)
                    .vendorId(vendorId)
                    .value(value)
                    .dataType(inferDataType(avpCode, value))
                    .encodedLength(avpLength)
                    .build();

            message.getAvps().add(avp);
        }
    }

    private void extractSessionInfo(DiameterMessage message) {
        for (DiameterAvp avp : message.getAvps()) {
            if (avp.getCode() == 263) {
                message.setSessionId(avp.getUtf8Value());
            } else if (avp.getCode() == 264) {
                message.setOriginHost(avp.getUtf8Value());
            } else if (avp.getCode() == 296) {
                message.setOriginRealm(avp.getUtf8Value());
            } else if (avp.getCode() == 268) {
                message.setResultCode(avp.getUnsigned32Value());
            }
        }
    }

    private DiameterAvp.AvpDataType inferDataType(long code, byte[] value) {
        return switch ((int) code) {
            case 263, 264, 296, 102, 655, 601, 602, 600, 703, 702, 612, 613 ->
                    DiameterAvp.AvpDataType.UTF8_STRING;
            case 258, 260, 266, 268, 617, 1400, 1602, 1647, 1631, 1615 ->
                    DiameterAvp.AvpDataType.UNSIGNED32;
            case 267 -> DiameterAvp.AvpDataType.UTF8_STRING;
            default -> DiameterAvp.AvpDataType.OCTET_STRING;
        };
    }
}
