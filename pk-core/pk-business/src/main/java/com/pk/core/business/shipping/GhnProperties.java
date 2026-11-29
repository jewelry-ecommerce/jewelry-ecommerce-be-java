package com.pk.core.business.shipping;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * GHN staging/production — đồ án mặc định staging (free, không phát sinh đơn thật).
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.ghn")
public class GhnProperties {
    /** Bật gọi API GHN; tắt thì fee=0 và tạo vận đơn giả. */
    private boolean enabled = false;
    private String token = "";
    private long shopId = 0;
    /** Staging: https://dev-online-gateway.ghn.vn */
    private String baseUrl = "https://dev-online-gateway.ghn.vn";
    private int serviceTypeId = 2;
    private int defaultWeightGrams = 200;
    private int defaultLengthCm = 20;
    private int defaultWidthCm = 15;
    private int defaultHeightCm = 10;
    /** Mô tả hàng gửi GHN (bắt buộc khi không gửi items chi tiết). */
    private String defaultParcelContent = "Trang sức / phụ kiện";
    private String defaultItemName = "Trang sức";
    /** Mã quận/huyện kho lấy hàng (legacy 3 cấp — chỉ dùng fallback cũ). */
    private int fromDistrictId = 1442;
    private String fromWardCode = "21211";
    /** Kho lấy hàng mặc định = IUH (12 Nguyễn Văn Bảo, Gò Vấp → Phường Hạnh Thông). */
    private String fromName = "IUH Jewelry Shop";
    private String fromPhone = "0796406514";
    private String fromAddress = "12 Nguyễn Văn Bảo";
    private String fromProvinceName = "Hồ Chí Minh";
    private String fromWardName = "Phường Hạnh Thông";
    /**
     * Đích giao fallback khi đơn chỉ có tên tỉnh/phường (không có mã GHN).
     * Mặc định = kho lấy hàng — đủ demo staging.
     */
    private int fallbackToDistrictId = 1442;
    private String fallbackToWardCode = "21211";

    public boolean hasNewFromAddress() {
        return fromProvinceName != null && !fromProvinceName.isBlank()
                && fromWardName != null && !fromWardName.isBlank()
                && fromAddress != null && !fromAddress.isBlank();
    }
    /**
     * Secret verify webhook GHN (header {@code Token} hoặc {@code X-Ghn-Webhook-Token}).
     * Để trống = không verify (chỉ dùng staging/demo).
     */
    private String webhookToken = "";

    public boolean ready() {
        return enabled && token != null && !token.isBlank() && shopId > 0
                && baseUrl != null && baseUrl.startsWith("https://");
    }

    public boolean webhookTokenConfigured() {
        return webhookToken != null && !webhookToken.isBlank();
    }
}
