package com.imscpaas.auth.util;

import com.nimbusds.jose.jwk.RSAKey;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.*;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Slf4j
@Component
public class KeyGeneratorUtil {

    private RSAKey rsaKey;
    private RSAPrivateKey privateKey;
    private RSAPublicKey publicKey;

    @Value("${app.jwt.private-key-path:file:./config/keys/private.pem}")
    private String privateKeyPath;

    @Value("${app.jwt.public-key-path:file:./config/keys/public.pem}")
    private String publicKeyPath;

    @Value("${app.jwt.key-store-path:classpath:keys/jwt-keys.json}")
    private Resource keyStoreResource;

    @PostConstruct
    public void init() {
        try {
            loadOrGenerateKeys();
            RSAKey tempRsaKey = new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .build();
            String keyId = tempRsaKey.computeThumbprint().toString();
            this.rsaKey = new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .keyID(keyId)
                .build();
            log.info("RSA key pair initialized successfully. Key ID: {}", rsaKey.getKeyID());
        } catch (Exception e) {
            log.error("Failed to initialize RSA key pair: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to initialize RSA key pair", e);
        }
    }

    private void loadOrGenerateKeys() throws Exception {
        Path privatePath = extractPath(privateKeyPath);
        Path publicPath = extractPath(publicKeyPath);

        if (Files.exists(privatePath) && Files.exists(publicPath)) {
            log.info("Loading existing RSA key pair from: {} and {}", privatePath, publicPath);
            String privateKeyPem = Files.readString(privatePath);
            String publicKeyPem = Files.readString(publicPath);
            this.privateKey = (RSAPrivateKey) parsePEMKey(privateKeyPem, true);
            this.publicKey = (RSAPublicKey) parsePEMKey(publicKeyPem, false);
        } else {
            log.info("Generating new RSA 4096-bit key pair...");
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(4096, new SecureRandom());
            KeyPair keyPair = generator.generateKeyPair();
            this.privateKey = (RSAPrivateKey) keyPair.getPrivate();
            this.publicKey = (RSAPublicKey) keyPair.getPublic();

            Files.createDirectories(privatePath.getParent());
            Files.writeString(privatePath, exportPEMKey(privateKey));
            Files.writeString(publicPath, exportPEMKey(publicKey));
            log.info("RSA key pair generated and saved to: {} and {}", privatePath, publicPath);
        }
    }

    private Path extractPath(String path) {
        if (path.startsWith("file:")) {
            return Paths.get(path.substring(5));
        }
        return Paths.get(path);
    }

    private Key parsePEMKey(String pem, boolean isPrivate) throws IOException, NoSuchAlgorithmException, InvalidKeySpecException {
        String base64 = pem
            .replace("-----BEGIN " + (isPrivate ? "PRIVATE" : "PUBLIC") + " KEY-----", "")
            .replace("-----END " + (isPrivate ? "PRIVATE" : "PUBLIC") + " KEY-----", "")
            .replaceAll("\\s", "");
        byte[] keyBytes = Base64.getDecoder().decode(base64);
        KeyFactory keyFactory = KeyFactory.getInstance("RSA");
        if (isPrivate) {
            return keyFactory.generatePrivate(new PKCS8EncodedKeySpec(keyBytes));
        } else {
            return keyFactory.generatePublic(new X509EncodedKeySpec(keyBytes));
        }
    }

    private String exportPEMKey(Key key) {
        String type = (key instanceof PrivateKey) ? "PRIVATE KEY" : "PUBLIC KEY";
        String base64 = Base64.getMimeEncoder(64, System.lineSeparator().getBytes()).encodeToString(key.getEncoded());
        return "-----BEGIN " + type + "-----\n" + base64 + "\n-----END " + type + "-----\n";
    }

    public RSAKey getRsaKey() {
        return rsaKey;
    }

    public RSAPrivateKey getPrivateKey() {
        return privateKey;
    }

    public RSAPublicKey getPublicKey() {
        return publicKey;
    }

    public JWKSetWrapper getJWKSet() {
        return new JWKSetWrapper(rsaKey);
    }

    public record JWKSetWrapper(com.nimbusds.jose.jwk.RSAKey rsaKey) {
        public com.nimbusds.jose.jwk.JWKSet toJWKSet() {
            return new com.nimbusds.jose.jwk.JWKSet(rsaKey);
        }
    }
}
