package com.example.E_commerce.services;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.E_commerce.dto.requests.ReviewRequest;
import com.example.E_commerce.dto.responses.ReviewResponse;
import com.example.E_commerce.exception.DuplicateResourceException;
import com.example.E_commerce.exception.InvalidReviewException;
import com.example.E_commerce.exception.ResourceNotFoundException;
import com.example.E_commerce.mappers.ReviewMapper;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.Review;
import com.example.E_commerce.repository.ProductRepository;
import com.example.E_commerce.repository.ReviewRepository;
import com.example.E_commerce.security.CurrentUserService;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final ReviewMapper reviewMapper;
    private final CurrentUserService currentUserService;

    public ReviewService(ReviewRepository reviewRepository, ProductRepository productRepository, ReviewMapper reviewMapper, CurrentUserService currentUserService) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
        this.reviewMapper = reviewMapper;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public ReviewResponse create(ReviewRequest request) {
        Customer current = currentUserService.getCurrentCustomer();

        if (!productRepository.existsById(request.getProductId())) {
            throw new ResourceNotFoundException("Product not found with id: " + request.getProductId());
        }

        if (reviewRepository.existsByProductIdAndCustomerId(request.getProductId(), current.getId())) {
            throw new DuplicateResourceException("You have already reviewed this product");
        }

        Review review = new Review();
        review.setProductId(request.getProductId());
        review.setCustomerId(current.getId());
        review.setRating(request.getRating());
        review.setComment(request.getComment());
        review.setCreatedAt(LocalDateTime.now());

        return reviewMapper.toResponse(reviewRepository.save(review));
    }

    public List<ReviewResponse> getByProductId(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product not found with id: " + productId);
        }

        return reviewRepository.findByProductIdOrderByCreatedAtDesc(productId)
                               .stream()
                               .map(reviewMapper::toResponse)
                               .collect(Collectors.toList());
    }

    public ReviewResponse getById(Long id) {
        return reviewMapper.toResponse(getEntity(id));
    }

    @Transactional
    public ReviewResponse update(Long id, ReviewRequest request) {
        Review review = getEntity(id);
        Customer current = currentUserService.getCurrentCustomer();
        requireOwnerOrAdmin(current, review);

        if (!review.getProductId().equals(request.getProductId())) {
            throw new InvalidReviewException("productId cannot be changed");
        }

        review.setRating(request.getRating());
        review.setComment(request.getComment());

        return reviewMapper.toResponse(reviewRepository.save(review));
    }

    @Transactional
    public void delete(Long id) {
        Review review = getEntity(id);
        Customer current = currentUserService.getCurrentCustomer();
        requireOwnerOrAdmin(current, review);
        reviewRepository.delete(review);
    }

    private Review getEntity(Long id) {
        return reviewRepository.findById(id)
                               .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + id));
    }

    private void requireOwnerOrAdmin(Customer current, Review review) {
        if (!currentUserService.isAdmin(current) && !current.getId().equals(review.getCustomerId())) {
            throw new AccessDeniedException("You can only manage your own reviews");
        }
    }
}
