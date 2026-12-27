package com.penuel.finance;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

/** Uses real requests, because Tomcat reads the proxy's header and MockMvc has no Tomcat. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ForwardedAddressTest {

    @LocalServerPort
    private int port;

    private int failedLogin(String forwardedFor) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .header("X-Forwarded-For", forwardedFor)
                .POST(HttpRequest.BodyPublishers.ofString("{\"username\": \"penny\", \"password\": \"wrong\"}"))
                .build();
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request, BodyHandlers.discarding()).statusCode();
        }
    }

    @Test
    void visitorsBehindOneProxyHaveSeparateLimits() throws Exception {
        for (int i = 0; i < 5; i++) {
            // The visitor can invent the first address. The proxy adds the real one at the end.
            assertThat(failedLogin("198.51.100." + i + ", 203.0.113.5")).isEqualTo(401);
        }

        assertThat(failedLogin("198.51.100.99, 203.0.113.5")).isEqualTo(429);
        assertThat(failedLogin("203.0.113.6")).isEqualTo(401);
    }
}
