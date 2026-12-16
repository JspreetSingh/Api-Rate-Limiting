package com.example.API.Rate.Limiting.controller;

import com.example.API.Rate.Limiting.dto.LoginRequest;
import com.example.API.Rate.Limiting.security.JwtUtil;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final JwtUtil jwtUtil;

    public AuthController(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/login")
    public Map<String, String> login(@RequestBody LoginRequest request) {

        // Hardcoded users
        if (("user1".equals(request.getUsername()) &&
        "password123".equals(request.getPassword())) ||
    ("user2".equals(request.getUsername()) &&
        "password456".equals(request.getPassword()))) {

    String token = jwtUtil.generateToken(request.getUsername());
    return Map.of("token", token);
}

        throw new RuntimeException("Invalid credentials");
    }
}
