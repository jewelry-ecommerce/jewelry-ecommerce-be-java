package com.pk.core.identity.security.jwt;

import com.pk.core.identity.security.model.Permission;
import com.pk.core.identity.security.model.SecurityUser;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * JWT xác thực danh tính. Role/permission ưu tiên lấy từ DB mỗi request (đổi quyền không cần login lại).
 * Nếu DB lỗi bất ngờ → fallback claim trong token để tránh 401 hàng loạt trên cloud.
 */
@Component
@RequiredArgsConstructor
public class JwtPrincipalConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final Logger log = LoggerFactory.getLogger(JwtPrincipalConverter.class);

    private final JwtAuthorityLoader authorityLoader;

    @Override
    public UsernamePasswordAuthenticationToken convert(Jwt jwt) {
        Long userId;
        try {
            userId = Long.valueOf(jwt.getSubject());
        } catch (RuntimeException ex) {
            throw new JwtException("Subject JWT không hợp lệ");
        }

        try {
            JwtAuthorityLoader.Snapshot snapshot = authorityLoader.load(userId);
            if (snapshot == null) {
                throw new JwtException("Tài khoản không tồn tại");
            }
            if (!snapshot.user().isEnabled()) {
                throw new JwtException("Tài khoản đã bị khoá");
            }
            List<String> roleNames = snapshot.roleNames();
            if (roleNames.isEmpty()) {
                // DB chưa có role (seed lệch) — dùng claim để không khoá ROOT/ADMIN đang login.
                return fromClaims(jwt, userId);
            }
            String phone = snapshot.user().getPhone() != null
                    ? snapshot.user().getPhone()
                    : jwt.getClaimAsString("phone");
            return authentication(userId, phone, roleNames, jwt.getTokenValue());
        } catch (JwtException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.warn("Không nạp được role từ DB cho userId={}: {} — fallback JWT claims", userId, ex.toString());
            return fromClaims(jwt, userId);
        }
    }

    private static UsernamePasswordAuthenticationToken fromClaims(Jwt jwt, Long userId) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null) {
            roles = List.of();
        }
        return authentication(userId, jwt.getClaimAsString("phone"), roles, jwt.getTokenValue());
    }

    private static UsernamePasswordAuthenticationToken authentication(
            Long userId, String phone, List<String> roleNames, String tokenValue) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        for (String role : roleNames) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
        }
        for (Permission permission : Permission.forRoles(roleNames)) {
            authorities.add(new SimpleGrantedAuthority(permission.name()));
        }
        SecurityUser principal = new SecurityUser(userId, phone, authorities);
        return new UsernamePasswordAuthenticationToken(principal, tokenValue, authorities);
    }
}
