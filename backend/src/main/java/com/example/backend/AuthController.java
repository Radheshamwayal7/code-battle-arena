package com.example.backend;

import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AccountRepository accounts;
    private final JwtService jwt;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();

    public AuthController(AccountRepository accounts, JwtService jwt) {
        this.accounts = accounts;
        this.jwt = jwt;
    }

    @PostMapping("/register")
    public AuthResponse register(@RequestBody AuthRequest request) {
        String name = request.username();
        String password = request.password();
        if (name == null || !name.matches("[A-Za-z0-9_]{3,20}")
                || password == null || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Username: 3-20 letters or numbers. Password: at least 8 characters.");
        }
        if (accounts.findByUsernameIgnoreCase(name).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is taken");
        }
        accounts.save(new Account(name, passwords.encode(password)));
        return new AuthResponse(name, jwt.createToken(name));
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody AuthRequest request) {
        var account = request.username() == null ? null
                : accounts.findByUsernameIgnoreCase(request.username()).orElse(null);
        if (account == null || request.password() == null
                || !passwords.matches(request.password(), account.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong username or password");
        }
        return new AuthResponse(account.getUsername(), jwt.createToken(account.getUsername()));
    }
}