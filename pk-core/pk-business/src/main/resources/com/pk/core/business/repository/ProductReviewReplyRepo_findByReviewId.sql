SELECT *
FROM product_review_replies
WHERE review_id = /*reviewId*/1
ORDER BY created_date ASC, id ASC
