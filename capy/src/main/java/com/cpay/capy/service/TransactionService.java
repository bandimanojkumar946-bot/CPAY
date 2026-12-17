
package com.cpay.capy.service;

import com.cpay.capy.dto.TransferRequest;
import com.cpay.capy.entity.Transaction;
import com.cpay.capy.entity.User;
import com.cpay.capy.repository.TransactionRepository;
import com.cpay.capy.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public TransactionService(
            TransactionRepository transactionRepository,
            UserRepository userRepository) {

        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    // GET ALL USER TRANSACTIONS
    @Transactional(readOnly = true)
    public List<Transaction> getUserTransactions(Long userId) {

        validateUserId(userId);

        return transactionRepository
                .findBySenderIdOrReceiverId(userId, userId);
    }

    // GET SENT TRANSACTIONS
    @Transactional(readOnly = true)
    public List<Transaction> getSentTransactions(Long userId) {

        validateUserId(userId);

        return transactionRepository.findBySenderId(userId);
    }

    // GET RECEIVED TRANSACTIONS
    @Transactional(readOnly = true)
    public List<Transaction> getReceivedTransactions(Long userId) {

        validateUserId(userId);

        return transactionRepository.findByReceiverId(userId);
    }

    // INTERNAL CPAY WALLET TRANSFER
    @Transactional
    public Transaction transferMoney(TransferRequest request) {

        if (request == null || !request.isValid()) {
            throw new IllegalArgumentException(
                    "Invalid transfer details."
            );
        }

        Long senderId = request.getSenderId();
        Long receiverId = request.getReceiverId();
        BigDecimal amount = request.getAmount();

        validateUserId(senderId);
        validateUserId(receiverId);

        if (senderId.equals(receiverId)) {
            throw new IllegalArgumentException(
                    "You cannot send money to yourself."
            );
        }

        if (amount == null ||
                amount.compareTo(BigDecimal.ZERO) <= 0 ||
                amount.scale() > 2 ||
                amount.precision() > 12) {

            throw new IllegalArgumentException(
                    "Invalid transfer amount."
            );
        }

        String description = request.getDescription();

        if (description != null && description.length() > 255) {
            throw new IllegalArgumentException(
                    "Transaction description is too long."
            );
        }

        // FETCH SENDER
        User sender = userRepository.findById(senderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Sender not found."));

        // FETCH RECEIVER
        User receiver = userRepository.findById(receiverId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Receiver not found."));

        BigDecimal senderBalance = sender.getBalance() == null
                ? BigDecimal.ZERO : sender.getBalance();

        BigDecimal receiverBalance = receiver.getBalance() == null
                ? BigDecimal.ZERO : receiver.getBalance();

        // CHECK SENDER BALANCE
        if (senderBalance.compareTo(amount) < 0) {
            throw new IllegalArgumentException(
                    "Insufficient wallet balance."
            );
        }

        // CALCULATE NEW BALANCES
        BigDecimal newSenderBalance = senderBalance.subtract(amount);
        BigDecimal newReceiverBalance = receiverBalance.add(amount);

        if (newSenderBalance.precision() > 12 ||
                newReceiverBalance.precision() > 12) {

            throw new IllegalArgumentException(
                    "Wallet balance limit exceeded."
            );
        }

        // UPDATE BOTH WALLETS
        sender.setBalance(newSenderBalance);
        receiver.setBalance(newReceiverBalance);

        userRepository.save(sender);
        userRepository.save(receiver);

        // SAVE TRANSACTION RECORD
        Transaction transaction = new Transaction();

        transaction.setSenderId(sender.getId());
        transaction.setReceiverId(receiver.getId());
        transaction.setAmount(amount);
        transaction.setTransactionType("WALLET_TRANSFER");
        transaction.setStatus("SUCCESS");

        transaction.setDescription(
                description == null || description.isBlank()
                        ? "CPay Wallet Transfer"
                        : description.trim()
        );

        return transactionRepository.save(transaction);
    }

    // USER ID VALIDATION
    private void validateUserId(Long userId) {

        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("Invalid user ID.");
        }
    }
}
