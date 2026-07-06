package com.tcpaas.ims.adapter.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiameterMessage {
    private int version;
    private boolean request;
    private long commandCode;
    private long applicationId;
    private long hopByHopId;
    private long endToEndId;
    private String sessionId;
    private String originHost;
    private String originRealm;
    private String destinationHost;
    private String destinationRealm;
    private long authApplicationId;
    private long acctApplicationId;
    private long vendorSpecificApplicationId;
    @Builder.Default
    private List<DiameterAvp> avps = new ArrayList<>();
    private long resultCode;
    private boolean proxiable;
    private boolean error;
    private boolean retransmitted;
    private long messageLength;

    public static final int VERSION_1 = 1;
    public static final long CMD_CAPABILITIES_EXCHANGE = 257;
    public static final long CMD_RE_AUTH = 258;
    public static final long CMD_ACCOUNTING = 271;
    public static final long CMD_ABORT_SESSION = 274;
    public static final long CMD_SESSION_TERMINATION = 275;
    public static final long CMD_DEVICE_WATCHDOG = 280;
    public static final long CMD_MULTIMEDIA_AUTH = 16777216;   // Sh/Cx MAR
    public static final long CMD_LOCATION_UPDATE = 16777217;   // Sh/Cx ULR
    public static final long CMD_LOCATION_CANCEL = 16777218;   // Sh/Cx CLR
    public static final long CMD_USER_DATA_INSERT = 16777219;  // Sh/Cx IDR
    public static final long CMD_USER_DATA_DELETE = 16777220;  // Sh/Cx DDR
    public static final long CMD_AUTHENTICATION = 16777221;    // Sh/Cx RTR
    public static final long CMD_SERVER_ASSIGNMENT = 16777222; // Sh SAR
    public static final long CMD_PUSH_PROFILE = 16777223;      // Sh PPR

    public static final long RESULT_SUCCESS = 2001;
    public static final long RESULT_LIMITED_SUCCESS = 2002;
    public static final long RESULT_DIAMETER_COMMAND_UNSUPPORTED = 3001;
    public static final long RESULT_DIAMETER_UNABLE_TO_DELIVER = 3002;
    public static final long RESULT_DIAMETER_REALM_NOT_SERVED = 3003;
    public static final long RESULT_DIAMETER_TOO_BUSY = 3004;
    public static final long RESULT_DIAMETER_LOOP_DETECTED = 3005;
    public static final long RESULT_DIAMETER_REDIRECT_INDICATION = 3006;
    public static final long RESULT_DIAMETER_APPLICATION_UNSUPPORTED = 3007;
    public static final long RESULT_DIAMETER_INVALID_HOP_BY_HOP_ID = 3008;
    public static final long RESULT_DIAMETER_INVALID_END_TO_END_ID = 3009;
    public static final long RESULT_DIAMETER_UNKNOWN_PEER = 3010;
    public static final long RESULT_DIAMETER_REALM_REDIRECT = 3011;
    public static final long RESULT_USER_UNKNOWN = 5001;
    public static final long RESULT_IDENTITIES_DONT_MATCH = 5002;
    public static final long RESULT_IDENTITY_NOT_REGISTERED = 5003;
    public static final long RESULT_ROAMING_NOT_ALLOWED = 5004;
    public static final long RESULT_IDENTITY_ALREADY_REGISTERED = 5005;
    public static final long RESULT_AUTH_REJECTED = 5006;
    public static final long RESULT_AUTH_PENDING = 5007;

    public static long generateHopByHopId() {
        return (long) (Math.random() * Long.MAX_VALUE);
    }

    public static long generateEndToEndId() {
        return (long) (Math.random() * Long.MAX_VALUE);
    }

    public boolean isSuccess() {
        return resultCode >= 2000 && resultCode < 3000;
    }

    public boolean isProtocolError() {
        return resultCode >= 3000 && resultCode < 4000;
    }

    public boolean isPermanentFailure() {
        return resultCode >= 5000 && resultCode < 6000;
    }

    public boolean isTransientFailure() {
        return resultCode >= 4000 && resultCode < 5000;
    }
}
