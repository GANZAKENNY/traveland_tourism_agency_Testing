package travel.tourism.traveland_tourism_agency.functional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

import travel.tourism.traveland_tourism_agency.domain.AppUser;
import travel.tourism.traveland_tourism_agency.support.ApiTestSupport;

/** FT-41 to FT-47 and FT-50: report section 5.9 (sign up and login, API side). FT-48 and FT-49 run in the browser. */
class AuthFunctionalTest extends ApiTestSupport {

    @Value("${app.security.max-failed-attempts}")
    private int maxAttempts; // N
    @Value("${app.jwt.expiration-minutes}")
    private long lifetimeMinutes;

    private ResultActions register(String fullName, String email, String password, String confirm) throws Exception {
        String name = fullName == null ? "" : "\"fullName\":\"" + fullName + "\",";
        return mvc.perform(post("/api/auth/register").contentType(JSON).content(
                "{%s\"email\":\"%s\",\"password\":\"%s\",\"confirmPassword\":\"%s\"}".formatted(name, email, password, confirm)));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)));
    }

    @Test
    @DisplayName("FT-41 (SF41) sign up with full name, email and valid matching password: account created")
    void ft41_signUp() throws Exception {
        register("Test User Two", "test.user2@example.test", "Passw0rd2", "Passw0rd2")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.email").value("test.user2@example.test"))
                .andExpect(jsonPath("$.fullName").value("Test User Two"));
        assertThat(users.findByEmail("test.user2@example.test")).isPresent();
    }

    @Test
    @DisplayName("FT-42 (SF42) only the 8-character letters-and-digits password is accepted; all other input rejected")
    void ft42_signUpValidation() throws Exception {
        SoftAssertions soft = new SoftAssertions();
        record Case(String label, String name, String email, String password, String confirm, int expected, String field) { }
        List<Case> cases = List.of(
                new Case("7 chars letters+digits", "User", "p7@example.test", "abcd123", "abcd123", 400, "password"),
                new Case("8 chars letters+digits", "User", "p8@example.test", "abcd1234", "abcd1234", 201, null),
                new Case("8 letters only", "User", "pl@example.test", "abcdefgh", "abcdefgh", 400, "password"),
                new Case("8 digits only", "User", "pd@example.test", "12345678", "12345678", 400, "password"),
                new Case("email user@", "User", "user@", "abcd1234", "abcd1234", 400, "email"),
                new Case("missing full name", null, "nf@example.test", "abcd1234", "abcd1234", 400, "fullName"),
                new Case("confirmation mismatch", "User", "cm@example.test", "abcd1234", "abcd1235", 400, "confirmPassword"));
        for (Case c : cases) {
            ResultActions r = register(c.name(), c.email(), c.password(), c.confirm());
            soft.assertThat(statusOf(r)).as(c.label() + " -> " + body(r)).isEqualTo(c.expected());
            if (c.field() != null) {
                Map<String, String> errors = JsonPath.read(body(r), "$.errors");
                soft.assertThat(errors).as(c.label() + " validation message").containsKey(c.field());
                soft.assertThat(errors.get(c.field())).as(c.label() + " message text").isNotBlank();
            }
        }
        soft.assertAll();
        assertThat(users.findAll()).extracting(AppUser::getEmail).containsExactly("p8@example.test");
    }

    @Test
    @DisplayName("FT-43 (SF43) sign up again with test.user2@example.test (any letter case): rejected")
    void ft43_duplicateEmail() throws Exception {
        register("Test User Two", "test.user2@example.test", "Passw0rd2", "Passw0rd2").andExpect(status().isCreated());

        register("Test User Two", "test.user2@example.test", "Passw0rd2", "Passw0rd2").andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.email").exists());
        register("Test User Two", "TEST.User2@Example.test", "Passw0rd2", "Passw0rd2").andExpect(status().isConflict());
        assertThat(users.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("FT-44 (SF44) stored password is a BCrypt hash; no response contains a password")
    void ft44_passwordStorage() throws Exception {
        String signUp = body(register("Test User Two", "test.user2@example.test", "Passw0rd2", "Passw0rd2"));
        String signIn = body(login("test.user2@example.test", "Passw0rd2").andExpect(status().isOk()));

        assertThat(users.findByEmail("test.user2@example.test").orElseThrow().getPasswordHash()).matches("^\\$2[aby]\\$.*");
        for (String response : List.of(signUp, signIn)) {
            assertThat(response).doesNotContain("Passw0rd2").doesNotContainIgnoringCase("password").doesNotContain("$2a$");
        }
    }

    @Test
    @DisplayName("FT-45 (SF45, SF46) valid login returns a token with an expiry claim")
    void ft45_loginToken() throws Exception {
        register("Test User Two", "test.user2@example.test", "Passw0rd2", "Passw0rd2");

        String body = body(login("test.user2@example.test", "Passw0rd2").andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresAt").isNotEmpty()));
        String token = JsonPath.read(body, "$.token");
        String payload = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        long iat = ((Number) JsonPath.read(payload, "$.iat")).longValue();
        long exp = ((Number) JsonPath.read(payload, "$.exp")).longValue();

        assertThat((String) JsonPath.read(payload, "$.sub")).isEqualTo("test.user2@example.test");
        assertThat(exp - iat).isEqualTo(lifetimeMinutes * 60);
        assertThat(Instant.ofEpochSecond(exp)).isAfter(Instant.now());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("FT-46 (SF47) wrong password and unknown email: same status code and same generic message")
    void ft46_genericError() throws Exception {
        register("Test User Two", "test.user2@example.test", "Passw0rd2", "Passw0rd2");

        ResultActions wrongPassword = login("test.user2@example.test", "WrongPass9");
        ResultActions unknownEmail = login("nobody@example.test", "WrongPass9");

        assertThat(statusOf(wrongPassword)).isEqualTo(statusOf(unknownEmail)).isEqualTo(401);
        String m1 = JsonPath.read(body(wrongPassword), "$.message");
        String m2 = JsonPath.read(body(unknownEmail), "$.message");
        assertThat(m1).isEqualTo(m2).isEqualTo("Invalid email or password");
    }

    @Test
    @DisplayName("FT-47 (SF48) one endpoint per section 1-8: 401 with no, malformed or expired token; 200 with a valid one")
    void ft47_everySectionNeedsToken() throws Exception {
        String valid = token();
        String expired = expiredToken();
        List<String> endpoints = List.of(
                "/api/languages/all",                          // 1 language and vehicle
                "/api/vehicles/free",                          // 1
                "/api/tourists/all",                           // 2 tourist
                "/api/tour-guides/all",                        // 3 tour guide
                "/api/tour-bookings/all",                      // 4 booking
                "/api/tour-bookings/by-status?status=BOOKED",  // 5 search
                "/api/tour-expenses/all",                      // 6 expense
                "/api/tour-bookings/stats/by-status",          // 7 statistics
                "/api/dashboard/summary",                      // 7 dashboard
                "/api/tour-bookings/page?page=0&size=5");      // 8 pagination

        SoftAssertions soft = new SoftAssertions();
        for (String url : endpoints) {
            soft.assertThat(statusOf(mvc.perform(get(url)))).as(url + " no token").isEqualTo(401);
            soft.assertThat(statusOf(mvc.perform(withToken(get(url), "abc.def.ghi")))).as(url + " malformed").isEqualTo(401);
            soft.assertThat(statusOf(mvc.perform(withToken(get(url), expired)))).as(url + " expired").isEqualTo(401);
            soft.assertThat(statusOf(mvc.perform(withToken(get(url), valid)))).as(url + " valid").isEqualTo(200);
        }
        soft.assertAll();
    }

    private static MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder b, String token) {
        return b.header("Authorization", "Bearer " + token);
    }

    @Test
    @DisplayName("FT-50 (SF51) with configured N and T: N-1 wrong then correct succeeds; N wrong then correct is blocked; after T allowed")
    void ft50_lockout() throws Exception {
        register("Test User Two", "test.user2@example.test", "Passw0rd2", "Passw0rd2");
        System.out.println("[FT-50] configured threshold N = " + maxAttempts);

        for (int i = 0; i < maxAttempts - 1; i++) {
            login("test.user2@example.test", "WrongPass9").andExpect(status().isUnauthorized());
        }
        login("test.user2@example.test", "Passw0rd2").andExpect(status().isOk());

        for (int i = 0; i < maxAttempts - 1; i++) {
            login("test.user2@example.test", "WrongPass9").andExpect(status().isUnauthorized());
        }
        login("test.user2@example.test", "WrongPass9").andExpect(status().isTooManyRequests());
        login("test.user2@example.test", "Passw0rd2").andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Try again")));

        // simulate the lock period T elapsing (the system test ST-04 waits for a real 1-minute T)
        AppUser u = users.findByEmail("test.user2@example.test").orElseThrow();
        u.setLockedUntil(Instant.now().minusSeconds(1));
        users.save(u);
        login("test.user2@example.test", "Passw0rd2").andExpect(status().isOk());
    }
}
