package com.example.E_commerce.services;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.example.E_commerce.dto.requests.ShipmentRequest;
import com.example.E_commerce.mappers.ShipmentMapper;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.Role;
import com.example.E_commerce.repository.OrderRepository;
import com.example.E_commerce.repository.ShipmentRepository;
import com.example.E_commerce.security.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class ShipmentServiceTest {

    @Mock
    private ShipmentRepository shipmentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CurrentUserService currentUserService;

    private final ShipmentMapper shipmentMapper = new ShipmentMapper();

    private ShipmentService shipmentService;

    private Customer customer;

    @BeforeEach
    void setUp(){
        shipmentService = new ShipmentService(shipmentRepository, orderRepository, shipmentMapper, currentUserService);

        customer = new Customer();
        customer.setId(1L);
        customer.setEmail("user@test.local");
        customer.setRole(Role.USER);
    }

    @Test
    void createRejectsNonAdminBeforeTouchingRepositories(){
        when(currentUserService.getCurrentCustomer()).thenReturn(customer);
        when(currentUserService.isAdmin(customer)).thenReturn(false);

        assertThatThrownBy(() -> shipmentService.create(request()))
            .isInstanceOf(AccessDeniedException.class)
            .hasMessage("Only administrators can manage shipments");

        verifyNoInteractions(shipmentRepository, orderRepository);
    }

    @Test
    void updateRejectsNonAdminBeforeTouchingRepositories(){
        when(currentUserService.getCurrentCustomer()).thenReturn(customer);
        when(currentUserService.isAdmin(customer)).thenReturn(false);

        assertThatThrownBy(() -> shipmentService.update(10L, request()))
            .isInstanceOf(AccessDeniedException.class)
            .hasMessage("Only administrators can manage shipments");

        verifyNoInteractions(shipmentRepository, orderRepository);
    }

    @Test
    void deleteRejectsNonAdminBeforeTouchingRepositories(){
        when(currentUserService.getCurrentCustomer()).thenReturn(customer);
        when(currentUserService.isAdmin(customer)).thenReturn(false);

        assertThatThrownBy(() -> shipmentService.delete(10L))
            .isInstanceOf(AccessDeniedException.class)
            .hasMessage("Only administrators can manage shipments");

        verifyNoInteractions(shipmentRepository, orderRepository);
    }

    private ShipmentRequest request(){
        ShipmentRequest request = new ShipmentRequest();
        request.setOrderId(1L);
        request.setCarrier("DHL");
        request.setTrackingNumber("TRK-123");
        return request;
    }
}
