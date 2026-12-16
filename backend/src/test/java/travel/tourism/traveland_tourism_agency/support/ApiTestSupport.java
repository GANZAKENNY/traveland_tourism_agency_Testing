package travel.tourism.traveland_tourism_agency.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

import travel.tourism.traveland_tourism_agency.domain.TourBooking;
import travel.tourism.traveland_tourism_agency.domain.TourStatus;
import travel.tourism.traveland_tourism_agency.repository.AppUserRepository;
import travel.tourism.traveland_tourism_agency.repository.LanguageRepository;
import travel.tourism.traveland_tourism_agency.repository.TourBookingRepository;
import travel.tourism.traveland_tourism_agency.repository.TourExpenseRepository;
import travel.tourism.traveland_tourism_agency.repository.TourGuideRepository;
import travel.tourism.traveland_tourism_agency.repository.TouristRepository;
import travel.tourism.traveland_tourism_agency.repository.VehicleRepository;
import travel.tourism.traveland_tourism_agency.security.JwtService;

/**
 * Base class for the functional (FT) and API integration (IT) tests.
 * Runs the full Spring context with the real security filter on H2; every request
 * except sign-up and login carries a real JWT obtained through /api/auth/login.
 *
 * Test-data notes (see the report, section 3):
 *  - passports are written without hyphens (PTEST0001) because the entity only allows letters and digits;
 *  - fleet numbers FL-001..FL-003 are the integers 1..3 because fleetNumber is numeric;
 *  - "id 9999" is a random UUID, because every identifier is a UUID;
 *  - the report's dates 2026-12-19..23 are taken relative to today (day(20) = today + 4 days),
 *    so the tests keep working after those dates have passed.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class ApiTestSupport {

    protected static final String USER_EMAIL = "test.user1@example.test";
    protected static final String USER_PASSWORD = "Passw0rd1";
    protected static final MediaType JSON = MediaType.APPLICATION_JSON;

    @Autowired protected MockMvc mvc;
    @Autowired protected JwtEncoder jwtEncoder;
    @Autowired protected AppUserRepository users;
    @Autowired protected LanguageRepository languages;
    @Autowired protected VehicleRepository vehicles;
    @Autowired protected TouristRepository tourists;
    @Autowired protected TourGuideRepository guides;
    @Autowired protected TourBookingRepository bookings;
    @Autowired protected TourExpenseRepository expenses;

    private String token;

    @BeforeEach
    @AfterEach
    void cleanDatabase() {
        expenses.deleteAll();
        bookings.deleteAll();
        guides.deleteAll();
        tourists.deleteAll();
        vehicles.deleteAll();
        languages.deleteAll();
        users.deleteAll();
        token = null;
    }

    /** Report date "2026-12-dd" mapped to today + (dd - 16) days. */
    protected static LocalDate day(int dayOfDecember) {
        return LocalDate.now().plusDays(dayOfDecember - 16L);
    }

    // ---------------------------------------------------------------- auth

    protected String token() throws Exception {
        if (token == null) {
            mvc.perform(post("/api/auth/register").contentType(JSON).content("""
                    {"fullName":"Test User One","email":"%s","password":"%s","confirmPassword":"%s"}
                    """.formatted(USER_EMAIL, USER_PASSWORD, USER_PASSWORD)))
                    .andExpect(status().isCreated());
            token = loginToken(USER_EMAIL, USER_PASSWORD);
        }
        return token;
    }

    protected String loginToken(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    /** A correctly signed token whose expiry is in the past. */
    protected String expiredToken() {
        Instant past = Instant.now().minus(2, ChronoUnit.HOURS);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtService.ISSUER)
                .issuedAt(past)
                .expiresAt(past.plus(1, ChronoUnit.HOURS))
                .subject(USER_EMAIL)
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    protected ResultActions call(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + token()));
    }

    protected ResultActions getJson(String url) throws Exception {
        return call(get(url));
    }

    protected ResultActions postJson(String url, String body) throws Exception {
        return call(post(url).contentType(JSON).content(body));
    }

    protected ResultActions putJson(String url, String body) throws Exception {
        return call(put(url).contentType(JSON).content(body));
    }

    protected ResultActions patchUrl(String url) throws Exception {
        return call(patch(url));
    }

    protected ResultActions deleteUrl(String url) throws Exception {
        return call(delete(url));
    }

    protected static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    protected static int statusOf(ResultActions result) {
        return result.andReturn().getResponse().getStatus();
    }

    // ------------------------------------------------------- data builders

    /** Runs a create call and returns the id of the one new row it added. */
    private static UUID newId(Supplier<List<UUID>> ids, ThrowingRunnable create) throws Exception {
        Set<UUID> before = new HashSet<>(ids.get());
        create.run();
        Set<UUID> added = ids.get().stream().filter(id -> !before.contains(id)).collect(Collectors.toSet());
        if (added.size() != 1) {
            throw new AssertionError("Expected exactly one new record, found " + added.size());
        }
        return added.iterator().next();
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    protected UUID createLanguage(String name) throws Exception {
        return newId(() -> languages.findAll().stream().map(l -> l.getId()).toList(),
                () -> postJson("/api/languages/save", "{\"name\":\"%s\"}".formatted(name))
                        .andExpect(status().isCreated()));
    }

    protected UUID createVehicle(int fleetNumber, String name) throws Exception {
        return newId(() -> vehicles.findAll().stream().map(v -> v.getId()).toList(),
                () -> postJson("/api/vehicles/save",
                        "{\"fleetNumber\":%d,\"name\":\"%s\"}".formatted(fleetNumber, name))
                        .andExpect(status().isCreated()));
    }

    protected UUID createTourist(String passport, String firstName, String lastName, String nationality)
            throws Exception {
        return newId(() -> tourists.findAll().stream().map(t -> t.getId()).toList(),
                () -> postJson("/api/tourists/save", touristJson(firstName, lastName, passport, nationality))
                        .andExpect(status().isCreated()));
    }

    protected static String touristJson(String firstName, String lastName, String passport, String nationality) {
        return """
                {"firstName":"%s","lastName":"%s","passportNumber":"%s","nationality":"%s"}
                """.formatted(firstName, lastName, passport, nationality);
    }

    protected UUID createGuide(String firstName, Integer fleetNumber, UUID... languageIds) throws Exception {
        return newId(() -> guides.findAll().stream().map(g -> g.getId()).toList(),
                () -> postJson("/api/tour-guides/save", guideJson(firstName, fleetNumber, languageIds))
                        .andExpect(status().isCreated()));
    }

    protected static String guideJson(String firstName, Integer fleetNumber, UUID... languageIds) {
        String vehicle = fleetNumber == null ? "" : ",\"vehicle\":{\"fleetNumber\":%d}".formatted(fleetNumber);
        String langs = java.util.Arrays.stream(languageIds)
                .map(id -> "{\"id\":\"" + id + "\"}").collect(Collectors.joining(","));
        return """
                {"firstName":"%s","lastName":"Guide","phone":"0788123456"%s,"languages":[%s]}
                """.formatted(firstName, vehicle, langs);
    }

    protected UUID createBooking(LocalDate date, String destination, int travellers, String passport, UUID guideId)
            throws Exception {
        return newId(() -> bookings.findAll().stream().map(b -> b.getId()).toList(),
                () -> postJson("/api/tour-bookings/save", bookingJson(date, destination, travellers, passport, guideId))
                        .andExpect(status().isCreated()));
    }

    protected static String bookingJson(LocalDate date, String destination, int travellers, String passport,
                                        UUID guideId) {
        String dateField = date == null ? "" : "\"tourDate\":\"" + date + "\",";
        String destField = destination == null ? "" : "\"destination\":\"" + destination + "\",";
        return """
                {%s%s"travellers":%d,"tourist":{"passportNumber":"%s"},"tourGuide":{"id":"%s"}}
                """.formatted(dateField, destField, travellers, passport, guideId);
    }

    /** Moves a booking through the allowed path BOOKED -> PAID -> CONDUCTED, or to CANCELLED. */
    protected void moveTo(UUID bookingId, TourStatus target) throws Exception {
        switch (target) {
            case BOOKED -> { }
            case PAID -> setStatus(bookingId, TourStatus.PAID);
            case CONDUCTED -> {
                setStatus(bookingId, TourStatus.PAID);
                setStatus(bookingId, TourStatus.CONDUCTED);
            }
            case CANCELLED -> setStatus(bookingId, TourStatus.CANCELLED);
        }
    }

    protected void setStatus(UUID bookingId, TourStatus status) throws Exception {
        patchUrl("/api/tour-bookings/" + bookingId + "/status?status=" + status).andExpect(status().isOk());
    }

    /**
     * Inserts a booking straight through the repository. Used only where the report's test data
     * needs one guide with two bookings on the same day, which the API refuses (see FT-36).
     */
    protected UUID insertBookingDirectly(LocalDate date, String destination, String passport, UUID guideId) {
        TourBooking b = new TourBooking();
        b.setTourDate(date);
        b.setDestination(destination);
        b.setTravellers(1);
        b.setStatus(TourStatus.BOOKED);
        b.setTourist(tourists.findByPassportNumber(passport).orElseThrow());
        b.setTourGuide(guides.findById(guideId).orElseThrow());
        return bookings.save(b).getId();
    }

    protected TourStatus statusOfBooking(UUID id) {
        return bookings.findById(id).orElseThrow().getStatus();
    }
}
