package travel.tourism.traveland_tourism_agency.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import travel.tourism.traveland_tourism_agency.domain.AppUser;
import travel.tourism.traveland_tourism_agency.dto.AuthResponse;
import travel.tourism.traveland_tourism_agency.dto.LoginRequest;
import travel.tourism.traveland_tourism_agency.dto.RegisterRequest;
import travel.tourism.traveland_tourism_agency.dto.UserResponse;
import travel.tourism.traveland_tourism_agency.exception.ApiException;
import travel.tourism.traveland_tourism_agency.repository.AppUserRepository;
import travel.tourism.traveland_tourism_agency.security.JwtService;

@Service
public class AuthService {

    // one generic message so the response never reveals which part was wrong (REQ-SF47)
    public static final String INVALID_CREDENTIALS = "Invalid email or password";

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final int maxFailedAttempts;
    private final Duration lockDuration;
    // compared against when the email is unknown, so both paths take similar time
    private final String dummyHash;

    public AuthService(AppUserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       @Value("${app.security.max-failed-attempts}") int maxFailedAttempts,
                       @Value("${app.security.lock-duration-minutes}") long lockDurationMinutes) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.maxFailedAttempts = maxFailedAttempts;
        this.lockDuration = Duration.ofMinutes(lockDurationMinutes);
        this.dummyHash = passwordEncoder.encode("dummy-password-1");
    }

    public UserResponse register(RegisterRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Validation failed",
                    Map.of("confirmPassword", "Passwords do not match"));
        }
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with that email already exists",
                    Map.of("email", "An account with that email already exists"));
        }
        AppUser user = new AppUser();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        return UserResponse.from(userRepository.save(user));
    }

    public AuthResponse login(LoginRequest request) {
        AppUser user = userRepository.findByEmail(normalize(request.email())).orElse(null);
        if (user == null) {
            passwordEncoder.matches(request.password(), dummyHash);
            throw new ApiException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }

        Instant now = Instant.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw lockedException(user.getLockedUntil(), now);
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            int attempts = user.getFailedAttempts() + 1;
            if (attempts >= maxFailedAttempts) {
                // REQ-SF51: block further attempts for the configured period
                user.setFailedAttempts(0);
                user.setLockedUntil(now.plus(lockDuration));
                userRepository.save(user);
                throw lockedException(user.getLockedUntil(), now);
            }
            user.setFailedAttempts(attempts);
            userRepository.save(user);
            throw new ApiException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }

        if (user.getFailedAttempts() != 0 || user.getLockedUntil() != null) {
            user.setFailedAttempts(0);
            user.setLockedUntil(null);
            userRepository.save(user);
        }
        JwtService.IssuedToken token = jwtService.issue(user);
        return new AuthResponse(token.value(), "Bearer", token.expiresAt(), UserResponse.from(user));
    }

    public UserResponse currentUser(String email) {
        return userRepository.findByEmail(normalize(email))
                .map(UserResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User no longer exists"));
    }

    private ApiException lockedException(Instant lockedUntil, Instant now) {
        long minutes = Math.max(1, (long) Math.ceil(Duration.between(now, lockedUntil).toSeconds() / 60.0));
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                "Too many failed login attempts. Try again in " + minutes + " minute(s).");
    }

    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
