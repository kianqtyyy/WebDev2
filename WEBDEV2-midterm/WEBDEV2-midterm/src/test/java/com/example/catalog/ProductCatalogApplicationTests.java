package com.example.catalog;

import com.example.catalog.repository.CategoryRepository;
import com.example.catalog.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class ProductCatalogApplicationTests {

    @Autowired private WebApplicationContext context;
    @Autowired private ProductRepository productRepository;
    @Autowired private CategoryRepository categoryRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        productRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    @Test
    void fullCatalogCrudValidationErrorHandlingPaginationAndFilteringWork() throws Exception {
        // 1. Create Category (201)
        String catResp = mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Electronics\",\"description\":\"Devices and accessories\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/categories/")))
                .andExpect(jsonPath("$.name").value("Electronics"))
                .andReturn().getResponse().getContentAsString();
        long elecId = Long.parseLong(catResp.replaceAll(".*\"id\":(\\d+).*", "$1"));

        String cat2Resp = mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Office\",\"description\":\"Stationery\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long officeId = Long.parseLong(cat2Resp.replaceAll(".*\"id\":(\\d+).*", "$1"));

        // Duplicate Category -> 409 Conflict
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Electronics\",\"description\":\"Duplicate\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 2. Create Products (201, status defaults to ACTIVE)
        String prod1Resp = mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Wireless Mouse","sku":"PROD-101","price":850.00,"stockQuantity":25,"categoryId":%d}
                                """.formatted(elecId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.categoryName").value("Electronics"))
                .andReturn().getResponse().getContentAsString();
        long prod1Id = Long.parseLong(prod1Resp.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Mechanical Keyboard","sku":"PROD-102","price":2499.00,"stockQuantity":10,"categoryId":%d}
                                """.formatted(elecId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ballpen Pack","sku":"OFF-201","price":120.00,"stockQuantity":50,"status":"DISCONTINUED","categoryId":%d}
                                """.formatted(officeId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DISCONTINUED"));

        // 3. Invalid Product payload -> 400 Bad Request with field-level errors
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"A","sku":"bad_sku","price":0,"stockQuantity":-1,"categoryId":%d}
                                """.formatted(elecId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors[*].field", hasItems("name", "sku", "price", "stockQuantity")));

        // Duplicate SKU -> 409 Conflict
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Mouse Clone","sku":"PROD-101","price":499.00,"stockQuantity":5,"categoryId":%d}
                                """.formatted(elecId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 4. Non-existent ID -> 404 Not Found
        mockMvc.perform(get("/api/products/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Product with ID 99999 not found"));

        // 5. Pagination & Sorting (GET /api/products?page=0&size=2&sort=name,asc)
        mockMvc.perform(get("/api/products?page=0&size=2&sort=name,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].name").value("Ballpen Pack"))
                .andExpect(jsonPath("$.content[1].name").value("Mechanical Keyboard"))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        // Category Filter (?categoryId=...)
        mockMvc.perform(get("/api/products?categoryId=" + elecId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(2));

        // Page Size Cap (?size=999 -> capped at 50)
        mockMvc.perform(get("/api/products?size=999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50));

        // Custom @Query status endpoint
        mockMvc.perform(get("/api/products/status/ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // Deliberate 409 when deleting Category with existing Products
        mockMvc.perform(delete("/api/categories/" + elecId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Update Product (200) + Delete Product (204)
        mockMvc.perform(put("/api/products/" + prod1Id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Wireless Mouse v2","sku":"PROD-101","price":990.00,"stockQuantity":20,"status":"ACTIVE","categoryId":%d}
                                """.formatted(elecId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Wireless Mouse v2"));

        mockMvc.perform(delete("/api/products/" + prod1Id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/products/" + prod1Id))
                .andExpect(status().isNotFound());
    }
}
