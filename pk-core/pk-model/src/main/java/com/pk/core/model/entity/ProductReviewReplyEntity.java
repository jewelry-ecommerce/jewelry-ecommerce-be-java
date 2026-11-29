package com.pk.core.model.entity;

import com.pk.core.common.entity.UpdateEntity;
import com.pk.core.model.constant.TableConstant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import vn.com.unit.miragesql.miragesql.annotation.Column;
import vn.com.unit.miragesql.miragesql.annotation.PrimaryKey;
import vn.com.unit.miragesql.miragesql.annotation.PrimaryKey.GenerationType;
import vn.com.unit.miragesql.miragesql.annotation.Table;

/** Một tin trong thread reply của đánh giá (CUSTOMER hoặc ADMIN). */
@Getter
@Setter
@NoArgsConstructor
@Table(name = TableConstant.PRODUCT_REVIEW_REPLIES)
public class ProductReviewReplyEntity extends UpdateEntity {

    public static final String AUTHOR_CUSTOMER = "CUSTOMER";
    public static final String AUTHOR_ADMIN = "ADMIN";

    @Id
    @PrimaryKey(generationType = GenerationType.SEQUENCE, generator = "product_review_replies_id_seq")
    @Column(name = "id")
    private Long id;

    @Column(name = "review_id")
    private Long reviewId;

    @Column(name = "author_type")
    private String authorType;

    @Column(name = "author_user_id")
    private Long authorUserId;

    @Column(name = "author_name")
    private String authorName = "";

    @Column(name = "message")
    private String message = "";
}
