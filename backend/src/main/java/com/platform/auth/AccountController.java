package com.platform.auth;

import com.platform.common.security.AuthCookieService;
import com.platform.common.security.CurrentUser;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/account")
public class AccountController {

    private final AccountService accountService;
    private final CurrentUser currentUser;
    private final AuthCookieService authCookieService;

    public AccountController(
            AccountService accountService,
            CurrentUser currentUser,
            AuthCookieService authCookieService
    ) {
        this.accountService = accountService;
        this.currentUser = currentUser;
        this.authCookieService = authCookieService;
    }

    @GetMapping("/export")
    public Map<String, Object> export() {
        return accountService.export(currentUser.requireUserId());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(HttpServletResponse response) {
        UUID userId = currentUser.requireUserId();
        accountService.delete(userId);
        authCookieService.clear(response);
    }
}
