package com.pk.core.business.service;

import java.util.List;
import java.util.Map;

/** Đánh giá: khách đã mua tạo/sửa/xóa; thread reply xen kẽ; admin xem/reply. */
public interface ProductReviewService {

    List<Map<String, Object>> adminList(String status);

    Map<String, Object> adminApprove(Long id, String reply);

    Map<String, Object> adminReject(Long id, String reason);

    Map<String, Object> adminReply(Long id, String reply);

    List<Map<String, Object>> publicByProduct(Long productId);

    Map<String, Object> publicSummary(Long productId);

    Map<String, Object> create(Long productId, Long orderId, Long userId, String authorName,
                              int rating, String title, String content, List<String> images);

    List<Map<String, Object>> createBatch(Long orderId, Long userId, String defaultAuthorName,
                                          List<Map<String, Object>> items);

    Map<String, Object> updateOwned(Long reviewId, Long userId, Integer rating, String title,
                                    String content, List<String> images, Boolean anonymous, String authorName);

    void deleteOwned(Long reviewId, Long userId);

    Map<String, Object> customerReply(Long reviewId, Long userId, String authorName, String message);

    Map<String, Object> updateOwnedReply(Long reviewId, Long replyId, Long userId, String message);

    void deleteOwnedReply(Long reviewId, Long replyId, Long userId);

    List<Map<String, Object>> myReviewedOrders(Long userId);

    Map<String, Object> byOrder(Long orderId, Long userId);
}
