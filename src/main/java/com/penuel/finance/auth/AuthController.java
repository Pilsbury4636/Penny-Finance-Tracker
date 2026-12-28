package com.penuel.finance.auth;

import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.penuel.finance.common.CurrentUserId;
import com.penuel.finance.demo.DemoService;
import com.penuel.finance.users.User;
import com.penuel.finance.users.UserResponse;
import com.penuel.finance.users.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserService userService;
    private final TokenService tokenService;
    private final LoginAttemptService loginAttempts;
    private final DemoService demoService;

    public AuthController(UserService userService, TokenService tokenService, LoginAttemptService loginAttempts,
            DemoService demoService) {
        this.userService = userService;
        this.tokenService = tokenService;
        this.loginAttempts = loginAttempts;
        this.demoService = demoService;
    }

    /** Login for apps: returns the token, which the app sends in the Authorization header. */
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        return tokenService.createToken(checkPassword(request, httpRequest).getId());
    }

    /** Login for the website: puts the token in a cookie and never shows it to JavaScript. */
    @PostMapping("/web-login")
    public ResponseEntity<UserResponse> webLogin(@Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        User user = checkPassword(request, httpRequest);
        LoginResponse login = tokenService.createToken(user.getId());
        return loggedIn(user, login);
    }

    /**
     * Logs a visitor in to a new demo user. It needs the custom header, so another website can't use it to
     * swap someone's login for a demo.
     */
    @PostMapping(path = "/demo", headers = WebLoginCookie.REQUIRED_HEADER)
    public ResponseEntity<UserResponse> demo(HttpServletRequest httpRequest) {
        loginAttempts.startSignUp(httpRequest.getRemoteAddr());
        DemoService.Demo demo = demoService.start();
        return loggedIn(demo.user(), demo.login());
    }

    /** Cancels the token used for this request. */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal Jwt token) {
        tokenService.cancel(UUID.fromString(token.getId()));
        return loggedOut();
    }

    /** Cancels all of the user's tokens, for example if one was stolen. */
    @PostMapping("/logout-all")
    public ResponseEntity<Void> logoutAll(@CurrentUserId Long userId) {
        tokenService.cancelAll(userId);
        return loggedOut();
    }

    private User checkPassword(LoginRequest request, HttpServletRequest httpRequest) {
        String address = httpRequest.getRemoteAddr();
        loginAttempts.start(request.username(), address);
        User user = userService.authenticate(request.username(), request.password());
        loginAttempts.succeeded(request.username(), address);
        return user;
    }

    private static ResponseEntity<UserResponse> loggedIn(User user, LoginResponse login) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, WebLoginCookie.create(login).toString())
                .body(UserResponse.from(user));
    }

    private static ResponseEntity<Void> loggedOut() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, WebLoginCookie.remove().toString())
                .build();
    }
}
