package com.booking.service;

import com.booking.dto.CreateUserRequest;
import com.booking.exception.NotFoundException;
import com.booking.model.User;
import com.booking.repository.UserRepository;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }

    public User getById(int userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " not found"));
    }

    // Only the BCrypt hash is stored, never the password
    public User create(CreateUserRequest request) {
        return userRepository.insert(
                new User(0, request.name().trim(), request.email().trim(), request.role()),
                passwordEncoder.encode(request.password()));
    }
    // Only the BCrypt hash is stored. Works for a first password and for a reset.
    public void setPassword(int userId, String newPassword) {
        if (!userRepository.updatePasswordHash(userId, passwordEncoder.encode(newPassword))) {
            throw new NotFoundException("User " + userId + " not found");
        }
    }
}