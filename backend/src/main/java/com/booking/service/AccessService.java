package com.booking.service;

import com.booking.exception.ForbiddenException;
import com.booking.exception.UnauthorizedException;
import com.booking.model.Role;
import com.booking.model.User;
import com.booking.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class AccessService {

    private final UserRepository userRepository;

    public AccessService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public void requireAdmin(Integer userId) {
        if (userId == null) {
            throw new UnauthorizedException("The X-User-Id header is required");
        }
        User user = userRepository.findById(userId).orElseThrow(() -> new UnauthorizedException("Unknown user " + userId));
        if (user.role() != Role.ADMIN) {
            throw new ForbiddenException("Only an ADMIN can do this");
        }
    }
}