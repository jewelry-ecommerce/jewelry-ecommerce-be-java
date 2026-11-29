package com.pk.core.business.service;

import com.pk.core.business.shipping.GhnClient;
import com.pk.core.business.shipping.GhnMasterDataParser;
import com.pk.core.business.shipping.GhnProperties;
import com.pk.core.business.shipping.LocationCodeCodec;
import com.pk.core.common.exception.BusinessException;
import com.pk.core.common.exception.ErrorCode;
import com.pk.core.model.entity.OrderEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/** Tính phí + tạo vận đơn GHN (staging) + master-data tỉnh/phường v3 cho đồ án. */
@Service
@RequiredArgsConstructor
public class GhnShippingService {

    private final GhnClient ghnClient;
    private final GhnProperties properties;

    public Map<String, Object> listProvinces(String search) {
        return GhnMasterDataParser.page(ghnClient.listProvinces(search));
    }

    public Map<String, Object> listWards(long provinceCode, String search) {
        if (provinceCode <= 0) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_FAILED, "Thiếu mã tỉnh/thành");
        }
        return GhnMasterDataParser.page(ghnClient.listWards(provinceCode, search));
    }

    public Map<String, Object> quoteFee(Long toWardIdV2, String toAddress, Integer weightGrams) {
        long wardId = toWardIdV2 == null ? 0L : toWardIdV2;
        int weight = weightGrams == null ? properties.getDefaultWeightGrams() : weightGrams;
        long fee = wardId <= 0 ? 0L : ghnClient.calculateFee(wardId, toAddress, weight);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("shippingFee", fee);
        out.put("currency", "VND");
        out.put("provider", "GHN");
        out.put("staging", properties.getBaseUrl() != null && properties.getBaseUrl().contains("dev-online-gateway"));
        out.put("configured", properties.ready());
        return out;
    }

    public Map<String, Object> detailByClientOrderCode(String clientOrderCode) {
        return ghnClient.getOrderDetailByClientOrderCode(clientOrderCode);
    }

    public Map<String, Object> detailByTrackingCode(String trackingCode) {
        return ghnClient.getOrderDetailByTrackingCode(trackingCode);
    }

    /** Tạo vận đơn khi admin chuyển đơn sang SHIPPING; gắn trackingCode (idempotent theo mã OMS). */
    public Map<String, Object> createShipmentForOrder(OrderEntity order) {
        Map<String, Object> existing = findExistingShipment(order.getCode());
        if (existing != null) {
            attachTracking(order, existing);
            return existing;
        }
        try {
            Map<String, Object> created = createNewShipment(order);
            attachTracking(order, created);
            return created;
        } catch (BusinessException ex) {
            if (!isBusyOrDuplicate(ex)) {
                throw ex;
            }
            Map<String, Object> recovered = findExistingShipment(order.getCode());
            if (recovered == null) {
                throw ex;
            }
            attachTracking(order, recovered);
            return recovered;
        }
    }

    private Map<String, Object> createNewShipment(OrderEntity order) {
        String name = order.getShipRecipientName() == null ? "Khach" : order.getShipRecipientName();
        String phone = order.getShipPhone() == null ? "0900000000" : order.getShipPhone();
        String address = order.getShipAddressLine() == null ? "" : order.getShipAddressLine().trim();
        String provinceName = order.getShipProvince() == null ? "" : order.getShipProvince().trim();
        String wardName = order.getShipWard() == null ? "" : order.getShipWard().trim();
        Long wardId = LocationCodeCodec.wardCode(order.getShipDistrict());
        if (wardId == null || wardId <= 0 || provinceName.isBlank() || wardName.isBlank() || address.isBlank()) {
            String detail = "Đơn thiếu địa chỉ GHN (tỉnh/phường chọn từ danh mục + số nhà). Sửa địa chỉ rồi thử lại.";
            throw BusinessException.badRequest(ErrorCode.GHN_API_FAILED, "GHN: " + detail, detail);
        }
        long cod = "COD".equalsIgnoreCase(order.getPaymentMethod()) && order.getGrandTotal() != null
                ? order.getGrandTotal().longValue() : 0L;
        return ghnClient.createShippingOrder(
                order.getCode(), name, phone, address, provinceName, wardName, wardId, cod);
    }

    private Map<String, Object> findExistingShipment(String clientOrderCode) {
        if (clientOrderCode == null || clientOrderCode.isBlank() || !properties.ready()) {
            return null;
        }
        try {
            Map<String, Object> detail = ghnClient.getOrderDetailByClientOrderCode(clientOrderCode);
            Object code = detail.get("order_code");
            if (code == null || String.valueOf(code).isBlank()) {
                return null;
            }
            return detail;
        } catch (BusinessException ignored) {
            return null;
        }
    }

    private static void attachTracking(OrderEntity order, Map<String, Object> shipment) {
        Object code = shipment.get("order_code");
        if (code != null && !String.valueOf(code).isBlank()) {
            order.setTrackingCode(String.valueOf(code));
        }
    }

    private static boolean isBusyOrDuplicate(BusinessException ex) {
        String message = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase();
        Object[] args = ex.getArgs();
        if (args != null && args.length > 0 && args[0] != null) {
            message = message + " " + String.valueOf(args[0]).toLowerCase();
        }
        return message.contains("too many request")
                || message.contains("processing")
                || message.contains("đã tồn tại")
                || message.contains("already exist")
                || message.contains("client_order_code");
    }
}
