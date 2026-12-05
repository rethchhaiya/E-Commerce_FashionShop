package com.example.E_commerce.services;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.E_commerce.dto.requests.OrderItemRequest;
import com.example.E_commerce.dto.responses.OrderItemResponse;
import com.example.E_commerce.exception.DuplicateResourceException;
import com.example.E_commerce.exception.InsufficientStockException;
import com.example.E_commerce.exception.InvalidOrderStateException;
import com.example.E_commerce.exception.ResourceNotFoundException;
import com.example.E_commerce.mappers.OrderItemMapper;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.InventoryReason;
import com.example.E_commerce.models.Order;
import com.example.E_commerce.models.OrderItem;
import com.example.E_commerce.models.OrderStatus;
import com.example.E_commerce.models.ProductVariant;
import com.example.E_commerce.repository.OrderItemRepository;
import com.example.E_commerce.repository.OrderRepository;
import com.example.E_commerce.repository.ProductVariantRepository;
import com.example.E_commerce.security.CurrentUserService;

@Service
public class OrderItemService {

    private final OrderItemRepository orderItemRepository;
    private final OrderRepository orderRepository;
    private final ProductVariantRepository productVariantRepository;
    private final InventoryService inventoryService;
    private final OrderItemMapper orderItemMapper;
    private final CurrentUserService currentUserService;
    private final OrderTotalsService orderTotalsService;

    public OrderItemService(OrderItemRepository orderItemRepository, OrderRepository orderRepository, ProductVariantRepository productVariantRepository, InventoryService inventoryService, OrderItemMapper orderItemMapper, CurrentUserService currentUserService, OrderTotalsService orderTotalsService){
        this.orderItemRepository = orderItemRepository;
        this.orderRepository = orderRepository;
        this.productVariantRepository = productVariantRepository;
        this.inventoryService = inventoryService;
        this.orderItemMapper = orderItemMapper;
        this.currentUserService = currentUserService;
        this.orderTotalsService = orderTotalsService;
    }

    @Transactional
    public OrderItemResponse create(OrderItemRequest request){
        Order order = getAccessibleOrder(request.getOrderId());
        requirePending(order);
        ProductVariant variant = getVariant(request.getVariantId());
        validateStock(variant, request.getQuantity());

        if(orderItemRepository.existsByOrderIdAndVariantId(request.getOrderId(), request.getVariantId())){
            throw new DuplicateResourceException("This variant is already in the order");
        }

        Customer current = currentUserService.getCurrentCustomer();

        OrderItem item = new OrderItem();
        copyRequest(item, request);
        item.setUnitPrice(variant.getPrice());
        item.setUnitCost(variant.getCost());

        OrderItem saved = orderItemRepository.save(item);

        if(order.isStockApplied()){
            inventoryService.recordSale(request.getVariantId(), request.getQuantity(), request.getOrderId(), current.getId(), null);
        }

        orderTotalsService.recalculate(request.getOrderId());

        return orderItemMapper.toResponse(saved);
    }

    public List<OrderItemResponse> getAll(Long orderId){
        Customer current = currentUserService.getCurrentCustomer();

        if(orderId != null){
            getAccessibleOrder(orderId);
            return orderItemRepository.findByOrderId(orderId).stream()
                                      .map(orderItemMapper::toResponse).collect(Collectors.toList());
        }

        if(currentUserService.isAdmin(current)){
            return orderItemRepository.findAll().stream()
                                      .map(orderItemMapper::toResponse).collect(Collectors.toList());
        }

        List<Long> orderIds = orderRepository.findByCustomer_Id(current.getId()).stream()
                                              .map(Order::getId).collect(Collectors.toList());

        if(orderIds.isEmpty()){
            return List.of();
        }

        return orderItemRepository.findByOrderIdIn(orderIds).stream()
                                  .map(orderItemMapper::toResponse).collect(Collectors.toList());
    }

    public OrderItemResponse getById(Long id){
        return orderItemMapper.toResponse(getAccessibleItem(id));
    }

    @Transactional
    public OrderItemResponse update(Long id, OrderItemRequest request){
        OrderItem item = getAccessibleItem(id);
        Order previousOrder = getAccessibleOrder(item.getOrderId());
        Order newOrder = getAccessibleOrder(request.getOrderId());
        requirePending(previousOrder);
        requirePending(newOrder);
        ProductVariant variant = getVariant(request.getVariantId());
        boolean variantChanged = !item.getVariantId().equals(request.getVariantId());

        boolean moved = !item.getOrderId().equals(request.getOrderId())
                        || !item.getVariantId().equals(request.getVariantId());

        if(moved && orderItemRepository.existsByOrderIdAndVariantId(request.getOrderId(), request.getVariantId())){
            throw new DuplicateResourceException("This variant is already in the order");
        }

        Long previousOrderId = item.getOrderId();
        Long previousVariantId = item.getVariantId();
        Integer previousQuantity = item.getQuantity();

        if(variantChanged || request.getQuantity() > previousQuantity){
            validateStock(variant, request.getQuantity());
        }

        Customer current = currentUserService.getCurrentCustomer();

        copyRequest(item, request);

        if(variantChanged){
            item.setUnitPrice(variant.getPrice());
            item.setUnitCost(variant.getCost());
        }

        OrderItem saved = orderItemRepository.save(item);

        applyStockChanges(previousOrder, previousVariantId, previousQuantity,
                          newOrder, request.getVariantId(), request.getQuantity(), current.getId());

        orderTotalsService.recalculate(previousOrderId);

        if(!previousOrderId.equals(request.getOrderId())){
            orderTotalsService.recalculate(request.getOrderId());
        }

        return orderItemMapper.toResponse(saved);
    }

    @Transactional
    public void delete(Long id){
        OrderItem item = getAccessibleItem(id);
        Order order = getAccessibleOrder(item.getOrderId());
        requirePending(order);
        Customer current = currentUserService.getCurrentCustomer();
        Long orderId = item.getOrderId();

        if(order.isStockApplied()){
            inventoryService.recordReturn(item.getVariantId(), item.getQuantity(), orderId, current.getId(), InventoryReason.returned, "Order item deleted");
        }

        orderItemRepository.delete(item);

        orderTotalsService.recalculate(orderId);
    }

    private void applyStockChanges(Order previousOrder, Long previousVariantId, Integer previousQuantity,
                                   Order newOrder, Long newVariantId, Integer newQuantity, Long createdBy){
        boolean previousApplied = previousOrder.isStockApplied();
        boolean newApplied = newOrder.isStockApplied();
        boolean moved = !previousOrder.getId().equals(newOrder.getId()) || !previousVariantId.equals(newVariantId);

        if(previousApplied && moved){
            inventoryService.recordReturn(previousVariantId, previousQuantity, previousOrder.getId(), createdBy,
                                          InventoryReason.returned, "Order item updated");
        }

        if(!newApplied){
            return;
        }

        if(!previousApplied || moved){
            inventoryService.recordSale(newVariantId, newQuantity, newOrder.getId(), createdBy, null);
            return;
        }

        int delta = newQuantity - previousQuantity;

        if(delta > 0){
            inventoryService.recordSale(newVariantId, delta, newOrder.getId(), createdBy, null);
        } else if(delta < 0){
            inventoryService.recordReturn(newVariantId, -delta, newOrder.getId(), createdBy, InventoryReason.returned, "Order item updated");
        }
    }

    private void requirePending(Order order){
        // TODO: add an admin-only adjustment/refund workflow for non-pending orders.
        if(order.getStatus() != OrderStatus.pending){
            throw new InvalidOrderStateException("Order items can only be modified while the order is pending");
        }
    }

    private void validateStock(ProductVariant variant, int quantity){
        if(variant.getStockQuantity() < quantity){
            throw new InsufficientStockException("Insufficient stock for SKU " + variant.getSku()
                                                 + ": requested " + quantity
                                                 + ", available " + variant.getStockQuantity());
        }
    }

    private void copyRequest(OrderItem item, OrderItemRequest request){
        item.setOrderId(request.getOrderId());
        item.setVariantId(request.getVariantId());
        item.setQuantity(request.getQuantity());
    }

    private ProductVariant getVariant(Long variantId){
        return productVariantRepository.findById(variantId)
                                       .orElseThrow(() -> new ResourceNotFoundException("Product-variants not found with id: " + variantId));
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

    private OrderItem getAccessibleItem(Long id){
        OrderItem item = getEntity(id);
        getAccessibleOrder(item.getOrderId());
        return item;
    }

    private OrderItem getEntity(Long id){
        return orderItemRepository.findById(id)
                                  .orElseThrow(() -> new ResourceNotFoundException("Order item not found with id: " + id));
    }
}
