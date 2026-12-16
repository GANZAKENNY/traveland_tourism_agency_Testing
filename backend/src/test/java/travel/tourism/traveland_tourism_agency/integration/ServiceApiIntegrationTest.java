package travel.tourism.traveland_tourism_agency.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.jayway.jsonpath.JsonPath;

import travel.tourism.traveland_tourism_agency.domain.Language;
import travel.tourism.traveland_tourism_agency.domain.TourBooking;
import travel.tourism.traveland_tourism_agency.domain.TourGuide;
import travel.tourism.traveland_tourism_agency.domain.TourStatus;
import travel.tourism.traveland_tourism_agency.domain.Tourist;
import travel.tourism.traveland_tourism_agency.domain.Vehicle;
import travel.tourism.traveland_tourism_agency.service.TourBookingService;
import travel.tourism.traveland_tourism_agency.service.TouristGuideService;
import travel.tourism.traveland_tourism_agency.support.ApiTestSupport;

/**
 * IT-02, IT-03: services with real repositories.
 * IT-04, IT-06, IT-07, IT-09: controller -> service -> repository through MockMvc with the security filter on.
 * IT-08 is in {@link SecurityFilterIntegrationTest}.
 */
class ServiceApiIntegrationTest extends ApiTestSupport {

    @Autowired private TouristGuideService guideService;
    @Autowired private TourBookingService bookingService;

    private static TourGuide guideRef(Integer fleetNumber, UUID... languageIds) {
        TourGuide g = new TourGuide();
        g.setFirstName("Integration");
        g.setLastName("Guide");
        g.setPhone("0788123456");
        if (fleetNumber != null) {
            Vehicle v = new Vehicle();
            v.setFleetNumber(fleetNumber);
            g.setVehicle(v);
        }
        for (UUID id : languageIds) {
            Language l = new Language();
            l.setId(id);
            g.getLanguages().add(l);
        }
        return g;
    }

    @Test
    @DisplayName("IT-02 (SF13, SF14, SF16, SF17) guide service resolves fleet number and language ids against the database")
    void it02_guideReferences() throws Exception {
        createVehicle(2, "Land Cruiser 2");
        createVehicle(3, "Land Cruiser 3");
        UUID english = createLanguage("English");
        UUID french = createLanguage("French");

        assertThat(guideService.saveTourGuide(guideRef(2, english))).isEqualTo("Tour guide saved successfully");
        TourGuide stored = guides.findAll().get(0);
        assertThat(stored.getVehicle().getFleetNumber()).isEqualTo(2);
        assertThat(stored.getLanguages()).extracting(Language::getName).containsExactly("English");

        // missing references: an error and no partial save
        assertThat(guideService.saveTourGuide(guideRef(999))).isEqualTo("The vehicle with that fleetNumber does not exist");
        assertThat(guideService.saveTourGuide(guideRef(3, english, UUID.randomUUID())))
                .isEqualTo("That language does not exist");
        assertThat(guides.count()).isEqualTo(1);
        assertThat(vehicles.findFreeVehicles()).extracting(Vehicle::getFleetNumber).containsExactly(3);

        // SF14 add a language, SF16 change the vehicle
        assertThat(guideService.addLanguage(stored.getId(), french)).isEqualTo("Language added to the tour guide");
        assertThat(guideService.changeVehicle(stored.getId(), 3)).isEqualTo("Vehicle changed successfully");
        TourGuide reloaded = guides.findById(stored.getId()).orElseThrow();
        assertThat(reloaded.getLanguages()).extracting(Language::getName).containsExactlyInAnyOrder("English", "French");
        assertThat(reloaded.getVehicle().getFleetNumber()).isEqualTo(3);
        assertThat(guideService.addLanguage(stored.getId(), UUID.randomUUID())).isEqualTo("That language does not exist");
        assertThat(guideService.changeVehicle(stored.getId(), 999)).isEqualTo("The vehicle with that fleetNumber does not exist");
        assertThat(guides.findById(stored.getId()).orElseThrow().getVehicle().getFleetNumber()).isEqualTo(3);
    }

    private static TourBooking bookingRef(String passport, UUID guideId) {
        TourBooking b = new TourBooking();
        b.setTourDate(day(20));
        b.setDestination("Volcanoes National Park");
        b.setTravellers(2);
        Tourist t = new Tourist();
        t.setPassportNumber(passport);
        b.setTourist(t);
        TourGuide g = new TourGuide();
        g.setId(guideId);
        b.setTourGuide(g);
        return b;
    }

    @Test
    @DisplayName("IT-03 (SF18, SF22) booking service links tourist and guide; missing references are rejected")
    void it03_bookingReferences() throws Exception {
        createTourist("PTEST0001", "Alice", "Uwase", "Rwandan");
        UUID g1 = createGuide("G1", null);

        assertThat(bookingService.saveTourBooking(bookingRef("PTEST0001", g1))).isEqualTo("Tour booking saved successfully");
        TourBooking stored = bookings.findAll().get(0);
        assertThat(stored.getTourist().getPassportNumber()).isEqualTo("PTEST0001");
        assertThat(stored.getTourGuide().getId()).isEqualTo(g1);

        assertThat(bookingService.saveTourBooking(bookingRef("PTEST9999", g1)))
                .isEqualTo("The tourist with that passportNumber does not exist");
        assertThat(bookingService.saveTourBooking(bookingRef("PTEST0001", UUID.randomUUID())))
                .isEqualTo("The tour guide with that id does not exist");
        assertThat(bookings.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("IT-04 (SF27, SF28, SF31, SF32) only the CONDUCTED booking gets an expense row, with its booking id")
    void it04_expenseFlow() throws Exception {
        createTourist("PTEST0001", "Alice", "Uwase", "Rwandan");
        UUID g1 = createGuide("G1", null);
        UUID conducted = createBooking(day(20), "Akagera", 2, "PTEST0001", g1);
        UUID booked = createBooking(day(21), "Nyungwe", 2, "PTEST0001", g1);
        moveTo(conducted, TourStatus.CONDUCTED);
        String expense = "{\"item\":\"Park entry fee\",\"notes\":\"two adults\",\"amountRwf\":50000}";

        postJson("/api/tour-expenses/save?tourBookingId=" + conducted, expense).andExpect(status().isCreated());
        postJson("/api/tour-expenses/save?tourBookingId=" + booked, expense).andExpect(status().isBadRequest());
        postJson("/api/tour-expenses/save?tourBookingId=" + UUID.randomUUID(), expense).andExpect(status().isNotFound());

        assertThat(expenses.findAll()).singleElement()
                .satisfies(e -> assertThat(e.getTourBooking().getId()).isEqualTo(conducted));
    }

    @Test
    @DisplayName("IT-06 (SF38, SF39, SF40) page, size and sort reach the query; invalid page reported")
    void it06_pagination() throws Exception {
        createTourist("PTEST0001", "Alice", "Uwase", "Rwandan");
        UUID g1 = createGuide("G1", null);
        for (int i = 0; i < 8; i++) {
            createBooking(LocalDate.now().plusDays(i + 1), "Trip " + i, 1, "PTEST0001", g1);
        }

        String body = body(getJson("/api/tour-bookings/page?page=1&size=5&sort=tourDate,desc").andExpect(status().isOk()));

        List<String> dates = JsonPath.read(body, "$.content[*].tourDate");
        assertThat(dates).containsExactly(LocalDate.now().plusDays(3).toString(),
                LocalDate.now().plusDays(2).toString(), LocalDate.now().plusDays(1).toString());
        assertThat((Integer) JsonPath.read(body, "$.page.number")).isEqualTo(1);
        assertThat((Integer) JsonPath.read(body, "$.page.size")).isEqualTo(5);
        assertThat((Integer) JsonPath.read(body, "$.page.totalElements")).isEqualTo(8);
        assertThat((Integer) JsonPath.read(body, "$.page.totalPages")).isEqualTo(2);

        getJson("/api/tour-bookings/page?page=-1").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Page")));
    }

    @Test
    @DisplayName("IT-07 (SF41-SF44) register stores a hashed password, response has no password, duplicate rejected")
    void it07_register() throws Exception {
        String request = """
                {"fullName":"Test User Three","email":"test.user3@example.test","password":"Passw0rd3","confirmPassword":"Passw0rd3"}
                """;
        mvc.perform(post("/api/auth/register").contentType(JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("test.user3@example.test"))
                .andExpect(content().string(not(containsString("assw"))))
                .andExpect(content().string(not(containsString("Passw0rd3"))));

        String hash = users.findByEmail("test.user3@example.test").orElseThrow().getPasswordHash();
        assertThat(hash).matches("^\\$2[aby]\\$\\d{2}\\$.{53}$");

        mvc.perform(post("/api/auth/register").contentType(JSON).content(request))
                .andExpect(status().isConflict());
        assertThat(users.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("IT-09 (SF33-SF35) statistics and dashboard totals match the database")
    void it09_dashboard() throws Exception {
        createTourist("PTEST0001", "Alice", "Uwase", "Rwandan");
        createTourist("PTEST0002", "Brian", "Otieno", "Kenyan");
        createVehicle(1, "Land Cruiser 1");
        createVehicle(2, "Land Cruiser 2");
        UUID g1 = createGuide("G1", 1);
        UUID g2 = createGuide("G2", null);
        TourStatus[] seed = {TourStatus.BOOKED, TourStatus.BOOKED, TourStatus.BOOKED, TourStatus.PAID,
                TourStatus.PAID, TourStatus.CONDUCTED, TourStatus.CONDUCTED, TourStatus.CANCELLED};
        for (int i = 0; i < seed.length; i++) {
            UUID id = createBooking(LocalDate.now().plusDays(i), "Trip " + i, 2, i % 2 == 0 ? "PTEST0001" : "PTEST0002",
                    i < 4 ? g1 : g2);
            moveTo(id, seed[i]);
        }
        UUID conducted = bookings.findByStatusOrderByTourDateAsc(TourStatus.CONDUCTED).get(0).getId();
        postJson("/api/tour-expenses/save?tourBookingId=" + conducted,
                "{\"item\":\"Fuel\",\"amountRwf\":20000}").andExpect(status().isCreated());

        String stats = body(getJson("/api/tour-bookings/stats/by-status").andExpect(status().isOk()));
        for (TourStatus s : TourStatus.values()) {
            assertThat(((Number) JsonPath.read(stats, "$." + s)).longValue()).as(s.name())
                    .isEqualTo(bookings.countByStatus(s));
        }

        String summary = body(getJson("/api/dashboard/summary").andExpect(status().isOk()));
        Map<String, Object> m = JsonPath.read(summary, "$");
        assertThat(m).containsEntry("tourists", 2).containsEntry("tourGuides", 2).containsEntry("freeVehicles", 1)
                .containsEntry("toursToday", 1).containsEntry("totalBookings", 8).containsEntry("booked", 3)
                .containsEntry("paid", 2).containsEntry("conducted", 2).containsEntry("cancelled", 1)
                .containsEntry("tourExpenses", 1).containsEntry("totalExpensesRwf", 20000);
    }

    @Test
    @DisplayName("IT-09 extra: dashboard needs a token")
    void it09_dashboardProtected() throws Exception {
        mvc.perform(get("/api/dashboard/summary")).andExpect(status().isUnauthorized());
    }
}
