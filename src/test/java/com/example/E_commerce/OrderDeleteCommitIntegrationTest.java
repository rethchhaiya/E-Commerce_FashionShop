package com.example.E_commerce;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.example.E_commerce.models.Category;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.Order;
import com.example.E_commerce.models.OrderStatus;
import com.example.E_commerce.models.PaymentStatus;
import com.example.E_commerce.models.Product;
import com.example.E_commerce.models.ProductVariant;
import com.example.E_commerce.models.Role;
import com.example.E_commerce.repository.CategoryRepository;
import com.example.E_commerce.repository.CustomerRepository;
import com.example.E_commerce.repository.InventoryTransactionRepository;
import com.example.E_commerce.repository.OrderRepository;
import com.example.E_commerce.repository.PaymentRepository;
import com.example.E_commerce.repository.ProductRepository;
import com.example.E_commerce.repository.ProductVariantRepository;
import com.example.E_commerce.repository.ShipmentRepository;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
class OrderDeleteCommitIntegrationTest {

    private static final String DELETE_REJECTION =
        "Only pending orders without payments or shipments can be deleted. Cancel or refund the order instead.";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private ShipmentRepository shipmentRepository;

    @Autowired
    private InventoryTransactionRepository inventoryTransactionRepository;

    private Customer user;
    private Customer other;
    private Customer admin;
    private Category category;
    private Product product;
    private ProductVariant variant;
    private final List<Long> orderIds = new ArrayList<>();

    @BeforeEach
    void setUp(){
        String suffix = Long.toString(System.nanoTime());

        user = createCustomer("delete-user-" + suffix + "@test.local", Role.USER);
        other = createCustomer("delete-other-" + suffix + "@test.local", Role.USER);
        admin = createCustomer("delete-admin-" + suffix + "@test.local", Role.ADMIN);

        category = new Category();
        category.setName("Delete Test " + suffix);
        category.setSlug("delete-test-" + suffix);
        category = categoryRepository.save(category);

        product = new Product();
        product.setCategoryId(category.getId());
        product.setName("Delete Test Product");
        product.setDescription("Commit integration test");
        product.setIsActive(true);
        product.setCreatedAt(LocalDateTime.now());
        product = productRepository.save(product);

        variant = new ProductVariant();
        variant.setProductId(product.getId());
        variant.setSku("DELETE-" + suffix);
        variant.setVariantName("Default");
        variant.setPrice(new BigDecimal("19.99"));
        variant.setCost(new BigDecimal("9.50"));
        variant.setStockQuantity(10);
        variant.setIsActive(true);
        variant.setCreatedAt(LocalDateTime.now());
        variant = productVariantRepository.save(variant);
    }

    @AfterEach
    void cleanUp(){
        for(Long orderId : orderIds){
            inventoryTransactionRepository.deleteAll(
                inventoryTransactionRepository.findByOrderIdOrderByCreatedAtDesc(orderId));
            shipmentRepository.deleteAll(shipmentRepository.findByOrder_Id(orderId));
            paymentRepository.deleteAll(paymentRepository.findByOrder_Id(orderId));
            orderRepository.findById(orderId).ifPresent(orderRepository::delete);
        }
        orderIds.clear();

        if(variant != null){
            productVariantRepository.deleteById(variant.getId());
        }
        if(product != null){
            productRepository.deleteById(product.getId());
        }
        if(category != null){
            categoryRepository.deleteById(category.getId());
        }
        customerRepository.deleteById(user.getId());
        customerRepository.deleteById(other.getId());
        customerRepository.deleteById(admin.getId());
    }

    @Test
    void pendingOrderWithoutPaymentsOrShipmentsIsDeleted() throws Exception {
        Long orderId = createOrder(user);

        mockMvc.perform(delete("/api/order/" + orderId)
                .with(SecurityMockMvcRequestPostProcessors.user(user.getEmail()).roles("USER")))
            .andExpect(status().isOk());

        assertThat(orderRepository.findById(orderId)).isEmpty();
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQuantity()).isEqualTo(10);
    }

    @Test
    void orderWithPaymentIsRejectedWithoutCommitTimeForeignKeyFailure() throws Exception {
        Long orderId = createOrder(user);
        Long paymentId = createPayment(orderId, user);

        mockMvc.perform(delete("/api/order/" + orderId)
                .with(SecurityMockMvcRequestPostProcessors.user(user.getEmail()).roles("USER")))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value(DELETE_REJECTION));

        assertThat(orderRepository.findById(orderId)).isPresent();
        assertThat(paymentRepository.findById(paymentId)).isPresent();
        assertThat(paymentRepository.findById(paymentId).orElseThrow().getStatus()).isEqualTo(PaymentStatus.pending);
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQuantity()).isEqualTo(10);
    }

    @Test
    void adminCannotDeleteOrderWithPayment() throws Exception {
        Long orderId = createOrder(user);
        Long paymentId = createPayment(orderId, user);

        mockMvc.perform(delete("/api/order/" + orderId)
                .with(SecurityMockMvcRequestPostProcessors.user(admin.getEmail()).roles("ADMIN")))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value(DELETE_REJECTION));

        assertThat(orderRepository.findById(orderId)).isPresent();
        assertThat(paymentRepository.findById(paymentId)).isPresent();
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQuantity()).isEqualTo(10);
    }

    @Test
    void orderWithShipmentIsRejected() throws Exception {
        Long orderId = createOrder(user);
        createShipment(orderId, admin);

        mockMvc.perform(delete("/api/order/" + orderId)
                .with(SecurityMockMvcRequestPostProcessors.user(user.getEmail()).roles("USER")))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value(DELETE_REJECTION));

        assertThat(orderRepository.findById(orderId)).isPresent();
        assertThat(shipmentRepository.findByOrder_Id(orderId)).hasSize(1);
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQuantity()).isEqualTo(10);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"paid", "shipped", "delivered", "cancelled", "refunded"})
    void nonPendingOrderIsRejected(OrderStatus status) throws Exception {
        Long orderId = createOrder(user);

        Order order = orderRepository.findById(orderId).orElseThrow();
        order.setStatus(status);
        orderRepository.saveAndFlush(order);

        mockMvc.perform(delete("/api/order/" + orderId)
                .with(SecurityMockMvcRequestPostProcessors.user(user.getEmail()).roles("USER")))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value(DELETE_REJECTION));

        assertThat(orderRepository.findById(orderId).orElseThrow().getStatus()).isEqualTo(status);
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQuantity()).isEqualTo(10);
    }

    @Test
    void userCannotDeleteAnotherCustomersOrder() throws Exception {
        Long orderId = createOrder(other);

        mockMvc.perform(delete("/api/order/" + orderId)
                .with(SecurityMockMvcRequestPostProcessors.user(user.getEmail()).roles("USER")))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message").value(containsString("Order not found")));

        assertThat(orderRepository.findById(orderId)).isPresent();
        assertThat(productVariantRepository.findById(variant.getId()).orElseThrow().getStockQuantity()).isEqualTo(10);
    }

    private Customer createCustomer(String email, Role role){
        Customer customer = new Customer();
        customer.setUserName("Delete Test " + role);
        customer.setEmail(email);
        customer.setPhone("012345678");
        customer.setPasswordHash("unused");
        customer.setCreatedAt(LocalDateTime.now());
        customer.setRole(role);
        return customerRepository.save(customer);
    }

    private Long createOrder(Customer owner) throws Exception {
        MvcResult created = mockMvc.perform(post("/api/order")
                .with(SecurityMockMvcRequestPostProcessors.user(owner.getEmail()).roles(owner.getRole().name()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" +
                    "\"customerId\":" + owner.getId() + "," +
                    "\"shippingRecipientName\":\"Recipient\"," +
                    "\"shippingPhone\":\"012345678\"," +
                    "\"shippingAddressLine\":\"Street 1\"," +
                    "\"shippingCity\":\"Phnom Penh\"," +
                    "\"shippingProvince\":\"Phnom Penh\"," +
                    "\"items\":[{\"variantId\":" + variant.getId() + ",\"quantity\":1}]" +
                "}"))
            .andExpect(status().isCreated())
            .andReturn();

        Number orderId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");
        orderIds.add(orderId.longValue());
        return orderId.longValue();
    }

    private Long createPayment(Long orderId, Customer owner) throws Exception {
        MvcResult created = mockMvc.perform(post("/api/payment")
                .with(SecurityMockMvcRequestPostProcessors.user(owner.getEmail()).roles(owner.getRole().name()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" +
                    "\"orderId\":" + orderId + "," +
                    "\"method\":\"card\"," +
                    "\"amount\":19.99" +
                "}"))
            .andExpect(status().isCreated())
            .andReturn();

        Number paymentId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");
        return paymentId.longValue();
    }

    private void createShipment(Long orderId, Customer owner) throws Exception {
        mockMvc.perform(post("/api/shipment")
                .with(SecurityMockMvcRequestPostProcessors.user(owner.getEmail()).roles(owner.getRole().name()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" +
                    "\"orderId\":" + orderId + "," +
                    "\"carrier\":\"DHL\"," +
                    "\"trackingNumber\":\"TRACK-" + System.nanoTime() + "\"" +
                "}"))
            .andExpect(status().isCreated());
    }
}
