package travel.tourism.traveland_tourism_agency.dto;

import java.time.Instant;

public record AuthResponse(String token, String tokenType, Instant expiresAt, UserResponse user) {
}
