package com.example.E_commerce.services;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.E_commerce.dto.requests.OrderRequest;
import com.example.E_commerce.dto.responses.OrderResponse;
import com.example.E_commerce.exception.InvalidDiscountException;
import com.example.E_commerce.exception.ResourceNotFoundException;
import com.example.E_commerce.mappers.OrderMapper;
import com.example.E_commerce.models.Address;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.Order;
import com.example.E_commerce.models.OrderStatus;
import com.example.E_commerce.repository.AddressRepository;
import com.example.E_commerce.repository.CustomerRepository;
import com.example.E_commerce.repository.OrderRepository;
import com.example.E_commerce.security.CurrentUserService;

import jakarta.transaction.Transactional;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final AddressRepository addressRepository;
    private final OrderMapper orderMapper;
    private final CurrentUserService currentUserService;

    public OrderService(OrderRepository orderRepository, CustomerRepository customerRepository, AddressRepository addressRepository, OrderMapper orderMapper, CurrentUserService currentUserService){
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.addressRepository = addressRepository;
        this.orderMapper = orderMapper;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public OrderResponse create(OrderRequest request){
        Customer current = currentUserService.getCurrentCustomer();
        requireAdminOrCustomer(current, request.getCustomerId());
        Customer customer = getCustomer(request.getCustomerId());
        validateShippingAddress(request.getCustomerId(), request.getShippingAddressId());

        Order order = new Order();
        order.setCustomer(customer);
        copyRequest(order, request);
        order.setStatus(OrderStatus.pending);
        order.setTotal(calculateTotal(request.getSubtotal(), request.getDiscount()));
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());

        Order saved = orderRepository.save(order);

        return orderMapper.toResponse(saved);
    }

    public List<OrderResponse> getAll(Long customerId){
        Customer current = currentUserService.getCurrentCustomer();
        Long filterCustomerId = currentUserService.isAdmin(current) ? customerId : current.getId();

        List<Order> orders = filterCustomerId == null
            ? orderRepository.findAll()
            : orderRepository.findByCustomer_Id(filterCustomerId);

        return orders.stream().map(orderMapper::toResponse).collect(Collectors.toList());
    }

    public OrderResponse getById(Long id){
        return orderMapper.toResponse(getAccessibleEntity(id));
    }

    @Transactional
    public OrderResponse update(Long id, OrderRequest request){
        Order order = getAccessibleEntity(id);
        Customer current = currentUserService.getCurrentCustomer();
        requireAdminOrCustomer(current, request.getCustomerId());
        Customer customer = getCustomer(request.getCustomerId());
        validateShippingAddress(request.getCustomerId(), request.getShippingAddressId());

        order.setCustomer(customer);
        copyRequest(order, request);
        order.setTotal(calculateTotal(request.getSubtotal(), request.getDiscount()));
        order.setUpdatedAt(LocalDateTime.now());

        Order saved = orderRepository.save(order);

        return orderMapper.toResponse(saved);
    }

    @Transactional
    public void delete(Long id){
        orderRepository.delete(getAccessibleEntity(id));
    }

    private void copyRequest(Order order, OrderRequest request){
        order.setShippingAddressId(request.getShippingAddressId());
        order.setShippingRecipientName(request.getShippingRecipientName());
        order.setShippingPhone(request.getShippingPhone());
        order.setShippingAddressLine(request.getShippingAddressLine());
        order.setShippingCity(request.getShippingCity());
        order.setShippingProvince(request.getShippingProvince());
        order.setSubtotal(request.getSubtotal());
        order.setDiscount(request.getDiscount() == null ? BigDecimal.ZERO : request.getDiscount());
    }

    private BigDecimal calculateTotal(BigDecimal subtotal, BigDecimal discount){
        BigDecimal effectiveDiscount = discount == null ? BigDecimal.ZERO : discount;

        if(effectiveDiscount.compareTo(subtotal) > 0){
            throw new InvalidDiscountException("Discount cannot be greater than subtotal");
        }

        return subtotal.subtract(effectiveDiscount);
    }

    private void validateShippingAddress(Long customerId, Long shippingAddressId){
        if(shippingAddressId == null){
            return;
        }

        Address address = addressRepository.findById(shippingAddressId)
            .orElseThrow(() -> new ResourceNotFoundException("Address not found with id: " + shippingAddressId));

        if(!address.getCustomerId().equals(customerId)){
            throw new ResourceNotFoundException("Address not found with id: " + shippingAddressId);
        }
    }

    private Customer getCustomer(Long customerId){
        return customerRepository.findById(customerId)
            .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
    }

    private Order getAccessibleEntity(Long id){
        Order order = getEntity(id);
        Customer current = currentUserService.getCurrentCustomer();

        if(!currentUserService.isAdmin(current) && !current.getId().equals(order.getCustomer().getId())){
            throw new ResourceNotFoundException("Order not found with id: " + id);
        }

        return order;
    }

    private void requireAdminOrCustomer(Customer current, Long customerId){
        if(!currentUserService.isAdmin(current) && !current.getId().equals(customerId)){
            throw new AccessDeniedException("You can only manage your own orders");
        }
    }

    private Order getEntity(Long id){
        return orderRepository.findById(id)
                                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));
    }
}
