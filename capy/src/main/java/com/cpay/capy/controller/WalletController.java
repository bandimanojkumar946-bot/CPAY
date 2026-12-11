
package com.cpay.capy.controller;

import com.cpay.capy.entity.User;
import com.cpay.capy.entity.Transaction;
import com.cpay.capy.repository.UserRepository;
import com.cpay.capy.repository.TransactionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/wallet")
@CrossOrigin(origins = "*")
public class WalletController {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;

    public WalletController(
            UserRepository userRepository,
            TransactionRepository transactionRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // GET WALLET BALANCE
    @GetMapping("/balance")
    public ResponseEntity<?> getBalance(@RequestParam Long userId) {

        if (userId == null || userId <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid user ID."));
        }

        User existingUser = userRepository.findById(userId)
                .orElse(null);

        if (existingUser == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "User not found."));
        }

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("balance", existingUser.getBalance() == null
                ? BigDecimal.ZERO
                : existingUser.getBalance());

        return ResponseEntity.ok(response);
    }

    // VERIFY SECURITY PIN AND SHOW BALANCE
    @PostMapping("/balance/verify")
    public ResponseEntity<?> verifyBalance(
            @RequestBody(required = false) Map<String, String> request) {

        if (request == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Request body is required."));
        }

        String userIdValue = request.get("userId");
        String pin = request.get("pin");

        if (userIdValue == null ||
                pin == null ||
                !pin.matches("[0-9]{4}")) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Valid user ID and 4-digit PIN are required."
                    ));
        }

        Long userId;

        try {
            userId = Long.parseLong(userIdValue);

            if (userId <= 0) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Invalid user ID."));
            }

        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid user ID."));
        }

        User existingUser = userRepository.findById(userId)
                .orElse(null);

        if (existingUser == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "User not found."));
        }

        String savedPinHash = existingUser.getSecurityPinHash();

        if (savedPinHash == null || savedPinHash.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Please set your CPay security PIN first."
                    ));
        }

        if (!passwordEncoder.matches(pin, savedPinHash)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "success", false,
                            "verified", false,
                            "message", "Incorrect PIN."
                    ));
        }

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("verified", true);
        response.put("balance", existingUser.getBalance() == null
                ? BigDecimal.ZERO
                : existingUser.getBalance());

        return ResponseEntity.ok(response);
    }

    // INTERNAL DEMO WALLET TOP-UP
    @PostMapping("/demo-top-up")
    @Transactional
    public ResponseEntity<?> demoTopUp(
            @RequestBody(required = false) Map<String, Object> request) {

        if (request == null ||
                request.get("userId") == null ||
                request.get("amount") == null) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message", "User ID and amount are required."));
        }

        Long userId;
        BigDecimal amount;

        try {
            userId = Long.parseLong(
                    String.valueOf(request.get("userId"))
            );

            amount = new BigDecimal(
                    String.valueOf(request.get("amount"))
            );

            amount = amount.setScale(2, RoundingMode.UNNECESSARY);

        } catch (NumberFormatException | ArithmeticException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid amount or user ID."));
        }

        if (userId <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid user ID."));
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0 ||
                amount.precision() > 12) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Enter a valid positive amount."));
        }

        User existingUser = userRepository.findById(userId)
                .orElse(null);

        if (existingUser == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "User not found."));
        }

        String description = request.get("description") == null
                ? "CPay Demo Wallet Top-Up"
                : String.valueOf(request.get("description"));

        if (description.length() > 255) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Description is too long."));
        }

        BigDecimal currentBalance = existingUser.getBalance() == null
                ? BigDecimal.ZERO
                : existingUser.getBalance();

        BigDecimal newBalance = currentBalance.add(amount);

        if (newBalance.precision() > 12) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Wallet balance limit exceeded."));
        }

        existingUser.setBalance(newBalance);
        userRepository.save(existingUser);

        Transaction transaction = new Transaction();
        transaction.setSenderId(null);
        transaction.setReceiverId(userId);
        transaction.setAmount(amount);
        transaction.setTransactionType("DEMO_TOP_UP");
        transaction.setStatus("SUCCESS");
        transaction.setDescription(description);

        Transaction savedTransaction =
                transactionRepository.save(transaction);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Demo wallet top-up successful.");
        response.put("amount", amount);
        response.put("balance", newBalance);
        response.put("transactionId", savedTransaction.getId());
        response.put("status", savedTransaction.getStatus());

        return ResponseEntity.ok(response);
    }
}
