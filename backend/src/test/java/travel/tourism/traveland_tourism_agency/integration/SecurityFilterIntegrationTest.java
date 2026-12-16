package travel.tourism.traveland_tourism_agency.integration;

import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import travel.tourism.traveland_tourism_agency.service.LanguageService;
import travel.tourism.traveland_tourism_agency.support.ApiTestSupport;

/** IT-08 (SF46, SF48): the JWT filter stops bad tokens before the controller is reached. */
class SecurityFilterIntegrationTest extends ApiTestSupport {

    @MockitoSpyBean
    private LanguageService languageService;

    @BeforeEach
    void resetSpy() {
        clearInvocations(languageService);
    }

    @Test
    @DisplayName("IT-08 valid token reaches the controller")
    void it08_valid() throws Exception {
        mvc.perform(get("/api/languages/all").header("Authorization", "Bearer " + token()))
                .andExpect(status().isOk());
        verify(languageService, times(1)).getAllLanguages();
    }

    @Test
    @DisplayName("IT-08 expired, malformed and missing tokens get 401 before the controller")
    void it08_rejected() throws Exception {
        token(); // a user exists, so a 401 is about the token and nothing else
        mvc.perform(get("/api/languages/all").header("Authorization", "Bearer " + expiredToken()))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(get("/api/languages/all").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/languages/all")).andExpect(status().isUnauthorized());

        verify(languageService, never()).getAllLanguages();
    }
}
