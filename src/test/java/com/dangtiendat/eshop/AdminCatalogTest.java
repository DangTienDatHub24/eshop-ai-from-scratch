package com.dangtiendat.eshop;

import com.dangtiendat.eshop.admin.*;
import com.dangtiendat.eshop.catalog.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class AdminCatalogTest {
    @Autowired AdminCatalogService admin;
    @Autowired CategoryRepository categories;
    @Autowired ProductRepository products;
    @Autowired MockMvc mvc;

    @Test void allAdminPagesRenderAndCustomerCannotWriteProducts() throws Exception {
        for (String path : new String[]{"/admin", "/admin/products", "/admin/products/new", "/admin/categories", "/admin/orders"}) {
            mvc.perform(get(path).with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
        }
        mvc.perform(post("/admin/products").with(user("customer").roles("CUSTOMER")).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/summary").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pending").isNumber());
    }

    @Test void adminProductFormValidatesPersistsAndCanBeEdited() throws Exception {
        Category category = categories.save(new Category("Admin test"));
        mvc.perform(post("/admin/products").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("name", "New product").param("description", "Description").param("price", "123000")
                        .param("stock", "12").param("categoryId", category.getId().toString()).param("active", "true"))
                .andExpect(redirectedUrl("/admin/products"));
        Product product = products.findAll().stream().filter(p -> p.getName().equals("New product")).findFirst().orElseThrow();
        mvc.perform(get("/admin/products/" + product.getId() + "/edit").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
        mvc.perform(post("/admin/products").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("name", "").param("price", "-1").param("stock", "-1"))
                .andExpect(view().name("admin/product-form")).andExpect(model().hasErrors());
    }

    @Test void productVersionPreventsStaleWritesAndHidingRemovesItFromPublicCatalog() {
        Category category = categories.save(new Category("Version category"));
        Long id = admin.create(new ProductForm("Version product", "Description", BigDecimal.TEN, 5, category.getId(), true, null));
        ProductForm original = admin.edit(id);
        admin.update(id, new ProductForm("Updated", "Description", BigDecimal.TEN, 6, category.getId(), true, original.version()));
        assertThatThrownBy(() -> admin.update(id, original)).isInstanceOf(ResponseStatusException.class);
        admin.deactivate(id, admin.edit(id).version());
        products.flush();
        assertThat(products.findById(id).orElseThrow().isActive()).isFalse();
    }

    @Test void categoryRejectsCaseInsensitiveDuplicateAndCannotDeleteReferencedCategory() {
        admin.saveCategory(null, new CategoryForm("Unique category"));
        assertThatThrownBy(() -> admin.saveCategory(null, new CategoryForm("UNIQUE CATEGORY"))).isInstanceOf(ResponseStatusException.class);
        Category category = categories.findAll().stream().filter(c -> c.getName().equals("Unique category")).findFirst().orElseThrow();
        admin.create(new ProductForm("Referenced", "Description", BigDecimal.TEN, 5, category.getId(), true, null));
        assertThatThrownBy(() -> admin.deleteCategory(category.getId())).isInstanceOf(ResponseStatusException.class);
    }
}
