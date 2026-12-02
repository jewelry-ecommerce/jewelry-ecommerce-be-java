package com.pk.core.identity.security.jwt;

import com.pk.core.business.repository.RoleRepo;
import com.pk.core.business.repository.UserRepo;
import com.pk.core.identity.security.model.Permission;
import com.pk.core.identity.security.model.SecurityUser;
import com.pk.core.model.entity.RoleEntity;
import com.pk.core.model.entity.UserEntity;
import lombok.RequiredArgsConstructor;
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
 * JWT chỉ xác thực danh tính (subject). Role/permission lấy lại từ DB mỗi request để khi ROOT đổi quyền
 * thì access token cũ không còn mang ROLE_ADMIN / perms cũ trong SecurityContext.
 */
@Component
@RequiredArgsConstructor
public class JwtPrincipalConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepo users;
    private final RoleRepo roles;

    @Override
    public UsernamePasswordAuthenticationToken convert(Jwt jwt) {
        Long userId;
        try {
            userId = Long.valueOf(jwt.getSubject());
        } catch (RuntimeException ex) {
            throw new JwtException("Subject JWT không hợp lệ");
        }
        UserEntity user = users.findOne(userId);
        if (user == null || user.getDeletedDate() != null) {
            throw new JwtException("Tài khoản không tồn tại");
        }
        if (!user.isEnabled()) {
            throw new JwtException("Tài khoản đã bị khoá");
        }
        user.getRoles().clear();
        user.getRoles().addAll(roles.findByUserId(userId));

        List<String> roleNames = user.getRoles().stream().map(RoleEntity::getName).sorted().toList();
        List<GrantedAuthority> authorities = new ArrayList<>();
        for (String role : roleNames) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
        }
        for (Permission permission : Permission.forRoles(roleNames)) {
            authorities.add(new SimpleGrantedAuthority(permission.name()));
        }

        String phone = user.getPhone() != null ? user.getPhone() : jwt.getClaimAsString("phone");
        SecurityUser principal = new SecurityUser(userId, phone, authorities);
        return new UsernamePasswordAuthenticationToken(principal, jwt.getTokenValue(), authorities);
    }
}
