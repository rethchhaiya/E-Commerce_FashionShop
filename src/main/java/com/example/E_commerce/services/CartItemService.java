package com.example.E_commerce.services;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.example.E_commerce.dto.requests.CartItemRequest;
import com.example.E_commerce.dto.responses.CartItemResponse;
import com.example.E_commerce.exception.DuplicateResourceException;
import com.example.E_commerce.exception.ResourceNotFoundException;
import com.example.E_commerce.mappers.CartItemMapper;
import com.example.E_commerce.models.Cart;
import com.example.E_commerce.models.CartItem;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.repository.CartItemRepository;
import com.example.E_commerce.repository.CartRepository;
import com.example.E_commerce.repository.ProductVariantRepository;
import com.example.E_commerce.security.CurrentUserService;

import jakarta.transaction.Transactional;

@Service
public class CartItemService {

    private final CartItemRepository cartItemRepository;
    private final CartRepository cartRepository;
    private final ProductVariantRepository productVariantRepository;
    private final CartItemMapper cartItemMapper;
    private final CurrentUserService currentUserService;

    public CartItemService(CartItemRepository cartItemRepository, CartRepository cartRepository, ProductVariantRepository productVariantRepository, CartItemMapper cartItemMapper, CurrentUserService currentUserService){
        this.cartItemRepository = cartItemRepository;
        this.cartRepository = cartRepository;
        this.productVariantRepository = productVariantRepository;
        this.cartItemMapper = cartItemMapper;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public CartItemResponse create(CartItemRequest request){
        Cart cart = getAccessibleCart(request.getCartId());
        validateVariant(request.getVariantId());

        if(cartItemRepository.existsByCart_IdAndVariantId(request.getCartId(), request.getVariantId())){
            throw new DuplicateResourceException("This variant is already in the cart");
        }

        CartItem item = new CartItem();
        copyRequest(item, request);
        item.setCart(cart);
        item.setAddedAt(LocalDateTime.now());

        CartItem saved = cartItemRepository.save(item);

        return cartItemMapper.toResponse(saved);
    }

    public List<CartItemResponse> getAll(Long cartId){
        Customer current = currentUserService.getCurrentCustomer();

        if(cartId != null){
            getAccessibleCart(cartId);
            return cartItemRepository.findByCart_Id(cartId).stream()
                                     .map(cartItemMapper::toResponse).collect(Collectors.toList());
        }

        if(currentUserService.isAdmin(current)){
            return cartItemRepository.findAll().stream()
                                     .map(cartItemMapper::toResponse).collect(Collectors.toList());
        }

        List<Long> cartIds = cartRepository.findByCustomer_Id(current.getId()).stream()
                                           .map(Cart::getId).collect(Collectors.toList());

        if(cartIds.isEmpty()){
            return List.of();
        }

        return cartItemRepository.findByCart_IdIn(cartIds).stream()
                                 .map(cartItemMapper::toResponse).collect(Collectors.toList());
    }

    public CartItemResponse getById(Long id){
        return cartItemMapper.toResponse(getAccessibleItem(id));
    }

    @Transactional
    public CartItemResponse update(Long id, CartItemRequest request){
        CartItem item = getAccessibleItem(id);
        Cart cart = getAccessibleCart(request.getCartId());
        validateVariant(request.getVariantId());

        boolean moved = !item.getCart().getId().equals(request.getCartId())
                        || !item.getVariantId().equals(request.getVariantId());

        if(moved && cartItemRepository.existsByCart_IdAndVariantId(request.getCartId(), request.getVariantId())){
            throw new DuplicateResourceException("This variant is already in the cart");
        }

        copyRequest(item, request);
        item.setCart(cart);

        CartItem saved = cartItemRepository.save(item);

        return cartItemMapper.toResponse(saved);
    }

    @Transactional
    public void delete(Long id){
        cartItemRepository.delete(getAccessibleItem(id));
    }

    private void copyRequest(CartItem item, CartItemRequest request){
        item.setVariantId(request.getVariantId());
        item.setQuantity(request.getQuantity());
    }

    private void validateVariant(Long variantId){
        if(!productVariantRepository.existsById(variantId)){
            throw new ResourceNotFoundException("Product-variants not found with id: " + variantId);
        }
    }

    private Cart getAccessibleCart(Long cartId){
        Cart cart = cartRepository.findById(cartId)
                                  .orElseThrow(() -> new ResourceNotFoundException("Cart not found with id: " + cartId));

        Customer current = currentUserService.getCurrentCustomer();

        if(!currentUserService.isAdmin(current) && !current.getId().equals(cart.getCustomer().getId())){
            throw new ResourceNotFoundException("Cart not found with id: " + cartId);
        }

        return cart;
    }

    private CartItem getAccessibleItem(Long id){
        CartItem item = getEntity(id);
        getAccessibleCart(item.getCart().getId());
        return item;
    }

    private CartItem getEntity(Long id){
        return cartItemRepository.findById(id)
                                 .orElseThrow(() -> new ResourceNotFoundException("Cart item not found with id: " + id));
    }
}
