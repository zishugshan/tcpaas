package com.tcpaas.ims.adapter.diameter;

import com.tcpaas.ims.adapter.model.DiameterAvp;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class DiameterAvpCodec {

    private static final int AVP_HEADER_SIZE = 8;
    private static final int AVP_HEADER_SIZE_VENDOR = 12;

    public byte[] encode(DiameterAvp avp) {
        boolean hasVendor = avp.isVendorSpecific() || avp.getVendorId() > 0;
        int headerSize = hasVendor ? AVP_HEADER_SIZE_VENDOR : AVP_HEADER_SIZE;

        byte[] valueBytes = getValueBytes(avp);
        int paddedValueLength = padTo4Bytes(valueBytes.length);
        int totalLength = headerSize + paddedValueLength;

        ByteBuffer buffer = ByteBuffer.allocate(totalLength);

        int flags = 0;
        if (avp.isMandatory()) flags |= 0x40;
        if (hasVendor) {
            flags |= 0x80;
            buffer.putInt((int) avp.getCode() | (flags << 24));
        } else {
            buffer.putInt((int) avp.getCode() | (flags << 24) | 0x000000);
        }

        buffer.putInt(totalLength);

        if (hasVendor) {
            buffer.putInt((int) avp.getVendorId());
        }

        buffer.put(valueBytes);

        int padding = paddedValueLength - valueBytes.length;
        for (int i = 0; i < padding; i++) {
            buffer.put((byte) 0);
        }

        return buffer.array();
    }

    public DiameterAvp decode(ByteBuffer buffer) {
        int codeAndFlags = buffer.getInt();
        int code = codeAndFlags & 0x00FFFFFF;
        int flags = (codeAndFlags >> 24) & 0xFF;
        int length = buffer.getInt();

        boolean vendorSpecific = (flags & 0x80) != 0;
        boolean mandatory = (flags & 0x40) != 0;
        boolean protected_ = (flags & 0x20) != 0;

        long vendorId = 0;
        int headerSize = AVP_HEADER_SIZE;
        if (vendorSpecific) {
            vendorId = buffer.getInt() & 0xFFFFFFFFL;
            headerSize = AVP_HEADER_SIZE_VENDOR;
        }

        int valueLength = length - headerSize;
        int paddedLength = padTo4Bytes(valueLength);

        byte[] value = new byte[valueLength];
        buffer.get(value);

        int padding = paddedLength - valueLength;
        if (padding > 0) {
            buffer.position(buffer.position() + padding);
        }

        return DiameterAvp.builder()
                .code(code)
                .mandatory(mandatory)
                .vendorSpecific(vendorSpecific)
                .vendorId(vendorId)
                .value(value)
                .dataType(inferDataType(code, value))
                .encodedLength(length)
                .build();
    }

    public List<DiameterAvp> decodeAvps(byte[] data, int offset, int length) {
        List<DiameterAvp> avps = new ArrayList<>();
        ByteBuffer buffer = ByteBuffer.wrap(data, offset, length);
        while (buffer.remaining() >= 8) {
            int pos = buffer.position();
            int codeAndFlags = buffer.getInt(pos);
            int avpLength = buffer.getInt(pos + 4);
            if (avpLength < 8 || avpLength > buffer.remaining()) break;

            DiameterAvp avp = decode(buffer);
            if (avp != null) {
                if (avp.getDataType() == DiameterAvp.AvpDataType.GROUPED) {
                    List<DiameterAvp> grouped = decodeAvps(avp.getValue(), 0, avp.getValue().length);
                    avp.setGroupedAvps(grouped);
                }
                avps.add(avp);
            }
        }
        return avps;
    }

    public byte[] encodeAvps(List<DiameterAvp> avps) {
        int totalSize = avps.stream().mapToInt(a -> encode(a).length).sum();
        ByteBuffer buffer = ByteBuffer.allocate(totalSize);
        for (DiameterAvp avp : avps) {
            buffer.put(encode(avp));
        }
        return buffer.array();
    }

    private byte[] getValueBytes(DiameterAvp avp) {
        if (avp.getGroupedAvps() != null && !avp.getGroupedAvps().isEmpty()) {
            return encodeAvps(avp.getGroupedAvps());
        }
        if (avp.getValue() != null) {
            return avp.getValue();
        }
        return new byte[0];
    }

    private DiameterAvp.AvpDataType inferDataType(long code, byte[] value) {
        return DiameterAvp.AvpDataType.OCTET_STRING;
    }

    private int padTo4Bytes(int length) {
        int padding = (4 - (length % 4)) % 4;
        return length + padding;
    }
}
