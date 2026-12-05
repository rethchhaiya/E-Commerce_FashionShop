package com.example.E_commerce.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.E_commerce.dto.requests.OrderItemLineRequest;
import com.example.E_commerce.dto.requests.OrderRequest;
import com.example.E_commerce.dto.responses.OrderItemSummaryResponse;
import com.example.E_commerce.dto.responses.OrderResponse;
import com.example.E_commerce.exception.DuplicateResourceException;
import com.example.E_commerce.exception.InsufficientStockException;
import com.example.E_commerce.exception.InvalidOrderStateException;
import com.example.E_commerce.mappers.OrderMapper;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.Order;
import com.example.E_commerce.models.OrderItem;
import com.example.E_commerce.models.OrderStatus;
import com.example.E_commerce.models.Product;
import com.example.E_commerce.models.ProductVariant;
import com.example.E_commerce.models.Role;
import com.example.E_commerce.repository.AddressRepository;
import com.example.E_commerce.repository.CustomerRepository;
import com.example.E_commerce.repository.OrderItemRepository;
import com.example.E_commerce.repository.OrderRepository;
import com.example.E_commerce.repository.PaymentRepository;
import com.example.E_commerce.repository.ProductRepository;
import com.example.E_commerce.repository.ProductVariantRepository;
import com.example.E_commerce.repository.ShipmentRepository;
import com.example.E_commerce.security.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private AddressRepository addressRepository;

    @Mock
    private ProductVariantRepository productVariantRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private ShipmentRepository shipmentRepository;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private OrderTotalsService orderTotalsService;

    private final OrderMapper orderMapper = new OrderMapper();

    private OrderService orderService;

    @BeforeEach
    void setUp(){
        orderService = new OrderService(orderRepository, customerRepository, addressRepository, productVariantRepository, productRepository, orderItemRepository, paymentRepository, shipmentRepository, inventoryService, orderMapper, currentUserService, orderTotalsService);
    }

    @Test
    void createIncludesCustomerSummary(){
        Customer user = customer(1L, "Reth Chhaiya", "reth@example.com", Role.USER);
        when(currentUserService.getCurrentCustomer()).thenReturn(user);
        when(currentUserService.isAdmin(user)).thenReturn(false);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(user));
        when(productVariantRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(variant(5L, "TSHIRT-BLK-M", "19.99", "9.50", 10)));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(10L);
            return order;
        });

        OrderResponse response = orderService.create(request(1L));

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getCustomerId()).isEqualTo(1L);
        assertThat(response.getCustomer()).isNotNull();
        assertThat(response.getCustomer().getId()).isEqualTo(1L);
        assertThat(response.getCustomer().getUserName()).isEqualTo("Reth Chhaiya");
        assertThat(response.getCustomer().getEmail()).isEqualTo("reth@example.com");
        assertThat(response.getDiscount()).isEqualByComparingTo("0.00");
        assertThat(response.getTotal()).isEqualByComparingTo("19.99");
        verify(orderTotalsService).recalculate(10L);
    }

    @Test
    void getAllMapsCustomerFromRelationship(){
        Customer admin = customer(9L, "Administrator", "admin@example.com", Role.ADMIN);
        Customer firstCustomer = customer(1L, "Reth Chhaiya", "reth@example.com", Role.USER);
        Customer secondCustomer = customer(2L, "Other User", "other@example.com", Role.USER);

        when(currentUserService.getCurrentCustomer()).thenReturn(admin);
        when(currentUserService.isAdmin(admin)).thenReturn(true);
        when(orderRepository.findAll()).thenReturn(List.of(
            order(10L, firstCustomer),
            order(11L, secondCustomer)
        ));

        List<OrderResponse> responses = orderService.getAll(null);

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getCustomerId()).isEqualTo(1L);
        assertThat(responses.get(0).getCustomer().getEmail()).isEqualTo("reth@example.com");
        assertThat(responses.get(1).getCustomerId()).isEqualTo(2L);
        assertThat(responses.get(1).getCustomer().getEmail()).isEqualTo("other@example.com");
    }

    @Test
    void getAllForUserOnlyLoadsOwnOrders(){
        Customer user = customer(1L, "Reth Chhaiya", "reth@example.com", Role.USER);
        when(currentUserService.getCurrentCustomer()).thenReturn(user);
        when(currentUserService.isAdmin(user)).thenReturn(false);
        when(orderRepository.findByCustomer_Id(1L)).thenReturn(List.of(order(10L, user)));

        List<OrderResponse> responses = orderService.getAll(null);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getCustomer().getEmail()).isEqualTo("reth@example.com");
        verify(orderRepository).findByCustomer_Id(1L);
        verify(orderRepository, never()).findAll();
    }

    @Test
    void getByIdIncludesCustomerSummary(){
        Customer admin = customer(9L, "Administrator", "admin@example.com", Role.ADMIN);
        Customer owner = customer(1L, "Reth Chhaiya", "reth@example.com", Role.USER);
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order(10L, owner)));
        when(currentUserService.getCurrentCustomer()).thenReturn(admin);
        when(currentUserService.isAdmin(admin)).thenReturn(true);

        OrderResponse response = orderService.getById(10L);

        assertThat(response.getCustomer()).isNotNull();
        assertThat(response.getCustomer().getId()).isEqualTo(1L);
        assertThat(response.getCustomer().getEmail()).isEqualTo("reth@example.com");
    }

    @Test
    void getByIdIncludesOrderItemsWithProductDetails(){
        Customer admin = customer(9L, "Administrator", "admin@example.com", Role.ADMIN);
        Customer owner = customer(1L, "Reth Chhaiya", "reth@example.com", Role.USER);
        ProductVariant variant = variant(5L, "NIKE-M-BLK", "50.00", "30.00", 10);
        variant.setProductId(3L);
        variant.setVariantName("Medium / Black");

        Product product = new Product();
        product.setId(3L);
        product.setName("Nike T-Shirt");

        when(orderRepository.findById(10L)).thenReturn(Optional.of(order(10L, owner)));
        when(currentUserService.getCurrentCustomer()).thenReturn(admin);
        when(currentUserService.isAdmin(admin)).thenReturn(true);
        when(orderItemRepository.findByOrderIdIn(List.of(10L)))
            .thenReturn(List.of(orderItem(101L, 10L, 5L, 2)));
        when(productVariantRepository.findAllById(Set.of(5L))).thenReturn(List.of(variant));
        when(productRepository.findAllById(Set.of(3L))).thenReturn(List.of(product));

        OrderResponse response = orderService.getById(10L);

        assertThat(response.getItems()).hasSize(1);
        OrderItemSummaryResponse item = response.getItems().get(0);
        assertThat(item.getId()).isEqualTo(101L);
        assertThat(item.getVariantId()).isEqualTo(5L);
        assertThat(item.getSku()).isEqualTo("NIKE-M-BLK");
        assertThat(item.getProductName()).isEqualTo("Nike T-Shirt");
        assertThat(item.getVariantName()).isEqualTo("Medium / Black");
        assertThat(item.getQuantity()).isEqualTo(2);
        assertThat(item.getUnitPrice()).isEqualByComparingTo("50.00");
        assertThat(item.getSubtotal()).isEqualByComparingTo("100.00");
    }

    @Test
    void updateIncludesNewCustomerSummary(){
        Customer admin = customer(9L, "Administrator", "admin@example.com", Role.ADMIN);
        Customer oldOwner = customer(1L, "Reth Chhaiya", "reth@example.com", Role.USER);
        Customer newOwner = customer(2L, "Other User", "other@example.com", Role.USER);
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order(10L, oldOwner)));
        when(currentUserService.getCurrentCustomer()).thenReturn(admin);
        when(currentUserService.isAdmin(admin)).thenReturn(true);
        when(customerRepository.findById(2L)).thenReturn(Optional.of(newOwner));

        OrderRequest request = request(2L);
        request.setItems(null);

        OrderResponse response = orderService.update(10L, request);

        assertThat(response.getCustomerId()).isEqualTo(2L);
        assertThat(response.getCustomer().getId()).isEqualTo(2L);
        assertThat(response.getCustomer().getEmail()).isEqualTo("other@example.com");
        verify(orderTotalsService).recalculate(any(Order.class));
    }

    @Test
    void updateRejectsNonPendingBeforeRecalculating(){
        Customer admin = customer(9L, "Administrator", "admin@example.com", Role.ADMIN);
        Customer oldOwner = customer(1L, "Reth Chhaiya", "reth@example.com", Role.USER);
        Order order = order(10L, oldOwner);
        order.setStatus(OrderStatus.paid);

        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
        when(currentUserService.getCurrentCustomer()).thenReturn(admin);
        when(currentUserService.isAdmin(admin)).thenReturn(true);

        OrderRequest request = request(2L);
        request.setItems(null);

        assertThatThrownBy(() -> orderService.update(10L, request))
            .isInstanceOf(InvalidOrderStateException.class)
            .hasMessage("Orders can only be updated while the order is pending");

        assertThat(order.getShippingRecipientName()).isEqualTo("Reth Chhaiya");
        assertThat(order.getShippingAddressLine()).isEqualTo("Street 1");
        verifyNoInteractions(customerRepository, orderTotalsService);
    }

    @Test
    void createWithItemsSnapshotsPricesWithoutChangingStock(){
        Customer user = customer(1L, "Reth Chhaiya", "reth@example.com", Role.USER);
        ProductVariant variant = variant(5L, "TSHIRT-BLK-M", "19.99", "9.50", 10);

        when(currentUserService.getCurrentCustomer()).thenReturn(user);
        when(currentUserService.isAdmin(user)).thenReturn(false);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(user));
        when(productVariantRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(variant));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(10L);
            return order;
        });

        OrderRequest request = request(1L);
        request.setItems(List.of(item(5L, 2)));

        OrderResponse response = orderService.create(request);

        assertThat(response.getSubtotal()).isEqualByComparingTo("39.98");
        assertThat(response.getDiscount()).isEqualByComparingTo("0.00");
        assertThat(response.getTotal()).isEqualByComparingTo("39.98");

        ArgumentCaptor<OrderItem> itemCaptor = ArgumentCaptor.forClass(OrderItem.class);
        verify(orderItemRepository).save(itemCaptor.capture());
        assertThat(itemCaptor.getValue().getOrderId()).isEqualTo(10L);
        assertThat(itemCaptor.getValue().getVariantId()).isEqualTo(5L);
        assertThat(itemCaptor.getValue().getQuantity()).isEqualTo(2);
        assertThat(itemCaptor.getValue().getUnitPrice()).isEqualByComparingTo("19.99");
        assertThat(itemCaptor.getValue().getUnitCost()).isEqualByComparingTo("9.50");

        verify(inventoryService, never()).recordSale(any(ProductVariant.class), anyInt(), anyLong(), anyLong(), isNull());

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(orderCaptor.capture());
        assertThat(orderCaptor.getValue().isStockApplied()).isFalse();

        verify(orderTotalsService).recalculate(10L);
    }

    @Test
    void createWithItemsRejectsInsufficientStock(){
        Customer user = customer(1L, "Reth Chhaiya", "reth@example.com", Role.USER);
        ProductVariant variant = variant(5L, "TSHIRT-BLK-M", "19.99", "9.50", 1);

        when(currentUserService.getCurrentCustomer()).thenReturn(user);
        when(currentUserService.isAdmin(user)).thenReturn(false);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(user));
        when(productVariantRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(variant));

        OrderRequest request = request(1L);
        request.setItems(List.of(item(5L, 2)));

        assertThatThrownBy(() -> orderService.create(request))
            .isInstanceOf(InsufficientStockException.class)
            .hasMessageContaining("Insufficient stock");

        verify(orderRepository, never()).save(any(Order.class));
        verify(inventoryService, never()).recordSale(any(ProductVariant.class), anyInt(), anyLong(), anyLong(), isNull());
    }

    @Test
    void createWithItemsRejectsDuplicateVariant(){
        Customer user = customer(1L, "Reth Chhaiya", "reth@example.com", Role.USER);
        ProductVariant variant = variant(5L, "TSHIRT-BLK-M", "19.99", "9.50", 10);

        when(currentUserService.getCurrentCustomer()).thenReturn(user);
        when(currentUserService.isAdmin(user)).thenReturn(false);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(user));
        when(productVariantRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(variant));

        OrderRequest request = request(1L);
        request.setItems(List.of(item(5L, 1), item(5L, 1)));

        assertThatThrownBy(() -> orderService.create(request))
            .isInstanceOf(DuplicateResourceException.class)
            .hasMessage("This variant is already in the order");

        verify(orderRepository, never()).save(any(Order.class));
    }

    private Customer customer(Long id, String userName, String email, Role role){
        Customer customer = new Customer();
        customer.setId(id);
        customer.setUserName(userName);
        customer.setEmail(email);
        customer.setPhone("012345678");
        customer.setRole(role);
        return customer;
    }

    private Order order(Long id, Customer customer){
        Order order = new Order();
        order.setId(id);
        order.setCustomer(customer);
        order.setShippingRecipientName("Reth Chhaiya");
        order.setShippingPhone("012345678");
        order.setShippingAddressLine("Street 1");
        order.setShippingCity("Phnom Penh");
        order.setShippingProvince("Phnom Penh");
        order.setStatus(OrderStatus.pending);
        order.setSubtotal(new BigDecimal("49.98"));
        order.setDiscount(new BigDecimal("5.00"));
        order.setTotal(new BigDecimal("44.98"));
        return order;
    }

    private OrderItem orderItem(Long id, Long orderId, Long variantId, int quantity){
        OrderItem item = new OrderItem();
        item.setId(id);
        item.setOrderId(orderId);
        item.setVariantId(variantId);
        item.setQuantity(quantity);
        item.setUnitPrice(new BigDecimal("50.00"));
        item.setUnitCost(new BigDecimal("30.00"));
        return item;
    }

    private OrderRequest request(Long customerId){
        OrderRequest request = new OrderRequest();
        request.setCustomerId(customerId);
        request.setShippingRecipientName("Reth Chhaiya");
        request.setShippingPhone("012345678");
        request.setShippingAddressLine("Street 1");
        request.setShippingCity("Phnom Penh");
        request.setShippingProvince("Phnom Penh");
        request.setItems(List.of(item(5L, 1)));
        return request;
    }

    private ProductVariant variant(Long id, String sku, String price, String cost, int stock){
        ProductVariant variant = new ProductVariant();
        variant.setId(id);
        variant.setSku(sku);
        variant.setPrice(new BigDecimal(price));
        variant.setCost(new BigDecimal(cost));
        variant.setStockQuantity(stock);
        variant.setIsActive(true);
        return variant;
    }

    private OrderItemLineRequest item(Long variantId, int quantity){
        OrderItemLineRequest item = new OrderItemLineRequest();
        item.setVariantId(variantId);
        item.setQuantity(quantity);
        return item;
    }
}
