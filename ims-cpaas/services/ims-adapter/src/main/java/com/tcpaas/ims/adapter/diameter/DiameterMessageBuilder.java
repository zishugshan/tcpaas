package com.tcpaas.ims.adapter.diameter;

import com.tcpaas.ims.adapter.model.DiameterAvp;
import com.tcpaas.ims.adapter.model.DiameterMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiameterMessageBuilder {

    private static final int DIAMETER_HEADER_SIZE = 20;

    public byte[] encode(DiameterMessage message) {
        int versionFlags = (DiameterMessage.VERSION_1 << 4) & 0xF0;
        if (message.isRequest()) versionFlags |= 0x80;
        if (message.isProxiable()) versionFlags |= 0x40;
        if (message.isError()) versionFlags |= 0x20;
        if (message.isRetransmitted()) versionFlags |= 0x10;

        byte[] avpBytes = encodeAvps(message.getAvps());
        int messageLength = DIAMETER_HEADER_SIZE + avpBytes.length;

        ByteBuffer buffer = ByteBuffer.allocate(messageLength);

        buffer.put((byte) versionFlags);
        buffer.put((byte) (messageLength >> 16));
        buffer.put((byte) (messageLength >> 8));
        buffer.put((byte) messageLength);

        buffer.put((byte) (message.getCommandCode() >> 16));
        buffer.put((byte) (message.getCommandCode() >> 8));
        buffer.put((byte) message.getCommandCode());

        buffer.putInt((int) message.getApplicationId());
        buffer.putInt((int) message.getHopByHopId());
        buffer.putInt((int) message.getEndToEndId());

        buffer.put(avpBytes);

        return buffer.array();
    }

    public DiameterMessage decode(byte[] data) {
        ByteBuffer buffer = ByteBuffer.wrap(data);

        int versionFlags = buffer.get() & 0xFF;
        int version = (versionFlags >> 4) & 0x0F;
        boolean request = (versionFlags & 0x80) != 0;
        boolean proxiable = (versionFlags & 0x40) != 0;
        boolean error = (versionFlags & 0x20) != 0;
        boolean retransmitted = (versionFlags & 0x10) != 0;

        int messageLength = (buffer.get() & 0xFF) << 16 |
                            (buffer.get() & 0xFF) << 8 |
                            (buffer.get() & 0xFF);

        long commandCode = (buffer.get() & 0xFFL) << 16 |
                           (buffer.get() & 0xFFL) << 8 |
                           (buffer.get() & 0xFFL);

        long applicationId = buffer.getInt() & 0xFFFFFFFFL;
        long hopByHopId = buffer.getInt() & 0xFFFFFFFFL;
        long endToEndId = buffer.getInt() & 0xFFFFFFFFL;

        List<DiameterAvp> avps = decodeAvps(buffer);

        return DiameterMessage.builder()
                .version(version)
                .request(request)
                .proxiable(proxiable)
                .error(error)
                .retransmitted(retransmitted)
                .messageLength(messageLength)
                .commandCode(commandCode)
                .applicationId(applicationId)
                .hopByHopId(hopByHopId)
                .endToEndId(endToEndId)
                .avps(avps)
                .build();
    }

    private byte[] encodeAvps(List<DiameterAvp> avps) {
        int totalSize = avps.stream()
                .mapToInt(DiameterAvp::getEncodedLength)
                .sum();
        ByteBuffer buffer = ByteBuffer.allocate(totalSize);
        for (DiameterAvp avp : avps) {
            buffer.put(encodeAvp(avp));
        }
        return buffer.array();
    }

    private byte[] encodeAvp(DiameterAvp avp) {
        boolean hasVendor = avp.isVendorSpecific() || avp.getVendorId() > 0;
        int headerSize = hasVendor ? 12 : 8;

        byte[] valueBytes;
        if (avp.getGroupedAvps() != null && !avp.getGroupedAvps().isEmpty()) {
            valueBytes = encodeAvps(avp.getGroupedAvps());
        } else if (avp.getValue() != null) {
            valueBytes = avp.getValue();
        } else {
            valueBytes = new byte[0];
        }

        int paddedLength = padTo4(valueBytes.length);
        int totalLength = headerSize + paddedLength;

        ByteBuffer bp = ByteBuffer.allocate(totalLength);

        int avpCode = (int) avp.getCode();
        int flags = 0;
        if (avp.isMandatory()) flags |= 0x40;
        if (hasVendor) flags |= 0x80;

        int codeField = ((flags & 0xFF) << 24) | (avpCode & 0x00FFFFFF);
        bp.putInt(codeField);
        bp.putInt(totalLength);

        if (hasVendor) {
            bp.putInt((int) avp.getVendorId());
        }

        bp.put(valueBytes);

        int padding = paddedLength - valueBytes.length;
        for (int i = 0; i < padding; i++) bp.put((byte) 0);

        return bp.array();
    }

    private List<DiameterAvp> decodeAvps(ByteBuffer buffer) {
        List<DiameterAvp> avps = new ArrayList<>();
        while (buffer.remaining() >= 8) {
            int mark = buffer.position();
            int codeAndFlags = buffer.getInt(mark);
            int avpLength = buffer.getInt(mark + 4);
            if (avpLength < 8 || avpLength > buffer.remaining()) break;

            int avpCode = codeAndFlags & 0x00FFFFFF;
            int flags = (codeAndFlags >> 24) & 0xFF;
            boolean vendorSpecific = (flags & 0x80) != 0;
            boolean mandatory = (flags & 0x40) != 0;

            int headerSize = vendorSpecific ? 12 : 8;
            int valueLength = avpLength - headerSize;

            long vendorId = 0;
            if (vendorSpecific) {
                buffer.getInt();
                vendorId = buffer.getInt(buffer.position() - 4) & 0xFFFFFFFFL;
            }

            byte[] value = new byte[valueLength];
            buffer.get(value);

            int paddedLength = padTo4(valueLength);
            int padding = paddedLength - valueLength;
            if (padding > 0) buffer.position(buffer.position() + padding);

            DiameterAvp avp = DiameterAvp.builder()
                    .code(avpCode)
                    .mandatory(mandatory)
                    .vendorSpecific(vendorSpecific)
                    .vendorId(vendorId)
                    .value(value)
                    .dataType(DiameterAvp.AvpDataType.OCTET_STRING)
                    .encodedLength(avpLength)
                    .build();

            if (mandatory && avpCode >= 10000) {
                avp.setDataType(DiameterAvp.AvpDataType.GROUPED);
                List<DiameterAvp> grouped = decodeAvps(ByteBuffer.wrap(value));
                avp.setGroupedAvps(grouped);
            }

            avps.add(avp);
        }
        return avps;
    }

    public DiameterMessage buildCer() {
        List<DiameterAvp> avps = new ArrayList<>();
        avps.add(DiameterAvp.createUtf8(264, "ims-adapter.tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(296, "tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUnsigned32(266, 10415, true));
        avps.add(DiameterAvp.createUtf8(267, "TCPaaS-IMS-Adapter", true));
        avps.add(DiameterAvp.createUnsigned32(258, 16777216, true));
        avps.add(DiameterAvp.createUnsigned32(258, 16777217, true));

        return DiameterMessage.builder()
                .version(1)
                .request(true)
                .commandCode(DiameterMessage.CMD_CAPABILITIES_EXCHANGE)
                .applicationId(0)
                .hopByHopId(DiameterMessage.generateHopByHopId())
                .endToEndId(DiameterMessage.generateEndToEndId())
                .avps(avps)
                .build();
    }

    public DiameterMessage buildDwr() {
        List<DiameterAvp> avps = new ArrayList<>();
        avps.add(DiameterAvp.createUtf8(264, "ims-adapter.tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(296, "tcpaas.ims.com", true));

        return DiameterMessage.builder()
                .version(1)
                .request(true)
                .commandCode(DiameterMessage.CMD_DEVICE_WATCHDOG)
                .applicationId(0)
                .hopByHopId(DiameterMessage.generateHopByHopId())
                .endToEndId(DiameterMessage.generateEndToEndId())
                .avps(avps)
                .build();
    }

    public DiameterMessage buildMar(String publicIdentity, String privateIdentity,
                                     String serverName, String visitedNetworkId) {
        List<DiameterAvp> avps = new ArrayList<>();
        avps.add(DiameterAvp.createUtf8(263, "session;" + UUID.randomUUID(), true));
        avps.add(DiameterAvp.createUtf8(264, "ims-adapter.tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(296, "tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(102, publicIdentity, true));
        avps.add(DiameterAvp.createUtf8(655, privateIdentity, true));
        avps.add(DiameterAvp.createUtf8(601, "SIP-Digest-AKAv1-MD5", true));
        avps.add(DiameterAvp.createUnsigned32(617, 1, true));

        if (serverName != null) {
            avps.add(DiameterAvp.createUtf8(602, serverName, true));
        }
        if (visitedNetworkId != null) {
            avps.add(DiameterAvp.createUtf8(600, visitedNetworkId, true));
        }

        return DiameterMessage.builder()
                .version(1)
                .request(true)
                .commandCode(DiameterMessage.CMD_MULTIMEDIA_AUTH)
                .applicationId(16777216)
                .hopByHopId(DiameterMessage.generateHopByHopId())
                .endToEndId(DiameterMessage.generateEndToEndId())
                .authApplicationId(16777216)
                .avps(avps)
                .build();
    }

    public DiameterMessage buildUlr(String publicIdentity, String privateIdentity,
                                     String visitedNetworkId, String serverName, long ulrFlags) {
        List<DiameterAvp> avps = new ArrayList<>();
        avps.add(DiameterAvp.createUtf8(263, "session;" + UUID.randomUUID(), true));
        avps.add(DiameterAvp.createUtf8(264, "ims-adapter.tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(296, "tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(102, publicIdentity, true));
        avps.add(DiameterAvp.createUtf8(655, privateIdentity, true));
        avps.add(DiameterAvp.createUtf8(600, visitedNetworkId != null ? visitedNetworkId : "unknown", true));
        avps.add(DiameterAvp.createUnsigned32(1400, ulrFlags, true));
        if (serverName != null) {
            avps.add(DiameterAvp.createUtf8(602, serverName, true));
        }

        return DiameterMessage.builder()
                .version(1)
                .request(true)
                .commandCode(DiameterMessage.CMD_LOCATION_UPDATE)
                .applicationId(16777216)
                .hopByHopId(DiameterMessage.generateHopByHopId())
                .endToEndId(DiameterMessage.generateEndToEndId())
                .authApplicationId(16777216)
                .avps(avps)
                .build();
    }

    public DiameterMessage buildSar(String publicIdentity, String privateIdentity,
                                     String serverName, String userData, boolean isRegistration) {
        List<DiameterAvp> avps = new ArrayList<>();
        avps.add(DiameterAvp.createUtf8(263, "session;" + UUID.randomUUID(), true));
        avps.add(DiameterAvp.createUtf8(264, "ims-adapter.tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(296, "tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(102, publicIdentity, true));
        if (privateIdentity != null) {
            avps.add(DiameterAvp.createUtf8(655, privateIdentity, true));
        }
        if (serverName != null) {
            avps.add(DiameterAvp.createUtf8(602, serverName, true));
        }
        avps.add(DiameterAvp.createUnsigned32(1602, isRegistration ? 0 : 1, true));
        if (userData != null) {
            avps.add(DiameterAvp.createUtf8(703, userData, true));
        }

        return DiameterMessage.builder()
                .version(1)
                .request(true)
                .commandCode(DiameterMessage.CMD_SERVER_ASSIGNMENT)
                .applicationId(16777216)
                .hopByHopId(DiameterMessage.generateHopByHopId())
                .endToEndId(DiameterMessage.generateEndToEndId())
                .authApplicationId(16777216)
                .avps(avps)
                .build();
    }

    public DiameterMessage buildClr(String publicIdentity, String cancellationType) {
        List<DiameterAvp> avps = new ArrayList<>();
        avps.add(DiameterAvp.createUtf8(263, "session;" + UUID.randomUUID(), true));
        avps.add(DiameterAvp.createUtf8(264, "ims-adapter.tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(296, "tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(102, publicIdentity, true));
        avps.add(DiameterAvp.createUnsigned32(1647,
                cancellationType != null && cancellationType.equals("NETWORK") ? 1 : 0, true));

        return DiameterMessage.builder()
                .version(1)
                .request(true)
                .commandCode(DiameterMessage.CMD_LOCATION_CANCEL)
                .applicationId(16777216)
                .hopByHopId(DiameterMessage.generateHopByHopId())
                .endToEndId(DiameterMessage.generateEndToEndId())
                .authApplicationId(16777216)
                .avps(avps)
                .build();
    }

    public DiameterMessage buildIdr(String publicIdentity, String userData) {
        List<DiameterAvp> avps = new ArrayList<>();
        avps.add(DiameterAvp.createUtf8(263, "session;" + UUID.randomUUID(), true));
        avps.add(DiameterAvp.createUtf8(264, "ims-adapter.tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(296, "tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(102, publicIdentity, true));
        if (userData != null) {
            avps.add(DiameterAvp.createUtf8(703, userData, true));
        }

        return DiameterMessage.builder()
                .version(1)
                .request(true)
                .commandCode(DiameterMessage.CMD_USER_DATA_INSERT)
                .applicationId(16777216)
                .hopByHopId(DiameterMessage.generateHopByHopId())
                .endToEndId(DiameterMessage.generateEndToEndId())
                .authApplicationId(16777216)
                .avps(avps)
                .build();
    }

    public DiameterMessage buildDdr(String publicIdentity, long unsupportedFeatures) {
        List<DiameterAvp> avps = new ArrayList<>();
        avps.add(DiameterAvp.createUtf8(263, "session;" + UUID.randomUUID(), true));
        avps.add(DiameterAvp.createUtf8(264, "ims-adapter.tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(296, "tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(102, publicIdentity, true));
        avps.add(DiameterAvp.createUnsigned32(1631, unsupportedFeatures, true));

        return DiameterMessage.builder()
                .version(1)
                .request(true)
                .commandCode(DiameterMessage.CMD_USER_DATA_DELETE)
                .applicationId(16777216)
                .hopByHopId(DiameterMessage.generateHopByHopId())
                .endToEndId(DiameterMessage.generateEndToEndId())
                .authApplicationId(16777216)
                .avps(avps)
                .build();
    }

    public DiameterMessage buildRar() {
        List<DiameterAvp> avps = new ArrayList<>();
        avps.add(DiameterAvp.createUtf8(263, "session;" + UUID.randomUUID(), true));
        avps.add(DiameterAvp.createUtf8(264, "ims-adapter.tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(296, "tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUnsigned32(260, 16777216, true));

        return DiameterMessage.builder()
                .version(1)
                .request(true)
                .commandCode(DiameterMessage.CMD_RE_AUTH)
                .applicationId(16777216)
                .hopByHopId(DiameterMessage.generateHopByHopId())
                .endToEndId(DiameterMessage.generateEndToEndId())
                .authApplicationId(16777216)
                .avps(avps)
                .build();
    }

    public DiameterMessage buildStr(String sessionId) {
        List<DiameterAvp> avps = new ArrayList<>();
        avps.add(DiameterAvp.createUtf8(263, sessionId, true));
        avps.add(DiameterAvp.createUtf8(264, "ims-adapter.tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUtf8(296, "tcpaas.ims.com", true));
        avps.add(DiameterAvp.createUnsigned32(260, 16777216, true));
        avps.add(DiameterAvp.createUnsigned32(1615, 0, true));

        return DiameterMessage.builder()
                .version(1)
                .request(true)
                .commandCode(DiameterMessage.CMD_SESSION_TERMINATION)
                .applicationId(16777216)
                .hopByHopId(DiameterMessage.generateHopByHopId())
                .endToEndId(DiameterMessage.generateEndToEndId())
                .authApplicationId(16777216)
                .avps(avps)
                .build();
    }

    private int padTo4(int value) {
        return value + ((4 - (value % 4)) % 4);
    }
}
