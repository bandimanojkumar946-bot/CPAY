
package com.cpay.capy.service;

import com.cpay.capy.dto.RegisterRequest;
import com.cpay.capy.dto.LoginRequest;
import com.cpay.capy.dto.LoginResponse;
import com.cpay.capy.dto.RegisterResponse;
import com.cpay.capy.entity.User;
import com.cpay.capy.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        if (request == null ||
                request.getName() == null ||
                request.getName().isBlank() ||
                request.getEmail() == null ||
                request.getEmail().isBlank() ||
                request.getMobile() == null ||
                !request.getMobile().matches("[0-9]{10}") ||
                request.getPassword() == null ||
                request.getPassword().length() < 6) {

            return new RegisterResponse(
                    false,
                    "Please provide valid registration details",
                    null
            );
        }

        String email = request.getEmail().trim().toLowerCase();
        String mobile = request.getMobile().trim();

        if (userRepository.existsByEmail(email)) {
            return new RegisterResponse(
                    false,
                    "Email already registered",
                    null
            );
        }

        if (userRepository.existsByPhone(mobile)) {
            return new RegisterResponse(
                    false,
                    "Phone already registered",
                    null
            );
        }

        User newUser = new User();

        newUser.setFullName(request.getName().trim());
        newUser.setEmail(email);
        newUser.setPhone(mobile);

        newUser.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        if (request.getDateOfBirth() != null &&
                !request.getDateOfBirth().isBlank()) {

            try {
                newUser.setDateOfBirth(
                        LocalDate.parse(request.getDateOfBirth())
                );
            } catch (DateTimeParseException e) {
                return new RegisterResponse(
                        false,
                        "Invalid date of birth. Use YYYY-MM-DD format",
                        null
                );
            }
        }

        User savedUser = userRepository.save(newUser);

        return new RegisterResponse(
                true,
                "Registration successful",
                savedUser.getId()
        );
    }

    public LoginResponse login(LoginRequest request) {

        if (request == null ||
                request.getEmail() == null ||
                request.getEmail().isBlank() ||
                request.getPassword() == null ||
                request.getPassword().isBlank()) {

            return new LoginResponse(
                    false,
                    "Email and password are required",
                    null,
                    null
            );
        }

        User existingUser = userRepository
                .findByEmail(request.getEmail().trim().toLowerCase())
                .orElse(null);

        if (existingUser == null ||
                !passwordEncoder.matches(
                        request.getPassword(),
                        existingUser.getPassword())) {

            return new LoginResponse(
                    false,
                    "Invalid email or password",
                    null,
                    null
            );
        }

        LoginResponse.UserData userData =
                new LoginResponse.UserData(
                        existingUser.getId(),
                        existingUser.getFullName(),
                        existingUser.getPhone(),
                        existingUser.getEmail(),
                        existingUser.getBalance()
                );

        return new LoginResponse(
                true,
                "Login successful",
                null,
                userData
        );
    }
}
