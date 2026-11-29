package com.example.E_commerce.mappers;

import org.springframework.stereotype.Component;

import com.example.E_commerce.dto.responses.ReviewResponse;
import com.example.E_commerce.models.Review;

@Component
public class ReviewMapper {

    public ReviewResponse toResponse(Review review) {
        return new ReviewResponse(
            review.getId(),
            review.getProductId(),
            review.getCustomerId(),
            review.getRating(),
            review.getComment(),
            review.getCreatedAt()
        );
    }
}
