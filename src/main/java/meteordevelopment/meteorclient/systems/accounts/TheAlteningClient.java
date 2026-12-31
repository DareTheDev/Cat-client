/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.accounts;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

public class TheAlteningClient {
    public static final String AUTH_URL = "https://authserver.thealtening.com/authenticate";
    public static final String JOIN_URL = "https://sessionserver.thealtening.com/session/minecraft/join";
    public static final String API_URL = "https://api.thealtening.com/v2";

    private static final HttpClient CLIENT = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .followRedirects(HttpClient.Redirect.NEVER)
        .build();

    private static final SSLContext INSECURE_CONTEXT = insecureContext();

    private static volatile boolean allowInsecureLogin;
    private static volatile Runnable insecureUsedListener;
    private static volatile long lastInsecureWarning;

    private final String authUrl;
    private final String joinUrl;
    private final String apiUrl;

    public static void setAllowInsecureLogin(boolean allow) {
        allowInsecureLogin = allow;
    }

    public static void setInsecureUsedListener(Runnable listener) {
        insecureUsedListener = listener;
    }

    public TheAlteningClient() {
        this(AUTH_URL, JOIN_URL, API_URL);
    }

    public TheAlteningClient(String authUrl, String joinUrl, String apiUrl) {
        this.authUrl = authUrl;
        this.joinUrl = joinUrl;
        this.apiUrl = apiUrl;
    }

    public AuthResult authenticate(String token) {
        if (token == null || token.isBlank()) return AuthResult.fail("Enter a TheAltening token.");

        JsonObject body = new JsonObject();
        JsonObject agent = new JsonObject();
        agent.addProperty("name", "Minecraft");
        agent.addProperty("version", 1);
        body.add("agent", agent);
        body.addProperty("username", token.trim());
        body.addProperty("password", token.trim());
        body.addProperty("clientToken", UUID.randomUUID().toString());
        body.addProperty("requestUser", true);

        HttpResponse<String> response;
        try {
            response = postJson(authUrl, body.toString());
        } catch (IOException e) {
            return AuthResult.fail(networkError(e, "Network error while contacting TheAltening."));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return AuthResult.fail("Network error while contacting TheAltening.");
        }

        if (response.statusCode() == 403 || response.statusCode() == 401) {
            return AuthResult.fail(authError(response.body()));
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            return AuthResult.fail("TheAltening login failed (HTTP " + response.statusCode() + ").");
        }

        try {
            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            String accessToken = string(json, "accessToken");
            if (accessToken == null || !json.has("selectedProfile") || !json.get("selectedProfile").isJsonObject()) {
                return AuthResult.fail("TheAltening returned an unexpected login response.");
            }
            JsonObject profile = json.getAsJsonObject("selectedProfile");
            String id = string(profile, "id");
            String name = string(profile, "name");
            if (id == null || name == null) return AuthResult.fail("TheAltening did not return a profile.");
            return AuthResult.ok(accessToken, id, name);
        } catch (RuntimeException e) {
            return AuthResult.fail("TheAltening returned an unexpected login response.");
        }
    }

    public ApiResult generate(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) return ApiResult.fail("No TheAltening API key is saved.");
        return getApi("/generate?key=" + encode(apiKey.trim()), true);
    }

    public ApiResult info(String apiKey, String token) {
        if (apiKey == null || apiKey.isBlank()) return ApiResult.fail("No TheAltening API key is saved.");
        if (token == null || token.isBlank()) return ApiResult.fail("Enter a TheAltening token.");
        return getApi("/info?key=" + encode(apiKey.trim()) + "&token=" + encode(token.trim()), false);
    }

    public JoinResult join(String accessToken, String uuid, String serverId) {
        JsonObject body = new JsonObject();
        body.addProperty("accessToken", accessToken);
        body.addProperty("selectedProfile", uuid);
        body.addProperty("serverId", serverId);

        try {
            HttpResponse<String> response = postJson(joinUrl, body.toString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) return JoinResult.ok();
            if (response.statusCode() == 401 || response.statusCode() == 403) {
                return JoinResult.fail("TheAltening session was rejected. The token may be invalid or expired.");
            }
            return JoinResult.fail("TheAltening session join failed (HTTP " + response.statusCode() + ").");
        } catch (IOException e) {
            return JoinResult.fail(networkError(e, "Network error while joining with TheAltening."));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return JoinResult.fail("Network error while joining with TheAltening.");
        }
    }

    private ApiResult getApi(String path, boolean generate) {
        HttpResponse<String> response;
        try {
            URI uri = checkedUri(apiUrl + path);
            HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .GET()
                .build();
            response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            return ApiResult.fail(networkError(e, "Network error while contacting the TheAltening API."));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ApiResult.fail("Network error while contacting the TheAltening API.");
        } catch (IllegalArgumentException e) {
            return ApiResult.fail(e.getMessage());
        }

        if (response.statusCode() == 401) {
            return ApiResult.fail("TheAltening API key was rejected.");
        }
        if (response.statusCode() == 403) {
            return ApiResult.fail(generate
                ? "This TheAltening plan does not include API access."
                : apiError(response.body(), "TheAltening API key or token was rejected."));
        }
        if (response.statusCode() >= 300 && response.statusCode() < 400) {
            return ApiResult.fail("TheAltening redirected the request. CatClient only uses HTTPS.");
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            return ApiResult.fail("TheAltening API request failed (HTTP " + response.statusCode() + ").");
        }

        try {
            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            if (json.has("error")) return ApiResult.fail(apiError(response.body(), "TheAltening API request failed."));

            String expires = string(json, "expires");
            if (expires != null && expired(expires)) return ApiResult.fail("This TheAltening token has expired.");

            if (generate) {
                if (limitReached(json)) {
                    return ApiResult.fail("TheAltening daily alt limit has been reached.");
                }
                String token = string(json, "token");
                if (token == null) return ApiResult.fail("TheAltening did not return a generated token.");
                return ApiResult.generated(token, expires);
            }

            return ApiResult.valid(expires);
        } catch (RuntimeException e) {
            return ApiResult.fail("TheAltening API returned an unexpected response.");
        }
    }

    private HttpResponse<String> postJson(String url, String body) throws IOException, InterruptedException {
        URI uri;
        try {
            uri = checkedUri(url);
        } catch (IllegalArgumentException e) {
            throw new IOException(e.getMessage(), e);
        }
        HttpRequest request = HttpRequest.newBuilder()
            .uri(uri)
            .timeout(Duration.ofSeconds(15))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();
        try {
            return send(CLIENT, request);
        } catch (IOException e) {
            if (!allowInsecureLogin || !insecureHost(uri.getHost()) || !tlsFailure(e) || INSECURE_CONTEXT == null) throw e;
            noteInsecureUse();
            return postInsecure(uri, body);
        }
    }

    private static HttpResponse<String> send(HttpClient client, HttpRequest request) throws IOException, InterruptedException {
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 300 && response.statusCode() < 400) {
            throw new IOException("TheAltening redirected the request. CatClient only uses HTTPS.");
        }
        return response;
    }

    static boolean insecureHost(String host) {
        return "authserver.thealtening.com".equalsIgnoreCase(host)
            || "sessionserver.thealtening.com".equalsIgnoreCase(host);
    }

    private static boolean tlsFailure(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof SSLException || current instanceof CertificateException) return true;
            current = current.getCause();
        }
        return false;
    }

    private static void noteInsecureUse() {
        long now = System.currentTimeMillis();
        if (now - lastInsecureWarning < 4000) return;
        lastInsecureWarning = now;
        Runnable listener = insecureUsedListener;
        if (listener != null) listener.run();
    }

    private static HttpResponse<String> postInsecure(URI uri, String body) throws IOException {
        if (!"https".equalsIgnoreCase(uri.getScheme()) || !insecureHost(uri.getHost())) {
            throw new IOException("TheAltening requests must use HTTPS.");
        }

        HttpsURLConnection connection = (HttpsURLConnection) uri.toURL().openConnection();
        connection.setSSLSocketFactory(INSECURE_CONTEXT.getSocketFactory());
        connection.setHostnameVerifier((host, session) -> insecureHost(host));
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(10_000);
        connection.setReadTimeout(15_000);
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("Accept", "application/json");

        try (OutputStream out = connection.getOutputStream()) {
            out.write(body.getBytes(StandardCharsets.UTF_8));
        }

        try {
            int status = connection.getResponseCode();
            if (status >= 300 && status < 400) {
                throw new IOException("TheAltening redirected the request. CatClient only uses HTTPS.");
            }

            InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
            String responseBody = "";
            if (stream != null) {
                try (InputStream in = stream) {
                    responseBody = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
            return new SimpleResponse(status, responseBody);
        } finally {
            connection.disconnect();
        }
    }

    private static SSLContext insecureContext() {
        try {
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, new TrustManager[] { new X509TrustManager() {
                @Override
                public void checkClientTrusted(X509Certificate[] chain, String authType) {
                }

                @Override
                public void checkServerTrusted(X509Certificate[] chain, String authType) {
                }

                @Override
                public X509Certificate[] getAcceptedIssuers() {
                    return new X509Certificate[0];
                }
            } }, new SecureRandom());
            return context;
        } catch (GeneralSecurityException e) {
            return null;
        }
    }

    private record SimpleResponse(int status, String body) implements HttpResponse<String> {
        @Override
        public int statusCode() {
            return status;
        }

        @Override
        public HttpRequest request() {
            return null;
        }

        @Override
        public java.util.Optional<HttpResponse<String>> previousResponse() {
            return java.util.Optional.empty();
        }

        @Override
        public java.net.http.HttpHeaders headers() {
            return java.net.http.HttpHeaders.of(java.util.Map.of(), (a, b) -> true);
        }

        @Override
        public String body() {
            return body;
        }

        @Override
        public java.util.Optional<javax.net.ssl.SSLSession> sslSession() {
            return java.util.Optional.empty();
        }

        @Override
        public URI uri() {
            return null;
        }

        @Override
        public HttpClient.Version version() {
            return HttpClient.Version.HTTP_1_1;
        }
    }

    static URI checkedUri(String url) {
        URI uri = URI.create(url);
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if ("https".equalsIgnoreCase(scheme)) return uri;
        if ("http".equalsIgnoreCase(scheme) && isLoopback(host)) return uri;
        throw new IllegalArgumentException("TheAltening requests must use HTTPS.");
    }

    private static boolean isLoopback(String host) {
        return "127.0.0.1".equals(host) || "localhost".equalsIgnoreCase(host) || "::1".equals(host);
    }

    static String networkError(Throwable error, String fallback) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof SSLException || current instanceof CertificateException) {
                return "TheAltening TLS certificate was rejected.";
            }
            String message = current.getMessage();
            if (message != null && (message.contains("only uses HTTPS") || message.contains("must use HTTPS"))) return message;
            current = current.getCause();
        }
        return fallback;
    }

    private static boolean limitReached(JsonObject json) {
        if (!json.has("limit") || json.get("limit").isJsonNull()) return false;
        try {
            if (json.get("limit").getAsJsonPrimitive().isBoolean()) return json.get("limit").getAsBoolean();
            return "true".equalsIgnoreCase(json.get("limit").getAsString());
        } catch (RuntimeException e) {
            return false;
        }
    }

    static String authError(String body) {
        String message = errorMessage(body);
        if (message != null && message.toLowerCase().contains("expired")) return "This TheAltening token has expired.";
        if (message != null && !message.isBlank()) return "Invalid TheAltening token. " + message;
        return "Invalid TheAltening token.";
    }

    static String apiError(String body, String fallback) {
        String message = errorMessage(body);
        if (message == null || message.isBlank()) return fallback;
        if (message.toLowerCase().contains("expired")) return "This TheAltening token has expired.";
        return message;
    }

    private static String errorMessage(String body) {
        if (body == null || body.isBlank()) return null;
        try {
            JsonObject json = JsonParser.parseString(body).getAsJsonObject();
            if (json.has("errorMessage")) return json.get("errorMessage").getAsString();
            if (json.has("error")) return json.get("error").getAsString();
        } catch (RuntimeException ignored) {
        }
        return null;
    }

    private static boolean expired(String expires) {
        try {
            return LocalDateTime.parse(expires).isBefore(LocalDateTime.now());
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    private static String string(JsonObject json, String key) {
        if (!json.has(key) || json.get(key).isJsonNull()) return null;
        String value = json.get(key).getAsString();
        return value == null || value.isBlank() ? null : value;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    public record AuthResult(boolean success, String error, String accessToken, String uuid, String username) {
        static AuthResult ok(String accessToken, String uuid, String username) {
            return new AuthResult(true, null, accessToken, uuid, username);
        }

        static AuthResult fail(String error) {
            return new AuthResult(false, error, null, null, null);
        }
    }

    public record ApiResult(boolean success, String error, String token, String expires) {
        static ApiResult generated(String token, String expires) {
            return new ApiResult(true, null, token, expires);
        }

        static ApiResult valid(String expires) {
            return new ApiResult(true, null, null, expires);
        }

        static ApiResult fail(String error) {
            return new ApiResult(false, error, null, null);
        }
    }

    public record JoinResult(boolean success, String error) {
        static JoinResult ok() {
            return new JoinResult(true, null);
        }

        static JoinResult fail(String error) {
            return new JoinResult(false, error);
        }
    }
}
