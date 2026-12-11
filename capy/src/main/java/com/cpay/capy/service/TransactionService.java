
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

        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("Invalid user ID");
        }

        return transactionRepository
                .findBySenderIdOrReceiverId(userId, userId);
    }

    // GET SENT TRANSACTIONS
    @Transactional(readOnly = true)
    public List<Transaction> getSentTransactions(Long userId) {

        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("Invalid user ID");
        }

        return transactionRepository.findBySenderId(userId);
    }

    // GET RECEIVED TRANSACTIONS
    @Transactional(readOnly = true)
    public List<Transaction> getReceivedTransactions(Long userId) {

        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("Invalid user ID");
        }

        return transactionRepository.findByReceiverId(userId);
    }

    // INTERNAL CPAY WALLET TRANSFER
    @Transactional
    public Transaction transferMoney(TransferRequest request) {

        if (request == null || !request.isValid()) {
            throw new IllegalArgumentException(
                    "Invalid transfer details"
            );
        }

        BigDecimal amount = request.getAmount();

        if (amount == null ||
                amount.compareTo(BigDecimal.ZERO) <= 0 ||
                amount.scale() > 2 ||
                amount.precision() > 12) {

            throw new IllegalArgumentException(
                    "Invalid transfer amount"
            );
        }

        User sender = userRepository.findById(request.getSenderId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Sender not found"));

        User receiver = userRepository.findById(request.getReceiverId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Receiver not found"));

        BigDecimal senderBalance = sender.getBalance();

        if (senderBalance == null ||
                senderBalance.compareTo(amount) < 0) {

            throw new IllegalArgumentException(
                    "Insufficient wallet balance"
            );
        }

        BigDecimal receiverBalance = receiver.getBalance();

        if (receiverBalance == null) {
            receiverBalance = BigDecimal.ZERO;
        }

        BigDecimal newReceiverBalance = receiverBalance.add(amount);

        if (newReceiverBalance.precision() > 12) {
            throw new IllegalArgumentException(
                    "Receiver wallet balance limit exceeded"
            );
        }

        // UPDATE WALLET BALANCES
        sender.setBalance(senderBalance.subtract(amount));
        receiver.setBalance(newReceiverBalance);

        userRepository.save(sender);
        userRepository.save(receiver);

        // CREATE TRANSACTION RECORD
        Transaction transaction = new Transaction();

        transaction.setSenderId(sender.getId());
        transaction.setReceiverId(receiver.getId());
        transaction.setAmount(amount);
        transaction.setTransactionType("WALLET_TRANSFER");
        transaction.setStatus("SUCCESS");
        transaction.setDescription(request.getDescription());

        return transactionRepository.save(transaction);
    }
}
