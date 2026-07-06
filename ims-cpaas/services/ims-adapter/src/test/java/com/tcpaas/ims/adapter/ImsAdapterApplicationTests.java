package com.tcpaas.ims.adapter;

import com.tcpaas.ims.adapter.diameter.DiameterAvpCodec;
import com.tcpaas.ims.adapter.model.DiameterAvp;
import com.tcpaas.ims.adapter.service.NumberTranslationService;
import com.tcpaas.ims.adapter.sip.SipAuthenticationHelper;
import com.tcpaas.ims.adapter.sip.SipHeaderUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ImsAdapterApplicationTests {

    @Test
    void testSipHeaderUtils() {
        String uri = "sip:user@host:5060;transport=UDP";
        assertEquals("host", SipHeaderUtils.getHostFromSipUri(uri));
        assertEquals(5060, SipHeaderUtils.getPortFromSipUri(uri));
        assertEquals("UDP", SipHeaderUtils.getTransportFromSipUri(uri));
    }

    @Test
    void testSipAuthentication() {
        String digest = SipAuthenticationHelper.calculateMd5Digest(
                "user", "realm", "password", "REGISTER",
                "sip:domain.com", "nonce", "opaque", "auth",
                "cnonce", "00000001");
        assertNotNull(digest);
        assertEquals(32, digest.length());
    }

    @Test
    void testDiameterAvpCodec() {
        DiameterAvpCodec codec = new DiameterAvpCodec();
        DiameterAvp original = DiameterAvp.createUtf8(264, "test-host.tcpaas.ims.com", true);
        byte[] encoded = codec.encode(original);
        assertTrue(encoded.length > 0);
    }

    @Test
    void testDiameterAvpRoundTrip() {
        DiameterAvpCodec codec = new DiameterAvpCodec();
        DiameterAvp original = DiameterAvp.createUtf8(264, "ims-adapter.tcpaas.ims.com", true);
        byte[] encoded = codec.encode(original);
        assertTrue(encoded.length > 0);

        DiameterAvp decoded = codec.decode(java.nio.ByteBuffer.wrap(encoded));
        assertEquals(original.getCode(), decoded.getCode());
    }

    @Test
    void testNumberTranslation() {
        NumberTranslationService nts = new NumberTranslationService();
        String normalized = nts.normalizeNumber("+1-212-555-1234");
        assertEquals("+12125551234", normalized);
    }

    @Test
    void testNumberTranslationInvalid() {
        NumberTranslationService nts = new NumberTranslationService();
        assertNull(nts.normalizeNumber("abc"));
    }
}
