package com.secureid.service;

import com.secureid.dto.LoginRequest;
import com.secureid.dto.TokenResponse;
import com.secureid.model.AuditAction;
import com.secureid.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuditService audit;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService, AuditService audit) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.audit = audit;
    }

    /**
     * Checks the password (BCrypt) and returns a signed token. A wrong username, wrong password
     * or disabled account all throw an AuthenticationException, answered with the same 401.
     */
    @Transactional
    public TokenResponse login(LoginRequest request) {
        Authentication authenticated = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        StaffService.normalize(request.username()), request.password()));
        audit.record(authenticated.getName(), AuditAction.LOGIN, "StaffUser", authenticated.getName());
        return jwtService.issue(authenticated);
    }
}
