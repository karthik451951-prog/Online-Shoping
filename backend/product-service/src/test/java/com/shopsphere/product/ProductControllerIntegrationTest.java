package com.shopsphere.product;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopsphere.product.dto.ProductRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ProductControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publicCanListProducts() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void anonymousCannotCreateProduct() throws Exception {
        ProductRequest req = validRequest();
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCreateAndRetrieveProduct() throws Exception {
        ProductRequest req = validRequest();

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Integration Test Watch"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidNegativePriceReturns400() throws Exception {
        ProductRequest req = validRequest();
        req.setPrice(new BigDecimal("-10.00"));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    private ProductRequest validRequest() {
        ProductRequest req = new ProductRequest();
        req.setName("Integration Test Watch");
        req.setDescription("Waterproof smart watch");
        req.setCategory("Electronics");
        req.setBrand("PulseFit");
        req.setPrice(new BigDecimal("3499.00"));
        req.setQuantity(15);
        req.setActive(true);
        return req;
    }
}
