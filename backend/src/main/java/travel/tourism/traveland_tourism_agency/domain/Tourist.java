package travel.tourism.traveland_tourism_agency.domain;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tourist")
@Getter
@Setter
@NoArgsConstructor
public class Tourist {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank(message = "First name is required")
    @Size(max = 50, message = "First name must be at most 50 characters")
    @Column(name = "first_name")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 50, message = "Last name must be at most 50 characters")
    @Column(name = "last_name")
    private String lastName;

    @NotBlank(message = "Passport number is required")
    @Pattern(regexp = "^[A-Za-z0-9]{5,20}$", message = "Passport number must be 5 to 20 letters or digits")
    @Column(name = "passport_number", unique = true)
    private String passportNumber;

    @NotBlank(message = "Nationality is required")
    @Size(max = 50, message = "Nationality must be at most 50 characters")
    private String nationality;
}
