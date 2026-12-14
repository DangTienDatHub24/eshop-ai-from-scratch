package com.dangtiendat.eshop.config;

import com.dangtiendat.eshop.account.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
public class DemoAccounts implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    public DemoAccounts(UserRepository users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
    }
    @Override @Transactional
    public void run(String... args) {
        seed("admin@eshop.test", "Quản trị demo", AppUser.Role.ADMIN);
        seed("customer@eshop.test", "Khách hàng demo", AppUser.Role.CUSTOMER);
    }
    private void seed(String email, String name, AppUser.Role role) {
        if (!users.existsByEmailIgnoreCase(email)) {
            users.save(new AppUser(email, name, passwords.encode("LocalDemo!234"), role));
        }
    }
}
