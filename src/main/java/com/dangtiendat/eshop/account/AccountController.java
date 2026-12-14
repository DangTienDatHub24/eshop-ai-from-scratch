package com.dangtiendat.eshop.account;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class AccountController {
    private final AccountService accounts;
    public AccountController(AccountService accounts) { this.accounts = accounts; }

    @GetMapping("/login") public String login() { return "login"; }

    @GetMapping("/register")
    public String registration(Model model) {
        model.addAttribute("registration", new Registration("", "", ""));
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registration") Registration request, BindingResult errors) {
        if (errors.hasErrors()) return "register";
        try {
            accounts.register(request);
            return "redirect:/login?registered";
        } catch (ResponseStatusException invalid) {
            errors.reject("registration", invalid.getReason());
            return "register";
        }
    }
}
