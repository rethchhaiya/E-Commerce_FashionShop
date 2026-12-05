package com.example.E_commerce.services;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.E_commerce.dto.requests.OrderItemLineRequest;
import com.example.E_commerce.dto.requests.OrderRequest;
import com.example.E_commerce.dto.responses.OrderItemSummaryResponse;
import com.example.E_commerce.dto.responses.OrderResponse;
import com.example.E_commerce.exception.DuplicateResourceException;
import com.example.E_commerce.exception.InsufficientStockException;
import com.example.E_commerce.exception.InvalidOrderRequestException;
import com.example.E_commerce.exception.InvalidOrderStateException;
import com.example.E_commerce.exception.ResourceNotFoundException;
import com.example.E_commerce.mappers.OrderMapper;
import com.example.E_commerce.models.Address;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.Order;
import com.example.E_commerce.models.OrderItem;
import com.example.E_commerce.models.OrderStatus;
import com.example.E_commerce.models.Product;
import com.example.E_commerce.models.ProductVariant;
import com.example.E_commerce.repository.AddressRepository;
import com.example.E_commerce.repository.CustomerRepository;
import com.example.E_commerce.repository.OrderItemRepository;
import com.example.E_commerce.repository.OrderRepository;
import com.example.E_commerce.repository.PaymentRepository;
import com.example.E_commerce.repository.ProductRepository;
import com.example.E_commerce.repository.ProductVariantRepository;
import com.example.E_commerce.repository.ShipmentRepository;
import com.example.E_commerce.security.CurrentUserService;

import jakarta.transaction.Transactional;

@Service
public class OrderService {

    private static final BigDecimal MAX_SUBTOTAL = new BigDecimal("9999999999.99");

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final AddressRepository addressRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;
    private final ShipmentRepository shipmentRepository;
    private final InventoryService inventoryService;
    private final OrderMapper orderMapper;
    private final CurrentUserService currentUserService;
    private final OrderTotalsService orderTotalsService;

    public OrderService(OrderRepository orderRepository, CustomerRepository customerRepository, AddressRepository addressRepository, ProductVariantRepository productVariantRepository, ProductRepository productRepository, OrderItemRepository orderItemRepository, PaymentRepository paymentRepository, ShipmentRepository shipmentRepository, InventoryService inventoryService, OrderMapper orderMapper, CurrentUserService currentUserService, OrderTotalsService orderTotalsService){
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.addressRepository = addressRepository;
        this.productVariantRepository = productVariantRepository;
        this.productRepository = productRepository;
        this.orderItemRepository = orderItemRepository;
        this.paymentRepository = paymentRepository;
        this.shipmentRepository = shipmentRepository;
        this.inventoryService = inventoryService;
        this.orderMapper = orderMapper;
        this.currentUserService = currentUserService;
        this.orderTotalsService = orderTotalsService;
    }

    @Transactional
    public OrderResponse create(OrderRequest request){
        Customer current = currentUserService.getCurrentCustomer();
        requireAdminOrCustomer(current, request.getCustomerId());
        Customer customer = getCustomer(request.getCustomerId());
        validateShippingAddress(request.getCustomerId(), request.getShippingAddressId());

        if(request.getItems() == null || request.getItems().isEmpty()){
            throw new InvalidOrderRequestException("Order must contain at least one item");
        }

        List<OrderLine> lines = prepareLines(request.getItems());
        BigDecimal subtotal = calculateSubtotal(lines);

        Order order = new Order();
        order.setCustomer(customer);
        copyRequest(order, request);
        // Discounts are server-controlled; TODO: apply validated promotions/coupons here.
        order.setDiscount(BigDecimal.ZERO);
        order.setSubtotal(subtotal);
        order.setStatus(OrderStatus.pending);
        order.setTotal(subtotal.subtract(order.getDiscount()));
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        order.setStockApplied(false);

        Order saved = orderRepository.save(order);

        for(OrderLine line : lines){
            OrderItem item = new OrderItem();
            item.setOrderId(saved.getId());
            item.setVariantId(line.variant().getId());
            item.setQuantity(line.quantity());
            item.setUnitPrice(line.variant().getPrice());
            item.setUnitCost(line.variant().getCost());
            orderItemRepository.save(item);
        }

        orderTotalsService.recalculate(saved.getId());

        return orderMapper.toResponse(saved, loadItemSummaries(List.of(saved)).getOrDefault(saved.getId(), List.of()));
    }

    public List<OrderResponse> getAll(Long customerId){
        Customer current = currentUserService.getCurrentCustomer();
        Long filterCustomerId = currentUserService.isAdmin(current) ? customerId : current.getId();

        List<Order> orders = filterCustomerId == null
            ? orderRepository.findAll()
            : orderRepository.findByCustomer_Id(filterCustomerId);

        Map<Long, List<OrderItemSummaryResponse>> itemsByOrder = loadItemSummaries(orders);

        return orders.stream()
                     .map(order -> orderMapper.toResponse(order, itemsByOrder.getOrDefault(order.getId(), List.of())))
                     .collect(Collectors.toList());
    }

    public OrderResponse getById(Long id){
        Order order = getAccessibleEntity(id);

        return orderMapper.toResponse(order, loadItemSummaries(List.of(order)).getOrDefault(id, List.of()));
    }

    @Transactional
    public OrderResponse update(Long id, OrderRequest request){
        if(request.getItems() != null && !request.getItems().isEmpty()){
            throw new InvalidOrderRequestException("Order items can only be set when creating an order; use /api/order-items");
        }

        Order order = getAccessibleEntity(id);
        Customer current = currentUserService.getCurrentCustomer();
        requireAdminOrCustomer(current, request.getCustomerId());
        requirePendingForUpdate(order);
        Customer customer = getCustomer(request.getCustomerId());
        validateShippingAddress(request.getCustomerId(), request.getShippingAddressId());

        order.setCustomer(customer);
        copyRequest(order, request);

        orderTotalsService.recalculate(order);

        return orderMapper.toResponse(order, loadItemSummaries(List.of(order)).getOrDefault(order.getId(), List.of()));
    }

    @Transactional
    public void delete(Long id){
        Order order = getAccessibleEntity(id);
        Customer current = currentUserService.getCurrentCustomer();

        // TODO: add an admin-only cancel/void workflow for orders with payments or shipments.
        requireDeletable(order);

        inventoryService.closeOrder(order.getId(), current.getId(), "Order " + order.getId() + " deleted");

        orderRepository.delete(order);
    }

    private void requireDeletable(Order order){
        if(order.getStatus() != OrderStatus.pending
                || paymentRepository.existsByOrder_Id(order.getId())
                || shipmentRepository.existsByOrder_Id(order.getId())){
            throw new InvalidOrderStateException("Only pending orders without payments or shipments can be deleted. Cancel or refund the order instead.");
        }
    }

    private void requirePendingForUpdate(Order order){
        // TODO: add an admin-only adjustment workflow for non-pending orders.
        if(order.getStatus() != OrderStatus.pending){
            throw new InvalidOrderStateException("Orders can only be updated while the order is pending");
        }
    }

    private Map<Long, List<OrderItemSummaryResponse>> loadItemSummaries(List<Order> orders){
        List<Long> orderIds = orders.stream()
                                    .map(Order::getId)
                                    .filter(Objects::nonNull)
                                    .toList();

        if(orderIds.isEmpty()){
            return Map.of();
        }

        List<OrderItem> items = orderItemRepository.findByOrderIdIn(orderIds);

        if(items.isEmpty()){
            return Map.of();
        }

        // use set to check the duplicate items if it has delete it
        Set<Long> variantIds = items.stream().map(OrderItem::getVariantId).collect(Collectors.toSet());
        Map<Long, ProductVariant> variants = productVariantRepository.findAllById(variantIds).stream()
            .collect(Collectors.toMap(ProductVariant::getId, variant -> variant));

        Set<Long> productIds = variants.values().stream().map(ProductVariant::getProductId).collect(Collectors.toSet());
        Map<Long, Product> products = productIds.isEmpty()
            ? Map.of()
            : productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getId, product -> product));

        return items.stream()
                    .sorted(Comparator.comparing(OrderItem::getId))
                    .collect(Collectors.groupingBy(
                        OrderItem::getOrderId,
                        LinkedHashMap::new,
                        Collectors.mapping(item -> toItemSummary(item, variants.get(item.getVariantId()), products), Collectors.toList())
                    ));
    }

    private OrderItemSummaryResponse toItemSummary(OrderItem item, ProductVariant variant, Map<Long, Product> products){
        Product product = variant == null ? null : products.get(variant.getProductId());

        return new OrderItemSummaryResponse(
            item.getId(),
            item.getVariantId(),
            variant == null ? null : variant.getSku(),
            product == null ? null : product.getName(),
            variant == null ? null : variant.getVariantName(),
            item.getQuantity(),
            item.getUnitPrice(),
            item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
        );
    }

    private void copyRequest(Order order, OrderRequest request){
        order.setShippingAddressId(request.getShippingAddressId());
        order.setShippingRecipientName(request.getShippingRecipientName());
        order.setShippingPhone(request.getShippingPhone());
        order.setShippingAddressLine(request.getShippingAddressLine());
        order.setShippingCity(request.getShippingCity());
        order.setShippingProvince(request.getShippingProvince());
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
