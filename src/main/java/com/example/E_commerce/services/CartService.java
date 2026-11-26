package com.example.E_commerce.services;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.E_commerce.dto.requests.CartRequest;
import com.example.E_commerce.dto.responses.CartResponse;
import com.example.E_commerce.exception.ResourceNotFoundException;
import com.example.E_commerce.mappers.CartMapper;
import com.example.E_commerce.models.Cart;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.repository.CartRepository;
import com.example.E_commerce.repository.CustomerRepository;
import com.example.E_commerce.security.CurrentUserService;

import jakarta.transaction.Transactional;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CustomerRepository customerRepository;
    private final CartMapper cartMapper;
    private final CurrentUserService currentUserService;

    public CartService(CartRepository cartRepository, CustomerRepository customerRepository, CartMapper cartMapper, CurrentUserService currentUserService){
        this.cartRepository = cartRepository;
        this.customerRepository = customerRepository;
        this.cartMapper = cartMapper;
        this.currentUserService = currentUserService;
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
