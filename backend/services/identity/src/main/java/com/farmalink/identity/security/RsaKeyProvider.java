package com.farmalink.identity.security;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RsaKeyProvider {

    private final RSAKey rsaJwk;

    public RsaKeyProvider(
            @Value("${app.jwt.key-id:farmalink-rsa-key-1}") String keyId,
            @Value("${app.jwt.private-key-pem:}") String privatePem,
            @Value("${app.jwt.public-key-pem:}") String publicPem
    ) {
        this.rsaJwk = resolveRsaKey(keyId, privatePem, publicPem);
    }

    public RSAKey getRsaJwk() {
        return rsaJwk;
    }

    public JWKSet getPublicJwkSet() {
        return new JWKSet(rsaJwk.toPublicJWK());
    }

    private RSAKey resolveRsaKey(String keyId, String privatePem, String publicPem) {
        try {
            if (privatePem != null && !privatePem.isBlank() && publicPem != null && !publicPem.isBlank()) {
                RSAPrivateKey privateKey = parsePrivateKey(privatePem);
                RSAPublicKey publicKey = parsePublicKey(publicPem);
                return new RSAKey.Builder(publicKey)
                        .privateKey(privateKey)
                        .keyID(keyId)
                        .build();
            }
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair pair = generator.generateKeyPair();
            return new RSAKey.Builder((RSAPublicKey) pair.getPublic())
                    .privateKey((RSAPrivateKey) pair.getPrivate())
                    .keyID(keyId)
                    .build();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to initialize RSA signing keys", ex);
        }
    }

    private RSAPrivateKey parsePrivateKey(String pem) throws Exception {
        String normalized = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s+", "");
        byte[] decoded = Base64.getDecoder().decode(normalized);
        PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(decoded);
        return (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(spec);
    }

    private RSAPublicKey parsePublicKey(String pem) throws Exception {
        String normalized = pem
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s+", "");
        byte[] decoded = Base64.getDecoder().decode(normalized);
        X509EncodedKeySpec spec = new X509EncodedKeySpec(decoded);
        return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(spec);
    }
}