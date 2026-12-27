package com.penuel.finance.users;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.penuel.finance.auth.LoginAttemptService;
import com.penuel.finance.common.CurrentUserId;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;
    private final LoginAttemptService attempts;

    public UserController(UserService userService, LoginAttemptService attempts) {
        this.userService = userService;
        this.attempts = attempts;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@RequestBody @Valid RegisterUserRequest request, HttpServletRequest httpRequest) {
        attempts.startSignUp(httpRequest.getRemoteAddr());
        User user = userService.register(request.username(), request.email(), request.password());
        return UserResponse.from(user);
    }

    @GetMapping("/me")
    public UserResponse me(@CurrentUserId Long userId) {
        return UserResponse.from(userService.getById(userId));
    }

}