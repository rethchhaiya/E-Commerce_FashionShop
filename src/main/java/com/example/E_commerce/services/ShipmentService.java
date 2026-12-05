package com.example.E_commerce.services;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.E_commerce.dto.requests.ShipmentRequest;
import com.example.E_commerce.dto.requests.ShipmentStatusRequest;
import com.example.E_commerce.dto.responses.ShipmentResponse;
import com.example.E_commerce.exception.InvalidShipmentStatusException;
import com.example.E_commerce.exception.ResourceNotFoundException;
import com.example.E_commerce.mappers.ShipmentMapper;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.Order;
import com.example.E_commerce.models.OrderStatus;
import com.example.E_commerce.models.Shipment;
import com.example.E_commerce.models.ShipmentStatus;
import com.example.E_commerce.repository.OrderRepository;
import com.example.E_commerce.repository.ShipmentRepository;
import com.example.E_commerce.security.CurrentUserService;

import jakarta.transaction.Transactional;

@Service
public class ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final OrderRepository orderRepository;
    private final ShipmentMapper shipmentMapper;
    private final CurrentUserService currentUserService;

    public ShipmentService(ShipmentRepository shipmentRepository, OrderRepository orderRepository, ShipmentMapper shipmentMapper, CurrentUserService currentUserService){
        this.shipmentRepository = shipmentRepository;
        this.orderRepository = orderRepository;
        this.shipmentMapper = shipmentMapper;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public ShipmentResponse create(ShipmentRequest request){
        requireAdmin();
        Order order = getAccessibleOrder(request.getOrderId());

        Shipment shipment = new Shipment();
        shipment.setOrder(order);
        copyRequest(shipment, request);
        shipment.setStatus(ShipmentStatus.pending);

        Shipment saved = shipmentRepository.save(shipment);

        return shipmentMapper.toResponse(saved);
    }

    public List<ShipmentResponse> getAll(Long orderId){
        Customer current = currentUserService.getCurrentCustomer();

        if(orderId != null){
            getAccessibleOrder(orderId);
            return shipmentRepository.findByOrder_Id(orderId).stream()
                                      .map(shipmentMapper::toResponse).collect(Collectors.toList());
        }

        if(currentUserService.isAdmin(current)){
            return shipmentRepository.findAll().stream()
                                      .map(shipmentMapper::toResponse).collect(Collectors.toList());
        }

        List<Long> orderIds = orderRepository.findByCustomer_Id(current.getId()).stream()
                                             .map(Order::getId).collect(Collectors.toList());

        if(orderIds.isEmpty()){
            return List.of();
        }

        return shipmentRepository.findByOrder_IdIn(orderIds).stream()
                                  .map(shipmentMapper::toResponse).collect(Collectors.toList());
    }

    public ShipmentResponse getById(Long id){
        return shipmentMapper.toResponse(getAccessibleShipment(id));
    }

    @Transactional
    public ShipmentResponse update(Long id, ShipmentRequest request){
        requireAdmin();
        Shipment shipment = getAccessibleShipment(id);
        Order order = getAccessibleOrder(request.getOrderId());

        shipment.setOrder(order);
        copyRequest(shipment, request);

        Shipment saved = shipmentRepository.save(shipment);

        return shipmentMapper.toResponse(saved);
    }

    @Transactional
    public void delete(Long id){
        requireAdmin();
        shipmentRepository.delete(getAccessibleShipment(id));
    }

    @Transactional
    public ShipmentResponse updateStatus(Long id, ShipmentStatusRequest request){
        Shipment shipment = getAccessibleShipment(id);
        Order order = getAccessibleOrderForUpdate(shipment.getOrder().getId());
        ShipmentStatus current = shipment.getStatus();
        ShipmentStatus next = request.getStatus();

        if(!isValidTransition(current, next)){
            throw new InvalidShipmentStatusException("Cannot change shipment status from " + current + " to " + next);
        }

        if(current != next){
            if(next == ShipmentStatus.shipped && order.getStatus() != OrderStatus.paid){
                throw new InvalidShipmentStatusException("Cannot mark shipment as shipped unless the order is paid; order status is " + order.getStatus());
            }
            if(next == ShipmentStatus.delivered && order.getStatus() != OrderStatus.shipped){
                throw new InvalidShipmentStatusException("Cannot mark shipment as delivered unless the order is shipped; order status is " + order.getStatus());
            }
        }

        if(next == ShipmentStatus.shipped && current != ShipmentStatus.shipped){
            if(shipment.getShippedAt() == null){
                shipment.setShippedAt(LocalDateTime.now());
            }
        } else if(next == ShipmentStatus.delivered && current != ShipmentStatus.delivered){
            if(shipment.getShippedAt() == null){
                shipment.setShippedAt(LocalDateTime.now());
            }
            if(shipment.getDeliveredAt() == null){
                shipment.setDeliveredAt(LocalDateTime.now());
            }
        }

        syncOrderStatus(order, next);

        shipment.setStatus(next);
        Shipment saved = shipmentRepository.save(shipment);

        return shipmentMapper.toResponse(saved);
    }

    private void syncOrderStatus(Order order, ShipmentStatus status){
        OrderStatus current = order.getStatus();

        OrderStatus next = switch(status){
            case shipped -> current == OrderStatus.paid ? OrderStatus.shipped : null;
            case delivered -> current == OrderStatus.shipped ? OrderStatus.delivered : null;
            case pending, in_transit, returned -> null;
        };

        if(next != null){
            order.setStatus(next);
            order.setUpdatedAt(LocalDateTime.now());
            orderRepository.save(order);
        }
    }

    private boolean isValidTransition(ShipmentStatus current, ShipmentStatus next){
        if(current == next){
            return true;
        }

        return switch(current){
            case pending -> next == ShipmentStatus.shipped;
            case shipped -> next == ShipmentStatus.in_transit || next == ShipmentStatus.delivered || next == ShipmentStatus.returned;
            case in_transit -> next == ShipmentStatus.delivered || next == ShipmentStatus.returned;
            case delivered -> next == ShipmentStatus.returned;
            case returned -> false;
        };
    }

    private void copyRequest(Shipment shipment, ShipmentRequest request){
        shipment.setCarrier(request.getCarrier());
        shipment.setTrackingNumber(request.getTrackingNumber());
    }

    private void requireAdmin(){
        Customer current = currentUserService.getCurrentCustomer();

        if(!currentUserService.isAdmin(current)){
            throw new AccessDeniedException("Only administrators can manage shipments");
        }
    }

    private Order getAccessibleOrder(Long orderId){
        Order order = orderRepository.findById(orderId)
                                     .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));

        Customer current = currentUserService.getCurrentCustomer();

        if(!currentUserService.isAdmin(current) && !current.getId().equals(order.getCustomer().getId())){
            throw new ResourceNotFoundException("Order not found with id: " + orderId);
        }

        return order;
    }

    private Order getAccessibleOrderForUpdate(Long orderId){
        Order order = orderRepository.findByIdForUpdate(orderId)
                                     .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));

        Customer current = currentUserService.getCurrentCustomer();

        if(!currentUserService.isAdmin(current) && !current.getId().equals(order.getCustomer().getId())){
            throw new ResourceNotFoundException("Order not found with id: " + orderId);
        }

        return order;
    }

    private Shipment getAccessibleShipment(Long id){
        Shipment shipment = shipmentRepository.findById(id)
                                              .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with id: " + id));

        getAccessibleOrder(shipment.getOrder().getId());

        return shipment;
    }
}
