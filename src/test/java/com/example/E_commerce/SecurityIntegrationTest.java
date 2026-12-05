package com.example.E_commerce;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.example.E_commerce.models.Category;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.InventoryReason;
import com.example.E_commerce.models.InventoryTransaction;
import com.example.E_commerce.models.Product;
import com.example.E_commerce.models.ProductVariant;
import com.example.E_commerce.models.Role;
import com.example.E_commerce.repository.CategoryRepository;
import com.example.E_commerce.repository.CustomerRepository;
import com.example.E_commerce.repository.InventoryTransactionRepository;
import com.example.E_commerce.repository.ProductRepository;
import com.example.E_commerce.repository.ProductVariantRepository;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerReposity;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private InventoryTransactionRepository inventoryTransactionRepository;

    private Customer user;
    private Customer other;
    private Customer admin;

    @BeforeEach
    void setUp(){
        user = createCustomer("user@test.local", Role.USER);
        other = createCustomer("other@test.local", Role.USER);
        admin = createCustomer("admin@test.local", Role.ADMIN);
    }

    @Test
    void publicCatalogReadsAreAnonymous() throws Exception {
        mockMvc.perform(get("/api/product")).andExpect(status().isOk());
        mockMvc.perform(get("/api/category")).andExpect(status().isOk());
    }

    @Test
    void protectedEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/customer")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/address")).andExpect(status().isUnauthorized());
    }

    @Test
    void registerReturnsCustomerAndUsableToken() throws Exception {
        String body = "{" +
            "\"userName\":\"New User\"," +
            "\"email\":\"new@test.local\"," +
            "\"phone\":\"012345678\"," +
            "\"password\":\"password123\"" +
        "}";

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.customerResponse.email").value("new@test.local"))
            .andExpect(jsonPath("$.customerResponse.role").value("USER"))
            .andExpect(jsonPath("$.tokenResponse.token").isNotEmpty())
            .andExpect(jsonPath("$.tokenResponse.tokenType").value("Bearer"))
            .andExpect(jsonPath("$.tokenResponse.expiresIn").isNumber())
            .andReturn();

        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.tokenResponse.token");

        mockMvc.perform(get("/api/customer/me")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("new@test.local"))
            .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    @WithMockUser(username = "user@test.local", roles = "USER")
    void userCannotListAllCustomers() throws Exception {
        mockMvc.perform(get("/api/customer")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user@test.local", roles = "USER")
    void userCanReadOwnProfileButNotOthers() throws Exception {
        mockMvc.perform(get("/api/customer/me"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("user@test.local"))
            .andExpect(jsonPath("$.role").value("USER"));

        mockMvc.perform(get("/api/customer/" + other.getId())).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "user@test.local", roles = "USER")
    void userCannotWriteCatalog() throws Exception {
        mockMvc.perform(post("/api/category")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Test\",\"slug\":\"test\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user@test.local", roles = "USER")
    void userCanCreateOwnAddressButNotForAnotherCustomer() throws Exception {
        mockMvc.perform(post("/api/address")
                .contentType(MediaType.APPLICATION_JSON)
                .content(addressJson(user.getId())))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.customerId").value(user.getId()));

        mockMvc.perform(post("/api/address")
                .contentType(MediaType.APPLICATION_JSON)
                .content(addressJson(other.getId())))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@test.local", roles = "ADMIN")
    void adminCanListCustomers() throws Exception {
        mockMvc.perform(get("/api/customer")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin@test.local", roles = "ADMIN")
    void adminSeesCustomerDetailsOnOrders() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/order")
                .contentType(MediaType.APPLICATION_JSON)
                .content(orderJson(user.getId())))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.customerId").value(user.getId()))
            .andExpect(jsonPath("$.customer.id").value(user.getId()))
            .andExpect(jsonPath("$.customer.userName").value("Test USER"))
            .andExpect(jsonPath("$.customer.email").value("user@test.local"))
            .andReturn();

        Number orderId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/order/" + orderId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.customer.email").value("user@test.local"));
    }

    @Test
    @WithMockUser(username = "admin@test.local", roles = "ADMIN")
    void adminListsOrdersWithCustomerDetails() throws Exception {
        mockMvc.perform(post("/api/order")
                .contentType(MediaType.APPLICATION_JSON)
                .content(orderJson(user.getId())))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/order").param("customerId", String.valueOf(user.getId())))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].customer.id").value(user.getId()))
            .andExpect(jsonPath("$[0].customer.userName").value("Test USER"))
            .andExpect(jsonPath("$[0].customer.email").value("user@test.local"));
    }

    @Test
    @WithMockUser(username = "user@test.local", roles = "USER")
    void userSeesOwnCustomerDetailsOnOrder() throws Exception {
        mockMvc.perform(post("/api/order")
                .contentType(MediaType.APPLICATION_JSON)
                .content(orderJson(user.getId())))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.customer.id").value(user.getId()))
            .andExpect(jsonPath("$.customer.email").value("user@test.local"));
    }

    @Test
    void userCannotSeeAnotherCustomersOrder() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/order")
                .with(SecurityMockMvcRequestPostProcessors.user("admin@test.local").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(orderJson(other.getId())))
            .andExpect(status().isCreated())
            .andReturn();

        Number orderId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/order/" + orderId)
                .with(SecurityMockMvcRequestPostProcessors.user("user@test.local").roles("USER")))
            .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "user@test.local", roles = "USER")
    void creatingOrderDoesNotDecreaseStockUntilPaymentIsPaid() throws Exception {
        ProductVariant variant = createVariant(10);

        MvcResult created = mockMvc.perform(post("/api/order")
                .contentType(MediaType.APPLICATION_JSON)
                .content(orderWithItemsJson(user.getId(), variant.getId(), 3)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal").value(59.97))
                .andExpect(jsonPath("$.discount").value(0.00))
                .andExpect(jsonPath("$.total").value(59.97))
                .andReturn();

        Number orderId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/order/" + orderId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items[0].variantId").value(variant.getId()))
            .andExpect(jsonPath("$.items[0].sku").value(variant.getSku()))
            .andExpect(jsonPath("$.items[0].productName").value("Cotton T-Shirt"))
            .andExpect(jsonPath("$.items[0].variantName").value("Black / Medium"))
            .andExpect(jsonPath("$.items[0].quantity").value(3))
            .andExpect(jsonPath("$.items[0].unitPrice").value(19.99))
            .andExpect(jsonPath("$.items[0].unitCost").value(9.50))
            .andExpect(jsonPath("$.items[0].subtotal").value(59.97));

        MvcResult paymentCreated = mockMvc.perform(post("/api/payment")
                .contentType(MediaType.APPLICATION_JSON)
                .content(paymentJson(orderId.longValue(), "59.97")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("pending"))
            .andReturn();

        Number paymentId = JsonPath.read(paymentCreated.getResponse().getContentAsString(), "$.id");

        ProductVariant afterPaymentCreated = productVariantRepository.findById(variant.getId()).orElseThrow();
        assertThat(afterPaymentCreated.getStockQuantity()).isEqualTo(10);
        assertThat(inventoryTransactionRepository.findByOrderIdOrderByCreatedAtDesc(orderId.longValue())).isEmpty();

        mockMvc.perform(patch("/api/payment/" + paymentId + "/status")
                .with(SecurityMockMvcRequestPostProcessors.user("admin@test.local").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"paid\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("paid"));

        ProductVariant afterPaid = productVariantRepository.findById(variant.getId()).orElseThrow();
        assertThat(afterPaid.getStockQuantity()).isEqualTo(7);

        List<InventoryTransaction> transactions = inventoryTransactionRepository.findByOrderIdOrderByCreatedAtDesc(orderId.longValue());
        assertThat(transactions).hasSize(1);

        InventoryTransaction transaction = transactions.get(0);
        assertThat(transaction.getVariantId()).isEqualTo(variant.getId());
        assertThat(transaction.getChangeQty()).isEqualTo(-3);
        assertThat(transaction.getReason()).isEqualTo(InventoryReason.sale);
        assertThat(transaction.getCreatedBy()).isEqualTo(admin.getId());
    }

    @Test
    @WithMockUser(username = "user@test.local", roles = "USER")
    void creatingOrderWithItemsRejectsInsufficientStock() throws Exception {
        ProductVariant variant = createVariant(2);

        mockMvc.perform(post("/api/order")
                .contentType(MediaType.APPLICATION_JSON)
                .content(orderWithItemsJson(user.getId(), variant.getId(), 3)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value(containsString("Insufficient stock")));

        ProductVariant unchanged = productVariantRepository.findById(variant.getId()).orElseThrow();
        assertThat(unchanged.getStockQuantity()).isEqualTo(2);
    }

    @Test
    @WithMockUser(username = "user@test.local", roles = "USER")
    void deletingPaidOrderRestoresStock() throws Exception {
        ProductVariant variant = createVariant(10);

        MvcResult created = mockMvc.perform(post("/api/order")
                .contentType(MediaType.APPLICATION_JSON)
                .content(orderWithItemsJson(user.getId(), variant.getId(), 3)))
            .andExpect(status().isCreated())
            .andReturn();

        Number orderId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        MvcResult paymentCreated = mockMvc.perform(post("/api/payment")
                .contentType(MediaType.APPLICATION_JSON)
                .content(paymentJson(orderId.longValue(), "59.97")))
                .andExpect(status().isCreated())
                .andReturn();

        Number paymentId = JsonPath.read(paymentCreated.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(patch("/api/payment/" + paymentId + "/status")
                .with(SecurityMockMvcRequestPostProcessors.user("admin@test.local").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"paid\"}"))
            .andExpect(status().isOk());

        ProductVariant afterPaid = productVariantRepository.findById(variant.getId()).orElseThrow();
        assertThat(afterPaid.getStockQuantity()).isEqualTo(7);

        mockMvc.perform(delete("/api/order/" + orderId))
            .andExpect(status().isOk());

        ProductVariant afterDelete = productVariantRepository.findById(variant.getId()).orElseThrow();
        assertThat(afterDelete.getStockQuantity()).isEqualTo(10);
    }

    @Test
    @WithMockUser(username = "user@test.local", roles = "USER")
    void orderCreationIgnoresClientDiscount() throws Exception {
        ProductVariant variant = createVariant(10);

        mockMvc.perform(post("/api/order")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" +
                    "\"customerId\":" + user.getId() + "," +
                    "\"shippingRecipientName\":\"Recipient\"," +
                    "\"shippingPhone\":\"012345678\"," +
                    "\"shippingAddressLine\":\"Street 1\"," +
                    "\"shippingCity\":\"Phnom Penh\"," +
                    "\"shippingProvince\":\"Phnom Penh\"," +
                    "\"discount\":59.97," +
                    "\"items\":[{\"variantId\":" + variant.getId() + ",\"quantity\":3}]" +
                "}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.subtotal").value(59.97))
            .andExpect(jsonPath("$.discount").value(0))
            .andExpect(jsonPath("$.total").value(59.97));
    }

    @Test
    @WithMockUser(username = "user@test.local", roles = "USER")
    void cartConversionIgnoresClientDiscount() throws Exception {
        ProductVariant variant = createVariant(10);

        MvcResult cartCreated = mockMvc.perform(post("/api/cart")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":" + user.getId() + "}"))
            .andExpect(status().isCreated())
            .andReturn();

        Number cartId = JsonPath.read(cartCreated.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/cart-items")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" +
                    "\"cartId\":" + cartId.longValue() + "," +
                    "\"variantId\":" + variant.getId() + "," +
                    "\"quantity\":3" +
                "}"))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/cart/" + cartId.longValue() + "/convert")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" +
                    "\"shippingRecipientName\":\"Recipient\"," +
                    "\"shippingPhone\":\"012345678\"," +
                    "\"shippingAddressLine\":\"Street 1\"," +
                    "\"shippingCity\":\"Phnom Penh\"," +
                    "\"shippingProvince\":\"Phnom Penh\"," +
                    "\"discount\":59.97" +
                "}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.subtotal").value(59.97))
            .andExpect(jsonPath("$.discount").value(0))
            .andExpect(jsonPath("$.total").value(59.97));
    }

    @Test
    @WithMockUser(username = "user@test.local", roles = "USER")
    void orderUpdateIgnoresClientDiscount() throws Exception {
        ProductVariant variant = createVariant(10);

        MvcResult created = mockMvc.perform(post("/api/order")
                .contentType(MediaType.APPLICATION_JSON)
                .content(orderWithItemsJson(user.getId(), variant.getId(), 3)))
            .andExpect(status().isCreated())
            .andReturn();

        Number orderId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(put("/api/order/" + orderId.longValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" +
                    "\"customerId\":" + user.getId() + "," +
                    "\"shippingRecipientName\":\"Recipient\"," +
                    "\"shippingPhone\":\"012345678\"," +
                    "\"shippingAddressLine\":\"Street 2\"," +
                    "\"shippingCity\":\"Phnom Penh\"," +
                    "\"shippingProvince\":\"Phnom Penh\"," +
                    "\"discount\":5.00" +
                "}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.subtotal").value(59.97))
            .andExpect(jsonPath("$.discount").value(0))
            .andExpect(jsonPath("$.total").value(59.97));
    }

    private Customer createCustomer(String email, Role role){
        Customer customer = new Customer();
        customer.setUserName("Test " + role);
        customer.setEmail(email);
        customer.setPhone("012345678");
        customer.setPasswordHash(passwordEncoder.encode("password123"));
        customer.setCreatedAt(LocalDateTime.now());
        customer.setRole(role);
        return customerReposity.save(customer);
    }

    private String addressJson(Long customerId){
        return "{" +
            "\"customerId\":" + customerId + "," +
            "\"recipientName\":\"Recipient\"," +
            "\"phone\":\"012345678\"," +
            "\"addressLine\":\"Street 1\"," +
            "\"city\":\"Phnom Penh\"," +
            "\"province\":\"Phnom Penh\"," +
            "\"isDefault\":false" +
        "}";
    }

    private String orderJson(Long customerId){
        ProductVariant variant = createVariant(10);
        return orderWithItemsJson(customerId, variant.getId(), 1);
    }

    private String orderWithItemsJson(Long customerId, Long variantId, int quantity){
        return "{" +
            "\"customerId\":" + customerId + "," +
            "\"shippingRecipientName\":\"Recipient\"," +
            "\"shippingPhone\":\"012345678\"," +
            "\"shippingAddressLine\":\"Street 1\"," +
            "\"shippingCity\":\"Phnom Penh\"," +
            "\"shippingProvince\":\"Phnom Penh\"," +
            "\"items\":[{\"variantId\":" + variantId + ",\"quantity\":" + quantity + "}]" +
        "}";
    }

    private String paymentJson(Long orderId, String amount){
        return "{" +
            "\"orderId\":" + orderId + "," +
            "\"method\":\"card\"," +
            "\"amount\":" + amount +
        "}";
    }

    private ProductVariant createVariant(int stock){
        Category category = new Category();
        category.setName("Clothing");
        category.setSlug("clothing-" + System.nanoTime());
        category = categoryRepository.save(category);

        Product product = new Product();
        product.setCategoryId(category.getId());
        product.setName("Cotton T-Shirt");
        product.setDescription("Test product");
        product.setIsActive(true);
        product.setCreatedAt(LocalDateTime.now());
        product = productRepository.save(product);

        ProductVariant variant = new ProductVariant();
        variant.setProductId(product.getId());
        variant.setSku("SKU-" + System.nanoTime());
        variant.setVariantName("Black / Medium");
        variant.setPrice(new BigDecimal("19.99"));
        variant.setCost(new BigDecimal("9.50"));
        variant.setStockQuantity(stock);
        variant.setIsActive(true);
        variant.setCreatedAt(LocalDateTime.now());
        return productVariantRepository.save(variant);
    }
}
