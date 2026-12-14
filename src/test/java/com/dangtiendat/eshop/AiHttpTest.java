package com.dangtiendat.eshop;

import com.dangtiendat.eshop.ai.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc
class AiHttpTest {
    @Autowired MockMvc mvc;
    @MockitoBean AiShoppingService assistant;
    @BeforeEach void answer() { when(assistant.answer(anyString())).thenReturn(new AiShoppingService.Answer("Gợi ý đã kiểm tra", List.of())); }

    @Test void enforcesAuthenticationCsrfAndInputLimits() throws Exception {
        mvc.perform(post("/api/assistant").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"hello\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/assistant").with(user("buyer")).contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"hello\"}"))
                .andExpect(status().isForbidden());
        for (String value : List.of("", " ", "a".repeat(351))) {
            mvc.perform(post("/api/assistant").with(user("buyer")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"message\":\"" + value + "\"}"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").exists());
        }
        verifyNoInteractions(assistant);
    }
    @Test void acceptsBoundaryAndConvertsUpstreamFailureToSafeMessage() throws Exception {
        mvc.perform(post("/api/assistant").with(user("buyer")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"" + "a".repeat(350) + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.answer").value("Gợi ý đã kiểm tra"));
        when(assistant.answer("failure")).thenThrow(new RuntimeException("private provider details"));
        mvc.perform(post("/api/assistant").with(user("buyer")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"failure\"}"))
                .andExpect(status().isBadGateway()).andExpect(jsonPath("$.message").value("Trợ lý đang bận. Bạn thử lại sau nhé."));
    }
    @Test void rateLimitIsPerSessionAndReturnsRetryAfter() throws Exception {
        MockHttpSession session = new MockHttpSession();
        for (int i = 0; i < 12; i++) {
            mvc.perform(post("/api/assistant").session(session).with(user("buyer")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"hello\"}"))
                    .andExpect(status().isOk());
        }
        mvc.perform(post("/api/assistant").session(session).with(user("buyer")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"hello\"}"))
                .andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "60"));
        verify(assistant, times(12)).answer("hello");
    }
}
