package travel.tourism.traveland_tourism_agency.dto;

import java.util.UUID;

import travel.tourism.traveland_tourism_agency.domain.AppUser;

public record UserResponse(UUID id, String fullName, String email) {

    public static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail());
    }
}
