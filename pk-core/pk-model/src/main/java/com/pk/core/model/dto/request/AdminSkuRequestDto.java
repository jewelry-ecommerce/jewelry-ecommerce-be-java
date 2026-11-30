package com.pk.core.model.dto.request;

import com.pk.core.model.constant.ProductPricingConstant;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** 1 phần tử trong `variants[]` lúc tạo sản phẩm (Admin Catalog: POST /admin/catalog/products). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AdminSkuRequestDto {

    @NotBlank(message = "Mã SKU không được để trống")
    private String skuCode;

    private String name;
    private String material;
    private String gemstone;
    private String sizeLabel;
    private String metalColorLabel;
    private BigDecimal caratWeight;
    private BigDecimal weightGram;

    /** Giá gạch / niêm yết (sau thuế). Phải > salePrice và ≥ 10.000. */
    @NotNull(message = "Giá gạch không được để trống")
    @DecimalMin(value = "10000", message = "Giá gạch phải từ 10.000 trở lên")
    private BigDecimal listPrice;

    /** Giá bán (sau thuế). Bắt buộc; phải < listPrice và ≥ 10.000. */
    @NotNull(message = "Giá bán không được để trống")
    @DecimalMin(value = "10000", message = "Giá bán phải từ 10.000 trở lên")
    private BigDecimal salePrice;

    /** Giá vốn (admin-only), >= 0, null = chưa có. */
    @PositiveOrZero(message = "Giá vốn không được âm")
    private BigDecimal costPrice;

    /** Thuế suất riêng (%) 0..100, null = theo sản phẩm/mặc định. */
    @jakarta.validation.constraints.DecimalMin("0")
    @jakarta.validation.constraints.DecimalMax("100")
    private BigDecimal taxRateOverride;
    @PositiveOrZero
    private BigDecimal length;
    @PositiveOrZero
    private BigDecimal width;
    @PositiveOrZero
    private BigDecimal height;

    @PositiveOrZero(message = "Tồn kho không được âm")
    private int onHand;

    private boolean isDefault;
    /** Chỉ dùng khi thêm/sửa SKU sau khi tạo sản phẩm: DRAFT | PUBLISHED | ARCHIVED. */
    private String status;

    @AssertTrue(message = "Giá gạch phải lớn hơn giá bán")
    public boolean isListPriceGreaterThanSalePrice() {
        if (listPrice == null || salePrice == null) {
            return true;
        }
        return listPrice.compareTo(salePrice) > 0
                && listPrice.compareTo(ProductPricingConstant.MIN_AFTER_TAX_PRICE_VND) >= 0
                && salePrice.compareTo(ProductPricingConstant.MIN_AFTER_TAX_PRICE_VND) >= 0;
    }
}
