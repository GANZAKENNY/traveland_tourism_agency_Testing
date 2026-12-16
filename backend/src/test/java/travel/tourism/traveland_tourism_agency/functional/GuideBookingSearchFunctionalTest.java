package travel.tourism.traveland_tourism_agency.functional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.jayway.jsonpath.JsonPath;

import travel.tourism.traveland_tourism_agency.domain.TourStatus;
import travel.tourism.traveland_tourism_agency.support.ApiTestSupport;

/** FT-12 to FT-28: report sections 5.3 (guide), 5.4 (booking) and 5.5 (search). */
class GuideBookingSearchFunctionalTest extends ApiTestSupport {

    // ------------------------------------------------------------ 5.3

    @Test
    @DisplayName("FT-12 (SF12) create, list, get, update and delete a tour guide")
    void ft12_guideCrud() throws Exception {
        UUID id = createGuide("Patrick", null);

        getJson("/api/tour-guides/all").andExpect(jsonPath("$", hasSize(1)));
        getJson("/api/tour-guides/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.firstName").value("Patrick"));
        putJson("/api/tour-guides/update/" + id,
                "{\"firstName\":\"Patrick\",\"lastName\":\"Nshuti\",\"phone\":\"0788999999\"}")
                .andExpect(status().isOk());
        getJson("/api/tour-guides/" + id).andExpect(jsonPath("$.lastName").value("Nshuti"))
                .andExpect(jsonPath("$.phone").value("0788999999"));
        deleteUrl("/api/tour-guides/delete/" + id).andExpect(status().isOk());
        getJson("/api/tour-guides/" + id).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("FT-13 (SF13) create a guide with vehicle FL-002: guide stored and linked to FL-002")
    void ft13_guideWithVehicle() throws Exception {
        createVehicle(2, "Vehicle 2");
        UUID id = createGuide("G1", 2);

        getJson("/api/tour-guides/" + id).andExpect(jsonPath("$.vehicle.fleetNumber").value(2));
    }

    @Test
    @DisplayName("FT-14 (SF14) add English, then French and Swahili: one language, then three")
    void ft14_addLanguages() throws Exception {
        UUID english = createLanguage("English");
        UUID french = createLanguage("French");
        UUID swahili = createLanguage("Swahili");
        UUID g1 = createGuide("G1", null);

        putJson("/api/tour-guides/" + g1 + "/languages/" + english, "").andExpect(status().isOk());
        getJson("/api/tour-guides/" + g1).andExpect(jsonPath("$.languages", hasSize(1)));
        putJson("/api/tour-guides/" + g1 + "/languages/" + french, "").andExpect(status().isOk());
        putJson("/api/tour-guides/" + g1 + "/languages/" + swahili, "").andExpect(status().isOk());
        List<String> names = JsonPath.read(body(getJson("/api/tour-guides/" + g1)), "$.languages[*].name");
        assertThat(names).containsExactlyInAnyOrder("English", "French", "Swahili");

        // "together": several languages in one request, when the guide is created
        UUID g2 = createGuide("G2", null, french, swahili);
        getJson("/api/tour-guides/" + g2).andExpect(jsonPath("$.languages", hasSize(2)));
    }

    @Test
    @DisplayName("FT-15 (SF15, SF26) guides speaking French; then Japanese gives an empty list")
    void ft15_byLanguage() throws Exception {
        UUID english = createLanguage("English");
        UUID french = createLanguage("French");
        createGuide("Frenchspeaker", null, french);
        createGuide("Englishspeaker", null, english);

        List<String> names = JsonPath.read(body(getJson("/api/tour-guides/by-language?name=French")
                .andExpect(status().isOk())), "$[*].firstName");
        assertThat(names).containsExactly("Frenchspeaker");
        getJson("/api/tour-guides/by-language?name=Japanese").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("FT-16 (SF16) change guide G1 from FL-001 to FL-003")
    void ft16_changeVehicle() throws Exception {
        createVehicle(1, "Vehicle 1");
        createVehicle(3, "Vehicle 3");
        UUID g1 = createGuide("G1", 1);

        patchUrl("/api/tour-guides/" + g1 + "/vehicle?fleetNumber=3").andExpect(status().isOk());
        getJson("/api/tour-guides/" + g1).andExpect(jsonPath("$.vehicle.fleetNumber").value(3));
        getJson("/api/vehicles/free").andExpect(jsonPath("$[*].fleetNumber").value(org.hamcrest.Matchers.contains(1)));
    }

    @Test
    @DisplayName("FT-17 (SF17) unknown guide, fleet FL-999 and unknown language: an error naming each, no change")
    void ft17_missingReferences() throws Exception {
        createVehicle(1, "Vehicle 1");
        UUID english = createLanguage("English");
        UUID g1 = createGuide("G1", 1, english);
        UUID missing = UUID.randomUUID();

        patchUrl("/api/tour-guides/" + missing + "/vehicle?fleetNumber=1").andExpect(status().isNotFound())
                .andExpect(content().string(containsString("tour guide")));
        putJson("/api/tour-guides/" + missing + "/languages/" + english, "").andExpect(status().isNotFound())
                .andExpect(content().string(containsString("tour guide")));
        patchUrl("/api/tour-guides/" + g1 + "/vehicle?fleetNumber=999").andExpect(status().isNotFound())
                .andExpect(content().string(containsString("vehicle")));
        putJson("/api/tour-guides/" + g1 + "/languages/" + missing, "").andExpect(status().isNotFound())
                .andExpect(content().string(containsString("language")));
        postJson("/api/tour-guides/save", guideJson("G2", 999)).andExpect(status().isNotFound())
                .andExpect(content().string(containsString("vehicle")));
        postJson("/api/tour-guides/save", guideJson("G3", null, missing)).andExpect(status().isNotFound())
                .andExpect(content().string(containsString("language")));

        assertThat(guides.count()).isEqualTo(1);
        getJson("/api/tour-guides/" + g1).andExpect(jsonPath("$.vehicle.fleetNumber").value(1))
                .andExpect(jsonPath("$.languages", hasSize(1)));
    }

    // ------------------------------------------------------------ 5.4

    private UUID g1;

    private void touristAndGuide() throws Exception {
        createTourist("PTEST0001", "Alice", "Uwase", "Rwandan");
        g1 = createGuide("G1", null);
    }

    @Test
    @DisplayName("FT-18 (SF18) booking 2026-12-20, Volcanoes National Park, 2 travellers: saved with every field")
    void ft18_createBooking() throws Exception {
        touristAndGuide();
        postJson("/api/tour-bookings/save", bookingJson(day(20), "Volcanoes National Park", 2, "PTEST0001", g1))
                .andExpect(status().isCreated());

        getJson("/api/tour-bookings/all").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tourDate").value(day(20).toString()))
                .andExpect(jsonPath("$[0].destination").value("Volcanoes National Park"))
                .andExpect(jsonPath("$[0].travellers").value(2))
                .andExpect(jsonPath("$[0].tourist.passportNumber").value("PTEST0001"))
                .andExpect(jsonPath("$[0].tourGuide.id").value(g1.toString()))
                .andExpect(jsonPath("$[0].status").value(org.hamcrest.Matchers.in(
                        List.of("BOOKED", "PAID", "CONDUCTED", "CANCELLED"))));
    }

    @Test
    @DisplayName("FT-19 (SF18, SF22) traveller count -1 and 0 rejected, 1 accepted")
    void ft19_travellerBoundaries() throws Exception {
        touristAndGuide();
        postJson("/api/tour-bookings/save", bookingJson(day(20), "Trip", -1, "PTEST0001", g1))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.travellers").exists());
        postJson("/api/tour-bookings/save", bookingJson(day(20), "Trip", 0, "PTEST0001", g1))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.travellers").exists());
        postJson("/api/tour-bookings/save", bookingJson(day(20), "Trip", 1, "PTEST0001", g1))
                .andExpect(status().isCreated());
        assertThat(bookings.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("FT-20 (SF22) missing tour date and missing destination: rejected, nothing saved")
    void ft20_missingFields() throws Exception {
        touristAndGuide();
        postJson("/api/tour-bookings/save", bookingJson(null, "Trip", 2, "PTEST0001", g1))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.tourDate").exists());
        postJson("/api/tour-bookings/save", bookingJson(day(20), null, 2, "PTEST0001", g1))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.destination").exists());
        assertThat(bookings.count()).isZero();
    }

    @Test
    @DisplayName("FT-21 (SF20) list, get, update and delete a booking by id")
    void ft21_bookingCrud() throws Exception {
        touristAndGuide();
        UUID id = createBooking(day(20), "Volcanoes National Park", 2, "PTEST0001", g1);

        getJson("/api/tour-bookings/all").andExpect(jsonPath("$", hasSize(1)));
        getJson("/api/tour-bookings/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.travellers").value(2));
        putJson("/api/tour-bookings/update/" + id, bookingJson(day(21), "Nyungwe Forest", 3, "PTEST0001", g1))
                .andExpect(status().isOk());
        getJson("/api/tour-bookings/" + id).andExpect(jsonPath("$.destination").value("Nyungwe Forest"))
                .andExpect(jsonPath("$.travellers").value(3)).andExpect(jsonPath("$.tourDate").value(day(21).toString()));
        deleteUrl("/api/tour-bookings/delete/" + id).andExpect(status().isOk());
        getJson("/api/tour-bookings/" + id).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("FT-22 (SF19, SF21) BOOKED -> PAID -> CONDUCTED stored; BOOKED -> CANCELLED stored; invalid moves get 400")
    void ft22_changeEachStatus() throws Exception {
        touristAndGuide();
        UUID id = createBooking(day(20), "Trip", 2, "PTEST0001", g1);
        UUID cancelled = createBooking(day(22), "Cancelled trip", 1, "PTEST0001", g1);

        SoftAssertions soft = new SoftAssertions();
        soft.assertThat(statusOfBooking(id)).as("a new booking starts as BOOKED").isEqualTo(TourStatus.BOOKED);

        // the allowed path for one booking, and cancellation for another
        record Move(UUID booking, TourStatus to) {}
        for (Move m : List.of(new Move(id, TourStatus.PAID), new Move(id, TourStatus.CONDUCTED),
                new Move(cancelled, TourStatus.CANCELLED))) {
            var result = patchUrl("/api/tour-bookings/" + m.booking() + "/status?status=" + m.to());
            soft.assertThat(statusOf(result)).as("HTTP status for change to %s (body: %s)", m.to(), body(result)).isEqualTo(200);
            soft.assertThat(statusOfBooking(m.booking())).as("stored status after change to %s", m.to()).isEqualTo(m.to());
        }

        // CONDUCTED and CANCELLED are final: any further change is rejected and nothing is stored
        for (Move m : List.of(new Move(id, TourStatus.CANCELLED), new Move(id, TourStatus.BOOKED),
                new Move(cancelled, TourStatus.PAID))) {
            TourStatus before = statusOfBooking(m.booking());
            var result = patchUrl("/api/tour-bookings/" + m.booking() + "/status?status=" + m.to());
            soft.assertThat(statusOf(result)).as("HTTP status for %s -> %s", before, m.to()).isEqualTo(400);
            soft.assertThat(body(result)).isEqualTo("Cannot change status from " + before + " to " + m.to());
            soft.assertThat(statusOfBooking(m.booking())).as("status after rejected %s -> %s", before, m.to()).isEqualTo(before);
        }
        soft.assertAll();
    }

    @Test
    @DisplayName("FT-23 (SF19, SF21) status REFUNDED and unknown booking id: both rejected, status unchanged")
    void ft23_invalidStatus() throws Exception {
        touristAndGuide();
        UUID id = createBooking(day(20), "Trip", 2, "PTEST0001", g1);

        patchUrl("/api/tour-bookings/" + id + "/status?status=REFUNDED").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Allowed values")));
        patchUrl("/api/tour-bookings/" + UUID.randomUUID() + "/status?status=PAID").andExpect(status().isNotFound());
        assertThat(statusOfBooking(id)).isEqualTo(TourStatus.BOOKED);
    }

    @Test
    @DisplayName("FT-24 (SF22) unknown tourist or unknown guide: rejected with an error naming the reference")
    void ft24_missingBookingReferences() throws Exception {
        touristAndGuide();
        postJson("/api/tour-bookings/save", bookingJson(day(20), "Trip", 2, "PTEST9999", g1))
                .andExpect(status().isNotFound()).andExpect(content().string(containsStringIgnoringCase("tourist")));
        postJson("/api/tour-bookings/save", bookingJson(day(20), "Trip", 2, "PTEST0001", UUID.randomUUID()))
                .andExpect(status().isNotFound()).andExpect(content().string(containsStringIgnoringCase("tour guide")));
        assertThat(bookings.count()).isZero();
    }

    // ------------------------------------------------------------ 5.5

    @Test
    @DisplayName("FT-25 (SF23) bookings with status PAID: only PAID returned")
    void ft25_byStatus() throws Exception {
        touristAndGuide();
        UUID paid1 = createBooking(day(20), "A", 1, "PTEST0001", g1);
        UUID paid2 = createBooking(day(21), "B", 1, "PTEST0001", g1);
        createBooking(day(22), "C", 1, "PTEST0001", g1);
        UUID cancelled = createBooking(day(23), "D", 1, "PTEST0001", g1);
        moveTo(paid1, TourStatus.PAID);
        moveTo(paid2, TourStatus.PAID);
        moveTo(cancelled, TourStatus.CANCELLED);

        String body = body(getJson("/api/tour-bookings/by-status?status=PAID").andExpect(status().isOk()));
        assertThat(JsonPath.<List<String>>read(body, "$[*].id")).containsExactlyInAnyOrder(paid1.toString(), paid2.toString());
        assertThat(JsonPath.<List<String>>read(body, "$[*].status")).containsOnly("PAID");
    }

    @Test
    @DisplayName("FT-26 (SF24) range 12-20 to 12-22 with bookings on 12-19, 12-20, 12-22, 12-23: end points included")
    void ft26_between() throws Exception {
        touristAndGuide();
        for (int d : new int[] {19, 20, 22, 23}) {
            createBooking(day(d), "Trip " + d, 1, "PTEST0001", g1);
        }

        String body = body(getJson("/api/tour-bookings/between?start=" + day(20) + "&end=" + day(22)).andExpect(status().isOk()));
        assertThat(JsonPath.<List<String>>read(body, "$[*].tourDate")).containsExactly(day(20).toString(), day(22).toString());
    }

    @Test
    @DisplayName("FT-27 (SF25) tourists for guide G1: only tourists with bookings with G1")
    void ft27_touristsOfGuide() throws Exception {
        createTourist("PTEST0001", "Alice", "Uwase", "Rwandan");
        createTourist("PTEST0002", "Brian", "Otieno", "Kenyan");
        createTourist("PTEST0003", "Carol", "Dubois", "French");
        UUID guide1 = createGuide("G1", null);
        UUID guide2 = createGuide("G2", null);
        createBooking(day(20), "A", 1, "PTEST0001", guide1);
        createBooking(day(21), "B", 1, "PTEST0002", guide1);
        createBooking(day(22), "C", 1, "PTEST0001", guide1);
        createBooking(day(20), "D", 1, "PTEST0003", guide2);

        String body = body(getJson("/api/tourists/of-tour-guide/" + guide1).andExpect(status().isOk()));
        assertThat(JsonPath.<List<String>>read(body, "$[*].passportNumber")).containsExactlyInAnyOrder("PTEST0001", "PTEST0002");
    }

    @Test
    @DisplayName("FT-28 (SF26) status UNKNOWN, date 20-12-2026, start after end: a suitable error, never a server error")
    void ft28_invalidSearch() throws Exception {
        token();
        var unknownStatus = getJson("/api/tour-bookings/by-status?status=UNKNOWN");
        var badDate = getJson("/api/tour-bookings/between?start=20-12-2026&end=" + day(22));
        var reversed = getJson("/api/tour-bookings/between?start=" + day(22) + "&end=" + day(20));

        SoftAssertions soft = new SoftAssertions();
        for (var r : List.of(unknownStatus, badDate, reversed)) {
            soft.assertThat(statusOf(r)).as(r.andReturn().getRequest().getRequestURI() + "?"
                    + r.andReturn().getRequest().getQueryString() + " -> " + body(r)).isBetween(400, 499);
        }
        soft.assertAll();
    }
}
