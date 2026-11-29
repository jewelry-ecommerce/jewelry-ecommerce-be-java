package com.pk.core.api.rest;

import com.pk.core.business.service.ProductReviewService;
import com.pk.core.business.web.AbstractRest;
import com.pk.core.common.exception.BusinessException;
import com.pk.core.common.exception.ErrorCode;
import com.pk.core.common.web.BaseRes;
import com.pk.core.identity.security.model.SecurityUser;
import com.pk.core.model.constant.UrlConstant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Storefront đánh giá: tạo/sửa/xóa + reply thread (khách 1 lần mỗi lượt admin). */
@RestController
@RequestMapping(UrlConstant.Common.API + UrlConstant.Common.VERSION)
@RequiredArgsConstructor
public class ProductReviewRest extends AbstractRest {

    private static final String BASE = UrlConstant.Product.REVIEWS;

    private final ProductReviewService productReviewService;

    @GetMapping(BASE + "/product/{productId}")
    public BaseRes list(@PathVariable Long productId, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        try {
            return restSuccessHandle.handleSuccess(productReviewService.publicByProduct(productId));
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, httpRequest, httpResponse);
        }
    }

    @GetMapping(BASE + "/product/{productId}/summary")
    public BaseRes summary(@PathVariable Long productId, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        try {
            return restSuccessHandle.handleSuccess(productReviewService.publicSummary(productId));
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, httpRequest, httpResponse);
        }
    }

    @GetMapping(BASE + "/my/orders")
    public BaseRes myOrders(@AuthenticationPrincipal SecurityUser principal,
                            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        try {
            return restSuccessHandle.handleSuccess(productReviewService.myReviewedOrders(requireUserId(principal)));
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, httpRequest, httpResponse);
        }
    }

    @GetMapping(BASE + "/order/{orderId}")
    public BaseRes byOrder(@AuthenticationPrincipal SecurityUser principal,
                           @PathVariable Long orderId,
                           HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        try {
            return restSuccessHandle.handleSuccess(productReviewService.byOrder(orderId, requireUserId(principal)));
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, httpRequest, httpResponse);
        }
    }

    @PostMapping(BASE + "/batch")
    public BaseRes createBatch(@AuthenticationPrincipal SecurityUser principal,
                               @RequestBody Map<String, Object> body,
                               HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        try {
            Long userId = requireUserId(principal);
            Long orderId = asLong(body.get("orderId"));
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = body.get("items") instanceof List<?> list
                    ? (List<Map<String, Object>>) list
                    : List.of();
            String authorName = body.get("authorName") == null ? principal.getPhone() : String.valueOf(body.get("authorName"));
            return restSuccessHandle.handleSuccess(productReviewService.createBatch(orderId, userId, authorName, items));
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, httpRequest, httpResponse);
        }
    }

    @PostMapping(BASE)
    public BaseRes create(@AuthenticationPrincipal SecurityUser principal,
                          @RequestBody Map<String, Object> body,
                          HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        try {
            Long userId = requireUserId(principal);
            boolean anonymous = isAnonymous(body.get("isAnonymous"));
            String authorName = anonymous
                    ? "Ẩn danh"
                    : (body.get("authorName") == null ? principal.getPhone() : String.valueOf(body.get("authorName")));
            @SuppressWarnings("unchecked")
            List<String> images = body.get("images") instanceof List<?> list ? (List<String>) list : List.of();
            return restSuccessHandle.handleSuccess(productReviewService.create(
                    asLong(body.get("productId")),
                    asLong(body.get("orderId")),
                    userId,
                    authorName,
                    asInt(body.get("rating")),
                    asText(body.get("headline"), body.get("title")),
                    asText(body.get("comment"), body.get("content")),
                    images));
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, httpRequest, httpResponse);
        }
    }

    @PutMapping(BASE + "/{reviewId}")
    public BaseRes update(@AuthenticationPrincipal SecurityUser principal,
                          @PathVariable Long reviewId,
                          @RequestBody Map<String, Object> body,
                          HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        try {
            Long userId = requireUserId(principal);
            Boolean anonymous = body.containsKey("isAnonymous") ? isAnonymous(body.get("isAnonymous")) : null;
            @SuppressWarnings("unchecked")
            List<String> images = body.containsKey("images") && body.get("images") instanceof List<?> list
                    ? (List<String>) list
                    : null;
            Integer rating = body.get("rating") == null ? null : asInt(body.get("rating"));
            String title = body.containsKey("headline") || body.containsKey("title")
                    ? asText(body.get("headline"), body.get("title"))
                    : null;
            String content = body.containsKey("comment") || body.containsKey("content")
                    ? asText(body.get("comment"), body.get("content"))
                    : null;
            String authorName = body.get("authorName") == null ? principal.getPhone() : String.valueOf(body.get("authorName"));
            return restSuccessHandle.handleSuccess(productReviewService.updateOwned(
                    reviewId, userId, rating, title, content, images, anonymous, authorName));
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, httpRequest, httpResponse);
        }
    }

    @DeleteMapping(BASE + "/{reviewId}")
    public BaseRes delete(@AuthenticationPrincipal SecurityUser principal,
                          @PathVariable Long reviewId,
                          HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        try {
            productReviewService.deleteOwned(reviewId, requireUserId(principal));
            return restSuccessHandle.handleSuccess(Map.of("deleted", true));
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, httpRequest, httpResponse);
        }
    }

    @PostMapping(BASE + "/{reviewId}/replies")
    public BaseRes customerReply(@AuthenticationPrincipal SecurityUser principal,
                                 @PathVariable Long reviewId,
                                 @RequestBody Map<String, Object> body,
                                 HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        try {
            Long userId = requireUserId(principal);
            String authorName = body.get("authorName") == null ? principal.getPhone() : String.valueOf(body.get("authorName"));
            String message = body.get("message") == null ? String.valueOf(body.get("reply")) : String.valueOf(body.get("message"));
            return restSuccessHandle.handleSuccess(productReviewService.customerReply(reviewId, userId, authorName, message));
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, httpRequest, httpResponse);
        }
    }

    @PutMapping(BASE + "/{reviewId}/replies/{replyId}")
    public BaseRes updateReply(@AuthenticationPrincipal SecurityUser principal,
                               @PathVariable Long reviewId,
                               @PathVariable Long replyId,
                               @RequestBody Map<String, Object> body,
                               HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        try {
            String message = body.get("message") == null ? String.valueOf(body.get("reply")) : String.valueOf(body.get("message"));
            return restSuccessHandle.handleSuccess(
                    productReviewService.updateOwnedReply(reviewId, replyId, requireUserId(principal), message));
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, httpRequest, httpResponse);
        }
    }

    @DeleteMapping(BASE + "/{reviewId}/replies/{replyId}")
    public BaseRes deleteReply(@AuthenticationPrincipal SecurityUser principal,
                               @PathVariable Long reviewId,
                               @PathVariable Long replyId,
                               HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        try {
            productReviewService.deleteOwnedReply(reviewId, replyId, requireUserId(principal));
            return restSuccessHandle.handleSuccess(Map.of("deleted", true));
        } catch (Exception ex) {
            return restErrorHandle.handleException(ex, httpRequest, httpResponse);
        }
    }

    private static Long requireUserId(SecurityUser principal) {
        if (principal == null || principal.getId() == null) {
            throw BusinessException.unauthorized(ErrorCode.UNAUTHORIZED, "Cần đăng nhập để đánh giá");
        }
        return principal.getId();
    }

    private static boolean isAnonymous(Object value) {
        return Boolean.TRUE.equals(value) || "true".equalsIgnoreCase(String.valueOf(value));
    }

    private static Long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            return null;
        }
        String raw = String.valueOf(value).trim();
        return raw.isEmpty() ? null : Long.parseLong(raw);
    }

    private static int asInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value == null) {
            return 0;
        }
        return Integer.parseInt(String.valueOf(value).trim());
    }

    private static String asText(Object primary, Object fallback) {
        Object value = primary != null ? primary : fallback;
        return value == null ? "" : String.valueOf(value);
    }
}
