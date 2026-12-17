
package com.cpay.capy.controller;

import com.cpay.capy.entity.User;
import com.cpay.capy.entity.Transaction;
import com.cpay.capy.repository.UserRepository;
import com.cpay.capy.repository.TransactionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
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

    // GET LOGGED-IN USER WALLET BALANCE
    @GetMapping("/balance")
    public ResponseEntity<?> getBalance(Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("balance", user.getBalance() == null
                ? BigDecimal.ZERO : user.getBalance());

        return ResponseEntity.ok(response);
    }

    // VERIFY LOGGED-IN USER SECURITY PIN
    @PostMapping("/balance/verify")
    public ResponseEntity<?> verifyBalance(
            @RequestBody(required = false) Map<String, String> request,
            Authentication authentication) {

        if (request == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Request body is required."));
        }

        String pin = request.get("pin");

        if (pin == null || !pin.matches("[0-9]{4}")) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Valid 4-digit PIN is required."));
        }

        User user = getAuthenticatedUser(authentication);

        String savedPinHash = user.getSecurityPinHash();

        if (savedPinHash == null || savedPinHash.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Please set your CPay security PIN first."));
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
        response.put("balance", user.getBalance() == null
                ? BigDecimal.ZERO : user.getBalance());

        return ResponseEntity.ok(response);
    }

    // INTERNAL DEMO WALLET TOP-UP
    @PostMapping("/demo-top-up")
    @Transactional
    public ResponseEntity<?> demoTopUp(
            @RequestBody(required = false) Map<String, Object> request,
            Authentication authentication) {

        if (request == null || request.get("amount") == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Amount is required."));
        }

        BigDecimal amount;

        try {
            amount = new BigDecimal(
                    String.valueOf(request.get("amount"))
            );

            amount = amount.setScale(2, RoundingMode.UNNECESSARY);

        } catch (NumberFormatException | ArithmeticException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid amount."));
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0
                || amount.precision() > 12
                || amount.compareTo(new BigDecimal("50000.00")) > 0) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Enter a valid amount. Maximum top-up is Rs. 50,000."));
        }

        User user = getAuthenticatedUser(authentication);

        String description = request.get("description") == null
                ? "CPay Demo Wallet Top-Up"
                : String.valueOf(request.get("description")).trim();

        if (description.isBlank() || description.length() > 255) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid description."));
        }

        BigDecimal currentBalance = user.getBalance() == null
                ? BigDecimal.ZERO : user.getBalance();

        BigDecimal newBalance = currentBalance.add(amount);

        if (newBalance.precision() > 12) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Wallet balance limit exceeded."));
        }

        user.setBalance(newBalance);
        userRepository.save(user);

        Transaction transaction = new Transaction();
        transaction.setSenderId(null);
        transaction.setReceiverId(user.getId());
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

    // GET USER FROM JWT AUTHENTICATION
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
}
