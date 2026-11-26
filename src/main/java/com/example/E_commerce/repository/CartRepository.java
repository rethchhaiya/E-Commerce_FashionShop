package com.example.E_commerce.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.E_commerce.models.Cart;

public interface CartRepository extends JpaRepository<Cart, Long>{

    @Override
    @EntityGraph(attributePaths = "customer")
    List<Cart> findAll();

    @EntityGraph(attributePaths = "customer")
    List<Cart> findByCustomer_Id(Long customerId);

    @Override
    @EntityGraph(attributePaths = "customer")
    Optional<Cart> findById(Long id);
}
