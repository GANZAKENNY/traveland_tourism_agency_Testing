package travel.tourism.traveland_tourism_agency.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import travel.tourism.traveland_tourism_agency.domain.TourBooking;
import travel.tourism.traveland_tourism_agency.domain.TourStatus;
import travel.tourism.traveland_tourism_agency.repository.TourBookingRepository;
import travel.tourism.traveland_tourism_agency.repository.TourExpenseRepository;
import travel.tourism.traveland_tourism_agency.repository.TourGuideRepository;
import travel.tourism.traveland_tourism_agency.repository.TouristRepository;
import travel.tourism.traveland_tourism_agency.service.TourBookingService;

/** UT-09 (changeStatus) and UT-13 (cancel-day) with repositories mocked. */
@ExtendWith(MockitoExtension.class)
class TourBookingServiceTest {

    @Mock private TourBookingRepository bookingRepo;
    @Mock private TouristRepository touristRepo;
    @Mock private TourGuideRepository guideRepo;
    @Mock private TourExpenseRepository expenseRepo;
    @InjectMocks private TourBookingService service;

    private TourBooking booking(TourStatus status) {
        TourBooking b = new TourBooking();
        b.setId(UUID.randomUUID());
        b.setStatus(status);
        b.setTourDate(LocalDate.now().plusDays(4));
        return b;
    }

    /**
     * SF19, SF21, SF32: the status follows BOOKED -> PAID -> CONDUCTED, and BOOKED or PAID may be
     * CANCELLED. These moves are accepted and stored.
     */
    @ParameterizedTest(name = "UT-09 (SF19, SF21) allowed move {0} -> {1}: status updated")
    @CsvSource({ "BOOKED, PAID", "BOOKED, CANCELLED", "PAID, CONDUCTED", "PAID, CANCELLED" })
    void ut09_allowedStatusMoves(TourStatus from, TourStatus to) {
        TourBooking b = booking(from);
        when(bookingRepo.findById(b.getId())).thenReturn(Optional.of(b));

        String result = service.changeStatus(b.getId(), to);

        assertThat(result).isEqualTo("Tour booking status updated successfully");
        assertThat(b.getStatus()).isEqualTo(to);
        verify(bookingRepo).save(b);
    }

    /** Every other move (skipping a step, staying put, leaving CONDUCTED or CANCELLED) is rejected. */
    @ParameterizedTest(name = "UT-09 (SF19, SF21) disallowed move {0} -> {1}: rejected, status unchanged")
    @CsvSource({
        "BOOKED, BOOKED", "BOOKED, CONDUCTED",
        "PAID, BOOKED", "PAID, PAID",
        "CONDUCTED, BOOKED", "CONDUCTED, PAID", "CONDUCTED, CONDUCTED", "CONDUCTED, CANCELLED",
        "CANCELLED, BOOKED", "CANCELLED, PAID", "CANCELLED, CONDUCTED", "CANCELLED, CANCELLED"
    })
    void ut09_disallowedStatusMoves(TourStatus from, TourStatus to) {
        TourBooking b = booking(from);
        when(bookingRepo.findById(b.getId())).thenReturn(Optional.of(b));

        String result = service.changeStatus(b.getId(), to);

        assertThat(result).isEqualTo("Cannot change status from " + from + " to " + to);
        assertThat(b.getStatus()).isEqualTo(from);
        verify(bookingRepo, never()).save(any());
    }

    @Test
    @DisplayName("UT-09 (SF21) unknown booking id gives a not-found error")
    void ut09_unknownBooking() {
        UUID id = UUID.randomUUID();
        when(bookingRepo.findById(id)).thenReturn(Optional.empty());

        assertThat(service.changeStatus(id, TourStatus.PAID)).isEqualTo("The tour booking with that id does not exist");
        verify(bookingRepo, never()).save(any());
    }

    @Test
    @DisplayName("UT-13 (SF36) cancel-day for an existing guide cancels that guide's bookings on that date")
    void ut13_cancelDay() {
        UUID guideId = UUID.randomUUID();
        LocalDate date = LocalDate.now().plusDays(4);
        when(guideRepo.existsById(guideId)).thenReturn(true);
        when(bookingRepo.cancelTourGuideDay(guideId, date, TourStatus.CANCELLED, TourStatus.CONDUCTED)).thenReturn(2);

        String result = service.cancelTourGuideDay(guideId, date);

        assertThat(result).isEqualTo("2 tour bookings cancelled");
        // the service hands the guide id and the exact date to one bulk update; the update itself
        // is checked against real rows in FT-36 and ST-02
        verify(bookingRepo).cancelTourGuideDay(guideId, date, TourStatus.CANCELLED, TourStatus.CONDUCTED);
    }

    @Test
    @DisplayName("UT-13 (SF37) cancel-day for an unknown guide gives an error and changes nothing")
    void ut13_unknownGuide() {
        UUID guideId = UUID.randomUUID();
        when(guideRepo.existsById(guideId)).thenReturn(false);

        assertThat(service.cancelTourGuideDay(guideId, LocalDate.now()))
                .isEqualTo("The tour guide with that id does not exist");
        verify(bookingRepo, never()).cancelTourGuideDay(any(), any(), any(), any());
    }

    @Test
    @DisplayName("extra (SF33) countByStatus reports every status, with 0 when there are none")
    void countByStatusHasAllStatuses() {
        when(bookingRepo.countTourBookingsByStatus())
                .thenReturn(java.util.List.<Object[]>of(new Object[] {TourStatus.PAID, 2L}));

        var counts = service.countByStatus();

        assertThat(counts).containsEntry(TourStatus.PAID, 2L).containsEntry(TourStatus.BOOKED, 0L)
                .containsEntry(TourStatus.CONDUCTED, 0L).containsEntry(TourStatus.CANCELLED, 0L);
        verify(bookingRepo, never()).cancelTourGuideDay(any(), any(), any(), any());
    }
}
