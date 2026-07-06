package com.tcpaas.ims.adapter.exception;

import lombok.Getter;

@Getter
public class RegistrationException extends ImsAdapterException {

    private final int sipStatusCode;
    private final long diameterResultCode;

    public RegistrationException(String message) {
        super(message, "REG_ERR_0000", 400);
        this.sipStatusCode = 0;
        this.diameterResultCode = 0;
    }

    public RegistrationException(String message, int sipStatusCode) {
        super(message, "REG_ERR_" + sipStatusCode, 400);
        this.sipStatusCode = sipStatusCode;
        this.diameterResultCode = 0;
    }

    public RegistrationException(String message, long diameterResultCode) {
        super(message, "REG_ERR_DIA_" + diameterResultCode, 400);
        this.sipStatusCode = 0;
        this.diameterResultCode = diameterResultCode;
    }

    public RegistrationException(String message, int sipStatusCode, long diameterResultCode) {
        super(message, "REG_ERR_" + sipStatusCode + "_" + diameterResultCode, 400);
        this.sipStatusCode = sipStatusCode;
        this.diameterResultCode = diameterResultCode;
    }

    public boolean isAuthRejected() {
        return diameterResultCode == 5006 || sipStatusCode == 403;
    }

    public boolean isAuthPending() {
        return diameterResultCode == 5007;
    }

    public boolean isRoamingNotAllowed() {
        return diameterResultCode == 5004;
    }
}
