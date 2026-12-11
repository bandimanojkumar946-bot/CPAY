
package com.cpay.capy.controller;

import com.cpay.capy.entity.User;
import com.cpay.capy.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
            @RequestBody(required = false) Map<String, String> request) {

        if (request == null) {
            return response(false, "Request body is required",
                    HttpStatus.BAD_REQUEST);
        }

        String userId = request.get("userId");
        String pin = request.get("pin");
        String confirmPin = request.get("confirmPin");

        if (userId == null || pin == null || confirmPin == null) {
            return response(false,
                    "User ID, PIN and confirm PIN are required",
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

        try {
            Long id = Long.parseLong(userId);

            if (id <= 0) {
                return response(false, "Invalid user ID",
                        HttpStatus.BAD_REQUEST);
            }

            User existingUser = userRepository.findById(id).orElse(null);

            if (existingUser == null) {
                return response(false, "User not found",
                        HttpStatus.NOT_FOUND);
            }

            String existingPinHash = existingUser.getSecurityPinHash();

            if (existingPinHash != null && !existingPinHash.isBlank()) {
                return response(false, "Security PIN already exists",
                        HttpStatus.CONFLICT);
            }

            existingUser.setSecurityPinHash(
                    passwordEncoder.encode(pin)
            );

            userRepository.save(existingUser);

            return response(true,
                    "CPay security PIN created successfully",
                    HttpStatus.OK);

        } catch (NumberFormatException e) {
            return response(false, "Invalid user ID",
                    HttpStatus.BAD_REQUEST);
        }
    }

    // CHANGE EXISTING SECURITY PIN
    @PutMapping("/security-pin")
    public ResponseEntity<Map<String, Object>> changePin(
            @RequestBody(required = false) Map<String, String> request) {

        if (request == null) {
            return response(false, "Request body is required",
                    HttpStatus.BAD_REQUEST);
        }

        String userId = request.get("userId");
        String currentPin = request.get("currentPin");
        String newPin = request.get("newPin");

        if (userId == null || currentPin == null || newPin == null) {
            return response(false,
                    "User ID and both PIN values are required",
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

        try {
            Long id = Long.parseLong(userId);

            if (id <= 0) {
                return response(false, "Invalid user ID",
                        HttpStatus.BAD_REQUEST);
            }

            User existingUser = userRepository.findById(id).orElse(null);

            if (existingUser == null) {
                return response(false, "User not found",
                        HttpStatus.NOT_FOUND);
            }

            String savedPin = existingUser.getSecurityPinHash();

            if (savedPin == null || savedPin.isBlank() ||
                    !passwordEncoder.matches(currentPin, savedPin)) {
                return response(false, "Current PIN is incorrect",
                        HttpStatus.UNAUTHORIZED);
            }

            existingUser.setSecurityPinHash(
                    passwordEncoder.encode(newPin)
            );

            userRepository.save(existingUser);

            return response(true,
                    "CPay security PIN changed successfully",
                    HttpStatus.OK);

        } catch (NumberFormatException e) {
            return response(false, "Invalid user ID",
                    HttpStatus.BAD_REQUEST);
        }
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
