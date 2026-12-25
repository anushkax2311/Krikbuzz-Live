package com.krikbuzz.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class VapidTest {

    @Test
    void signsForTheEndpointOrigin() throws Exception {
        var keys = Vapid.generate();
        assertThat(Base64.getUrlDecoder().decode(keys.publicKey())).hasSize(65);
        var header = Vapid.authorization(keys, URI.create("https://fcm.googleapis.com/fcm/send/abc"), 100);
        assertThat(header).startsWith("vapid t=").endsWith(", k=" + keys.publicKey());
    }

    @Test
    void onlyAcceptsBrowserPushServices() {
        assertThat(Vapid.allowedEndpoint("https://fcm.googleapis.com/fcm/send/abc")).isTrue();
        assertThat(Vapid.allowedEndpoint("http://fcm.googleapis.com/x")).isFalse();
        assertThat(Vapid.allowedEndpoint("https://localhost/x")).isFalse();
        assertThat(Vapid.allowedEndpoint("https://fcm.googleapis.com.evil.test/x")).isFalse();
    }
}
