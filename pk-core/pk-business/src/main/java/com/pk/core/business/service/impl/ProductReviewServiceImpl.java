package com.pk.core.business.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pk.core.business.repository.OrderRepo;
import com.pk.core.business.repository.ProductReviewReplyRepo;
import com.pk.core.business.repository.ProductReviewRepo;
import com.pk.core.business.service.ProductReviewService;
import com.pk.core.common.exception.BusinessException;
import com.pk.core.common.exception.ErrorCode;
import com.pk.core.common.exception.ResourceNotFoundException;
import com.pk.core.model.entity.OrderEntity;
import com.pk.core.model.entity.ProductReviewEntity;
import com.pk.core.model.entity.ProductReviewReplyEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductReviewServiceImpl implements ProductReviewService {

    private final ProductReviewRepo reviews;
    private final ProductReviewReplyRepo replyRepo;
    private final OrderRepo orders;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    @Override
    public List<Map<String, Object>> adminList(String status) {
        String filter = status == null || status.isBlank() || "ALL".equalsIgnoreCase(status) ? null : status.trim().toUpperCase();
        List<ProductReviewEntity> rows = filter == null
                ? new ArrayList<>(reviews.findAll(Sort.unsorted()))
                : reviews.findByStatus(filter);
        if (filter == null) {
            rows.sort((a, b) -> Long.compare(nullSafeId(b), nullSafeId(a)));
        }
        return rows.stream().map(this::toAdminMap).collect(Collectors.toList());
    }

    @Transactional
    @Override
    public Map<String, Object> adminApprove(Long id, String reply) {
        ProductReviewEntity r = require(id);
        r.setStatus(ProductReviewEntity.APPROVED);
        if (reply != null && !reply.isBlank()) {
            appendReply(r.getId(), ProductReviewReplyEntity.AUTHOR_ADMIN, null, "Cửa hàng", reply.trim());
        }
        r.setRejectedReason(null);
        r.touch();
        reviews.update(r);
        return toAdminMap(r);
    }

    @Transactional
    @Override
    public Map<String, Object> adminReject(Long id, String reason) {
        ProductReviewEntity r = require(id);
        r.setStatus(ProductReviewEntity.REJECTED);
        r.setRejectedReason(reason == null || reason.isBlank() ? "Không đạt yêu cầu hiển thị" : reason.trim());
        r.touch();
        reviews.update(r);
        return toAdminMap(r);
    }

    @Transactional
    @Override
    public Map<String, Object> adminReply(Long id, String reply) {
        ProductReviewEntity r = require(id);
        String message = requireMessage(reply);
        appendReply(r.getId(), ProductReviewReplyEntity.AUTHOR_ADMIN, null, "Cửa hàng", message);
        r.setAdminReply(message);
        r.touch();
        reviews.update(r);
        return toAdminMap(r);
    }

    @Transactional(readOnly = true)
    @Override
    public List<Map<String, Object>> publicByProduct(Long productId) {
        return reviews.findByProductId(productId).stream()
                .filter(r -> ProductReviewEntity.APPROVED.equals(r.getStatus()))
                .map(this::toPublicMap)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    @Override
    public Map<String, Object> publicSummary(Long productId) {
        List<ProductReviewEntity> approved = reviews.findByProductId(productId).stream()
                .filter(r -> ProductReviewEntity.APPROVED.equals(r.getStatus()))
                .toList();
        double avg = approved.isEmpty() ? 0d : approved.stream().mapToInt(ProductReviewEntity::getRating).average().orElse(0d);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("productId", String.valueOf(productId));
        out.put("averageRating", Math.round(avg * 10d) / 10d);
        out.put("totalReviews", approved.size());
        return out;
    }

    @Transactional
    @Override
    public Map<String, Object> create(Long productId, Long orderId, Long userId, String authorName,
                                      int rating, String title, String content, List<String> images) {
        requireDeliveredOwnedOrder(orderId, userId);
        requireValidCreateInput(productId, rating);
        rejectDuplicate(orderId, productId);
        ProductReviewEntity r = new ProductReviewEntity();
        r.setProductId(productId);
        r.setOrderId(orderId);
        r.setUserId(userId);
        r.setAuthorName(resolveAuthorName(authorName));
        r.setRating(rating);
        r.setTitle(blankToEmpty(title));
        r.setContent(blankToEmpty(content));
        r.setImagesJson(writeImages(images));
        r.setStatus(ProductReviewEntity.APPROVED);
        reviews.create(r);
        return toAdminMap(r);
    }

    @Transactional
    @Override
    public List<Map<String, Object>> createBatch(Long orderId, Long userId, String defaultAuthorName,
                                                 List<Map<String, Object>> items) {
        if (items == null || items.isEmpty()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_FAILED, "items không được trống");
        }
        return items.stream()
                .map(item -> create(
                        asLong(item.get("productId")),
                        orderId,
                        userId,
                        resolveBatchAuthor(item, defaultAuthorName),
                        asInt(item.get("rating")),
                        asText(item.get("headline"), item.get("title")),
                        asText(item.get("comment"), item.get("content")),
                        asImages(item.get("images"))))
                .toList();
    }

    @Transactional
    @Override
    public Map<String, Object> updateOwned(Long reviewId, Long userId, Integer rating, String title,
                                           String content, List<String> images, Boolean anonymous, String authorName) {
        ProductReviewEntity r = requireOwnedReview(reviewId, userId);
        if (rating != null) {
            requireValidCreateInput(r.getProductId(), rating);
            r.setRating(rating);
        }
        if (title != null) {
            r.setTitle(title.trim());
        }
        if (content != null) {
            r.setContent(content.trim());
        }
        if (images != null) {
            r.setImagesJson(writeImages(images));
        }
        if (Boolean.TRUE.equals(anonymous)) {
            r.setAuthorName("Ẩn danh");
        } else if (Boolean.FALSE.equals(anonymous)) {
            r.setAuthorName(resolveAuthorName(authorName));
        }
        r.touch();
        reviews.update(r);
        return toAdminMap(r);
    }

    @Transactional
    @Override
    public void deleteOwned(Long reviewId, Long userId) {
        ProductReviewEntity r = requireOwnedReview(reviewId, userId);
        deleteRepliesOf(r.getId());
        reviews.delete(r);
    }

    @Transactional
    @Override
    public Map<String, Object> customerReply(Long reviewId, Long userId, String authorName, String message) {
        ProductReviewEntity r = requireOwnedReview(reviewId, userId);
        assertCustomerCanReply(r.getId());
        appendReply(r.getId(), ProductReviewReplyEntity.AUTHOR_CUSTOMER, userId, resolveAuthorName(authorName), requireMessage(message));
        r.touch();
        reviews.update(r);
        return toAdminMap(r);
    }

    @Transactional
    @Override
    public Map<String, Object> updateOwnedReply(Long reviewId, Long replyId, Long userId, String message) {
        requireOwnedReview(reviewId, userId);
        ProductReviewReplyEntity reply = requireOwnedCustomerReply(reviewId, replyId, userId);
        reply.setMessage(requireMessage(message));
        reply.touch();
        replyRepo.update(reply);
        return toAdminMap(require(reviewId));
    }

    @Transactional
    @Override
    public void deleteOwnedReply(Long reviewId, Long replyId, Long userId) {
        requireOwnedReview(reviewId, userId);
        ProductReviewReplyEntity reply = requireOwnedCustomerReply(reviewId, replyId, userId);
        replyRepo.delete(reply);
    }

    @Transactional(readOnly = true)
    @Override
    public List<Map<String, Object>> myReviewedOrders(Long userId) {
        if (userId == null) {
            return List.of();
        }
        Set<Long> orderIds = new LinkedHashSet<>();
        for (ProductReviewEntity review : reviews.findByUserId(userId)) {
            if (review.getOrderId() != null) {
                orderIds.add(review.getOrderId());
            }
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Long orderId : orderIds) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("orderId", String.valueOf(orderId));
            out.add(row);
        }
        return out;
    }

    @Transactional(readOnly = true)
    @Override
    public Map<String, Object> byOrder(Long orderId, Long userId) {
        requireOwnedOrder(orderId, userId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("orderId", String.valueOf(orderId));
        out.put("reviews", reviews.findByOrderId(orderId).stream().map(this::toOrderReviewMap).toList());
        return out;
    }

    private void assertCustomerCanReply(Long reviewId) {
        List<ProductReviewReplyEntity> thread = replyRepo.findByReviewId(reviewId);
        if (thread.isEmpty()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_FAILED,
                    "Chỉ được phản hồi sau khi cửa hàng trả lời");
        }
        ProductReviewReplyEntity last = thread.get(thread.size() - 1);
        if (!ProductReviewReplyEntity.AUTHOR_ADMIN.equals(last.getAuthorType())) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_FAILED,
                    "Đã phản hồi rồi. Chờ cửa hàng trả lời tiếp mới được gửi tiếp");
        }
    }

    private void appendReply(Long reviewId, String authorType, Long authorUserId, String authorName, String message) {
        ProductReviewReplyEntity reply = new ProductReviewReplyEntity();
        reply.setReviewId(reviewId);
        reply.setAuthorType(authorType);
        reply.setAuthorUserId(authorUserId);
        reply.setAuthorName(authorName == null || authorName.isBlank() ? "Khách" : authorName.trim());
        reply.setMessage(message);
        replyRepo.create(reply);
    }

    private void deleteRepliesOf(Long reviewId) {
        for (ProductReviewReplyEntity reply : replyRepo.findByReviewId(reviewId)) {
            replyRepo.delete(reply);
        }
    }

    private void requireValidCreateInput(Long productId, int rating) {
        if (productId == null || productId < 1) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_FAILED, "productId không hợp lệ");
        }
        if (rating < 1 || rating > 5) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_FAILED, "rating phải từ 1 đến 5");
        }
    }

    private void requireDeliveredOwnedOrder(Long orderId, Long userId) {
        OrderEntity order = requireOwnedOrder(orderId, userId);
        if (!OrderEntity.DELIVERED.equals(order.getStatus())) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_FAILED, "Chỉ đánh giá đơn đã giao thành công");
        }
    }

    private OrderEntity requireOwnedOrder(Long orderId, Long userId) {
        if (orderId == null || orderId < 1) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_FAILED, "orderId không hợp lệ");
        }
        if (userId == null) {
            throw BusinessException.unauthorized(ErrorCode.UNAUTHORIZED, "Cần đăng nhập để đánh giá");
        }
        OrderEntity order = orders.findOne(orderId);
        if (order == null) {
            throw new ResourceNotFoundException("Đơn hàng", "Order", orderId);
        }
        if (order.getUserId() == null || !order.getUserId().equals(userId)) {
            throw BusinessException.forbidden(ErrorCode.FORBIDDEN, "Không phải đơn của bạn");
        }
        return order;
    }

    private ProductReviewEntity requireOwnedReview(Long reviewId, Long userId) {
        ProductReviewEntity r = require(reviewId);
        if (userId == null || r.getUserId() == null || !r.getUserId().equals(userId)) {
            throw BusinessException.forbidden(ErrorCode.FORBIDDEN, "Không phải đánh giá của bạn");
        }
        return r;
    }

    private ProductReviewReplyEntity requireOwnedCustomerReply(Long reviewId, Long replyId, Long userId) {
        ProductReviewReplyEntity reply = replyRepo.findOne(replyId);
        if (reply == null || !reviewId.equals(reply.getReviewId())) {
            throw new ResourceNotFoundException("Phản hồi", "ProductReviewReply", replyId);
        }
        if (!ProductReviewReplyEntity.AUTHOR_CUSTOMER.equals(reply.getAuthorType())
                || reply.getAuthorUserId() == null
                || !reply.getAuthorUserId().equals(userId)) {
            throw BusinessException.forbidden(ErrorCode.FORBIDDEN, "Không phải phản hồi của bạn");
        }
        return reply;
    }

    private void rejectDuplicate(Long orderId, Long productId) {
        boolean exists = reviews.findByOrderId(orderId).stream()
                .anyMatch(r -> productId.equals(r.getProductId()));
        if (exists) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_FAILED, "Sản phẩm này đã được đánh giá cho đơn");
        }
    }

    private ProductReviewEntity require(Long id) {
        ProductReviewEntity r = reviews.findOne(id);
        if (r == null) {
            throw new ResourceNotFoundException("Đánh giá", "ProductReview", id);
        }
        return r;
    }

    private String requireMessage(String reply) {
        if (reply == null || reply.isBlank()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_FAILED, "Nội dung phản hồi không được trống");
        }
        return reply.trim();
    }

    private Map<String, Object> toAdminMap(ProductReviewEntity r) {
        Map<String, Object> m = toPublicMap(r);
        m.put("status", r.getStatus());
        m.put("rejectedReason", r.getRejectedReason());
        m.put("orderId", r.getOrderId() == null ? null : String.valueOf(r.getOrderId()));
        m.put("userId", r.getUserId() == null ? null : String.valueOf(r.getUserId()));
        m.put("canCustomerReply", canCustomerReply(r.getId()));
        return m;
    }

    private Map<String, Object> toOrderReviewMap(ProductReviewEntity r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", String.valueOf(r.getId()));
        m.put("productId", String.valueOf(r.getProductId()));
        m.put("orderId", r.getOrderId() == null ? null : String.valueOf(r.getOrderId()));
        m.put("rating", r.getRating());
        m.put("headline", r.getTitle());
        m.put("comment", r.getContent());
        m.put("images", readImages(r.getImagesJson()));
        m.put("isAnonymous", isAnonymous(r.getAuthorName()));
        m.put("status", r.getStatus());
        m.put("createdAt", r.getCreatedDate());
        m.put("updatedAt", r.getUpdatedDate());
        m.put("replies", loadReplyMaps(r.getId()));
        m.put("canCustomerReply", canCustomerReply(r.getId()));
        return m;
    }

    private Map<String, Object> toPublicMap(ProductReviewEntity r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", String.valueOf(r.getId()));
        m.put("productId", String.valueOf(r.getProductId()));
        m.put("authorName", r.getAuthorName());
        m.put("rating", r.getRating());
        m.put("title", r.getTitle());
        m.put("content", r.getContent());
        m.put("headline", r.getTitle());
        m.put("comment", r.getContent());
        m.put("images", readImages(r.getImagesJson()));
        m.put("isAnonymous", isAnonymous(r.getAuthorName()));
        List<Map<String, Object>> replies = loadReplyMaps(r.getId());
        m.put("replies", replies);
        m.put("adminReply", lastAdminMessage(replies, r.getAdminReply()));
        m.put("createdAt", r.getCreatedDate());
        return m;
    }

    private List<Map<String, Object>> loadReplyMaps(Long reviewId) {
        return replyRepo.findByReviewId(reviewId).stream().map(this::toReplyMap).toList();
    }

    private Map<String, Object> toReplyMap(ProductReviewReplyEntity reply) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", String.valueOf(reply.getId()));
        m.put("reviewId", String.valueOf(reply.getReviewId()));
        m.put("authorType", reply.getAuthorType());
        m.put("authorUserId", reply.getAuthorUserId() == null ? null : String.valueOf(reply.getAuthorUserId()));
        m.put("authorName", reply.getAuthorName());
        m.put("message", reply.getMessage());
        m.put("createdAt", reply.getCreatedDate());
        m.put("updatedAt", reply.getUpdatedDate());
        m.put("createdByUser", Map.of(
                "id", reply.getAuthorUserId() == null ? "shop" : String.valueOf(reply.getAuthorUserId()),
                "displayName", reply.getAuthorName() == null ? "" : reply.getAuthorName()));
        return m;
    }

    private boolean canCustomerReply(Long reviewId) {
        List<ProductReviewReplyEntity> thread = replyRepo.findByReviewId(reviewId);
        if (thread.isEmpty()) {
            return false;
        }
        return ProductReviewReplyEntity.AUTHOR_ADMIN.equals(thread.get(thread.size() - 1).getAuthorType());
    }

    private static String lastAdminMessage(List<Map<String, Object>> replies, String legacy) {
        for (int i = replies.size() - 1; i >= 0; i--) {
            if (ProductReviewReplyEntity.AUTHOR_ADMIN.equals(replies.get(i).get("authorType"))) {
                return String.valueOf(replies.get(i).get("message"));
            }
        }
        return legacy;
    }

    private String resolveAuthorName(String authorName) {
        return authorName == null || authorName.isBlank() ? "Khách" : authorName.trim();
    }

    private String resolveBatchAuthor(Map<String, Object> item, String defaultAuthorName) {
        if (Boolean.TRUE.equals(item.get("isAnonymous")) || "true".equalsIgnoreCase(String.valueOf(item.get("isAnonymous")))) {
            return "Ẩn danh";
        }
        return resolveAuthorName(defaultAuthorName);
    }

    private static boolean isAnonymous(String authorName) {
        return "Ẩn danh".equalsIgnoreCase(authorName);
    }

    private static String blankToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private static long nullSafeId(ProductReviewEntity r) {
        return r.getId() == null ? 0L : r.getId();
    }

    private String writeImages(List<String> images) {
        try {
            return objectMapper.writeValueAsString(images == null ? List.of() : images);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private List<String> readImages(String json) {
        try {
            if (json == null || json.isBlank()) {
                return new ArrayList<>();
            }
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception ex) {
            return new ArrayList<>();
        }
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

    @SuppressWarnings("unchecked")
    private static List<String> asImages(Object value) {
        if (value instanceof List<?> list) {
            return (List<String>) list;
        }
        return List.of();
    }
}
