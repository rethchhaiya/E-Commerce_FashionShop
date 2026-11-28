package com.example.E_commerce.services;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.E_commerce.dto.requests.CartConversionRequest;
import com.example.E_commerce.dto.requests.CartRequest;
import com.example.E_commerce.dto.requests.OrderItemLineRequest;
import com.example.E_commerce.dto.requests.OrderRequest;
import com.example.E_commerce.dto.responses.CartResponse;
import com.example.E_commerce.dto.responses.OrderResponse;
import com.example.E_commerce.exception.CartAlreadyConvertedException;
import com.example.E_commerce.exception.InvalidOrderRequestException;
import com.example.E_commerce.exception.ResourceNotFoundException;
import com.example.E_commerce.mappers.CartMapper;
import com.example.E_commerce.models.Cart;
import com.example.E_commerce.models.CartItem;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.repository.CartItemRepository;
import com.example.E_commerce.repository.CartRepository;
import com.example.E_commerce.repository.CustomerRepository;
import com.example.E_commerce.security.CurrentUserService;

import jakarta.transaction.Transactional;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final CustomerRepository customerRepository;
    private final CartMapper cartMapper;
    private final CurrentUserService currentUserService;
    private final OrderService orderService;

    public CartService(CartRepository cartRepository, CartItemRepository cartItemRepository, CustomerRepository customerRepository, CartMapper cartMapper, CurrentUserService currentUserService, OrderService orderService){
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.customerRepository = customerRepository;
        this.cartMapper = cartMapper;
        this.currentUserService = currentUserService;
        this.orderService = orderService;
    }

    @Transactional
    public CartResponse create(CartRequest request){
        Customer current = currentUserService.getCurrentCustomer();
        requireAdminOrCustomer(current, request.getCustomerId());
        Customer customer = getCustomer(request.getCustomerId());

        Cart cart = new Cart();
        cart.setCustomer(customer);
        cart.setCreatedAt(LocalDateTime.now());

        Cart saved = cartRepository.save(cart);

        return cartMapper.toResponse(saved);
    }

    @Transactional
    public OrderResponse convert(Long id, CartConversionRequest request){
        Cart cart = getAccessibleEntity(id);

        if(cart.getConvertedOrderId() != null){
            throw new CartAlreadyConvertedException("Cart has already been converted to order " + cart.getConvertedOrderId());
        }

        List<CartItem> items = cartItemRepository.findByCart_Id(id);

        if(items.isEmpty()){
            throw new InvalidOrderRequestException("Cart has no items");
        }

        OrderRequest orderRequest = new OrderRequest();
        orderRequest.setCustomerId(cart.getCustomer().getId());
        orderRequest.setShippingAddressId(request.getShippingAddressId());
        orderRequest.setShippingRecipientName(request.getShippingRecipientName());
        orderRequest.setShippingPhone(request.getShippingPhone());
        orderRequest.setShippingAddressLine(request.getShippingAddressLine());
        orderRequest.setShippingCity(request.getShippingCity());
        orderRequest.setShippingProvince(request.getShippingProvince());
        orderRequest.setDiscount(request.getDiscount());

        // orderRequest.setItems(items.stream().map(item -> this.toOrderLine(item)).collect(Collectors.toList()));
                                                //reference method it is a shorter version of the line of code above
        orderRequest.setItems(items.stream().map(this::toOrderLine).collect(Collectors.toList()));

        OrderResponse order = orderService.create(orderRequest);

        cart.setConvertedOrderId(order.getId());
        cartRepository.save(cart);

        cartItemRepository.deleteAll(items);

        return order;
    }

    private OrderItemLineRequest toOrderLine(CartItem item){
        OrderItemLineRequest line = new OrderItemLineRequest();
        line.setVariantId(item.getVariantId());
        line.setQuantity(item.getQuantity());
        return line;
    }

    public List<CartResponse> getAll(Long customerId){
        Customer current = currentUserService.getCurrentCustomer();
        Long filterCustomerId = currentUserService.isAdmin(current) ? customerId : current.getId();

        List<Cart> carts = filterCustomerId == null
            ? cartRepository.findAll()
            : cartRepository.findByCustomer_Id(filterCustomerId);

        return carts.stream().map(cartMapper::toResponse).collect(Collectors.toList());
    }

    public CartResponse getById(Long id){
        return cartMapper.toResponse(getAccessibleEntity(id));
    }

    @Transactional
    public void delete(Long id){
        cartRepository.delete(getAccessibleEntity(id));
    }

    private Cart getAccessibleEntity(Long id){
        Cart cart = getEntity(id);
        Customer current = currentUserService.getCurrentCustomer();

        if(!currentUserService.isAdmin(current) && !current.getId().equals(cart.getCustomer().getId())){
            throw new ResourceNotFoundException("Cart not found with id: " + id);
        }

        return cart;
    }

    private void requireAdminOrCustomer(Customer current, Long customerId){
        if(!currentUserService.isAdmin(current) && !current.getId().equals(customerId)){
            throw new AccessDeniedException("You can only manage your own carts");
        }
    }

    private Customer getCustomer(Long customerId){
        return customerRepository.findById(customerId)
            .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
    }

    private Cart getEntity(Long id){
        return cartRepository.findById(id)
                                .orElseThrow(() -> new ResourceNotFoundException("Cart not found with id: " + id));
    }
}
