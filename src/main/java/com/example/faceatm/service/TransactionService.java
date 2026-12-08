package com.example.faceatm.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.example.faceatm.model.Account;
import com.example.faceatm.model.Transaction;
import com.example.faceatm.model.User;

import com.example.faceatm.repository.AccountRepository;
import com.example.faceatm.repository.TransactionRepository;

@Service
public class TransactionService {

    private final AccountRepository accounts;

    private final TransactionRepository transactions;

    private final EmailService emailService;


    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public TransactionService(
            AccountRepository accounts,
            TransactionRepository transactions,
            EmailService emailService) {

        this.accounts = accounts;

        this.transactions = transactions;

        this.emailService = emailService;
    }


    // ==========================================
    // GET BANK ACCOUNT
    // ==========================================

    private Account getAccount(
            String mobile,
            String bank) {

        return accounts
                .findByUserPhoneAndBankName(mobile, bank)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Bank account not found"));
    }


    // ==========================================
    // VERIFY ATM PIN
    // ==========================================

    private void verifyPin(
            Account account,
            String pin) {

        if (pin == null ||
                !pin.matches("[0-9]{4}")) {

            throw new IllegalArgumentException(
                    "Enter a valid 4-digit ATM PIN");
        }

        if (!pin.equals(
                String.valueOf(account.getPin()))) {

            throw new IllegalArgumentException(
                    "Incorrect ATM PIN");
        }
    }


    // ==========================================
    // BALANCE ENQUIRY
    // ==========================================

    @Transactional(readOnly = true)
    public BigDecimal balance(
            String mobile,
            String bank,
            String pin) {

        Account account = getAccount(mobile, bank);

        verifyPin(account, pin);

        return account.getBalance();
    }


    // ==========================================
    // NORMAL WITHDRAWAL WITH PIN
    // ==========================================

    @Transactional
    public String withdraw(
            String mobile,
            String bank,
            String pin,
            BigDecimal amount) {

        Account account = getAccount(mobile, bank);

        verifyPin(account, pin);

        return processWithdrawal(account, amount);
    }


    // ==========================================
    // AUTHORIZED WITHDRAWAL
    // ==========================================

    @Transactional
    public String withdrawAuthorized(
            String mobile,
            String bank,
            BigDecimal amount) {

        Account account = getAccount(mobile, bank);

        return processWithdrawal(account, amount);
    }


    // ==========================================
    // PROCESS WITHDRAWAL
    // ==========================================

    private String processWithdrawal(
            Account account,
            BigDecimal amount) {

        if (amount == null ||
                amount.compareTo(
                        new BigDecimal("100")) < 0 ||
                amount.scale() > 2) {

            throw new IllegalArgumentException(
                    "Minimum withdrawal amount is ₹100");
        }


        // CHECK AVAILABLE BALANCE

        if (account.getBalance()
                .compareTo(amount) < 0) {

            throw new IllegalArgumentException(
                    "Insufficient balance");
        }


        // CALCULATE REMAINING BALANCE

        BigDecimal newBalance =
                account.getBalance().subtract(amount);


        // UPDATE ACCOUNT BALANCE

        account.setBalance(newBalance);

        accounts.save(account);


        // SAVE TRANSACTION HISTORY

        saveTransaction(
                account,
                amount,
                "WITHDRAW");


        // ======================================
        // SEND WITHDRAWAL EMAIL
        // ======================================

        User user = account.getUser();

        if (user != null) {

            String email = user.getEmail();

            String name = user.getName();

            String bankName = account.getBankName();

            String accountNumber =
                    account.getAccountNumber();


            // SEND ONLY AFTER DATABASE COMMIT

            TransactionSynchronizationManager
                    .registerSynchronization(

                        new TransactionSynchronization() {

                            @Override
                            public void afterCommit() {

                                emailService.sendWithdrawalEmail(

                                        email,

                                        name,

                                        bankName,

                                        accountNumber,

                                        amount,

                                        newBalance
                                );
                            }
                        }
                    );
        }


        return "Withdrawal successful";
    }


    // ==========================================
    // MONEY TRANSFER
    // ==========================================

    @Transactional
    public String transfer(
            String senderMobile,
            String senderBank,
            String receiverMobile,
            String receiverBank,
            BigDecimal amount) {

        if (amount == null ||
                amount.compareTo(BigDecimal.ZERO) <= 0 ||
                amount.scale() > 2) {

            throw new IllegalArgumentException(
                    "Enter a valid transfer amount");
        }

        Account sender = getAccount(
                senderMobile,
                senderBank);

        Account receiver = getAccount(
                receiverMobile,
                receiverBank);

        if (Objects.equals(
                sender.getId(),
                receiver.getId())) {

            throw new IllegalArgumentException(
                    "Cannot transfer to the same account");
        }

        if (sender.getBalance()
                .compareTo(amount) < 0) {

            throw new IllegalArgumentException(
                    "Insufficient balance");
        }


        sender.setBalance(
                sender.getBalance().subtract(amount));

        receiver.setBalance(
                receiver.getBalance().add(amount));


        accounts.save(sender);

        accounts.save(receiver);


        saveTransaction(
                sender,
                amount,
                "TRANSFER_DEBIT");

        saveTransaction(
                receiver,
                amount,
                "TRANSFER_CREDIT");


        return "Money transferred successfully";
    }


    // ==========================================
    // SAVE TRANSACTION
    // ==========================================

    private void saveTransaction(
            Account account,
            BigDecimal amount,
            String type) {

        Transaction transaction =
                new Transaction();

        transaction.setAccount(account);

        transaction.setAmount(amount);

        transaction.setType(type);

        transactions.save(transaction);
    }


    // ==========================================
    // TRANSACTION HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public List<Transaction> history(
            String mobile,
            String bank) {

        Account account = getAccount(mobile, bank);

        return transactions.findAll()
                .stream()
                .filter(transaction ->
                        transaction.getAccount() != null
                        && Objects.equals(
                                transaction.getAccount().getId(),
                                account.getId()))
                .toList();
    }
}