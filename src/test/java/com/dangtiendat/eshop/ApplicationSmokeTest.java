package com.dangtiendat.eshop;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ApplicationSmokeTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void applicationExposesHealthStatus() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application").value("eshop-ai"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void homePageRendersWithTheStylesheet() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(content().string(containsString("Danh mục sản phẩm")))
                .andExpect(content().string(containsString("/css/style.css")));
        mvc.perform(get("/css/style.css"))
                .andExpect(status().isOk());
    }
}
