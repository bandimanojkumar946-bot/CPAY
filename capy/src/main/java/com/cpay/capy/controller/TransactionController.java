
package com.cpay.capy.controller;

import com.cpay.capy.dto.TransferRequest;
import com.cpay.capy.entity.Transaction;
import com.cpay.capy.entity.User;
import com.cpay.capy.repository.UserRepository;
import com.cpay.capy.service.TransactionService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
@CrossOrigin(origins = "*")
public class TransactionController {

    private final TransactionService transactionService;
    private final UserRepository userRepository;

    public TransactionController(
            TransactionService transactionService,
            UserRepository userRepository) {

        this.transactionService = transactionService;
        this.userRepository = userRepository;
    }

    // GET ALL LOGGED-IN USER TRANSACTIONS
    @GetMapping
    public List<Transaction> getTransactions(
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return transactionService.getUserTransactions(user.getId());
    }

    // GET SENT TRANSACTIONS
    @GetMapping("/sent")
    public List<Transaction> getSentTransactions(
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return transactionService.getSentTransactions(user.getId());
    }

    // GET RECEIVED TRANSACTIONS
    @GetMapping("/received")
    public List<Transaction> getReceivedTransactions(
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        return transactionService.getReceivedTransactions(user.getId());
    }

    // INTERNAL CPAY WALLET TRANSFER
    @PostMapping("/transfer")
    public Transaction transferMoney(
            @RequestBody(required = false) TransferRequest request,
            Authentication authentication) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transfer details are required."
            );
        }

        User sender = getAuthenticatedUser(authentication);

        // Sender ID is always taken from JWT user.
        // Client-supplied sender ID is ignored.
        request.setSenderId(sender.getId());

        if (!request.isValid()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid transfer details."
            );
        }

        try {
            return transactionService.transferMoney(request);

        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    // GET LOGGED-IN USER FROM JWT
    private User getAuthenticatedUser(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please login first."
            );
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Authenticated user not found."
                        ));
    }
}
