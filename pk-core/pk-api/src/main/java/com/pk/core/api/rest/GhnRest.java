package com.pk.core.api.rest;

import com.pk.core.business.service.GhnShippingService;
import com.pk.core.business.service.OrderService;
import com.pk.core.business.shipping.GhnProperties;
import com.pk.core.business.web.AbstractRest;
import com.pk.core.common.exception.BusinessException;
import com.pk.core.common.exception.ErrorCode;
import com.pk.core.common.web.BaseRes;
import com.pk.core.model.constant.UrlConstant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/** Tính phí GHN + webhook status (staging/demo đồ án). */
@RestController
@RequestMapping(UrlConstant.Common.API + UrlConstant.Common.VERSION)
@RequiredArgsConstructor
public class GhnRest extends AbstractRest {

    private final GhnShippingService shipping;
    private final OrderService orders;
    private final GhnProperties ghnProperties;

    @PostMapping(UrlConstant.Ghn.FEE)
    public BaseRes fee(@RequestBody(required = false) Map<String, Object> body,
                       HttpServletRequest rq, HttpServletResponse rs) {
        try {
            Long wardId = firstLong(body, "toWardIdV2", "toWardCode", "wardCode");
            String address = body == null || body.get("toAddress") == null ? null : String.valueOf(body.get("toAddress"));
            Integer weight = body == null || body.get("weightGrams") == null ? null
                    : Integer.valueOf(String.valueOf(body.get("weightGrams")));
            return restSuccessHandle.handleSuccess(shipping.quoteFee(wardId, address, weight));
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, rq, rs);
        }
    }

    private static Long firstLong(Map<String, Object> body, String... keys) {
        if (body == null) {
            return null;
        }
        for (String key : keys) {
            Object raw = body.get(key);
            if (raw == null) {
                continue;
            }
            try {
                return Long.valueOf(String.valueOf(raw).trim());
            } catch (NumberFormatException ignored) {
                // try next key
            }
        }
        return null;
    }

    @PostMapping(UrlConstant.Ghn.WEBHOOK)
    public BaseRes webhook(@RequestBody(required = false) Map<String, Object> body,
                           HttpServletRequest rq, HttpServletResponse rs) {
        try {
            verifyWebhookToken(rq);
            Map<String, Object> applied = orders.handleGhnWebhook(body);
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("received", true);
            out.putAll(applied);
            return restSuccessHandle.handleSuccess(out);
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, rq, rs);
        }
    }

    private void verifyWebhookToken(HttpServletRequest request) {
        if (!ghnProperties.webhookTokenConfigured()) {
            return;
        }
        String expected = ghnProperties.getWebhookToken().trim();
        String actual = firstHeader(request, "X-Ghn-Webhook-Token", "Token");
        if (actual == null || !expected.equals(actual.trim())) {
            throw BusinessException.unauthorized(ErrorCode.UNAUTHORIZED, "Webhook GHN token không hợp lệ");
        }
    }

    private static String firstHeader(HttpServletRequest request, String... names) {
        for (String name : names) {
            String value = request.getHeader(name);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
