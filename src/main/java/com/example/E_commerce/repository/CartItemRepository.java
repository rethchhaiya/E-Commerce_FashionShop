package com.example.E_commerce.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.E_commerce.models.CartItem;

public interface CartItemRepository extends JpaRepository<CartItem, Long>{
    List<CartItem> findByCart_Id(Long cartId);

    List<CartItem> findByCart_IdIn(List<Long> cartIds);

    Optional<CartItem> findByCart_IdAndVariantId(Long cartId, Long variantId);

    boolean existsByCart_IdAndVariantId(Long cartId, Long variantId);
}
