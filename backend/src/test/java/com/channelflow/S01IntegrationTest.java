package com.channelflow;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.net.http.WebSocketHandshakeException;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.channelflow.room.RoomService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "cf.limits.signup=200", "cf.limits.login=200", "cf.limits.direct=200"
})
@Import(SqlProbe.class)
@ExtendWith(OutputCaptureExtension.class)
class S01IntegrationTest {
    private static final String SIGNUP = "/api/auth/signup";
    private static final String LOGIN = "/api/auth/login";
    private static final String LOGOUT = "/api/auth/logout";
    private static final String ROOMS = "/api/rooms";
    private static final String OPEN = ROOMS + "/direct";
    private static final String ORIGIN = "http://127.0.0.1:5173";
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(5)).build();

    @LocalServerPort int port;
    @Autowired SqlProbe sql;
    @Autowired S01EvidenceMapper evidence;
    @Autowired RoomService rooms;

    @Test
    void sessionRotationCsrfLogoutAndIndependentLogin(CapturedOutput logs) throws Exception {
        var a = new Browser();
        a.get("/api/me", 401);
        a.get(ROOMS, 401);
        a.open("user-" + UUID.randomUUID(), 401);
        a.post(SIGNUP, a.registration(), 403, null);
        a.post(SIGNUP, a.registration(), 403, "invalid");
        a.post(SIGNUP, a.registration(), 201, a.csrf);
        a.get("/api/me", 401);
        String beforeLogin = a.session;
        String oldCsrf = a.csrf;
        a.post(LOGIN, a.loginForm(), 403, null);
        a.login();
        assertThat(beforeLogin != null && !a.session.equals(beforeLogin)).isTrue();
        assertThat(a.localCookieFlags).isTrue();
        assertThat(a.csrf.equals(oldCsrf)).isFalse();
        a.post(OPEN, "{}", 403, oldCsrf);
        a.post(LOGOUT, "", 403, null);
        a.get("/api/me", 200);

        var other = new Browser();
        other.email = a.email;
        other.password = a.password;
        other.login();
        assertThat(other.userId).isEqualTo(a.userId);
        String oldSession = a.session;
        a.post(LOGOUT, "", 204, a.csrf);
        a.fetchCsrf();
        a.get(ROOMS, 401);
        a.session = oldSession;
        a.get("/api/me", 401);
        other.get("/api/me", 200);
        assertThat(List.of(a.password, a.email, oldCsrf, oldSession, other.csrf, other.session)
                .stream().noneMatch(logs.getAll()::contains)).isTrue();
    }

    @Test
    void invalidInputDuplicateAndWrongLoginAreRejected() throws Exception {
        var a = new Browser();
        a.post(SIGNUP, "{}", 400, a.csrf);
        String original = a.password;
        a.password = "가".repeat(25); // 75 bytes despite passing a character-count check
        a.post(SIGNUP, a.registration(), 400, a.csrf);
        a.password = original;
        a.post(LOGIN, a.loginForm(), 401, a.csrf);
        a.post(SIGNUP, a.registration(), 201, a.csrf);
        a.email = a.email.toUpperCase(Locale.ROOT);
        a.post(SIGNUP, a.registration(), 409, a.csrf);
        a.password = UUID.randomUUID().toString();
        a.post(LOGIN, a.loginForm(), 401, a.csrf);
        a.password = original;
        a.login();
        a.open(a.userId, 400);
        a.open("user-" + UUID.randomUUID(), 404);
        a.post(OPEN, json(Map.of("peerUserId", "user-" + UUID.randomUUID(),
                "senderId", a.userId, "role", "OWNER")), 400, a.csrf);
    }

    @Test
    void bothDirectionsRaceOnIndependentTransactionsAndLeaveOneRoom() throws Exception {
        Browser a = member(), b = member(), c = member();
        var before = evidence.counts();
        sql.connections.clear();
        sql.beforePair = new CyclicBarrier(2);
        String id;
        try (var executor = Executors.newFixedThreadPool(2)) {
            var left = executor.submit(() -> a.sendOpen(b.userId));
            var right = executor.submit(() -> b.sendOpen(a.userId));
            var first = left.get(20, TimeUnit.SECONDS);
            var second = right.get(20, TimeUnit.SECONDS);
            assertThat(sql.connections.size()).isEqualTo(2);
            assertThat(List.of(first.statusCode(), second.statusCode())).containsExactlyInAnyOrder(200, 201);
            id = readRoomId(first);
            assertThat(readRoomId(second)).isEqualTo(id);
        } finally {
            sql.beforePair = null;
            sql.connections.clear();
        }

        assertThat(a.open(b.userId, 200)).isEqualTo(id);
        assertThat(b.open(a.userId, 200)).isEqualTo(id);
        assertThat(evidence.counts()).isEqualTo(new S01EvidenceMapper.Counts(
                before.rooms() + 1, before.pairs() + 1, before.members() + 2, 0));
        assertThat(evidence.activeMembers(id)).isEqualTo(2);
        a.verifyRoom(id, b);
        b.verifyRoom(id, a);
        c.get(ROOMS + "/" + id, 404);
        c.get(ROOMS + "/dm-" + UUID.randomUUID(), 404);
        assertThat(c.get(ROOMS, 200).size()).isZero();
    }

    @Test
    void memberWriteFailureRollsBackAndRetryCanCreate() throws Exception {
        Browser a = member(), b = member();
        var before = evidence.counts();
        sql.failAfterMembers.set(true);
        try {
            assertThatThrownBy(() -> rooms.open(a.userId, b.userId))
                    .hasRootCauseMessage("S01 test: fail after member write");
            assertThat(sql.failAfterMembers.get()).isFalse();
        } finally {
            sql.failAfterMembers.set(false);
        }
        assertThat(evidence.counts()).isEqualTo(before);
        assertThat(evidence.activeMembers(a.open(b.userId, 201))).isEqualTo(2);
    }

    @Test
    void listingIsOneStatementAndMembershipIsNotCachedInSession() throws Exception {
        Browser a = member(), b = member();
        String id = a.open(b.userId, 201);
        a.verifyList(1);
        a.open(member().userId, 201);
        a.open(member().userId, 201);
        a.verifyList(3);
        assertThat(evidence.deactivate(id, a.userId)).isOne();
        a.get(ROOMS + "/" + id, 404);
        a.open(b.userId, 404);
        a.verifyList(2);
    }

    @Test
    void labAndSocketPathsAreUnavailableBeforeAndAfterLogin() throws Exception {
        for (Browser browser : List.of(new Browser(), member())) {
            for (String path : List.of("/lab/stomp-connect.html", "/lab/auth/whoami",
                    "/airs/auth/login", "/internal/v1/auth/jwks/chat-access", "/ws", "/lab/ws",
                    "/ws-auth-lab", "/ws-chat-token-lab")) {
                var response = browser.request(path, null, null);
                assertThat(response.statusCode()).as(path).isIn(401, 403, 404, 405);
            }
            for (String path : List.of("/ws", "/lab/ws", "/ws-auth-lab", "/ws-chat-token-lab")) {
                browser.verifyUpgradeDenied(path);
            }
        }
    }

    private Browser member() throws Exception {
        Browser browser = new Browser();
        browser.post(SIGNUP, browser.registration(), 201, browser.csrf);
        browser.login();
        return browser;
    }

    private static String json(Object object) {
        return JSON.writeValueAsString(object);
    }

    private static String readRoomId(HttpResponse<String> response) {
        JsonNode body = JSON.readTree(response.body());
        assertThat(body.propertyNames()).containsExactly("roomId");
        return body.path("roomId").asString();
    }

    private class Browser {
        String email = UUID.randomUUID() + "@example.test";
        String password = UUID.randomUUID().toString();
        String name = "사용자-" + email.substring(0, 8);
        String userId;
        String session;
        String csrfHeader;
        String csrf;
        boolean localCookieFlags;

        Browser() throws Exception {
            fetchCsrf();
        }

        void fetchCsrf() throws Exception {
            JsonNode body = get("/api/auth/csrf", 200);
            csrfHeader = body.path("headerName").asString();
            csrf = body.path("token").asString();
        }

        String registration() {
            return json(Map.of("email", email, "password", password, "displayName", name));
        }

        String loginForm() {
            return "email=" + URLEncoder.encode(email, UTF_8) + "&password=" + URLEncoder.encode(password, UTF_8);
        }

        void login() throws Exception {
            post(LOGIN, loginForm(), 204, csrf);
            fetchCsrf();
            JsonNode me = get("/api/me", 200);
            assertThat(me.propertyNames()).containsExactlyInAnyOrder("userId", "displayName");
            userId = me.path("userId").asString();
            name = me.path("displayName").asString();
        }

        String open(String peer, int status) throws Exception {
            var response = sendOpen(peer);
            assertThat(response.statusCode()).isEqualTo(status);
            return status < 300 ? readRoomId(response) : null;
        }

        HttpResponse<String> sendOpen(String peer) throws Exception {
            return request(OPEN, json(Map.of("peerUserId", peer)), csrf);
        }

        void verifyList(int size) throws Exception {
            sql.prepared.set(0);
            assertThat(get(ROOMS, 200).size()).isEqualTo(size);
            assertThat(sql.prepared.get()).isOne();
        }

        void verifyRoom(String id, Browser peer) throws Exception {
            JsonNode detail = get(ROOMS + "/" + id, 200);
            assertThat(detail.propertyNames()).containsExactlyInAnyOrder("roomId", "peerUserId", "peerDisplayName");
            assertThat(detail.path("roomId").asString()).isEqualTo(id);
            assertThat(detail.path("peerUserId").asString()).isEqualTo(peer.userId);
            assertThat(detail.path("peerDisplayName").asString()).isEqualTo(peer.name);
            assertThat(get(ROOMS, 200).path(0).equals(detail)).isTrue();
        }

        void verifyUpgradeDenied(String path) throws Exception {
            var socket = HTTP.newWebSocketBuilder()
                    .connectTimeout(Duration.ofSeconds(5)).header("Origin", ORIGIN)
                    .header("Cookie", "CF_SESSION=" + session);
            URI address = URI.create("ws://127.0.0.1:" + port + path);
            int status = socket.buildAsync(address, new WebSocket.Listener() {})
                    .handle((connected, error) -> {
                        if (connected != null) {
                            connected.abort();
                            return 101;
                        }
                        // Transport failures are not proof that the server rejected an upgrade.
                        while (error != null && !(error instanceof WebSocketHandshakeException)) {
                            error = error.getCause();
                        }
                        return error instanceof WebSocketHandshakeException rejected
                                ? rejected.getResponse().statusCode() : -1;
                    }).get(10, TimeUnit.SECONDS);
            assertThat(status).as("Upgrade " + path).isIn(401, 403, 404, 405);
        }

        JsonNode get(String path, int status) throws Exception {
            var response = request(path, null, null);
            assertThat(response.statusCode()).as(path).isEqualTo(status);
            return status == 200 ? JSON.readTree(response.body()) : null;
        }

        void post(String path, String body, int status, String token) throws Exception {
            var response = request(path, body, token);
            assertThat(response.statusCode()).as(path).isEqualTo(status);
            assertThat(response.body().contains(email) || response.body().contains(password)).isFalse();
        }

        HttpResponse<String> request(String path, String body, String token) throws Exception {
            var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                    .timeout(Duration.ofSeconds(18)).header("Origin", ORIGIN);
            if (session != null) builder.header("Cookie", "CF_SESSION=" + session);
            if (token != null) builder.header(csrfHeader, token);
            if (body != null) {
                builder.header("Content-Type", path.equals(LOGIN)
                        ? "application/x-www-form-urlencoded" : "application/json");
                builder.POST(HttpRequest.BodyPublishers.ofString(body));
            }
            var response = HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            for (String cookie : response.headers().allValues("Set-Cookie")) {
                if (cookie.startsWith("CF_SESSION=")) {
                    session = cookie.split(";", 2)[0].substring("CF_SESSION=".length());
                    localCookieFlags = cookie.contains("Path=/") && cookie.contains("HttpOnly")
                            && cookie.contains("SameSite=Strict") && !cookie.contains("Secure");
                }
            }
            return response;
        }
    }
}
