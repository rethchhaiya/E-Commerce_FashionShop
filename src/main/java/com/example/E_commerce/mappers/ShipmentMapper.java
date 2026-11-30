package com.example.E_commerce.mappers;

import org.springframework.stereotype.Component;

import com.example.E_commerce.dto.responses.ShipmentResponse;
import com.example.E_commerce.models.Order;
import com.example.E_commerce.models.Shipment;

@Component
public class ShipmentMapper {

    public ShipmentResponse toResponse(Shipment shipment){
        Order order = shipment.getOrder();

        return new ShipmentResponse(
            shipment.getId(),
            order == null ? null : order.getId(),
            shipment.getCarrier(),
            shipment.getTrackingNumber(),
            shipment.getStatus(),
            shipment.getShippedAt(),
            shipment.getDeliveredAt()
        );
    }
}
