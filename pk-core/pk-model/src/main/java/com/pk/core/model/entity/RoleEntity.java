package com.pk.core.model.entity;

import com.pk.core.model.constant.TableConstant;
import com.pk.core.common.entity.CreateEntity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import vn.com.unit.miragesql.miragesql.annotation.Column;
import vn.com.unit.miragesql.miragesql.annotation.PrimaryKey;
import vn.com.unit.miragesql.miragesql.annotation.PrimaryKey.GenerationType;
import vn.com.unit.miragesql.miragesql.annotation.Table;

@Getter
@Setter
@NoArgsConstructor
@Table(name = TableConstant.ROLES)
public class RoleEntity extends CreateEntity {

    public static final String ADMIN = "ADMIN";
    public static final String CUSTOMER = "CUSTOMER";
    /** Superuser phân quyền trang — chỉ ROOT quản lý màn phân quyền. */
    public static final String ROOT = "ROOT";

    /** PIM — sản phẩm, danh mục, thuộc tính, duyệt SP, import/export SP. */
    public static final String PIM_MANAGER = "PIM_MANAGER";
    /** CMS — trang nội dung, điều hướng, banner, badge. */
    public static final String CMS_MANAGER = "CMS_MANAGER";
    /** Promotion — chiến dịch khuyến mãi, voucher. */
    public static final String PROMOTION_MANAGER = "PROMOTION_MANAGER";
    /** OMS — đơn hàng, đổi trả, khách hàng, dashboard, đặt trước. */
    public static final String OMS_MANAGER = "OMS_MANAGER";
    /** WMS — tồn kho, điều chỉnh, lịch sử xuất nhập. */
    public static final String WMS_MANAGER = "WMS_MANAGER";
    /** CS — yêu cầu khách hàng (back-in-stock, order support, newsletter). */
    public static final String CS_MANAGER = "CS_MANAGER";

    /** @deprecated Giữ cho tài khoản cũ; không gán mới. */
    public static final String CATALOG_MANAGER = "CATALOG_MANAGER";
    /** @deprecated Giữ cho tài khoản cũ; không gán mới. */
    public static final String ORDER_MANAGER = "ORDER_MANAGER";

    public static final java.util.Set<String> STAFF_ROLES = java.util.Set.of(
            ROOT, ADMIN,
            PIM_MANAGER, CMS_MANAGER, PROMOTION_MANAGER, OMS_MANAGER, WMS_MANAGER, CS_MANAGER,
            CATALOG_MANAGER, ORDER_MANAGER);

    /** Module nghiệp vụ — ADMIN (và ROOT) gán cho nhân viên; 1 user có thể nhiều module. */
    public static final java.util.Set<String> DOMAIN_ROLES = java.util.Set.of(
            PIM_MANAGER, CMS_MANAGER, PROMOTION_MANAGER, OMS_MANAGER, WMS_MANAGER, CS_MANAGER);

    /** Vai trò gán được khi tạo/sửa nhân viên (không gồm ROOT). ADMIN chỉ ROOT mới được gán. */
    public static final java.util.Set<String> ASSIGNABLE_ROLES = java.util.Set.of(
            ADMIN, PIM_MANAGER, CMS_MANAGER, PROMOTION_MANAGER, OMS_MANAGER, WMS_MANAGER, CS_MANAGER, CUSTOMER);

    /** ADMIN Retail chỉ được gán module domain (+ CUSTOMER nếu cần). */
    public static final java.util.Set<String> ASSIGNABLE_BY_ADMIN = java.util.Set.of(
            PIM_MANAGER, CMS_MANAGER, PROMOTION_MANAGER, OMS_MANAGER, WMS_MANAGER, CS_MANAGER, CUSTOMER);

    @Id
    @PrimaryKey(generationType = GenerationType.SEQUENCE, generator = "roles_id_seq")
    @Column(name = "id")
    private Long id;

    @Column(name = "name")
    private String name;

    public RoleEntity(String name) {
        this.name = name;
    }
}
