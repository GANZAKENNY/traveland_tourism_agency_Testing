package travel.tourism.traveland_tourism_agency.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "language")
@Getter
@Setter
@NoArgsConstructor
public class Language {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank(message = "Language name is required")
    @Size(max = 50, message = "Language name must be at most 50 characters")
    private String name;

    @ManyToMany(mappedBy = "languages")
    @JsonIgnore
    private List<TourGuide> tourGuides = new ArrayList<>();
}
