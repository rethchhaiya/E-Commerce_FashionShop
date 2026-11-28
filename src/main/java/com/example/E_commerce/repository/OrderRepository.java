package com.example.E_commerce.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);
}
