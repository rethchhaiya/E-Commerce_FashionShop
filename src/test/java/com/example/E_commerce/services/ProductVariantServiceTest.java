package com.example.E_commerce.services;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.example.E_commerce.dto.requests.ProductVariantRequest;
import com.example.E_commerce.mappers.ProductVariantMapper;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.Role;
import com.example.E_commerce.repository.ProductRepository;
import com.example.E_commerce.repository.ProductVariantRepository;
import com.example.E_commerce.security.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class ProductVariantServiceTest {

    @Mock
    private ProductVariantRepository productVariantRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CurrentUserService currentUserService;

    private final ProductVariantMapper productVariantMapper = new ProductVariantMapper();

    private ProductVariantService productVariantService;

    @BeforeEach
    void setUp(){
        productVariantService = new ProductVariantService(productVariantMapper, productVariantRepository, productRepository, currentUserService);
    }

    @Test
    void updateRejectsNonAdmin(){
        Customer user = new Customer();
        user.setId(1L);
        user.setRole(Role.USER);

        when(currentUserService.getCurrentCustomer()).thenReturn(user);
        when(currentUserService.isAdmin(user)).thenReturn(false);

        assertThatThrownBy(() -> productVariantService.update(10L, new ProductVariantRequest()))
            .isInstanceOf(AccessDeniedException.class)
            .hasMessage("Only administrators can manage product variants");

        verify(productVariantRepository, never()).findById(any());
        verify(productVariantRepository, never()).save(any());
    }

    @Test
    void deleteRejectsNonAdmin(){
        Customer user = new Customer();
        user.setId(1L);
        user.setRole(Role.USER);

        when(currentUserService.getCurrentCustomer()).thenReturn(user);
        when(currentUserService.isAdmin(user)).thenReturn(false);

        assertThatThrownBy(() -> productVariantService.delete(10L))
            .isInstanceOf(AccessDeniedException.class)
            .hasMessage("Only administrators can manage product variants");

        verify(productVariantRepository, never()).findById(any());
        verify(productVariantRepository, never()).delete(any());
    }
}
