package travel.tourism.traveland_tourism_agency.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import travel.tourism.traveland_tourism_agency.domain.TourBooking;
import travel.tourism.traveland_tourism_agency.domain.TourExpense;
import travel.tourism.traveland_tourism_agency.domain.TourGuide;
import travel.tourism.traveland_tourism_agency.domain.TourStatus;
import travel.tourism.traveland_tourism_agency.domain.Tourist;
import travel.tourism.traveland_tourism_agency.repository.TourBookingRepository;
import travel.tourism.traveland_tourism_agency.repository.TourExpenseRepository;
import travel.tourism.traveland_tourism_agency.repository.TouristRepository;

/** IT-01 and IT-05: repositories against a real (H2) database. */
@DataJpaTest
class RepositoryIntegrationTest {

    @Autowired private TestEntityManager em;
    @Autowired private TouristRepository touristRepo;
    @Autowired private TourBookingRepository bookingRepo;
    @Autowired private TourExpenseRepository expenseRepo;

    private static final LocalDate D19 = LocalDate.of(2026, 12, 19);
    private static final LocalDate D20 = LocalDate.of(2026, 12, 20);
    private static final LocalDate D22 = LocalDate.of(2026, 12, 22);
    private static final LocalDate D23 = LocalDate.of(2026, 12, 23);

    private Tourist t1, t2, t3;
    private TourGuide g1, g2;
    private TourBooking b19, b20, b22, b23;

    private Tourist tourist(String passport, String nationality) {
        Tourist t = new Tourist();
        t.setFirstName("First");
        t.setLastName("Last" + passport);
        t.setPassportNumber(passport);
        t.setNationality(nationality);
        return t;
    }

    private TourGuide guide(String name) {
        TourGuide g = new TourGuide();
        g.setFirstName(name);
        g.setLastName("Guide");
        g.setPhone("0788123456");
        return em.persist(g);
    }

    private TourBooking booking(LocalDate date, TourStatus status, Tourist t, TourGuide g) {
        TourBooking b = new TourBooking();
        b.setTourDate(date);
        b.setStatus(status);
        b.setDestination("Destination " + date);
        b.setTravellers(2);
        b.setTourist(t);
        b.setTourGuide(g);
        return em.persist(b);
    }

    private TourExpense expense(TourBooking b, LocalDate spent, int amount) {
        TourExpense e = new TourExpense();
        e.setItem("Item " + amount);
        e.setAmountRwf(amount);
        e.setSpentDate(spent);
        e.setTourBooking(b);
        return em.persist(e);
    }

    @Test
    @DisplayName("IT-01 (SF09) saving passport PTEST0001 twice violates the unique constraint; one row only")
    void it01_uniquePassport() {
        touristRepo.saveAndFlush(tourist("PTEST0001", "Rwandan"));

        assertThatThrownBy(() -> touristRepo.saveAndFlush(tourist("PTEST0001", "Kenyan")))
                .isInstanceOf(DataIntegrityViolationException.class);
        em.clear();
        assertThat(touristRepo.existsByPassportNumber("PTEST0001")).isTrue();
    }

    @Test
    @DisplayName("IT-01 (SF09) only one row is stored after the rejected duplicate")
    void it01_oneRow() {
        touristRepo.saveAndFlush(tourist("PTEST0001", "Rwandan"));
        try {
            touristRepo.saveAndFlush(tourist("PTEST0001", "Kenyan"));
        } catch (DataIntegrityViolationException expected) {
            // second insert refused by the database
        }
        em.clear();
        // count in a fresh query so the failed entity is not counted from the session
        assertThat(em.getEntityManager()
                .createQuery("select count(t) from Tourist t where t.passportNumber = 'PTEST0001'", Long.class)
                .getSingleResult()).isEqualTo(1L);
    }

    @BeforeEach
    void seed() {
        // the seed is only used by the IT-05 tests below; IT-01 uses its own passports
        t1 = em.persist(tourist("PSEED0001", "Rwandan"));
        t2 = em.persist(tourist("PSEED0002", "Kenyan"));
        t3 = em.persist(tourist("PSEED0003", "French"));
        g1 = guide("G1");
        g2 = guide("G2");
        b19 = booking(D19, TourStatus.BOOKED, t1, g1);
        b20 = booking(D20, TourStatus.PAID, t2, g1);
        b22 = booking(D22, TourStatus.CONDUCTED, t1, g1);
        b23 = booking(D23, TourStatus.PAID, t3, g2);
        expense(b22, LocalDate.of(2026, 12, 22), 30_000);
        expense(b22, LocalDate.of(2026, 12, 23), 50_000);
        em.flush();
        em.clear();
    }

    @Test
    @DisplayName("IT-05 (SF23) status query returns exactly the PAID bookings, ordered by date")
    void it05_byStatus() {
        assertThat(bookingRepo.findByStatusOrderByTourDateAsc(TourStatus.PAID))
                .extracting(TourBooking::getId).containsExactly(b20.getId(), b23.getId());
    }

    @Test
    @DisplayName("IT-05 (SF24) date-range query includes both end points")
    void it05_between() {
        assertThat(bookingRepo.findByTourDateBetweenOrderByTourDateAsc(D20, D22))
                .extracting(TourBooking::getTourDate).containsExactly(D20, D22);
    }

    @Test
    @DisplayName("IT-05 (SF25) guide-to-tourist query returns each of G1's tourists once")
    void it05_touristsOfGuide() {
        assertThat(touristRepo.findTouristsOfTourGuide(g1.getId()))
                .extracting(Tourist::getPassportNumber).containsExactlyInAnyOrder("PSEED0001", "PSEED0002");
    }

    @Test
    @DisplayName("IT-05 (SF29) passport-to-expense query returns that tourist's expenses, newest first")
    void it05_touristHistory() {
        assertThat(expenseRepo.findTouristHistory("PSEED0001"))
                .extracting(TourExpense::getAmountRwf).containsExactly(50_000, 30_000);
        assertThat(expenseRepo.findTouristHistory("PSEED0002")).isEmpty();
        assertThat(expenseRepo.findTouristHistory("X0000")).isEmpty();
    }
}
