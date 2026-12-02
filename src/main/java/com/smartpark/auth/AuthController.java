package com.smartpark.auth;

import com.smartpark.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authManager;
    private final JwtService jwt;

    public AuthController(AuthenticationManager authManager, JwtService jwt) {
        this.authManager = authManager;
        this.jwt = jwt;
    }

    @PostMapping("/login")
    LoginResponse login(@Valid @RequestBody LoginRequest req) {
        // wrong credentials throw BadCredentialsException -> 401 via GlobalExceptionHandler
        authManager.authenticate(new UsernamePasswordAuthenticationToken(req.username(), req.password()));
        return new LoginResponse(jwt.generateToken(req.username()), "Bearer", jwt.expiresInSeconds());
    }
}
