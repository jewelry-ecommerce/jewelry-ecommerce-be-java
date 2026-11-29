package com.pk.core.identity.service;

import com.pk.core.model.dto.request.AdminUserCreateRequestDto;
import com.pk.core.model.dto.request.AdminUserRolesRequestDto;
import com.pk.core.model.dto.request.AdminUserUpdateRequestDto;
import com.pk.core.model.dto.response.AdminUserResponseDto;
import com.pk.core.model.dto.response.RoleResponseDto;

import java.util.List;

/** Quản lý tài khoản, vai trò và quyền (chỉ ADMIN). Quyền chi tiết do vai trò mang (xem Permission). Đặt ở pk-identity vì
 * cần PasswordEncoder, RefreshTokenService và bảng quyền {@code Permission}. */
public interface AdminUserService {

    /** Tạo user. actorRoot=true → được gán ADMIN; actorRoot=false (ADMIN Retail) → chỉ module domain. */
    AdminUserResponseDto create(boolean actorRoot, AdminUserCreateRequestDto req);

    AdminUserResponseDto findById(Long id);

    /** PATCH: sửa họ tên/email, Active/Inactive. Không cho tự khoá mình; ADMIN không sửa ADMIN/ROOT. */
    AdminUserResponseDto update(boolean actorRoot, Long actorId, Long id, AdminUserUpdateRequestDto req);

    /** Gán vai trò (thay toàn bộ). Chỉ ROOT gán được ADMIN. Bắt buộc ≥1 role. Không cho tự gỡ ADMIN của chính mình. */
    AdminUserResponseDto assignRoles(boolean actorRoot, Long actorId, Long id, AdminUserRolesRequestDto req);

    /** Xoá mềm tài khoản. Không tự xoá mình; ADMIN không xoá tài khoản ADMIN/ROOT. */
    void delete(boolean actorRoot, Long actorId, Long id);

    /** Danh sách vai trò kèm quyền chi tiết. */
    List<RoleResponseDto> listRoles();
}
