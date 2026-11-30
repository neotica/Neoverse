package id.neotica.neoverse.legacy.feature.auth.data;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.runners.MockitoJUnitRunner;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import id.neotica.neoverse.legacy.network.ApiHttpClient;
import id.neotica.neoverse.legacy.network.ApiResult;
import id.neotica.neoverse.legacy.network.RawHttpResponse;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(MockitoJUnitRunner.class)
public class AuthRepositoryImplTest {

    private FakeHttpClient http;
    private AuthRepositoryImpl repository;

    private static class CapturedRequest {
        String method;
        String url;
        String body;
        Map<String, String> headers;

        String header(String name) {
            return headers == null ? null : headers.get(name);
        }
    }

    private static class FakeHttpClient extends ApiHttpClient {
        final List<CapturedRequest> requests = new ArrayList<CapturedRequest>();
        final List<RawHttpResponse> responses = new ArrayList<RawHttpResponse>();

        @Override
        public RawHttpResponse request(String method, String url, String body,
                                       Map<String, String> headers) {
            CapturedRequest request = new CapturedRequest();
            request.method = method;
            request.url = url;
            request.body = body;
            request.headers = headers == null
                    ? null
                    : new HashMap<String, String>(headers);
            requests.add(request);
            if (responses.isEmpty()) {
                return RawHttpResponse.networkError("no response queued");
            }
            return responses.remove(0);
        }
    }

    @Before
    public void setUp() {
        http = new FakeHttpClient();
        repository = new AuthRepositoryImpl(http);
    }

    @Test
    public void login_success_fetchesUserIdentity() {
        http.responses.add(new RawHttpResponse(200,
                "{\"token\":\"jwt\",\"refreshToken\":\"ref\",\"expirationTime\":123}", null));
        http.responses.add(new RawHttpResponse(200, "user-1", null));
        http.responses.add(new RawHttpResponse(200, "john", null));

        ApiResult<AuthSession> result = repository.login("john", "secret");

        assertTrue(result.isSuccess());
        assertEquals("jwt", result.data.token);
        assertEquals("ref", result.data.refreshToken);
        assertEquals("user-1", result.data.userId);
        assertEquals("john", result.data.username);
        assertEquals(3, http.requests.size());
        assertEquals("GET", http.requests.get(0).method);
        assertTrue(http.requests.get(0).url.endsWith("/auth/login"));
        assertEquals("john", http.requests.get(0).header("Username"));
        assertEquals("secret", http.requests.get(0).header("Password"));
        assertEquals("Bearer jwt", http.requests.get(1).header("Authorization"));
        assertEquals("Bearer jwt", http.requests.get(2).header("Authorization"));
    }

    @Test
    public void login_invalidCredentials() {
        http.responses.add(new RawHttpResponse(401, "", null));

        ApiResult<AuthSession> result = repository.login("john", "wrong");

        assertFalse(result.isSuccess());
        assertEquals("Invalid username or password", result.errorMessage);
        assertEquals(401, result.statusCode);
    }

    @Test
    public void login_unverifiedEmail() {
        http.responses.add(new RawHttpResponse(403, "", null));

        ApiResult<AuthSession> result = repository.login("john", "secret");

        assertFalse(result.isSuccess());
        assertEquals("Email not verified. Check your email.", result.errorMessage);
    }

    @Test
    public void login_userInfoFailure_returnsError() {
        http.responses.add(new RawHttpResponse(200,
                "{\"token\":\"jwt\",\"refreshToken\":\"ref\",\"expirationTime\":123}", null));
        http.responses.add(new RawHttpResponse(200, "user-1", null));
        http.responses.add(new RawHttpResponse(500, "", null));

        ApiResult<AuthSession> result = repository.login("john", "secret");

        assertFalse(result.isSuccess());
        assertEquals("Unable to load account details", result.errorMessage);
    }

    @Test
    public void refresh_usesRefreshTokenBearer() {
        http.responses.add(new RawHttpResponse(200,
                "{\"token\":\"new\",\"refreshToken\":\"new-ref\",\"expirationTime\":456}", null));

        ApiResult<AuthSession> result = repository.refresh("old-ref");

        assertTrue(result.isSuccess());
        assertEquals("new", result.data.token);
        assertTrue(http.requests.get(0).url.endsWith("/auth/reload"));
        assertEquals("Bearer old-ref", http.requests.get(0).header("Authorization"));
    }

    @Test
    public void register_sendsJsonAndParsesMessage() {
        http.responses.add(new RawHttpResponse(200,
                "{\"message\":\"Check your email\"}", null));

        ApiResult<String> result = repository.register("john", "a@b.c", "secret");

        assertTrue(result.isSuccess());
        assertEquals("Check your email", result.data);
        assertEquals("POST", http.requests.get(0).method);
        assertTrue(http.requests.get(0).body.contains("\"username\":\"john\""));
        assertTrue(http.requests.get(0).body.contains("\"email\":\"a@b.c\""));
        assertTrue(http.requests.get(0).body.contains("\"password\":\"secret\""));
    }

    @Test
    public void register_conflict_surfacesServerMessage() {
        http.responses.add(new RawHttpResponse(409,
                "{\"message\":\"Username is already taken.\"}", null));

        ApiResult<String> result = repository.register("john", "a@b.c", "secret");

        assertFalse(result.isSuccess());
        assertEquals("Username is already taken.", result.errorMessage);
        assertEquals(409, result.statusCode);
    }

    @Test
    public void forgotPassword_sendsEmailHeader() {
        http.responses.add(new RawHttpResponse(200,
                "{\"message\":\"If the email exists, a reset link has been sent.\"}", null));

        ApiResult<String> result = repository.forgotPassword("a@b.c");

        assertTrue(result.isSuccess());
        assertTrue(http.requests.get(0).url.endsWith("/auth/forgot-password"));
        assertEquals("a@b.c", http.requests.get(0).header("Email"));
    }

    @Test
    public void resendVerification_sendsEmailHeader() {
        http.responses.add(new RawHttpResponse(200, "", null));

        ApiResult<String> result = repository.resendVerification("a@b.c");

        assertTrue(result.isSuccess());
        assertTrue(http.requests.get(0).url.endsWith("/auth/resend-verification"));
        assertEquals("a@b.c", http.requests.get(0).header("Email"));
    }
}
