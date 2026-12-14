package com.dangtiendat.eshop;

import com.dangtiendat.eshop.account.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class AccountSecurityTest {
    @Autowired MockMvc mvc;
    @Autowired AccountService accounts;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwords;

    @Test void registrationHashesPasswordAndLoginAuthenticatesAgainstDatabase() throws Exception {
        mvc.perform(post("/register").with(csrf()).param("fullName", "Test User")
                        .param("email", "New@Test.Example").param("password", "Password!123"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?registered"));
        AppUser user = users.findByEmailIgnoreCase("new@test.example").orElseThrow();
        assertThat(user.getRole()).isEqualTo(AppUser.Role.CUSTOMER);
        assertThat(passwords.matches("Password!123", user.getPasswordHash())).isTrue();
        assertThat(user.getPasswordHash()).isNotEqualTo("Password!123");
        mvc.perform(formLogin().user("new@test.example").password("Password!123"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/"));
        mvc.perform(formLogin().user("new@test.example").password("wrong"))
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test void duplicateAndInvalidRegistrationDoNotCreateAnAccount() throws Exception {
        accounts.register(new Registration("Original", "duplicate@test.example", "Password!123"));
        mvc.perform(post("/register").with(csrf()).param("fullName", "Duplicate")
                        .param("email", "DUPLICATE@test.example").param("password", "Password!123"))
                .andExpect(view().name("register")).andExpect(model().hasErrors());
        mvc.perform(post("/register").with(csrf()).param("fullName", "")
                        .param("email", "bad").param("password", "short"))
                .andExpect(view().name("register")).andExpect(model().hasErrors());
    }

    @Test void authorizationAndCsrfAreEnforcedByRealSecurityFilters() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin").with(user("customer").roles("CUSTOMER"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
        mvc.perform(get("/api/admin/example")).andExpect(status().isUnauthorized());
        mvc.perform(post("/register").param("email", "x@test.example")).andExpect(status().isForbidden());
    }
    @Test void applicationAndAssistantPageWorkWithoutExternalAiServices() throws Exception {
        mvc.perform(get("/assistant")).andExpect(status().isOk());
        mvc.perform(post("/api/assistant").with(user("buyer")).with(csrf()).contentType("application/json").content("{\"message\":\"hello\"}"))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.message").exists());
    }
}
