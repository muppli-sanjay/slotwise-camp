package com.booking.service;

import com.booking.dto.LoginRequest;
import com.booking.dto.LoginResponse;
import com.booking.exception.UnauthorizedException;
import com.booking.model.User;
import com.booking.repository.UserRepository;
import com.booking.repository.UserRepository.UserCredentials;
import com.booking.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    // The same message for "no such email" and "wrong password", so an attacker cannot find out which emails exist
    private static final String BAD_LOGIN = "Invalid email or password";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        UserCredentials credentials = userRepository
                .findCredentialsByEmail(request.email().trim())
                .orElseThrow(() -> new UnauthorizedException(BAD_LOGIN));

        if (credentials.passwordHash() == null|| !passwordEncoder.matches(request.password(), credentials.passwordHash())) {
            throw new UnauthorizedException(BAD_LOGIN);
        }

        User user = credentials.user();
        return new LoginResponse(jwtService.generateToken(user.userId(), user.role()),user.userId(), user.name(), user.role());
    }
}