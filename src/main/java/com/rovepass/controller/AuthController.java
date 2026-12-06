package com.rovepass.controller;

import com.rovepass.dto.AuthResponse;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @GetMapping("/me")
    public AuthResponse me(Authentication authentication) {
        String role = authentication.getAuthorities().iterator().next().getAuthority().substring(5);
        return new AuthResponse(authentication.getName(), role);
    }
}
