package travel.tourism.traveland_tourism_agency.domain;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity 
@Table(name = "tour_expenses")
@Getter
@Setter
@NoArgsConstructor
public class TourExpense {
    
    @Id 
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank(message = "Item is required")
    @Size(max = 100, message = "Item must be at most 100 characters")
    private String item;

    @Size(max = 500, message = "Notes must be at most 500 characters")
    private String notes;

    @Min(value = 1, message = "Amount must be greater than 0")
    @Column(name = "amount_rwf")
    private int amountRwf;

    @Column(name = "spent_date")
    private LocalDate spentDate;

    @ManyToOne
    @JoinColumn(name = "tour_booking_id")
    private TourBooking tourBooking;
}
