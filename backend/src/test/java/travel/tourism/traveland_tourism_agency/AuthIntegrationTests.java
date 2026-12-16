package travel.tourism.traveland_tourism_agency;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import travel.tourism.traveland_tourism_agency.repository.AppUserRepository;

@SpringBootTest
@AutoConfigureMockMvc
class AuthIntegrationTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AppUserRepository userRepository;

    private void register(String email, String password) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Test User","email":"%s","password":"%s","confirmPassword":"%s"}
                                """.formatted(email, password, password)))
                .andExpect(status().isCreated())
                .andExpect(content().string(not(containsString("password"))));
    }

    private String login(String email, String password) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        String body = r.getResponse().getContentAsString();
        return body.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }

    @Test
    void registerHashesPasswordAndLoginReturnsUsableToken() throws Exception {
        register("alice@example.com", "secret123");
        String hash = userRepository.findByEmail("alice@example.com").orElseThrow().getPasswordHash();
        org.assertj.core.api.Assertions.assertThat(hash).startsWith("$2").isNotEqualTo("secret123");

        String token = login("ALICE@example.com", "secret123");
        mvc.perform(get("/api/languages/all").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.email").value("alice@example.com"));
    }

    @Test
    void protectedEndpointsRejectMissingOrInvalidToken() throws Exception {
        mvc.perform(get("/api/tourists/all")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/dashboard/summary").header("Authorization", "Bearer not.a.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateEmailAndWeakPasswordAreRejected() throws Exception {
        register("bob@example.com", "secret123");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Bob\",\"email\":\"BOB@example.com\",\"password\":\"secret123\",\"confirmPassword\":\"secret123\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"\",\"email\":\"bad\",\"password\":\"short\",\"confirmPassword\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fullName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Bo\",\"email\":\"bo@example.com\",\"password\":\"secret123\",\"confirmPassword\":\"secret124\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.confirmPassword").value("Passwords do not match"));
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveSameMessageAndAccountLocks() throws Exception {
        register("carol@example.com", "secret123");
        String wrong = "{\"email\":\"carol@example.com\",\"password\":\"wrongpass1\"}";
        String unknown = "{\"email\":\"nobody@example.com\",\"password\":\"wrongpass1\"}";

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(unknown))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrong))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrong))
                .andExpect(status().isUnauthorized());
        // third failure reaches the test limit of 3
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrong))
                .andExpect(status().isTooManyRequests());
        // correct password is still blocked while locked
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"carol@example.com\",\"password\":\"secret123\"}"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void invalidPaginationAndSearchParametersAreReported() throws Exception {
        register("dave@example.com", "secret123");
        String auth = "Bearer " + login("dave@example.com", "secret123");
        mvc.perform(get("/api/tour-bookings/page?size=0").header("Authorization", auth))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/tour-bookings/page?sort=hack,asc").header("Authorization", auth))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/tour-bookings/page?page=0&size=5&sort=tourDate,desc").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(5));
        mvc.perform(get("/api/tour-bookings/between?start=2026-12-10&end=2026-01-01").header("Authorization", auth))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/tour-bookings/by-status?status=NOPE").header("Authorization", auth))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/tour-bookings/stats/by-status").header("Authorization", auth))
                .andExpect(jsonPath("$.BOOKED").value(0));
        mvc.perform(post("/api/tourists/save").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"\",\"lastName\":\"X\",\"passportNumber\":\"!\",\"nationality\":\"RW\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.passportNumber").exists());
    }
}
