package travel.tourism.traveland_tourism_agency.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.util.ReflectionTestUtils;

import travel.tourism.traveland_tourism_agency.config.SecurityConfig;
import travel.tourism.traveland_tourism_agency.domain.AppUser;
import travel.tourism.traveland_tourism_agency.security.JwtService;

/** UT-02, UT-03: token issue (JwtService) and verification (the JwtDecoder built by SecurityConfig). */
class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-that-is-at-least-32-bytes";
    private static final long LIFETIME_MINUTES = 60;

    private JwtEncoder encoder;
    private JwtDecoder decoder;
    private JwtService jwtService;
    private AppUser user;

    private static SecurityConfig configWithSecret(String secret) {
        SecurityConfig config = new SecurityConfig();
        ReflectionTestUtils.setField(config, "jwtSecret", secret);
        return config;
    }

    @BeforeEach
    void setUp() {
        SecurityConfig config = configWithSecret(SECRET);
        encoder = config.jwtEncoder();
        decoder = config.jwtDecoder();
        jwtService = new JwtService(encoder, LIFETIME_MINUTES);
        user = new AppUser();
        user.setId(UUID.randomUUID());
        user.setEmail("test.user1@example.test");
        user.setFullName("Test User One");
    }

    @Test
    @DisplayName("UT-02 (SF46) valid token: subject is the email and expiry = issue time + configured lifetime")
    void ut02_validTokenRoundTrip() {
        Instant before = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        JwtService.IssuedToken issued = jwtService.issue(user);

        Jwt jwt = decoder.decode(issued.value());

        assertThat(jwt.getSubject()).isEqualTo("test.user1@example.test");
        assertThat(jwt.getIssuedAt()).isNotNull();
        assertThat(jwt.getExpiresAt()).isNotNull();
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()))
                .isEqualTo(Duration.ofMinutes(LIFETIME_MINUTES));
        assertThat(jwt.getIssuedAt()).isAfterOrEqualTo(before);
        assertThat(issued.expiresAt().truncatedTo(ChronoUnit.SECONDS)).isEqualTo(jwt.getExpiresAt());
        assertThat(jwt.getClaimAsString("uid")).isEqualTo(user.getId().toString());
    }

    @Test
    @DisplayName("UT-03 (SF48) malformed token is rejected")
    void ut03_malformed() {
        assertThatThrownBy(() -> decoder.decode("not.a.jwt")).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("UT-03 (SF48) expired token is rejected")
    void ut03_expired() {
        Instant past = Instant.now().minus(2, ChronoUnit.HOURS);
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(JwtService.ISSUER)
                .issuedAt(past).expiresAt(past.plus(1, ChronoUnit.HOURS)).subject("test.user1@example.test").build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class)
                .hasMessageContaining("expired");
    }

    @Test
    @DisplayName("UT-03 (SF48) token signed with a different secret is rejected")
    void ut03_wrongSignature() {
        JwtEncoder otherEncoder = configWithSecret("another-secret-key-also-at-least-32-bytes-long").jwtEncoder();
        String forged = new JwtService(otherEncoder, LIFETIME_MINUTES).issue(user).value();

        assertThatThrownBy(() -> decoder.decode(forged)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("UT-03 (SF48) empty token is rejected")
    void ut03_empty() {
        assertThatThrownBy(() -> decoder.decode("")).isInstanceOf(Exception.class);
    }

    @Test
    @DisplayName("UT-03 (SF48) extra: token from another issuer is rejected")
    void ut03_wrongIssuer() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("someone-else")
                .issuedAt(now).expiresAt(now.plus(1, ChronoUnit.HOURS)).subject("test.user1@example.test").build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("OBS-02 a JWT secret shorter than 32 bytes is refused at startup")
    void shortSecretRefused() {
        assertThatThrownBy(() -> configWithSecret("too-short").jwtEncoder())
                .isInstanceOf(IllegalStateException.class);
    }
}
