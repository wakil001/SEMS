package com.wsk.SEMS.Service;

import com.wsk.SEMS.Model.Role;
import com.wsk.SEMS.Model.User;
import com.wsk.SEMS.Repo.UserRepo;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final Logger logger = LoggerFactory.getLogger(UserService.class);

    private final UserRepo userRepo;
    private final RoleService roleService;
    private final BCryptPasswordEncoder passwordEncoder;

    public UserService(UserRepo userRepo, RoleService roleService, BCryptPasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.roleService = roleService;
        this.passwordEncoder = passwordEncoder;
    }


    @Transactional
    public User registerUser(String username, String password, String email, List<String> roleNames) {
        logger.info("Processing registration for username: {}", username);
        if (username == null || username.trim().isEmpty()) {
            logger.warn("Username is null or empty");
            throw new IllegalArgumentException("Username is required");
        }
        if (password == null || password.trim().isEmpty()) {
            logger.warn("Password is null or empty");
            throw new IllegalArgumentException("Password is required");
        }
        if (email == null || email.trim().isEmpty()) {
            logger.warn("Email is null or empty");
            throw new IllegalArgumentException("Email is required");
        }
        if (roleNames == null || roleNames.isEmpty()) {
            logger.warn("Roles are null or empty");
            throw new IllegalArgumentException("At least one role is required");
        }

        if (Optional.ofNullable(userRepo.findByUsername(username)).isPresent()) {
            logger.warn("Username already exists: {}", username);
            throw new IllegalArgumentException("Username already exists: " + username);
        }
        if (userRepo.findByEmail(email).isPresent()) {
            logger.warn("Email already exists: {}", email);
            throw new IllegalArgumentException("Email already exists: " + email);
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setEmail(email);

        List<Role> roles = roleNames.stream()
                .map(roleName -> {
                    logger.debug("Processing role: {}", roleName);
                    if (roleName == null || roleName.trim().isEmpty()) {
                        throw new IllegalArgumentException("Role name cannot be null or empty");
                    }
                    return roleService.findOrCreateRole(roleName);
                })
                .collect(Collectors.toList());
        user.setRoles(roles);

        try {
            User savedUser = userRepo.save(user);
            logger.info("User registered successfully: {}", username);
            return savedUser;
        } catch (Exception e) {
            logger.error("Failed to register user: {}", username, e);
            throw new RuntimeException("Failed to register user: " + (e.getMessage() != null ? e.getMessage() : "Unknown error"), e);
        }
    }

    public User loginUser(String username, String password) {
        User user = Optional.of(userRepo.findByUsername(username))
                .orElseThrow(() -> {
                    return new IllegalArgumentException("Invalid username or password");
                });
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("Invalid username or password");
        }

        return user;
    }
}
