package com.example.karyawan.controller;

import com.example.karyawan.dto.request.LoginRequest;
import com.example.karyawan.dto.request.RegisterRequest;
import com.example.karyawan.dto.response.ApiResponse;
import com.example.karyawan.dto.response.AuthResponse;
import com.example.karyawan.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Login & Register")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register user baru")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Registrasi berhasil", authService.register(request)));
    }

    @PostMapping("/login")
    @Operation(summary = "Login dan dapatkan JWT token")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Login berhasil", authService.login(request)));
    }
}
