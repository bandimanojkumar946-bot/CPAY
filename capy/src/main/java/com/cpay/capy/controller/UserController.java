
package com.cpay.capy.controller;

import com.cpay.capy.entity.User;
import com.cpay.capy.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // FIRST-TIME SECURITY PIN SETUP
    @PostMapping("/security-pin/setup")
    public ResponseEntity<Map<String, Object>> setupPin(
            @RequestBody(required = false) Map<String, String> request,
            Authentication authentication) {

        if (request == null) {
            return response(false, "Request body is required",
                    HttpStatus.BAD_REQUEST);
        }

        String pin = request.get("pin");
        String confirmPin = request.get("confirmPin");

        if (pin == null || confirmPin == null) {
            return response(false, "PIN and confirm PIN are required",
                    HttpStatus.BAD_REQUEST);
        }

        if (!pin.matches("[0-9]{4}")) {
            return response(false,
                    "CPay PIN must contain exactly 4 digits",
                    HttpStatus.BAD_REQUEST);
        }

        if (!pin.equals(confirmPin)) {
            return response(false,
                    "PIN and confirm PIN do not match",
                    HttpStatus.BAD_REQUEST);
        }

        User user = getAuthenticatedUser(authentication);

        String existingPinHash = user.getSecurityPinHash();

        if (existingPinHash != null && !existingPinHash.isBlank()) {
            return response(false, "Security PIN already exists",
                    HttpStatus.CONFLICT);
        }

        user.setSecurityPinHash(passwordEncoder.encode(pin));
        userRepository.save(user);

        return response(true,
                "CPay security PIN created successfully",
                HttpStatus.OK);
    }

    // CHANGE EXISTING SECURITY PIN
    @PutMapping("/security-pin")
    public ResponseEntity<Map<String, Object>> changePin(
            @RequestBody(required = false) Map<String, String> request,
            Authentication authentication) {

        if (request == null) {
            return response(false, "Request body is required",
                    HttpStatus.BAD_REQUEST);
        }

        String currentPin = request.get("currentPin");
        String newPin = request.get("newPin");

        if (currentPin == null || newPin == null) {
            return response(false,
                    "Current PIN and new PIN are required",
                    HttpStatus.BAD_REQUEST);
        }

        if (!currentPin.matches("[0-9]{4}") ||
                !newPin.matches("[0-9]{4}")) {
            return response(false,
                    "PIN must contain exactly 4 digits",
                    HttpStatus.BAD_REQUEST);
        }

        if (currentPin.equals(newPin)) {
            return response(false, "Choose a different PIN",
                    HttpStatus.BAD_REQUEST);
        }

        User user = getAuthenticatedUser(authentication);

        String savedPin = user.getSecurityPinHash();

        if (savedPin == null || savedPin.isBlank() ||
                !passwordEncoder.matches(currentPin, savedPin)) {
            return response(false, "Current PIN is incorrect",
                    HttpStatus.UNAUTHORIZED);
        }

        user.setSecurityPinHash(passwordEncoder.encode(newPin));
        userRepository.save(user);

        return response(true,
                "CPay security PIN changed successfully",
                HttpStatus.OK);
    }

    // GET LOGGED-IN USER FROM JWT
    private User getAuthenticatedUser(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please login first."
            );
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Authenticated user not found."
                        ));
    }

    // COMMON RESPONSE
    private ResponseEntity<Map<String, Object>> response(
            boolean success,
            String message,
            HttpStatus status) {

        Map<String, Object> result = new HashMap<>();

        result.put("success", success);
        result.put("message", message);

        return ResponseEntity.status(status).body(result);
    }
}
