package com.example.E_commerce.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.E_commerce.dto.requests.OrderRequest;
import com.example.E_commerce.dto.responses.OrderResponse;
import com.example.E_commerce.mappers.OrderMapper;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.Order;
import com.example.E_commerce.models.OrderStatus;
import com.example.E_commerce.models.Role;
import com.example.E_commerce.repository.AddressRepository;
import com.example.E_commerce.repository.CustomerRepository;
import com.example.E_commerce.repository.OrderRepository;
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
    private CurrentUserService currentUserService;

    private final OrderMapper orderMapper = new OrderMapper();

    private OrderService orderService;

    @BeforeEach
    void setUp(){
        orderService = new OrderService(orderRepository, customerRepository, addressRepository, orderMapper, currentUserService);
    }

    @Test
    void createIncludesCustomerSummary(){
        Customer user = customer(1L, "Reth Chhaiya", "reth@example.com", Role.USER);
        when(currentUserService.getCurrentCustomer()).thenReturn(user);
        when(currentUserService.isAdmin(user)).thenReturn(false);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(user));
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
        assertThat(response.getTotal()).isEqualByComparingTo("44.98");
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
    void updateIncludesNewCustomerSummary(){
        Customer admin = customer(9L, "Administrator", "admin@example.com", Role.ADMIN);
        Customer oldOwner = customer(1L, "Reth Chhaiya", "reth@example.com", Role.USER);
        Customer newOwner = customer(2L, "Other User", "other@example.com", Role.USER);
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order(10L, oldOwner)));
        when(currentUserService.getCurrentCustomer()).thenReturn(admin);
        when(currentUserService.isAdmin(admin)).thenReturn(true);
        when(customerRepository.findById(2L)).thenReturn(Optional.of(newOwner));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.update(10L, request(2L));

        assertThat(response.getCustomerId()).isEqualTo(2L);
        assertThat(response.getCustomer().getId()).isEqualTo(2L);
        assertThat(response.getCustomer().getEmail()).isEqualTo("other@example.com");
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

    private OrderRequest request(Long customerId){
        OrderRequest request = new OrderRequest();
        request.setCustomerId(customerId);
        request.setShippingRecipientName("Reth Chhaiya");
        request.setShippingPhone("012345678");
        request.setShippingAddressLine("Street 1");
        request.setShippingCity("Phnom Penh");
        request.setShippingProvince("Phnom Penh");
        request.setSubtotal(new BigDecimal("49.98"));
        request.setDiscount(new BigDecimal("5.00"));
        return request;
    }
}
