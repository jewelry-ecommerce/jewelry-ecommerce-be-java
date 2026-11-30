package com.pk.core.model.constant;

import java.math.BigDecimal;

/** Ngưỡng giá SKU — khớp admin FE `MIN_AFTER_TAX_PRICE_VND`. */
public final class ProductPricingConstant {

    /** Giá gạch / giá bán tối thiểu (VND, sau thuế). */
    public static final BigDecimal MIN_AFTER_TAX_PRICE_VND = new BigDecimal("10000");

    private ProductPricingConstant() {
    }
}
