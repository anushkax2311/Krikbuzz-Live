package com.krikbuzz.notification;

import java.math.BigInteger;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

/** The signature that identifies this server to a browser's push service (RFC 8292). */
final class Vapid {

    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();

    record Keys(String publicKey, String privateKey) {
    }

    private Vapid() {
    }

    static Keys generate() throws GeneralSecurityException {
        var generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        var pair = generator.generateKeyPair();
        var point = ((ECPublicKey) pair.getPublic()).getW();
        byte[] raw = new byte[65];
        raw[0] = 4;
        copy(point.getAffineX(), raw, 1);
        copy(point.getAffineY(), raw, 33);
        return new Keys(B64.encodeToString(raw), B64.encodeToString(pair.getPrivate().getEncoded()));
    }

    /** The value of the Authorization header for one push endpoint. */
    static String authorization(Keys keys, URI endpoint, long expiresAtSeconds) throws GeneralSecurityException {
        String header = encode("{\"typ\":\"JWT\",\"alg\":\"ES256\"}");
        String claims = encode("{\"aud\":\"%s://%s\",\"exp\":%d,\"sub\":\"mailto:admin@krikbuzz.invalid\"}"
                .formatted(endpoint.getScheme(), endpoint.getHost(), expiresAtSeconds));
        PrivateKey key = KeyFactory.getInstance("EC")
                .generatePrivate(new PKCS8EncodedKeySpec(Base64.getUrlDecoder().decode(keys.privateKey())));
        var signer = Signature.getInstance("SHA256withECDSAinP1363Format");
        signer.initSign(key);
        signer.update((header + "." + claims).getBytes(StandardCharsets.US_ASCII));
        return "vapid t=" + header + "." + claims + "." + B64.encodeToString(signer.sign()) + ", k=" + keys.publicKey();
    }

    /** Only real browser push services, so a subscription cannot make this server call anything else. */
    static boolean allowedEndpoint(String endpoint) {
        try {
            var uri = URI.create(endpoint);
            String host = uri.getHost();
            return "https".equals(uri.getScheme()) && host != null && uri.getPort() == -1 && uri.getUserInfo() == null
                    && (host.equals("fcm.googleapis.com") || host.endsWith(".push.services.mozilla.com")
                            || host.endsWith(".notify.windows.com") || host.endsWith(".push.apple.com"));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static String encode(String json) {
        return B64.encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private static void copy(BigInteger value, byte[] into, int offset) {
        byte[] bytes = value.toByteArray();
        int length = Math.min(bytes.length, 32);
        System.arraycopy(bytes, bytes.length - length, into, offset + 32 - length, length);
    }
}
