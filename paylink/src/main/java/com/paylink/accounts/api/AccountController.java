package com.paylink.accounts.api;

import com.paylink.accounts.application.AccountService;
import com.paylink.accounts.domain.Customer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Email;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {
    private final AccountService accountService;
    public AccountController(AccountService accountService) { this.accountService = accountService; }
    public record RegisterRequest(@NotBlank String name, @NotBlank @Pattern(regexp="\\+?[0-9]{8,15}") String phone, @Email String email) {}
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Customer register(@Valid @RequestBody RegisterRequest request) { return accountService.register(request.name(), request.phone(), request.email()); }
    @GetMapping("/{id}") public Customer get(@PathVariable Long id) { return accountService.findById(id); }
    @PostMapping("/{id}/verify") public Customer verify(@PathVariable Long id) { return accountService.upgradeToVerified(id); }
    public record BlockRequest(boolean blocked, String reason) {}
    @PatchMapping("/{id}/block") public Customer block(@PathVariable Long id, @RequestBody BlockRequest request) {
        return accountService.setBlocked(id, request.blocked(), request.reason());
    }
}
