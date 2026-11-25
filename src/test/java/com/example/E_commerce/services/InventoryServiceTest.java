package com.example.E_commerce.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.E_commerce.dto.requests.InventoryAdjustmentRequest;
import com.example.E_commerce.dto.responses.InventoryTransactionResponse;
import com.example.E_commerce.exception.InsufficientStockException;
import com.example.E_commerce.exception.InvalidInventoryAdjustmentException;
import com.example.E_commerce.mappers.InventoryTransactionMapper;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.InventoryReason;
import com.example.E_commerce.models.InventoryTransaction;
import com.example.E_commerce.models.ProductVariant;
import com.example.E_commerce.models.Role;
import com.example.E_commerce.repository.InventoryTransactionRepository;
import com.example.E_commerce.repository.ProductVariantRepository;
import com.example.E_commerce.security.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryTransactionRepository inventoryTransactionRepository;

    @Mock
    private ProductVariantRepository productVariantRepository;

    @Mock
    private CurrentUserService currentUserService;

    private final InventoryTransactionMapper inventoryTransactionMapper = new InventoryTransactionMapper();

    private InventoryService inventoryService;

    @BeforeEach
    void setUp(){
        inventoryService = new InventoryService(inventoryTransactionRepository, productVariantRepository, inventoryTransactionMapper, currentUserService);
    }

    @Test
    void adjustRestockIncreasesStockAndWritesLedger(){
        Customer admin = customer(9L, Role.ADMIN);
        ProductVariant variant = variant(5L, 5);
        InventoryAdjustmentRequest request = adjustment(5L, 3, InventoryReason.restock, "Supplier delivery");

        when(currentUserService.getCurrentCustomer()).thenReturn(admin);
        when(productVariantRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(variant));
        when(inventoryTransactionRepository.save(any(InventoryTransaction.class))).thenAnswer(invocation -> {
            InventoryTransaction transaction = invocation.getArgument(0);
            transaction.setId(1L);
            return transaction;
        });

        InventoryTransactionResponse response = inventoryService.adjust(request);

        assertThat(variant.getStockQuantity()).isEqualTo(8);
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getVariantId()).isEqualTo(5L);
        assertThat(response.getChangeQty()).isEqualTo(3);
        assertThat(response.getReason()).isEqualTo(InventoryReason.restock);
        assertThat(response.getCreatedBy()).isEqualTo(9L);
        assertThat(response.getNote()).isEqualTo("Supplier delivery");

        ArgumentCaptor<InventoryTransaction> captor = ArgumentCaptor.forClass(InventoryTransaction.class);
        verify(inventoryTransactionRepository).save(captor.capture());
        assertThat(captor.getValue().getVariantId()).isEqualTo(5L);
        assertThat(captor.getValue().getChangeQty()).isEqualTo(3);
        assertThat(captor.getValue().getReason()).isEqualTo(InventoryReason.restock);
        assertThat(captor.getValue().getCreatedBy()).isEqualTo(9L);
    }

    @Test
    void adjustRejectsZeroChange(){
        Customer admin = customer(9L, Role.ADMIN);
        when(currentUserService.getCurrentCustomer()).thenReturn(admin);

        assertThatThrownBy(() -> inventoryService.adjust(adjustment(5L, 0, InventoryReason.adjustment, null)))
            .isInstanceOf(InvalidInventoryAdjustmentException.class)
            .hasMessage("changeQty must not be zero");

        verifyNoInteractions(productVariantRepository, inventoryTransactionRepository);
    }

    @Test
    void adjustRejectsSaleReason(){
        Customer admin = customer(9L, Role.ADMIN);
        when(currentUserService.getCurrentCustomer()).thenReturn(admin);

        assertThatThrownBy(() -> inventoryService.adjust(adjustment(5L, -1, InventoryReason.sale, null)))
            .isInstanceOf(InvalidInventoryAdjustmentException.class)
            .hasMessage("Sales are recorded automatically from orders");

        verifyNoInteractions(productVariantRepository, inventoryTransactionRepository);
    }

    @Test
    void adjustRejectsNegativeResultingStock(){
        Customer admin = customer(9L, Role.ADMIN);
        ProductVariant variant = variant(5L, 2);

        when(currentUserService.getCurrentCustomer()).thenReturn(admin);
        when(productVariantRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(variant));

        assertThatThrownBy(() -> inventoryService.adjust(adjustment(5L, -3, InventoryReason.damage, "Broken")))
            .isInstanceOf(InsufficientStockException.class)
            .hasMessageContaining("Insufficient stock");

        verify(productVariantRepository, never()).save(any(ProductVariant.class));
        verify(inventoryTransactionRepository, never()).save(any(InventoryTransaction.class));
    }

    @Test
    void recordSaleDecrementsStockAndWritesLedger(){
        ProductVariant variant = variant(5L, 5);

        inventoryService.recordSale(variant, 2, 10L, 1L, null);

        assertThat(variant.getStockQuantity()).isEqualTo(3);

        ArgumentCaptor<InventoryTransaction> captor = ArgumentCaptor.forClass(InventoryTransaction.class);
        verify(inventoryTransactionRepository).save(captor.capture());
        assertThat(captor.getValue().getVariantId()).isEqualTo(5L);
        assertThat(captor.getValue().getChangeQty()).isEqualTo(-2);
        assertThat(captor.getValue().getReason()).isEqualTo(InventoryReason.sale);
        assertThat(captor.getValue().getOrderId()).isEqualTo(10L);
        assertThat(captor.getValue().getCreatedBy()).isEqualTo(1L);
    }

    @Test
    void recordSaleRejectsInsufficientStock(){
        ProductVariant variant = variant(5L, 1);

        assertThatThrownBy(() -> inventoryService.recordSale(variant, 2, 10L, 1L, null))
            .isInstanceOf(InsufficientStockException.class)
            .hasMessageContaining("Insufficient stock");

        verify(productVariantRepository, never()).save(any(ProductVariant.class));
        verifyNoInteractions(inventoryTransactionRepository);
    }

    @Test
    void closeOrderRestoresRemainingStock(){
        ProductVariant variant = variant(5L, 10);

        when(inventoryTransactionRepository.findByOrderIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(
            transaction(5L, -5, InventoryReason.sale, 10L),
            transaction(5L, 2, InventoryReason.returned, 10L)
        ));
        when(productVariantRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(variant));
        when(inventoryTransactionRepository.save(any(InventoryTransaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        inventoryService.closeOrder(10L, 1L, "Order 10 deleted");

        assertThat(variant.getStockQuantity()).isEqualTo(13);

        ArgumentCaptor<InventoryTransaction> captor = ArgumentCaptor.forClass(InventoryTransaction.class);
        verify(inventoryTransactionRepository).save(captor.capture());
        assertThat(captor.getValue().getChangeQty()).isEqualTo(3);
        assertThat(captor.getValue().getReason()).isEqualTo(InventoryReason.cancellation);
        assertThat(captor.getValue().getOrderId()).isEqualTo(10L);
        assertThat(captor.getValue().getCreatedBy()).isEqualTo(1L);
        assertThat(captor.getValue().getNote()).isEqualTo("Order 10 deleted");
    }

    private Customer customer(Long id, Role role){
        Customer customer = new Customer();
        customer.setId(id);
        customer.setUserName("Test " + role);
        customer.setEmail("user@test.local");
        customer.setPhone("012345678");
        customer.setRole(role);
        return customer;
    }

    private ProductVariant variant(Long id, int stock){
        ProductVariant variant = new ProductVariant();
        variant.setId(id);
        variant.setSku("SKU-" + id);
        variant.setVariantName("Variant " + id);
        variant.setPrice(new BigDecimal("19.99"));
        variant.setCost(new BigDecimal("9.50"));
        variant.setStockQuantity(stock);
        variant.setIsActive(true);
        return variant;
    }

    private InventoryAdjustmentRequest adjustment(Long variantId, int changeQty, InventoryReason reason, String note){
        InventoryAdjustmentRequest request = new InventoryAdjustmentRequest();
        request.setVariantId(variantId);
        request.setChangeQty(changeQty);
        request.setReason(reason);
        request.setNote(note);
        return request;
    }

    private InventoryTransaction transaction(Long variantId, int changeQty, InventoryReason reason, Long orderId){
        InventoryTransaction transaction = new InventoryTransaction();
        transaction.setVariantId(variantId);
        transaction.setChangeQty(changeQty);
        transaction.setReason(reason);
        transaction.setOrderId(orderId);
        transaction.setCreatedBy(1L);
        transaction.setCreatedAt(LocalDateTime.now());
        return transaction;
    }
}
