package travel.tourism.traveland_tourism_agency.domain;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tour_bookings")
@Getter
@Setter
@NoArgsConstructor
public class TourBooking {
    
    @Id 
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull(message = "Tour date is required")
    @Column(name = "tour_date")
    private LocalDate tourDate;

    @Enumerated(EnumType.STRING)
    private TourStatus status;

    @NotBlank(message = "Destination is required")
    @Size(max = 100, message = "Destination must be at most 100 characters")
    private String destination;

    @Min(value = 1, message = "There must be at least 1 traveller")
    @Max(value = 100, message = "There can be at most 100 travellers")
    private int travellers;

    @NotNull(message = "Tourist is required")
    @ManyToOne
    @JoinColumn(name = "tourist_id")
    private Tourist tourist;

    @NotNull(message = "Tour guide is required")
    @ManyToOne
    @JoinColumn(name = "tour_guide_id")
    private TourGuide tourGuide;
}
