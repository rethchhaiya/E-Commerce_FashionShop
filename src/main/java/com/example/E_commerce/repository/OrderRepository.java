package com.example.E_commerce.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.E_commerce.models.Order;

public interface OrderRepository extends JpaRepository<Order, Long>{

    @Override
    @EntityGraph(attributePaths = "customer")
    List<Order> findAll();

    @EntityGraph(attributePaths = "customer")
    List<Order> findByCustomer_Id(Long customerId);

    @Override
    @EntityGraph(attributePaths = "customer")
    Optional<Order> findById(Long id);
}
