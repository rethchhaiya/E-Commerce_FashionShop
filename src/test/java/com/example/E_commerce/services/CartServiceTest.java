package com.example.E_commerce.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.E_commerce.dto.requests.CartConversionRequest;
import com.example.E_commerce.dto.requests.OrderRequest;
import com.example.E_commerce.dto.responses.OrderResponse;
import com.example.E_commerce.exception.CartAlreadyConvertedException;
import com.example.E_commerce.exception.InvalidOrderRequestException;
import com.example.E_commerce.exception.ResourceNotFoundException;
import com.example.E_commerce.mappers.CartMapper;
import com.example.E_commerce.models.Cart;
import com.example.E_commerce.models.CartItem;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.Role;
import com.example.E_commerce.repository.CartItemRepository;
import com.example.E_commerce.repository.CartRepository;
import com.example.E_commerce.repository.CustomerRepository;
import com.example.E_commerce.security.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private OrderService orderService;

    private final CartMapper cartMapper = new CartMapper();

    private CartService cartService;

    private Customer customer;
    private Cart cart;

    @BeforeEach
    void setUp(){
        cartService = new CartService(cartRepository, cartItemRepository, customerRepository, cartMapper, currentUserService, orderService);

        customer = new Customer();
        customer.setId(1L);
        customer.setEmail("user@test.local");
        customer.setRole(Role.USER);

        cart = new Cart();
        cart.setId(10L);
        cart.setCustomer(customer);
    }

    @Test
    void convertCreatesOrderFromCartAndClearsItems(){
        CartItem item = cartItem(5L, 2);
        OrderResponse order = new OrderResponse();
        order.setId(100L);

        when(currentUserService.getCurrentCustomer()).thenReturn(customer);
        when(currentUserService.isAdmin(customer)).thenReturn(false);
        when(cartRepository.findById(10L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCart_Id(10L)).thenReturn(List.of(item));
        when(orderService.create(any(OrderRequest.class))).thenReturn(order);

        OrderResponse response = cartService.convert(10L, conversionRequest());

        assertThat(response.getId()).isEqualTo(100L);
        assertThat(cart.getConvertedOrderId()).isEqualTo(100L);

        ArgumentCaptor<OrderRequest> captor = ArgumentCaptor.forClass(OrderRequest.class);
        verify(orderService).create(captor.capture());
        OrderRequest orderRequest = captor.getValue();
        assertThat(orderRequest.getCustomerId()).isEqualTo(1L);
        assertThat(orderRequest.getShippingRecipientName()).isEqualTo("Reth Chhaiya");
        assertThat(orderRequest.getItems()).hasSize(1);
        assertThat(orderRequest.getItems().get(0).getVariantId()).isEqualTo(5L);
        assertThat(orderRequest.getItems().get(0).getQuantity()).isEqualTo(2);

        verify(cartRepository).save(cart);
        verify(cartItemRepository).deleteAll(List.of(item));
    }

    @Test
    void convertRejectsAlreadyConvertedCart(){
        cart.setConvertedOrderId(99L);

        when(currentUserService.getCurrentCustomer()).thenReturn(customer);
        when(currentUserService.isAdmin(customer)).thenReturn(false);
        when(cartRepository.findById(10L)).thenReturn(Optional.of(cart));

        assertThatThrownBy(() -> cartService.convert(10L, conversionRequest()))
            .isInstanceOf(CartAlreadyConvertedException.class)
            .hasMessageContaining("already been converted");

        verifyNoInteractions(orderService, cartItemRepository);
    }

    @Test
    void convertRejectsEmptyCart(){
        when(currentUserService.getCurrentCustomer()).thenReturn(customer);
        when(currentUserService.isAdmin(customer)).thenReturn(false);
        when(cartRepository.findById(10L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCart_Id(10L)).thenReturn(List.of());

        assertThatThrownBy(() -> cartService.convert(10L, conversionRequest()))
            .isInstanceOf(InvalidOrderRequestException.class)
            .hasMessage("Cart has no items");

        verifyNoInteractions(orderService);
    }

    @Test
    void convertRejectsAnotherCustomersCart(){
        Customer other = new Customer();
        other.setId(2L);
        other.setEmail("other@test.local");
        other.setRole(Role.USER);

        when(currentUserService.getCurrentCustomer()).thenReturn(other);
        when(currentUserService.isAdmin(other)).thenReturn(false);
        when(cartRepository.findById(10L)).thenReturn(Optional.of(cart));

        assertThatThrownBy(() -> cartService.convert(10L, conversionRequest()))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("Cart not found");

        verifyNoInteractions(orderService, cartItemRepository);
    }

    private CartItem cartItem(Long variantId, int quantity){
        CartItem item = new CartItem();
        item.setCart(cart);
        item.setVariantId(variantId);
        item.setQuantity(quantity);
        return item;
    }

    private CartConversionRequest conversionRequest(){
        CartConversionRequest request = new CartConversionRequest();
        request.setShippingRecipientName("Reth Chhaiya");
        request.setShippingPhone("012345678");
        request.setShippingAddressLine("Street 1");
        request.setShippingCity("Phnom Penh");
        request.setShippingProvince("Phnom Penh");
        request.setDiscount(new BigDecimal("5.00"));
        return request;
    }
}
