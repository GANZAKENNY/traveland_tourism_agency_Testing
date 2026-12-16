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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import travel.tourism.traveland_tourism_agency.domain.TourBooking;
import travel.tourism.traveland_tourism_agency.domain.TourExpense;
import travel.tourism.traveland_tourism_agency.domain.TourGuide;
import travel.tourism.traveland_tourism_agency.domain.TourStatus;
import travel.tourism.traveland_tourism_agency.domain.Tourist;
import travel.tourism.traveland_tourism_agency.domain.Vehicle;
import travel.tourism.traveland_tourism_agency.repository.LanguageRepository;
import travel.tourism.traveland_tourism_agency.repository.TourBookingRepository;
import travel.tourism.traveland_tourism_agency.repository.TourExpenseRepository;
import travel.tourism.traveland_tourism_agency.repository.TourGuideRepository;
import travel.tourism.traveland_tourism_agency.repository.TouristRepository;
import travel.tourism.traveland_tourism_agency.repository.VehicleRepository;
import travel.tourism.traveland_tourism_agency.service.TourExpenseService;
import travel.tourism.traveland_tourism_agency.service.TouristGuideService;
import travel.tourism.traveland_tourism_agency.service.TouristService;

/** UT-10 (expense), UT-11 (tourist) and UT-12 (guide vehicle) with repositories mocked. */
class OtherServicesTest {

    @Nested
    @ExtendWith(MockitoExtension.class)
    class TourExpenseServiceTest {
        @Mock private TourExpenseRepository expenseRepo;
        @Mock private TourBookingRepository bookingRepo;
        @InjectMocks private TourExpenseService service;

        private TourExpense expense() {
            TourExpense e = new TourExpense();
            e.setItem("Park fees");
            e.setAmountRwf(50_000);
            return e;
        }

        @Test
        @DisplayName("UT-10 (SF31) booking missing: error, nothing saved")
        void ut10_missingBooking() {
            UUID id = UUID.randomUUID();
            when(bookingRepo.findById(id)).thenReturn(Optional.empty());

            assertThat(service.saveTourExpense(expense(), id)).isEqualTo("The tour booking with that id does not exist");
            verify(expenseRepo, never()).save(any());
        }

        @Test
        @DisplayName("UT-10 (SF27, SF28) CONDUCTED booking: expense saved and linked to the booking")
        void ut10_conducted() {
            TourBooking b = new TourBooking();
            b.setId(UUID.randomUUID());
            b.setStatus(TourStatus.CONDUCTED);
            when(bookingRepo.findById(b.getId())).thenReturn(Optional.of(b));

            assertThat(service.saveTourExpense(expense(), b.getId())).isEqualTo("Tour expense saved successfully");
            ArgumentCaptor<TourExpense> saved = ArgumentCaptor.forClass(TourExpense.class);
            verify(expenseRepo).save(saved.capture());
            assertThat(saved.getValue().getTourBooking()).isSameAs(b);
            assertThat(saved.getValue().getSpentDate()).isEqualTo(LocalDate.now());
        }

        @ParameterizedTest(name = "UT-10 (SF32) {0} booking: expense rejected")
        @EnumSource(value = TourStatus.class, names = {"BOOKED", "PAID", "CANCELLED"})
        void ut10_notConducted(TourStatus status) {
            TourBooking b = new TourBooking();
            b.setId(UUID.randomUUID());
            b.setStatus(status);
            when(bookingRepo.findById(b.getId())).thenReturn(Optional.of(b));

            assertThat(service.saveTourExpense(expense(), b.getId()))
                    .isEqualTo("Tour expenses are only for CONDUCTED tour bookings");
            verify(expenseRepo, never()).save(any());
        }
    }

    @Nested
    @ExtendWith(MockitoExtension.class)
    class TouristServiceTest {
        @Mock private TouristRepository touristRepo;
        @Mock private TourBookingRepository bookingRepo;
        @InjectMocks private TouristService service;

        @Test
        @DisplayName("UT-11 (SF09) duplicate passport PTEST0001: rejected and not saved")
        void ut11_duplicatePassport() {
            Tourist t = new Tourist();
            t.setPassportNumber("PTEST0001");
            when(touristRepo.existsByPassportNumber("PTEST0001")).thenReturn(true);

            assertThat(service.saveTourist(t)).isEqualTo("A tourist with that passportNumber already exists");
            verify(touristRepo, never()).save(any());
        }

        @Test
        @DisplayName("UT-11 (SF07) extra: new passport is saved")
        void ut11_newPassport() {
            Tourist t = new Tourist();
            t.setPassportNumber("PTEST0006");
            when(touristRepo.existsByPassportNumber("PTEST0006")).thenReturn(false);

            assertThat(service.saveTourist(t)).isEqualTo("Tourist saved successfully");
            verify(touristRepo).save(t);
        }
    }

    @Nested
    @ExtendWith(MockitoExtension.class)
    class TourGuideServiceTest {
        @Mock private TourGuideRepository guideRepo;
        @Mock private VehicleRepository vehicleRepo;
        @Mock private LanguageRepository languageRepo;
        @Mock private TourBookingRepository bookingRepo;
        @InjectMocks private TouristGuideService service;

        private Vehicle fleet(int number) {
            Vehicle v = new Vehicle();
            v.setId(UUID.randomUUID());
            v.setFleetNumber(number);
            v.setName("Land Cruiser " + number);
            return v;
        }

        private TourGuide guideWithVehicleRef(int fleetNumber) {
            TourGuide g = new TourGuide();
            g.setFirstName("G1");
            Vehicle ref = new Vehicle();
            ref.setFleetNumber(fleetNumber);
            g.setVehicle(ref);
            return g;
        }

        @Test
        @DisplayName("UT-12 (SF13) fleet FL-001 exists: linked to the new guide")
        void ut12_vehicleFound() {
            Vehicle v1 = fleet(1);
            when(vehicleRepo.findByFleetNumber(1)).thenReturn(Optional.of(v1));
            when(guideRepo.existsByVehicle(v1)).thenReturn(false);
            TourGuide g = guideWithVehicleRef(1);

            assertThat(service.saveTourGuide(g)).isEqualTo("Tour guide saved successfully");
            assertThat(g.getVehicle()).isSameAs(v1);
            verify(guideRepo).save(g);
        }

        @Test
        @DisplayName("UT-12 (SF17) fleet FL-999 missing: not-found error, guide not saved")
        void ut12_vehicleMissing() {
            when(vehicleRepo.findByFleetNumber(999)).thenReturn(Optional.empty());

            assertThat(service.saveTourGuide(guideWithVehicleRef(999)))
                    .isEqualTo("The vehicle with that fleetNumber does not exist");
            verify(guideRepo, never()).save(any());
        }

        @Test
        @DisplayName("UT-12 (SF16) change vehicle: FL-001 linked to an existing guide")
        void ut12_changeVehicleFound() {
            TourGuide g = new TourGuide();
            g.setId(UUID.randomUUID());
            Vehicle v1 = fleet(1);
            when(guideRepo.findById(g.getId())).thenReturn(Optional.of(g));
            when(vehicleRepo.findByFleetNumber(1)).thenReturn(Optional.of(v1));
            when(guideRepo.existsByVehicleAndIdNot(v1, g.getId())).thenReturn(false);

            assertThat(service.changeVehicle(g.getId(), 1)).isEqualTo("Vehicle changed successfully");
            assertThat(g.getVehicle()).isSameAs(v1);
        }

        @Test
        @DisplayName("UT-12 (SF17) change vehicle to FL-999: not-found error, guide unchanged")
        void ut12_changeVehicleMissing() {
            TourGuide g = new TourGuide();
            g.setId(UUID.randomUUID());
            Vehicle old = fleet(2);
            g.setVehicle(old);
            when(guideRepo.findById(g.getId())).thenReturn(Optional.of(g));
            when(vehicleRepo.findByFleetNumber(999)).thenReturn(Optional.empty());

            assertThat(service.changeVehicle(g.getId(), 999)).isEqualTo("The vehicle with that fleetNumber does not exist");
            assertThat(g.getVehicle()).isSameAs(old);
            verify(guideRepo, never()).save(any());
        }
    }
}
