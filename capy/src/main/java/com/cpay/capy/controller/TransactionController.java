
package com.cpay.capy.controller;

import com.cpay.capy.dto.TransferRequest;
import com.cpay.capy.entity.Transaction;
import com.cpay.capy.service.TransactionService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
@CrossOrigin(origins = "*")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    // GET ALL USER TRANSACTIONS
    @GetMapping("/{userId}")
    public List<Transaction> getTransactions(
            @PathVariable Long userId) {

        validateUserId(userId);

        return transactionService.getUserTransactions(userId);
    }

    // GET SENT TRANSACTIONS
    @GetMapping("/{userId}/sent")
    public List<Transaction> getSentTransactions(
            @PathVariable Long userId) {

        validateUserId(userId);

        return transactionService.getSentTransactions(userId);
    }

    // GET RECEIVED TRANSACTIONS
    @GetMapping("/{userId}/received")
    public List<Transaction> getReceivedTransactions(
            @PathVariable Long userId) {

        validateUserId(userId);

        return transactionService.getReceivedTransactions(userId);
    }

    // INTERNAL CPAY WALLET TRANSFER
    @PostMapping("/transfer")
    public Transaction transferMoney(
            @RequestBody(required = false) TransferRequest request) {

        if (request == null || !request.isValid()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid transfer details"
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

    // USER ID VALIDATION
    private void validateUserId(Long userId) {

        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid user ID"
            );
        }
    }
}
