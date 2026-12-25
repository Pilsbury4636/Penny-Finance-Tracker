package com.penuel.finance.auth;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.penuel.finance.common.CurrentUserId;
import com.penuel.finance.users.User;
import com.penuel.finance.users.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserService userService;
    private final TokenService tokenService;
    private final LoginAttemptService loginAttempts;

    public AuthController(UserService userService, TokenService tokenService, LoginAttemptService loginAttempts) {
        this.userService = userService;
        this.tokenService = tokenService;
        this.loginAttempts = loginAttempts;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String address = httpRequest.getRemoteAddr();
        loginAttempts.start(request.username(), address);
        User user = userService.authenticate(request.username(), request.password());
        loginAttempts.succeeded(request.username(), address);
        return tokenService.createToken(user.getId());
    }

    /** Cancels the token used for this request. */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal Jwt token) {
        tokenService.cancel(UUID.fromString(token.getId()));
    }

    /** Cancels all of the user's tokens, for example if one was stolen. */
    @PostMapping("/logout-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logoutAll(@CurrentUserId Long userId) {
        tokenService.cancelAll(userId);
    }
}
