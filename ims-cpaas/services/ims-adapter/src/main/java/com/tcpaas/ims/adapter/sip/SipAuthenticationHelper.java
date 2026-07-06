package com.tcpaas.ims.adapter.sip;

import lombok.extern.slf4j.Slf4j;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
public class SipAuthenticationHelper {

    private static final SecureRandom RANDOM = new SecureRandom();

    private SipAuthenticationHelper() {}

    public static String calculateMd5Digest(String username, String realm, String password,
                                             String method, String uri, String nonce,
                                             String opaque, String qop, String cnonce,
                                             String nc) {
        try {
            String ha1Input = username + ":" + realm + ":" + password;
            String ha1 = md5Hex(ha1Input);

            String ha2Input = method + ":" + uri;
            String ha2 = md5Hex(ha2Input);

            String response;
            if (qop != null && qop.equalsIgnoreCase("auth")) {
                response = md5Hex(ha1 + ":" + nonce + ":" + nc + ":" + cnonce + ":" + qop + ":" + ha2);
            } else {
                response = md5Hex(ha1 + ":" + nonce + ":" + ha2);
            }
            return response;
        } catch (Exception e) {
            log.error("MD5 digest calculation failed: {}", e.getMessage());
            return null;
        }
    }

    public static String calculateSha256Digest(String username, String realm, String password,
                                                String method, String uri, String nonce,
                                                String qop, String cnonce, String nc) {
        try {
            String ha1Input = username + ":" + realm + ":" + password;
            String ha1 = sha256Hex(ha1Input);

            String ha2Input = method + ":" + uri;
            String ha2 = sha256Hex(ha2Input);

            String response;
            if (qop != null && qop.equalsIgnoreCase("auth")) {
                response = sha256Hex(ha1 + ":" + nonce + ":" + nc + ":" + cnonce + ":" + qop + ":" + ha2);
            } else {
                response = sha256Hex(ha1 + ":" + nonce + ":" + ha2);
            }
            return response;
        } catch (Exception e) {
            log.error("SHA-256 digest calculation failed: {}", e.getMessage());
            return null;
        }
    }

    public static String generateNonce() {
        byte[] nonceBytes = new byte[16];
        RANDOM.nextBytes(nonceBytes);
        return Base64.getEncoder().encodeToString(nonceBytes);
    }

    public static String generateOpaque() {
        byte[] opaqueBytes = new byte[12];
        RANDOM.nextBytes(opaqueBytes);
        return Base64.getEncoder().encodeToString(opaqueBytes);
    }

    public static String generateCnonce() {
        byte[] cnonceBytes = new byte[8];
        RANDOM.nextBytes(cnonceBytes);
        return HexFormat.of().formatHex(cnonceBytes);
    }

    public static String generateAkaChallenge() {
        byte[] rand = new byte[16];
        RANDOM.nextBytes(rand);
        byte[] autn = new byte[16];
        RANDOM.nextBytes(autn);
        String randB64 = Base64.getEncoder().encodeToString(rand);
        String autnB64 = Base64.getEncoder().encodeToString(autn);
        return "AKAv1-MD5 " + Base64.getEncoder().encodeToString((randB64 + ":" + autnB64).getBytes());
    }

    public static String generateAkaResponse(String challenge, String key) {
        return md5Hex(key + ":" + challenge);
    }

    public static boolean verifyDigest(String calculatedResponse, String providedResponse) {
        return MessageDigest.isEqual(
                calculatedResponse.getBytes(StandardCharsets.UTF_8),
                providedResponse.getBytes(StandardCharsets.UTF_8));
    }

    public static String parseWwwAuthenticate(String header) {
        if (header == null) return null;
        String[] parts = header.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.startsWith("nonce")) {
                return trimmed.substring(trimmed.indexOf('"') + 1, trimmed.lastIndexOf('"'));
            }
        }
        return null;
    }

    public static String buildAuthorizationHeader(String username, String realm, String nonce,
                                                   String uri, String response, String algorithm,
                                                   String qop, String cnonce, String nc, String opaque) {
        StringBuilder sb = new StringBuilder("Digest ");
        sb.append("username=\"").append(username).append("\", ");
        sb.append("realm=\"").append(realm).append("\", ");
        sb.append("nonce=\"").append(nonce).append("\", ");
        sb.append("uri=\"").append(uri).append("\", ");
        sb.append("response=\"").append(response).append("\"");
        if (algorithm != null && !algorithm.isEmpty()) {
            sb.append(", algorithm=").append(algorithm);
        }
        if (qop != null && !qop.isEmpty()) {
            sb.append(", qop=").append(qop);
            sb.append(", cnonce=\"").append(cnonce).append("\"");
            sb.append(", nc=").append(nc);
        }
        if (opaque != null && !opaque.isEmpty()) {
            sb.append(", opaque=\"").append(opaque).append("\"");
        }
        return sb.toString();
    }

    public static String buildWwwAuthenticateHeader(String realm, String nonce,
                                                     String algorithm, String qop,
                                                     String opaque) {
        StringBuilder sb = new StringBuilder("Digest ");
        sb.append("realm=\"").append(realm).append("\", ");
        sb.append("nonce=\"").append(nonce).append("\", ");
        sb.append("opaque=\"").append(opaque).append("\"");
        if (algorithm != null && !algorithm.isEmpty()) {
            sb.append(", algorithm=").append(algorithm);
        }
        if (qop != null && !qop.isEmpty()) {
            sb.append(", qop=\"").append(qop).append("\"");
        }
        return sb.toString();
    }

    public static String buildAkaWwwAuthenticate(String realm, String challenge, String version) {
        return "AKAv1-MD5 realm=\"" + realm + "\", "
                + "algorithm=AKAv1-MD5, "
                + "nonce=\"" + challenge + "\", "
                + "version=" + version;
    }

    private static String md5Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new RuntimeException("MD5 not available", e);
        }
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
