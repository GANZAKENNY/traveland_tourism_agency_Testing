package travel.tourism.traveland_tourism_agency.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import travel.tourism.traveland_tourism_agency.domain.AppUser;
import travel.tourism.traveland_tourism_agency.dto.AuthResponse;
import travel.tourism.traveland_tourism_agency.dto.LoginRequest;
import travel.tourism.traveland_tourism_agency.dto.RegisterRequest;
import travel.tourism.traveland_tourism_agency.dto.UserResponse;
import travel.tourism.traveland_tourism_agency.exception.ApiException;
import travel.tourism.traveland_tourism_agency.repository.AppUserRepository;
import travel.tourism.traveland_tourism_agency.security.JwtService;
import travel.tourism.traveland_tourism_agency.service.AuthService;

/** UT-04 to UT-08: AuthService with the repository and JwtService mocked. */
class AuthServiceTest {

    private static final int MAX_ATTEMPTS = 3; // N
    private static final long LOCK_MINUTES = 15; // T
    private static final String EMAIL = "test.user1@example.test";
    private static final String PASSWORD = "Passw0rd1";

    private AppUserRepository repo;
    private PasswordEncoder encoder;
    private JwtService jwtService;
    private AuthService service;

    @BeforeEach
    void setUp() {
        repo = mock(AppUserRepository.class);
        encoder = spy(new BCryptPasswordEncoder(4)); // low cost keeps the unit tests fast
        jwtService = mock(JwtService.class);
        when(jwtService.issue(any())).thenReturn(
                new JwtService.IssuedToken("signed.jwt.token", Instant.now().plus(1, ChronoUnit.HOURS)));
        when(repo.save(any(AppUser.class))).thenAnswer(inv -> {
            AppUser u = inv.getArgument(0);
            if (u.getId() == null) {
                u.setId(UUID.randomUUID());
            }
            return u;
        });
        service = new AuthService(repo, encoder, jwtService, MAX_ATTEMPTS, LOCK_MINUTES);
    }

    private AppUser storedUser() {
        AppUser u = new AppUser();
        u.setId(UUID.randomUUID());
        u.setEmail(EMAIL);
        u.setFullName("Test User One");
        u.setPasswordHash(encoder.encode(PASSWORD));
        when(repo.findByEmail(EMAIL)).thenReturn(Optional.of(u));
        return u;
    }

    private AuthResponse login(String password) {
        return service.login(new LoginRequest(EMAIL, password));
    }

    @Test
    @DisplayName("UT-04 (SF43) duplicate email: registration rejected and save() never called")
    void ut04_duplicateEmail() {
        when(repo.existsByEmail(EMAIL)).thenReturn(true);

        ApiException ex = catchThrowableOfType(ApiException.class, () -> service.register(
                new RegisterRequest("Test User", "Test.User1@Example.test", PASSWORD, PASSWORD)));

        assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("UT-05 (SF42) password confirmation mismatch is rejected with a validation error")
    void ut05_confirmationMismatch() {
        ApiException ex = catchThrowableOfType(ApiException.class, () -> service.register(
                new RegisterRequest("Test User", EMAIL, PASSWORD, "Passw0rd2")));

        assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(ex.getErrors()).containsKey("confirmPassword");
        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("UT-06 (SF44) valid sign-up: encode() called once, BCrypt hash saved, no password in response")
    void ut06_passwordIsHashed() {
        UserResponse response = service.register(new RegisterRequest(" Test User ", EMAIL, PASSWORD, PASSWORD));

        verify(encoder, times(1)).encode(PASSWORD);
        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(repo).save(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).startsWith("$2").isNotEqualTo(PASSWORD);
        assertThat(encoder.matches(PASSWORD, saved.getValue().getPasswordHash())).isTrue();
        assertThat(saved.getValue().getEmail()).isEqualTo(EMAIL);
        assertThat(UserResponse.class.getRecordComponents())
                .extracting(c -> c.getName().toLowerCase()).noneMatch(n -> n.contains("password"));
        assertThat(response.toString()).doesNotContain(PASSWORD);
    }

    @Test
    @DisplayName("UT-07 (SF47) unknown email and wrong password give the same exception and message")
    void ut07_genericLoginError() {
        storedUser();
        when(repo.findByEmail("nobody@example.test")).thenReturn(Optional.empty());

        ApiException unknown = catchThrowableOfType(ApiException.class,
                () -> service.login(new LoginRequest("nobody@example.test", PASSWORD)));
        ApiException wrong = catchThrowableOfType(ApiException.class, () -> login("WrongPass1"));

        assertThat(unknown.getClass()).isEqualTo(wrong.getClass());
        assertThat(unknown.getStatus()).isEqualTo(wrong.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(unknown.getMessage()).isEqualTo(wrong.getMessage()).isEqualTo(AuthService.INVALID_CREDENTIALS);
        // both paths run a BCrypt comparison, so timing does not reveal which part was wrong
        verify(encoder, times(2)).matches(anyString(), anyString());
    }

    @Test
    @DisplayName("UT-08 (SF51) N-1 failures then a correct login: succeeds and the counter resets")
    void ut08_belowThreshold() {
        AppUser user = storedUser();
        for (int i = 0; i < MAX_ATTEMPTS - 1; i++) {
            assertThatThrownBy(() -> login("WrongPass1")).isInstanceOf(ApiException.class);
        }
        assertThat(user.getFailedAttempts()).isEqualTo(MAX_ATTEMPTS - 1);

        AuthResponse ok = login(PASSWORD);

        assertThat(ok.token()).isEqualTo("signed.jwt.token");
        assertThat(user.getFailedAttempts()).isZero();
        assertThat(user.getLockedUntil()).isNull();
    }

    @Test
    @DisplayName("UT-08 (SF51) N failures: account blocked, even for the correct password")
    void ut08_atThreshold() {
        AppUser user = storedUser();
        for (int i = 0; i < MAX_ATTEMPTS - 1; i++) {
            assertThatThrownBy(() -> login("WrongPass1")).isInstanceOf(ApiException.class);
        }
        ApiException nth = catchThrowableOfType(ApiException.class, () -> login("WrongPass1"));
        assertThat(nth.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(user.getLockedUntil()).isAfter(Instant.now().plus(LOCK_MINUTES - 1, ChronoUnit.MINUTES));

        ApiException blocked = catchThrowableOfType(ApiException.class, () -> login(PASSWORD));
        assertThat(blocked.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        verify(jwtService, never()).issue(any());
    }

    @Test
    @DisplayName("UT-08 (SF51) after the lock period the correct password is accepted again")
    void ut08_afterLockPeriod() {
        AppUser user = storedUser();
        user.setLockedUntil(Instant.now().minusSeconds(1));

        AuthResponse ok = login(PASSWORD);

        assertThat(ok.token()).isNotBlank();
        assertThat(user.getLockedUntil()).isNull();
        assertThat(user.getFailedAttempts()).isZero();
    }
}
