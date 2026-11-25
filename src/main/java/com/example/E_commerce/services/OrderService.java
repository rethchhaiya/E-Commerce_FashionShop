package com.example.E_commerce.services;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.E_commerce.dto.requests.OrderItemLineRequest;
import com.example.E_commerce.dto.requests.OrderRequest;
import com.example.E_commerce.dto.responses.OrderResponse;
import com.example.E_commerce.exception.DuplicateResourceException;
import com.example.E_commerce.exception.InsufficientStockException;
import com.example.E_commerce.exception.InvalidDiscountException;
import com.example.E_commerce.exception.InvalidOrderRequestException;
import com.example.E_commerce.exception.ResourceNotFoundException;
import com.example.E_commerce.mappers.OrderMapper;
import com.example.E_commerce.models.Address;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.Order;
import com.example.E_commerce.models.OrderItem;
import com.example.E_commerce.models.OrderStatus;
import com.example.E_commerce.models.ProductVariant;
import com.example.E_commerce.repository.AddressRepository;
import com.example.E_commerce.repository.CustomerRepository;
import com.example.E_commerce.repository.OrderItemRepository;
import com.example.E_commerce.repository.OrderRepository;
import com.example.E_commerce.repository.ProductVariantRepository;
import com.example.E_commerce.security.CurrentUserService;

import jakarta.transaction.Transactional;

@Service
public class OrderService {

    private static final BigDecimal MAX_SUBTOTAL = new BigDecimal("9999999999.99");

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final AddressRepository addressRepository;
    private final ProductVariantRepository productVariantRepository;
    private final OrderItemRepository orderItemRepository;
    private final InventoryService inventoryService;
    private final OrderMapper orderMapper;
    private final CurrentUserService currentUserService;

    public OrderService(OrderRepository orderRepository, CustomerRepository customerRepository, AddressRepository addressRepository, ProductVariantRepository productVariantRepository, OrderItemRepository orderItemRepository, InventoryService inventoryService, OrderMapper orderMapper, CurrentUserService currentUserService){
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.addressRepository = addressRepository;
        this.productVariantRepository = productVariantRepository;
        this.orderItemRepository = orderItemRepository;
        this.inventoryService = inventoryService;
        this.orderMapper = orderMapper;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public OrderResponse create(OrderRequest request){
        Customer current = currentUserService.getCurrentCustomer();
        requireAdminOrCustomer(current, request.getCustomerId());
        Customer customer = getCustomer(request.getCustomerId());
        validateShippingAddress(request.getCustomerId(), request.getShippingAddressId());

        List<OrderLine> lines = prepareLines(request.getItems());
        BigDecimal subtotal = lines.isEmpty() ? requireSubtotal(request.getSubtotal()) : calculateSubtotal(lines);

        Order order = new Order();
        order.setCustomer(customer);
        copyRequest(order, request);
        order.setSubtotal(subtotal);
        order.setStatus(OrderStatus.pending);
        order.setTotal(calculateTotal(subtotal, request.getDiscount()));
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());

        Order saved = orderRepository.save(order);

        for(OrderLine line : lines){
            OrderItem item = new OrderItem();
            item.setOrderId(saved.getId());
            item.setVariantId(line.variant().getId());
            item.setQuantity(line.quantity());
            item.setUnitPrice(line.variant().getPrice());
            item.setUnitCost(line.variant().getCost());
            orderItemRepository.save(item);

            inventoryService.recordSale(line.variant(), line.quantity(), saved.getId(), current.getId(), null);
        }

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
        if(request.getItems() != null && !request.getItems().isEmpty()){
            throw new InvalidOrderRequestException("Order items can only be set when creating an order; use /api/order-items");
        }

        Order order = getAccessibleEntity(id);
        Customer current = currentUserService.getCurrentCustomer();
        requireAdminOrCustomer(current, request.getCustomerId());
        Customer customer = getCustomer(request.getCustomerId());
        validateShippingAddress(request.getCustomerId(), request.getShippingAddressId());

        order.setCustomer(customer);
        copyRequest(order, request);
        order.setSubtotal(requireSubtotal(request.getSubtotal()));
        order.setTotal(calculateTotal(request.getSubtotal(), request.getDiscount()));
        order.setUpdatedAt(LocalDateTime.now());

        Order saved = orderRepository.save(order);

        return orderMapper.toResponse(saved);
    }

    @Transactional
    public void delete(Long id){
        Order order = getAccessibleEntity(id);
        Customer current = currentUserService.getCurrentCustomer();

        inventoryService.closeOrder(order.getId(), current.getId(), "Order " + order.getId() + " deleted");

        orderRepository.delete(order);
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

    private BigDecimal requireSubtotal(BigDecimal subtotal){
        if(subtotal == null){
            throw new InvalidOrderRequestException("Subtotal is required when the order has no items");
        }

        return subtotal;
    }

    private List<OrderLine> prepareLines(List<OrderItemLineRequest> items){
        if(items == null || items.isEmpty()){
            return List.of();
        }

        List<OrderItemLineRequest> sorted = items.stream()
            .sorted(Comparator.comparing(OrderItemLineRequest::getVariantId))
            .toList();

        Set<Long> seen = new HashSet<>();
        List<OrderLine> lines = new ArrayList<>();

        for(OrderItemLineRequest item : sorted){
            if(!seen.add(item.getVariantId())){
                throw new DuplicateResourceException("This variant is already in the order");
            }

            ProductVariant variant = productVariantRepository.findByIdForUpdate(item.getVariantId())
                .orElseThrow(() -> new ResourceNotFoundException("Product-variants not found with id: " + item.getVariantId()));

            if(variant.getStockQuantity() < item.getQuantity()){
                throw new InsufficientStockException("Insufficient stock for SKU " + variant.getSku() + ": requested " + item.getQuantity() + ", available " + variant.getStockQuantity());
            }

            lines.add(new OrderLine(variant, item.getQuantity()));
        }

        return lines;
    }

    private BigDecimal calculateSubtotal(List<OrderLine> lines){
        BigDecimal subtotal = lines.stream()
            .map(line -> line.variant().getPrice().multiply(BigDecimal.valueOf(line.quantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        if(subtotal.compareTo(MAX_SUBTOTAL) > 0){
            throw new InvalidOrderRequestException("Order subtotal exceeds the maximum allowed value");
        }

        return subtotal;
    }

    private record OrderLine(ProductVariant variant, Integer quantity){}
}
