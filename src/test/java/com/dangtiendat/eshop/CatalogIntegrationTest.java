package com.dangtiendat.eshop;

import com.dangtiendat.eshop.catalog.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class CatalogIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ProductRepository products;
    @Autowired CategoryRepository categories;

    @Test void searchesFiltersSortsAndRendersRealDatabaseRows() throws Exception {
        Category desk = categories.save(new Category("Test desk"));
        Category home = categories.save(new Category("Test home"));
        products.save(new Product("Notebook test", "Paper", new BigDecimal("200"), 2, desk));
        products.save(new Product("Notebook small", "Paper", new BigDecimal("100"), 2, desk));
        products.save(new Product("Notebook home", "Paper", new BigDecimal("50"), 2, home));
        mvc.perform(get("/api/products").param("q", "NOTEBOOK").param("category", desk.getId().toString()).param("sort", "price-asc"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Notebook small"));
        mvc.perform(get("/").param("category", desk.getId().toString()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Notebook test")));
    }

    @Test void missingProductAndInvalidPagingHaveAppropriateStatuses() throws Exception {
        mvc.perform(get("/api/products/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/products").param("page", "-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/products").param("sort", "arbitrary-column")).andExpect(status().isBadRequest());
    }
}
