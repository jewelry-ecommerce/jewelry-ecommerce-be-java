package com.pk.core.business.shipping;

import com.fasterxml.jackson.databind.JsonNode;
import com.pk.core.common.exception.BusinessException;
import com.pk.core.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client GHN staging/production. Khi chưa cấu hình token → mock fee 0 / mã vận đơn giả (đủ demo offline).
 */
@Component
public class GhnClient {

    private final GhnProperties properties;
    private final RestClient ghnRestClient;

    public GhnClient(GhnProperties properties, @Qualifier("ghnRestClient") RestClient ghnRestClient) {
        this.properties = properties;
        this.ghnRestClient = ghnRestClient;
    }

    public List<Map<String, Object>> listProvinces(String search) {
        if (!properties.ready()) {
            return GhnMasterDataParser.provinces(mockProvinces(), search);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("offset", 0);
        body.put("limit", 100);
        return GhnMasterDataParser.provinces(post("/shiip/public-api/v3/master-data/province/all", body), search);
    }

    public List<Map<String, Object>> listWards(long provinceId, String search) {
        if (!properties.ready()) {
            return GhnMasterDataParser.wards(mockWards(provinceId), search);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("province_id", provinceId);
        body.put("offset", 0);
        body.put("limit", 500);
        return GhnMasterDataParser.wards(
                post("/shiip/public-api/v3/master-data/ward/all-by-province-id", body), search);
    }

    public long calculateFee(long toWardIdV2, String toAddress, int weightGrams) {
        if (!properties.ready()) {
            return 0L;
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("shop_id", properties.getShopId());
        body.put("service_type_id", properties.getServiceTypeId());
        body.put("is_new_from_address", true);
        body.put("is_new_to_address", true);
        body.put("to_ward_id_v2", toWardIdV2);
        body.put("to_address_v2", toAddress == null || toAddress.isBlank() ? "Nhà" : toAddress);
        body.put("weight", weightGrams > 0 ? weightGrams : properties.getDefaultWeightGrams());
        body.put("length", properties.getDefaultLengthCm());
        body.put("width", properties.getDefaultWidthCm());
        body.put("height", properties.getDefaultHeightCm());
        JsonNode data = post("/shiip/public-api/v2/shipping-order/fee", body);
        return data.path("total").asLong(data.path("service_fee").asLong(0));
    }

    public Map<String, Object> createShippingOrder(String clientOrderCode, String toName, String toPhone,
                                                   String toAddress, String toProvinceName, String toWardName,
                                                   long toWardIdV2, long codAmount) {
        if (!properties.ready()) {
            Map<String, Object> mock = new LinkedHashMap<>();
            mock.put("order_code", "MOCK-" + clientOrderCode);
            mock.put("total_fee", 0);
            mock.put("mock", true);
            return mock;
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("payment_type_id", 1);
        body.put("required_note", "CHOXEMHANGKHONGTHU");
        body.put("client_order_code", clientOrderCode);
        body.put("to_name", toName);
        body.put("to_phone", toPhone);
        body.put("to_address", toAddress);
        body.put("to_province_name", toProvinceName);
        body.put("to_ward_name", toWardName);
        body.put("to_ward_id_v2", toWardIdV2);
        body.put("to_address_v2", toAddress);
        body.put("is_new_to_address", true);
        body.put("cod_amount", Math.max(codAmount, 0));
        body.put("weight", properties.getDefaultWeightGrams());
        body.put("length", properties.getDefaultLengthCm());
        body.put("width", properties.getDefaultWidthCm());
        body.put("height", properties.getDefaultHeightCm());
        body.put("service_type_id", properties.getServiceTypeId());
        JsonNode data = post("/shiip/public-api/v2/shipping-order/create", body);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("order_code", data.path("order_code").asText());
        out.put("total_fee", data.path("total_fee").asLong(0));
        out.put("expected_delivery_time", data.path("expected_delivery_time").asText(null));
        out.put("mock", false);
        return out;
    }

    /** Tra cứu vận đơn theo mã GHN ({@code order_code}). */
    public Map<String, Object> getOrderDetailByTrackingCode(String trackingCode) {
        if (!properties.ready()) {
            return mockDetail(trackingCode, null);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("order_code", trackingCode);
        return toDetailMap(post("/shiip/public-api/v2/shipping-order/detail", body));
    }

    /** Tra cứu vận đơn theo mã đơn OMS (= client_order_code gửi lúc tạo). */
    public Map<String, Object> getOrderDetailByClientOrderCode(String clientOrderCode) {
        if (!properties.ready()) {
            return mockDetail(null, clientOrderCode);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("client_order_code", clientOrderCode);
        return toDetailMap(post("/shiip/public-api/v2/shipping-order/detail-by-client-code", body));
    }

    private static Map<String, Object> mockDetail(String trackingCode, String clientOrderCode) {
        Map<String, Object> mock = new LinkedHashMap<>();
        mock.put("order_code", trackingCode != null ? trackingCode : "MOCK-" + clientOrderCode);
        mock.put("client_order_code", clientOrderCode);
        mock.put("status", "ready_to_pick");
        mock.put("mock", true);
        return mock;
    }

    private static Map<String, Object> toDetailMap(JsonNode data) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("order_code", data.path("order_code").asText(null));
        out.put("client_order_code", data.path("client_order_code").asText(null));
        out.put("status", data.path("status").asText(null));
        out.put("mock", false);
        return out;
    }

    private JsonNode post(String path, Map<String, Object> body) {
        try {
            JsonNode root = ghnRestClient.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Token", properties.getToken())
                    .header("ShopId", String.valueOf(properties.getShopId()))
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            if (root == null || root.path("code").asInt(-1) != 200) {
                String message = root == null ? "GHN không phản hồi" : root.path("message").asText("GHN lỗi");
                throw BusinessException.badRequest(ErrorCode.GHN_API_FAILED, message);
            }
            return root.path("data");
        } catch (RestClientException ex) {
            throw BusinessException.badRequest(ErrorCode.GHN_API_FAILED, "Không gọi được GHN: " + ex.getMessage());
        }
    }

    private static JsonNode mockProvinces() {
        return com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode()
                .add(objectNode("ProvinceID", 202, "ProvinceName", "Hồ Chí Minh"))
                .add(objectNode("ProvinceID", 201, "ProvinceName", "Hà Nội"));
    }

    private static JsonNode mockWards(long provinceId) {
        var array = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
        if (provinceId == 202) {
            array.add(objectNode("_id", 1_003_580, "WardName", "Phường Bến Nghé"));
            array.add(objectNode("_id", 1_003_581, "WardName", "Phường Đa Kao"));
        } else {
            array.add(objectNode("_id", 1_000_001, "WardName", "Phường Phúc Xá"));
        }
        return array;
    }

    private static com.fasterxml.jackson.databind.node.ObjectNode objectNode(
            String k1, long v1, String k2, String v2) {
        var node = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
        node.put(k1, v1);
        node.put(k2, v2);
        return node;
    }
}
