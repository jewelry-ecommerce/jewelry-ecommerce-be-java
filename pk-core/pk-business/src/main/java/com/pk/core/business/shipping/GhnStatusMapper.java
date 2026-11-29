package com.pk.core.business.shipping;

import com.pk.core.model.entity.OrderEntity;

/**
 * Map raw status GHN (webhook / detail API) → trạng thái OMS đồ án.
 * Trả {@code null} khi chỉ cập nhật vận chuyển, OMS giữ nguyên (thường đang SHIPPING).
 */
public final class GhnStatusMapper {

    private GhnStatusMapper() {
    }

    public static String toOrderStatus(String rawGhnStatus) {
        if (rawGhnStatus == null || rawGhnStatus.isBlank()) {
            return null;
        }
        return switch (rawGhnStatus.trim().toLowerCase()) {
            case "delivered" -> OrderEntity.DELIVERED;
            case "cancel", "cancelled", "canceled", "lost", "damage", "scrap",
                 "returned", "return", "return_fail" -> OrderEntity.CANCELLED;
            default -> null;
        };
    }
}
