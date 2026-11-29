package com.pulse.controller;

import com.pulse.dto.AuthResponse;
import com.pulse.dto.LoginRequest;
import com.pulse.dto.RegisterRequest;
import com.pulse.dto.UserResponse;
import com.pulse.ratelimit.ClientIp;
import com.pulse.ratelimit.RateLimiter;
import com.pulse.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;

@Tag(name = "Auth", description = "Register, sign in, or start a one-click demo session; returns a JWT.")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final RateLimiter rateLimiter;

    @Value("${rate-limit.auth-per-minute:10}")
    private int authPerMinute;

    @Operation(summary = "Create an account and get a JWT")
    @SecurityRequirements
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request,
                                                 HttpServletRequest httpRequest) {
        limitAuth(httpRequest);
        AuthResponse response = authService.register(request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Sign in with username or email and get a JWT")
    @SecurityRequirements
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                              HttpServletRequest httpRequest) {
        limitAuth(httpRequest);
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    // One-click sign-in as a seeded demo account. ?user=bob picks a specific one.
    @Operation(summary = "Sign in as a seeded demo account, no password",
            description = "Defaults to the first demo user (bob). Copy the returned token into Authorize to try the other endpoints.")
    @SecurityRequirements
    @PostMapping("/demo")
    public ResponseEntity<AuthResponse> demoLogin(@RequestParam(required = false) String user,
                                                  HttpServletRequest httpRequest) {
        limitAuth(httpRequest);
        return ResponseEntity.ok(authService.demoLogin(user));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser() {
        Long currentUserId = extractCurrentUserId();
        UserResponse user = authService.getCurrentUser(currentUserId);
        return ResponseEntity.ok(user);
    }

    private void limitAuth(HttpServletRequest httpRequest) {
        rateLimiter.check("auth:" + ClientIp.of(httpRequest), authPerMinute, Duration.ofMinutes(1));
    }

    private Long extractCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof Long userId) {
            return userId;
        }

        if (principal instanceof String str && !str.isBlank() && !"anonymousUser".equals(str)) {
            try {
                return Long.parseLong(str);
            } catch (NumberFormatException ignored) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
            }
        }

        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
    }
}
