package com.pk.core.test.identity;

import com.pk.core.business.repository.RoleRepo;
import com.pk.core.business.repository.UserRepo;
import com.pk.core.identity.security.jwt.JwtAuthorityLoader;
import com.pk.core.model.entity.RoleEntity;
import com.pk.core.model.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthorityLoaderTest {

    @Mock UserRepo users;
    @Mock RoleRepo roles;

    private JwtAuthorityLoader loader;

    @BeforeEach
    void setUp() {
        loader = new JwtAuthorityLoader(users, roles);
    }

    private UserEntity user(Long id, String phone) {
        UserEntity u = new UserEntity(phone, "hash", "Root");
        ReflectionTestUtils.setField(u, "id", id);
        u.setEnabled(true);
        return u;
    }

    @Test
    void loadReturnsNullWhenUserMissing() {
        when(users.findOne(2L)).thenReturn(null);
        assertNull(loader.load(2L));
    }

    @Test
    void loadReturnsNullWhenUserSoftDeleted() {
        UserEntity u = user(2L, "0796406514");
        u.setDeletedDate(new Date());
        when(users.findOne(2L)).thenReturn(u);
        assertNull(loader.load(2L));
    }

    @Test
    void loadAttachesSortedRolesAndToleratesNullRolesCollection() {
        UserEntity u = user(2L, "0796406514");
        u.setRoles(null);
        when(users.findOne(2L)).thenReturn(u);
        when(roles.findByUserId(2L)).thenReturn(List.of(
                new RoleEntity(RoleEntity.ROOT),
                new RoleEntity(RoleEntity.ADMIN)));

        JwtAuthorityLoader.Snapshot snapshot = loader.load(2L);

        assertEquals(u, snapshot.user());
        assertEquals(List.of("ADMIN", "ROOT"), snapshot.roleNames());
        assertTrue(u.getRoles().stream().anyMatch(r -> RoleEntity.ROOT.equals(r.getName())));
        verify(roles).findByUserId(2L);
    }

    @Test
    void loadReturnsEmptyRoleNamesWhenNoRolesAssigned() {
        UserEntity u = user(9L, "0901111222");
        when(users.findOne(9L)).thenReturn(u);
        when(roles.findByUserId(9L)).thenReturn(List.of());

        JwtAuthorityLoader.Snapshot snapshot = loader.load(9L);

        assertTrue(snapshot.roleNames().isEmpty());
    }
}
