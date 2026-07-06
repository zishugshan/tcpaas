package com.tcpaas.ims.adapter.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiameterAvp {
    private long code;
    private boolean mandatory;
    private boolean vendorSpecific;
    private long vendorId;
    private byte[] value;
    private AvpDataType dataType;
    private List<DiameterAvp> groupedAvps;
    private int encodedLength;

    public enum AvpDataType {
        OCTET_STRING,
        INTEGER32,
        INTEGER64,
        UNSIGNED32,
        UNSIGNED64,
        FLOAT32,
        FLOAT64,
        ADDRESS,
        TIME,
        UTF8_STRING,
        DIAMETER_IDENTITY,
        DIAMETER_URI,
        ENUMERATED,
        IPFILTER_RULE,
        QOS_FILTER_RULE,
        GROUPED
    }

    public static DiameterAvp createUtf8(long code, String value, boolean mandatory) {
        return DiameterAvp.builder()
                .code(code)
                .mandatory(mandatory)
                .vendorSpecific(false)
                .dataType(AvpDataType.UTF8_STRING)
                .value(value != null ? value.getBytes(java.nio.charset.StandardCharsets.UTF_8) : new byte[0])
                .build();
    }

    public static DiameterAvp createOctetString(long code, byte[] value, boolean mandatory) {
        return DiameterAvp.builder()
                .code(code)
                .mandatory(mandatory)
                .vendorSpecific(false)
                .dataType(AvpDataType.OCTET_STRING)
                .value(value)
                .build();
    }

    public static DiameterAvp createUnsigned32(long code, long value, boolean mandatory) {
        byte[] bytes = new byte[4];
        bytes[0] = (byte) ((value >> 24) & 0xFF);
        bytes[1] = (byte) ((value >> 16) & 0xFF);
        bytes[2] = (byte) ((value >> 8) & 0xFF);
        bytes[3] = (byte) (value & 0xFF);
        return DiameterAvp.builder()
                .code(code)
                .mandatory(mandatory)
                .vendorSpecific(false)
                .dataType(AvpDataType.UNSIGNED32)
                .value(bytes)
                .build();
    }

    public static DiameterAvp createInteger32(long code, int value, boolean mandatory) {
        byte[] bytes = new byte[4];
        bytes[0] = (byte) ((value >> 24) & 0xFF);
        bytes[1] = (byte) ((value >> 16) & 0xFF);
        bytes[2] = (byte) ((value >> 8) & 0xFF);
        bytes[3] = (byte) (value & 0xFF);
        return DiameterAvp.builder()
                .code(code)
                .mandatory(mandatory)
                .vendorSpecific(false)
                .dataType(AvpDataType.INTEGER32)
                .value(bytes)
                .build();
    }

    public static DiameterAvp createUnsigned64(long code, long value, boolean mandatory) {
        byte[] bytes = new byte[8];
        bytes[0] = (byte) ((value >> 56) & 0xFF);
        bytes[1] = (byte) ((value >> 48) & 0xFF);
        bytes[2] = (byte) ((value >> 40) & 0xFF);
        bytes[3] = (byte) ((value >> 32) & 0xFF);
        bytes[4] = (byte) ((value >> 24) & 0xFF);
        bytes[5] = (byte) ((value >> 16) & 0xFF);
        bytes[6] = (byte) ((value >> 8) & 0xFF);
        bytes[7] = (byte) (value & 0xFF);
        return DiameterAvp.builder()
                .code(code)
                .mandatory(mandatory)
                .vendorSpecific(false)
                .dataType(AvpDataType.UNSIGNED64)
                .value(bytes)
                .build();
    }

    public static DiameterAvp createGrouped(long code, List<DiameterAvp> avps, boolean mandatory) {
        return DiameterAvp.builder()
                .code(code)
                .mandatory(mandatory)
                .vendorSpecific(false)
                .dataType(AvpDataType.GROUPED)
                .groupedAvps(avps != null ? avps : new ArrayList<>())
                .build();
    }

    public String getUtf8Value() {
        if (dataType == AvpDataType.UTF8_STRING && value != null) {
            return new String(value, java.nio.charset.StandardCharsets.UTF_8);
        }
        return null;
    }

    public long getUnsigned32Value() {
        if (value == null || value.length < 4) return 0;
        return ((long) (value[0] & 0xFF) << 24) |
               ((long) (value[1] & 0xFF) << 16) |
               ((long) (value[2] & 0xFF) << 8) |
               ((long) (value[3] & 0xFF));
    }

    public int getInteger32Value() {
        if (value == null || value.length < 4) return 0;
        return (value[0] << 24) | ((value[1] & 0xFF) << 16) |
               ((value[2] & 0xFF) << 8) | (value[3] & 0xFF);
    }

    public long getUnsigned64Value() {
        if (value == null || value.length < 8) return 0;
        return ((long) (value[0] & 0xFF) << 56) |
               ((long) (value[1] & 0xFF) << 48) |
               ((long) (value[2] & 0xFF) << 40) |
               ((long) (value[3] & 0xFF) << 32) |
               ((long) (value[4] & 0xFF) << 24) |
               ((long) (value[5] & 0xFF) << 16) |
               ((long) (value[6] & 0xFF) << 8) |
               ((long) (value[7] & 0xFF));
    }

    public int getEncodedLength() {
        return encodedLength > 0 ? encodedLength : (12 + getPaddedValueLength());
    }

    private int getPaddedValueLength() {
        int len = value != null ? value.length : 0;
        if (groupedAvps != null && !groupedAvps.isEmpty()) {
            len = groupedAvps.stream().mapToInt(DiameterAvp::getEncodedLength).sum();
        }
        int padding = (4 - (len % 4)) % 4;
        return len + padding;
    }
}
