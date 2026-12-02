package com.pk.core.test.identity;

import com.pk.core.identity.security.jwt.JwtAuthorityLoader;
import com.pk.core.identity.security.jwt.JwtPrincipalConverter;
import com.pk.core.identity.security.model.SecurityUser;
import com.pk.core.model.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtPrincipalConverterTest {

    @Mock JwtAuthorityLoader authorityLoader;

    private JwtPrincipalConverter converter;

    @BeforeEach
    void setUp() {
        converter = new JwtPrincipalConverter(authorityLoader);
    }

    private Jwt jwt(String subject, List<String> roles) {
        Instant now = Instant.now();
        Jwt.Builder builder = Jwt.withTokenValue("access.token.value")
                .header("alg", "RS256")
                .subject(subject)
                .issuer("pk-core")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(900))
                .claim("phone", "0796406514");
        if (roles != null) {
            builder.claim("roles", roles);
        }
        return builder.build();
    }

    private UserEntity user(Long id, boolean enabled) {
        UserEntity u = new UserEntity("0796406514", "hash", "Root");
        ReflectionTestUtils.setField(u, "id", id);
        u.setEnabled(enabled);
        return u;
    }

    @Test
    void convertUsesDbRolesForRootAdmin() {
        UserEntity u = user(2L, true);
        when(authorityLoader.load(2L)).thenReturn(new JwtAuthorityLoader.Snapshot(u, List.of("ADMIN", "ROOT")));

        UsernamePasswordAuthenticationToken auth = converter.convert(jwt("2", List.of("CUSTOMER")));

        SecurityUser principal = (SecurityUser) auth.getPrincipal();
        assertEquals(2L, principal.getId());
        assertEquals("0796406514", principal.getPhone());
        assertTrue(principal.getAuthorities().stream().anyMatch(a -> "ROLE_ROOT".equals(a.getAuthority())));
        assertTrue(principal.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())));
        assertTrue(principal.getAuthorities().stream().anyMatch(a -> "USER_MANAGE".equals(a.getAuthority())));
        assertEquals("access.token.value", auth.getCredentials());
    }

    @Test
    void convertFallsBackToClaimsWhenDbRolesEmpty() {
        UserEntity u = user(2L, true);
        when(authorityLoader.load(2L)).thenReturn(new JwtAuthorityLoader.Snapshot(u, List.of()));

        UsernamePasswordAuthenticationToken auth = converter.convert(jwt("2", List.of("ROOT", "ADMIN")));

        SecurityUser principal = (SecurityUser) auth.getPrincipal();
        assertTrue(principal.getAuthorities().stream().anyMatch(a -> "ROLE_ROOT".equals(a.getAuthority())));
        assertTrue(principal.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())));
    }

    @Test
    void convertFallsBackToClaimsWhenDbThrowsUnexpectedly() {
        when(authorityLoader.load(2L)).thenThrow(new IllegalStateException("db down"));

        UsernamePasswordAuthenticationToken auth = converter.convert(jwt("2", List.of("ROOT")));

        SecurityUser principal = (SecurityUser) auth.getPrincipal();
        assertEquals(2L, principal.getId());
        assertTrue(principal.getAuthorities().stream().anyMatch(a -> "ROLE_ROOT".equals(a.getAuthority())));
    }

    @Test
    void convertRejectsMissingUser() {
        when(authorityLoader.load(2L)).thenReturn(null);
        JwtException ex = assertThrows(JwtException.class, () -> converter.convert(jwt("2", List.of("ROOT"))));
        assertEquals("Tài khoản không tồn tại", ex.getMessage());
    }

    @Test
    void convertRejectsDisabledUser() {
        UserEntity u = user(2L, false);
        when(authorityLoader.load(2L)).thenReturn(new JwtAuthorityLoader.Snapshot(u, List.of("ROOT")));
        JwtException ex = assertThrows(JwtException.class, () -> converter.convert(jwt("2", List.of("ROOT"))));
        assertEquals("Tài khoản đã bị khoá", ex.getMessage());
    }

    @Test
    void convertRejectsInvalidSubject() {
        JwtException ex = assertThrows(JwtException.class, () -> converter.convert(jwt("abc", List.of("ROOT"))));
        assertEquals("Subject JWT không hợp lệ", ex.getMessage());
    }

    @Test
    void convertUsesDbPhoneOverClaim() {
        UserEntity u = user(2L, true);
        u.setPhone("0909999888");
        when(authorityLoader.load(2L)).thenReturn(new JwtAuthorityLoader.Snapshot(u, List.of("ROOT")));

        UsernamePasswordAuthenticationToken auth = converter.convert(jwt("2", List.of("ROOT")));
        SecurityUser principal = (SecurityUser) auth.getPrincipal();
        assertEquals("0909999888", principal.getPhone());
    }
}
