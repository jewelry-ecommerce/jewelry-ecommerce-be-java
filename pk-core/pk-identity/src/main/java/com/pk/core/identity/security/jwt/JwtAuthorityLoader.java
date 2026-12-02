package com.pk.core.identity.security.jwt;

import com.pk.core.business.repository.RoleRepo;
import com.pk.core.business.repository.UserRepo;
import com.pk.core.model.entity.RoleEntity;
import com.pk.core.model.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;

/**
 * Nạp user + roles trong transaction (filter JWT không có Open Session như controller).
 */
@Service
@RequiredArgsConstructor
public class JwtAuthorityLoader {

    public record Snapshot(UserEntity user, List<String> roleNames) {
    }

    private final UserRepo users;
    private final RoleRepo roles;

    @Transactional(readOnly = true)
    public Snapshot load(Long userId) {
        UserEntity user = users.findOne(userId);
        if (user == null || user.getDeletedDate() != null) {
            return null;
        }
        if (user.getRoles() == null) {
            user.setRoles(new HashSet<>());
        }
        user.getRoles().clear();
        user.getRoles().addAll(roles.findByUserId(userId));
        List<String> roleNames = user.getRoles().stream().map(RoleEntity::getName).sorted().toList();
        return new Snapshot(user, roleNames);
    }
}
