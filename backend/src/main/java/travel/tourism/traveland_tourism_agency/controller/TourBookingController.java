package travel.tourism.traveland_tourism_agency.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import travel.tourism.traveland_tourism_agency.domain.TourBooking;
import travel.tourism.traveland_tourism_agency.domain.TourStatus;
import travel.tourism.traveland_tourism_agency.exception.ApiException;
import travel.tourism.traveland_tourism_agency.service.TourBookingService;

@RestController
@RequestMapping("/api/tour-bookings")
public class TourBookingController {

    @Autowired
    private TourBookingService tourBookingService;

    @PostMapping("/save")
    public ResponseEntity<String> saveTourBooking(@Valid @RequestBody TourBooking tourBooking) {
        String result = tourBookingService.saveTourBooking(tourBooking);
        if (result.equals("Tour booking saved successfully")) {
            return new ResponseEntity<>(result, HttpStatus.CREATED);
        } else if (result.equals("Tour guide is already booked on that date")) {
            return new ResponseEntity<>(result, HttpStatus.CONFLICT);
        } else if (result.equals("Tour booking date cannot be in the past")) {
            return new ResponseEntity<>(result, HttpStatus.BAD_REQUEST);
        }
        return new ResponseEntity<>(result, HttpStatus.NOT_FOUND);
    }

    @GetMapping("/all")
    public ResponseEntity<List<TourBooking>> getAllTourBookings() {
        return new ResponseEntity<>(tourBookingService.getAllTourBookings(), HttpStatus.OK);
    }

    @GetMapping("/by-status")
    public ResponseEntity<List<TourBooking>> getTourBookingsByStatus(@RequestParam TourStatus status) {
        return new ResponseEntity<>(tourBookingService.getTourBookingsByStatus(status), HttpStatus.OK);
    }

    @GetMapping("/between")
    public ResponseEntity<List<TourBooking>> getTourBookingsBetween(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        if (start.isAfter(end)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The start date must be on or before the end date");
        }
        return new ResponseEntity<>(tourBookingService.getTourBookingsBetween(start, end), HttpStatus.OK);
    }

    @GetMapping("/stats/by-status")
    public ResponseEntity<Map<TourStatus, Long>> countByStatus() {
        return new ResponseEntity<>(tourBookingService.countByStatus(), HttpStatus.OK);
    }

    @PatchMapping("/cancel-day")
    public ResponseEntity<String> cancelTourGuideDay(@RequestParam UUID tourGuideId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        String result = tourBookingService.cancelTourGuideDay(tourGuideId, date);
        if (result.equals("The tour guide with that id does not exist")) {
            return new ResponseEntity<>(result, HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    private static final Set<String> SORTABLE_FIELDS = Set.of("tourDate", "destination", "travellers", "status");

    @GetMapping("/page")
    public ResponseEntity<Page<TourBooking>> getTourBookingsPage(@RequestParam(defaultValue = "0") int page,
                                                                 @RequestParam(defaultValue = "5") int size,
                                                                 @RequestParam(defaultValue = "tourDate,asc") String sort) {
        if (page < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Page must be 0 or greater");
        }
        if (size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Size must be between 1 and 100");
        }
        String[] parts = sort.split(",");
        String field = parts[0].trim();
        if (!SORTABLE_FIELDS.contains(field)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Invalid sort field '" + field + "'. Allowed: " + SORTABLE_FIELDS);
        }
        Sort.Direction direction = Sort.Direction.ASC;
        if (parts.length > 1) {
            String dir = parts[1].trim();
            if (dir.equalsIgnoreCase("desc")) {
                direction = Sort.Direction.DESC;
            } else if (!dir.equalsIgnoreCase("asc")) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Sort direction must be 'asc' or 'desc'");
            }
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, field));
        return new ResponseEntity<>(tourBookingService.getTourBookingsPage(pageable), HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getTourBookingById(@PathVariable UUID id) {
        Optional<TourBooking> tourBooking = tourBookingService.getTourBookingById(id);
        if (tourBooking.isPresent()) {
            return new ResponseEntity<>(tourBooking.get(), HttpStatus.OK);
        }
        return new ResponseEntity<>("The tour booking with that id does not exist", HttpStatus.NOT_FOUND);
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<String> updateTourBooking(@PathVariable UUID id, @Valid @RequestBody TourBooking tourBooking) {
        String result = tourBookingService.updateTourBooking(id, tourBooking);
        if (result.equals("Tour booking updated successfully")) {
            return new ResponseEntity<>(result, HttpStatus.OK);
        } else if (result.equals("Tour guide is already booked on that date")) {
            return new ResponseEntity<>(result, HttpStatus.CONFLICT);
        } else if (result.equals("Tour booking date cannot be in the past")) {
            return new ResponseEntity<>(result, HttpStatus.BAD_REQUEST);
        }
        return new ResponseEntity<>(result, HttpStatus.NOT_FOUND);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<String> changeStatus(@PathVariable UUID id, @RequestParam TourStatus status) {
        String result = tourBookingService.changeStatus(id, status);
        if (result.equals("Tour booking status updated successfully")) {
            return new ResponseEntity<>(result, HttpStatus.OK);
        } else if (result.startsWith("Cannot change status")) {
            return new ResponseEntity<>(result, HttpStatus.BAD_REQUEST);
        }
        return new ResponseEntity<>(result, HttpStatus.NOT_FOUND);
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> deleteTourBooking(@PathVariable UUID id) {
        String result = tourBookingService.deleteTourBooking(id);
        if (result.equals("Tour booking deleted successfully")) {
            return new ResponseEntity<>(result, HttpStatus.OK);
        } else if (result.equals("That tour booking has tour expenses, delete them first")) {
            return new ResponseEntity<>(result, HttpStatus.CONFLICT);
        }
        return new ResponseEntity<>(result, HttpStatus.NOT_FOUND);
    }
}
