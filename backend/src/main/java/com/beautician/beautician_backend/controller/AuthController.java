
package com.beautician.beautician_backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.beautician.beautician_backend.DTO.LoginRequest;
import com.beautician.beautician_backend.DTO.LoginResponse;
import com.beautician.beautician_backend.DTO.SignupResponse;
import com.beautician.beautician_backend.model.User;
import com.beautician.beautician_backend.service.UserService;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    // Signup
    @PostMapping("/signup")
    public ResponseEntity<SignupResponse> signup(
            @RequestBody User user) {

        return ResponseEntity.ok(userService.signup(user));
    }

    // Login
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @RequestBody LoginRequest request) {

        return ResponseEntity.ok(userService.login(request));
    }
}
