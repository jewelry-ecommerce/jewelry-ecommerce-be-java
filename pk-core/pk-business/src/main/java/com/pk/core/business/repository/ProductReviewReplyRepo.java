package com.pk.core.business.repository;

import com.pk.core.model.entity.ProductReviewReplyEntity;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductReviewReplyRepo extends PkRepo<ProductReviewReplyEntity, Long> {

    List<ProductReviewReplyEntity> findByReviewId(@Param("reviewId") Long reviewId);
}
