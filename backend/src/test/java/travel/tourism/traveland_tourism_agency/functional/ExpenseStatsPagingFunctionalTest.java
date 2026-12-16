package travel.tourism.traveland_tourism_agency.functional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.jayway.jsonpath.JsonPath;

import travel.tourism.traveland_tourism_agency.domain.TourStatus;
import travel.tourism.traveland_tourism_agency.support.ApiTestSupport;

/** FT-29 to FT-40: report sections 5.6 (expense), 5.7 (statistics) and 5.8 (cancellation and pagination). */
class ExpenseStatsPagingFunctionalTest extends ApiTestSupport {

    private static final String EXPENSE = "{\"item\":\"Park entry fee\",\"notes\":\"two adults\",\"amountRwf\":50000}";

    private UUID g1;

    private UUID bookingIn(TourStatus status, int dayOfDecember, String passport) throws Exception {
        UUID id = createBooking(day(dayOfDecember), "Trip " + dayOfDecember + " " + status, 2, passport, g1);
        moveTo(id, status);
        return id;
    }

    private void touristAndGuide() throws Exception {
        createTourist("PTEST0001", "Alice", "Uwase", "Rwandan");
        g1 = createGuide("G1", null);
    }

    // ------------------------------------------------------------ 5.6

    @Test
    @DisplayName("FT-29 (SF27, SF28) 50,000 RWF expense for a CONDUCTED booking: saved and linked to the booking")
    void ft29_expenseForConducted() throws Exception {
        touristAndGuide();
        UUID conducted = bookingIn(TourStatus.CONDUCTED, 20, "PTEST0001");

        String response = body(postJson("/api/tour-expenses/save?tourBookingId=" + conducted, EXPENSE)
                .andExpect(status().isCreated()));

        getJson("/api/tour-expenses/all").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].amountRwf").value(50000))
                .andExpect(jsonPath("$[0].tourBooking.id").value(conducted.toString()));
        System.out.println("[FT-29] create response body: " + response);
    }

    @Test
    @DisplayName("FT-30 (SF32) expense for a BOOKED, a PAID and a CANCELLED booking: all three rejected")
    void ft30_expenseNotConducted() throws Exception {
        touristAndGuide();
        for (TourStatus s : List.of(TourStatus.BOOKED, TourStatus.PAID, TourStatus.CANCELLED)) {
            UUID id = bookingIn(s, 20 + s.ordinal(), "PTEST0001");
            postJson("/api/tour-expenses/save?tourBookingId=" + id, EXPENSE).andExpect(status().isBadRequest());
        }
        assertThat(expenses.count()).isZero();
    }

    @Test
    @DisplayName("FT-31 (SF31) expense for a booking id that does not exist: error, nothing saved")
    void ft31_expenseUnknownBooking() throws Exception {
        postJson("/api/tour-expenses/save?tourBookingId=" + UUID.randomUUID(), EXPENSE)
                .andExpect(status().isNotFound())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("tour booking")));
        assertThat(expenses.count()).isZero();
    }

    @Test
    @DisplayName("FT-32 (SF29, SF26) expenses for passport PTEST0001 only; unknown passport X0000 gives an empty list")
    void ft32_expensesByPassport() throws Exception {
        touristAndGuide();
        createTourist("PTEST0002", "Brian", "Otieno", "Kenyan");
        UUID mine = bookingIn(TourStatus.CONDUCTED, 20, "PTEST0001");
        UUID other = bookingIn(TourStatus.CONDUCTED, 21, "PTEST0002");
        postJson("/api/tour-expenses/save?tourBookingId=" + mine, EXPENSE).andExpect(status().isCreated());
        postJson("/api/tour-expenses/save?tourBookingId=" + other, EXPENSE).andExpect(status().isCreated());

        String body = body(getJson("/api/tour-expenses/tourist/PTEST0001").andExpect(status().isOk()));
        assertThat(JsonPath.<List<String>>read(body, "$[*].tourBooking.tourist.passportNumber")).containsExactly("PTEST0001");
        getJson("/api/tour-expenses/tourist/X0000").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("FT-33 (SF30) delete an expense by id; deleting an unknown id gives an error")
    void ft33_deleteExpense() throws Exception {
        touristAndGuide();
        UUID conducted = bookingIn(TourStatus.CONDUCTED, 20, "PTEST0001");
        postJson("/api/tour-expenses/save?tourBookingId=" + conducted, EXPENSE).andExpect(status().isCreated());
        UUID expenseId = expenses.findAll().get(0).getId();

        deleteUrl("/api/tour-expenses/delete/" + expenseId).andExpect(status().isOk());
        assertThat(expenses.existsById(expenseId)).isFalse();
        deleteUrl("/api/tour-expenses/delete/" + UUID.randomUUID()).andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------ 5.7

    /** The report seed: 3 BOOKED, 2 PAID, 2 CONDUCTED, 1 CANCELLED, on separate days. */
    private void seedEight() throws Exception {
        touristAndGuide();
        TourStatus[] seed = {TourStatus.BOOKED, TourStatus.BOOKED, TourStatus.BOOKED, TourStatus.PAID,
                TourStatus.PAID, TourStatus.CONDUCTED, TourStatus.CONDUCTED, TourStatus.CANCELLED};
        for (int i = 0; i < seed.length; i++) {
            bookingIn(seed[i], 17 + i, "PTEST0001");
        }
    }

    @Test
    @DisplayName("FT-34 (SF33) counts per status match the seed 3 BOOKED, 2 PAID, 2 CONDUCTED, 1 CANCELLED")
    void ft34_statsByStatus() throws Exception {
        seedEight();

        getJson("/api/tour-bookings/stats/by-status").andExpect(status().isOk())
                .andExpect(jsonPath("$.BOOKED").value(3)).andExpect(jsonPath("$.PAID").value(2))
                .andExpect(jsonPath("$.CONDUCTED").value(2)).andExpect(jsonPath("$.CANCELLED").value(1));
    }

    @Test
    @DisplayName("FT-35 (SF34, SF35) dashboard summary is structured JSON whose values match the database")
    void ft35_dashboard() throws Exception {
        seedEight();
        createVehicle(1, "Vehicle 1");

        String body = body(getJson("/api/dashboard/summary").andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(JSON)));
        Map<String, Object> m = JsonPath.read(body, "$");
        assertThat(m).containsEntry("tourists", (int) tourists.count())
                .containsEntry("tourGuides", (int) guides.count())
                .containsEntry("freeVehicles", 1)
                .containsEntry("totalBookings", 8).containsEntry("booked", 3).containsEntry("paid", 2)
                .containsEntry("conducted", 2).containsEntry("cancelled", 1)
                .containsEntry("tourExpenses", 0).containsEntry("totalExpensesRwf", 0)
                .containsKey("toursToday");
    }

    // ------------------------------------------------------------ 5.8

    @Test
    @DisplayName("FT-36 (SF36) cancel-day for G1 on 12-20: only G1's two bookings that day become CANCELLED")
    void ft36_cancelDay() throws Exception {
        createTourist("PTEST0001", "Alice", "Uwase", "Rwandan");
        createTourist("PTEST0002", "Brian", "Otieno", "Kenyan");
        UUID guide1 = createGuide("G1", null);
        UUID guide2 = createGuide("G2", null);
        UUID first = createBooking(day(20), "Morning tour", 1, "PTEST0001", guide1);

        // the report's data needs a second G1 booking on 12-20; the API refuses it (a rule the SRS does not state)
        var second = postJson("/api/tour-bookings/save", bookingJson(day(20), "Afternoon tour", 1, "PTEST0002", guide1));
        System.out.println("[FT-36] second G1 booking on the same day via the API -> HTTP " + statusOf(second)
                + " " + body(second) + "; inserted through the repository instead");
        UUID secondId = statusOf(second) == 201
                ? bookings.findAll().stream().filter(b -> b.getDestination().equals("Afternoon tour")).findFirst().orElseThrow().getId()
                : insertBookingDirectly(day(20), "Afternoon tour", "PTEST0002", guide1);
        UUID nextDay = createBooking(day(21), "Next day", 1, "PTEST0001", guide1);
        UUID otherGuide = createBooking(day(20), "Other guide", 1, "PTEST0002", guide2);

        patchUrl("/api/tour-bookings/cancel-day?tourGuideId=" + guide1 + "&date=" + day(20))
                .andExpect(status().isOk()).andExpect(content().string("2 tour bookings cancelled"));

        assertThat(statusOfBooking(first)).isEqualTo(TourStatus.CANCELLED);
        assertThat(statusOfBooking(secondId)).isEqualTo(TourStatus.CANCELLED);
        assertThat(statusOfBooking(nextDay)).isEqualTo(TourStatus.BOOKED);
        assertThat(statusOfBooking(otherGuide)).isEqualTo(TourStatus.BOOKED);
    }

    @Test
    @DisplayName("FT-37 (SF37) unknown guide, date 2026-13-40, missing date: an error each, no booking changed")
    void ft37_cancelDayValidation() throws Exception {
        touristAndGuide();
        UUID b = createBooking(day(20), "Trip", 1, "PTEST0001", g1);

        patchUrl("/api/tour-bookings/cancel-day?tourGuideId=" + UUID.randomUUID() + "&date=" + day(20))
                .andExpect(status().isNotFound());
        patchUrl("/api/tour-bookings/cancel-day?tourGuideId=" + g1 + "&date=2026-13-40")
                .andExpect(status().isBadRequest());
        patchUrl("/api/tour-bookings/cancel-day?tourGuideId=" + g1)
                .andExpect(status().isBadRequest());
        assertThat(statusOfBooking(b)).isEqualTo(TourStatus.BOOKED);
    }

    private void eightBookings() throws Exception {
        touristAndGuide();
        for (int i = 0; i < 8; i++) {
            createBooking(LocalDate.now().plusDays(8 - i), "Trip " + i, i + 1, "PTEST0001", g1);
        }
    }

    @Test
    @DisplayName("FT-38 (SF38) 8 bookings: page 0 size 1, page 0 size 8, page 1 size 5, page 2 size 5")
    void ft38_pagination() throws Exception {
        eightBookings();
        int[][] cases = {{0, 1, 1, 8}, {0, 8, 8, 1}, {1, 5, 3, 2}, {2, 5, 0, 2}}; // page, size, items, totalPages

        SoftAssertions soft = new SoftAssertions();
        for (int[] c : cases) {
            String body = body(getJson("/api/tour-bookings/page?page=" + c[0] + "&size=" + c[1]).andExpect(status().isOk()));
            String label = "page=" + c[0] + ",size=" + c[1];
            soft.assertThat(JsonPath.<List<Object>>read(body, "$.content")).as(label + " items").hasSize(c[2]);
            soft.assertThat((Integer) JsonPath.read(body, "$.page.totalElements")).as(label + " totalElements").isEqualTo(8);
            soft.assertThat((Integer) JsonPath.read(body, "$.page.totalPages")).as(label + " totalPages").isEqualTo(c[3]);
            soft.assertThat((Integer) JsonPath.read(body, "$.page.number")).as(label + " number").isEqualTo(c[0]);
            soft.assertThat((Integer) JsonPath.read(body, "$.page.size")).as(label + " size").isEqualTo(c[1]);
        }
        soft.assertAll();
    }

    @Test
    @DisplayName("FT-39 (SF39) sort=tourDate,asc then sort=tourDate,desc")
    void ft39_sorting() throws Exception {
        eightBookings();

        List<String> asc = JsonPath.read(body(getJson("/api/tour-bookings/page?size=8&sort=tourDate,asc")), "$.content[*].tourDate");
        List<String> desc = JsonPath.read(body(getJson("/api/tour-bookings/page?size=8&sort=tourDate,desc")), "$.content[*].tourDate");

        List<String> expectedAsc = new ArrayList<>(asc);
        expectedAsc.sort(Comparator.naturalOrder());
        assertThat(asc).hasSize(8).isEqualTo(expectedAsc);
        assertThat(desc).isEqualTo(expectedAsc.reversed());
    }

    @Test
    @DisplayName("FT-40 (SF40) page=-1, size=0, sort=unknownField: each reported as an error, not a server error")
    void ft40_invalidPaging() throws Exception {
        token();
        getJson("/api/tour-bookings/page?page=-1").andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").exists());
        getJson("/api/tour-bookings/page?size=0").andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").exists());
        getJson("/api/tour-bookings/page?sort=unknownField,asc").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("unknownField")));
        getJson("/api/tour-bookings/page?page=abc").andExpect(status().isBadRequest());
    }
}
