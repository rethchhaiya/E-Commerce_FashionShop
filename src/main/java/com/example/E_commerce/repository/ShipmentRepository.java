package com.example.E_commerce.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.E_commerce.models.Shipment;

public interface ShipmentRepository extends JpaRepository<Shipment, Long>{

    @Override
    @EntityGraph(attributePaths = "order")
    List<Shipment> findAll();

    @EntityGraph(attributePaths = "order")
    List<Shipment> findByOrder_Id(Long orderId);

    boolean existsByOrder_Id(Long orderId);

    @EntityGraph(attributePaths = "order")
    List<Shipment> findByOrder_IdIn(List<Long> orderIds);

    @Override
    @EntityGraph(attributePaths = "order")
    Optional<Shipment> findById(Long id);
}
