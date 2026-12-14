package com.dangtiendat.eshop;

import com.dangtiendat.eshop.account.*;
import com.dangtiendat.eshop.catalog.*;
import com.dangtiendat.eshop.order.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc
class CheckoutIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired AccountService accounts;
    @Autowired UserRepository users;
    @Autowired CategoryRepository categories;
    @Autowired ProductRepository products;
    @Autowired OrderRepository orders;
    @Autowired OrderService service;
    Product product;

    @BeforeEach void seed() {
        accounts.register(new Registration("Buyer", "buyer@test.example", "Password!123"));
        accounts.register(new Registration("Other", "other@test.example", "Password!123"));
        Category category = categories.save(new Category("Checkout category"));
        product = products.save(new Product("Checkout product", "Product", new BigDecimal("40000"), 10, category));
    }
    @AfterEach void clean() {
        orders.deleteAll(); products.deleteAll(); categories.deleteAll(); users.deleteAll();
    }
    CheckoutRequest request() { return new CheckoutRequest("Buyer", "0901234567", "123 Nguyen Hue, Ho Chi Minh", UUID.randomUUID().toString()); }

    @Test void browserFlowChecksOutAtDatabasePriceAndRepeatedSubmitDoesNotChargeStockTwice() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/cart/add/" + product.getId()).session(session).with(csrf()).param("quantity", "2"))
                .andExpect(redirectedUrl("/cart"));
        mvc.perform(get("/cart").session(session)).andExpect(status().isOk());
        mvc.perform(get("/checkout").session(session)).andExpect(status().is3xxRedirection());
        mvc.perform(get("/checkout").session(session).with(user("buyer@test.example"))).andExpect(status().isOk());
        String key = (String) session.getAttribute("checkoutKey");
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(post("/checkout").session(session).with(user("buyer@test.example")).with(csrf())
                            .param("recipient", "Buyer").param("phone", "0901234567").param("address", "123 Nguyen Hue, Ho Chi Minh")
                            .param("requestKey", key).param("total", "1"))
                    .andExpect(status().is3xxRedirection());
        }
        assertThat(orders.count()).isEqualTo(1);
        assertThat(orders.findAll().get(0).getTotal()).isEqualByComparingTo("80000");
        assertThat(products.findById(product.getId()).orElseThrow().getStock()).isEqualTo(8);
        Long id = orders.findAll().get(0).getId();
        mvc.perform(get("/orders/" + id).with(user("buyer@test.example"))).andExpect(status().isOk());
        mvc.perform(get("/orders").with(user("buyer@test.example"))).andExpect(status().isOk());
        mvc.perform(get("/orders/" + id).with(user("other@test.example"))).andExpect(status().isNotFound());
    }

    @Test void insufficientStockRollsBackEarlierStockChangesAndTheWholeOrder() {
        Product empty = products.save(new Product("Empty", "Out of stock", new BigDecimal("10"), 0, product.getCategory()));
        assertThatThrownBy(() -> service.place("buyer@test.example", request(), Map.of(product.getId(), 2, empty.getId(), 1)))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(products.findById(product.getId()).orElseThrow().getStock()).isEqualTo(10);
        assertThat(orders.count()).isZero();
    }

    @Test void concurrentCustomersCannotBothBuyTheLastUnit() throws Exception {
        Product last = products.save(new Product("Last unit", "One left", new BigDecimal("100"), 1, product.getCategory()));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Boolean>> results = new ArrayList<>();
            for (String email : List.of("buyer@test.example", "other@test.example")) {
                results.add(pool.submit(() -> {
                    start.await();
                    try { service.place(email, request(), Map.of(last.getId(), 1)); return true; }
                    catch (ResponseStatusException rejected) { return false; }
                }));
            }
            start.countDown();
            long successes = 0;
            for (Future<Boolean> result : results) if (result.get(15, TimeUnit.SECONDS)) successes++;
            assertThat(successes).isEqualTo(1);
            assertThat(orders.count()).isEqualTo(1);
            assertThat(products.findById(last.getId()).orElseThrow().getStock()).isZero();
        } finally { pool.shutdownNow(); }
    }

    @Test void checkoutRejectsMissingTokenAndCartRejectsNegativeQuantity() throws Exception {
        mvc.perform(post("/checkout").with(user("buyer@test.example")).with(csrf())
                        .param("recipient", "Buyer").param("phone", "0901234567").param("address", "Address here"))
                .andExpect(status().isBadRequest());
        assertThatThrownBy(() -> service.place("buyer@test.example", request(), Map.of(product.getId(), -1)))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(orders.count()).isZero();
    }

    @Test void cancellationRestoresStockExactlyOnceAndDoesNotExposeOtherCustomersOrders() {
        Long id = service.place("buyer@test.example", request(), Map.of(product.getId(), 3));
        assertThatThrownBy(() -> service.cancelMine("other@test.example", id)).isInstanceOf(ResponseStatusException.class);
        service.cancelMine("buyer@test.example", id);
        service.cancelMine("buyer@test.example", id);
        assertThat(products.findById(product.getId()).orElseThrow().getStock()).isEqualTo(10);
        assertThat(orders.findById(id).orElseThrow().getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThatThrownBy(() -> service.changeStatus(id, OrderStatus.CONFIRMED)).isInstanceOf(ResponseStatusException.class);
    }

    @Test void orderStateMachineAndRevenueOnlyCountCompletedOrders() throws Exception {
        Long id = service.place("buyer@test.example", request(), Map.of(product.getId(), 2));
        assertThat(orders.completedRevenue()).isEqualByComparingTo("0");
        assertThatThrownBy(() -> service.changeStatus(id, OrderStatus.COMPLETED)).isInstanceOf(ResponseStatusException.class);
        service.changeStatus(id, OrderStatus.CONFIRMED);
        assertThatThrownBy(() -> service.cancelMine("buyer@test.example", id)).isInstanceOf(ResponseStatusException.class);
        service.changeStatus(id, OrderStatus.SHIPPING);
        assertThatThrownBy(() -> service.changeStatus(id, OrderStatus.CANCELLED)).isInstanceOf(ResponseStatusException.class);
        service.changeStatus(id, OrderStatus.COMPLETED);
        assertThat(orders.completedRevenue()).isEqualByComparingTo("80000");
        mvc.perform(get("/admin/orders").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
    }
}
