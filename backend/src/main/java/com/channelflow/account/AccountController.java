package com.channelflow.account;

import java.security.Principal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class AccountController {
    record Signup(@NotBlank @Email @Size(max = 254) String email,
                  @NotBlank @Size(min = 10, max = 64) String password,
                  @NotBlank @Size(max = 30) String displayName) {
        public String toString() { return "Signup[redacted]"; }
    }

    record Me(String userId, String displayName) {}
    record Csrf(String headerName, String token) {}

    private final AccountService accounts;

    AccountController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/auth/csrf")
    Csrf csrf(CsrfToken token) {
        return new Csrf(token.getHeaderName(), token.getToken());
    }

    @PostMapping("/auth/signup")
    @ResponseStatus(HttpStatus.CREATED)
    void signup(@Valid @RequestBody Signup request) {
        accounts.signup(request.email(), request.password(), request.displayName());
    }

    @GetMapping("/me")
    Me me(Principal principal) {
        String userId = principal.getName();
        return new Me(userId, accounts.displayName(userId));
    }
}
