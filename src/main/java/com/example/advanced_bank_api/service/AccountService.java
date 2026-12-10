package com.example.advanced_bank_api.service;

import com.example.advanced_bank_api.model.AccountEntity;
import com.example.advanced_bank_api.repository.AccountRepository;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Transactional
    public AccountEntity createAccount(String ownerName, String email, BigDecimal initialDeposit) {
        String normalizedEmail = email.trim().toLowerCase();
        if (accountRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateAccountException("An account with email " + normalizedEmail + " already exists");
        }
        validateNonNegative(initialDeposit, "Initial deposit cannot be negative");
        AccountEntity entity = new AccountEntity(ownerName.trim(), normalizedEmail, initialDeposit);
        return accountRepository.save(entity);
    }

    @Transactional(readOnly = true)
    public AccountEntity getAccount(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Account " + id + " not found"));
    }

    @Transactional
    public AccountEntity deposit(Long id, BigDecimal amount) {
        validatePositive(amount);
        AccountEntity account = getAccount(id);
        account.setBalance(account.getBalance().add(amount));
        return accountRepository.save(account);
    }

    @Transactional
    public AccountEntity withdraw(Long id, BigDecimal amount) {
        validatePositive(amount);
        AccountEntity account = getAccount(id);
        if (amount.compareTo(account.getBalance()) > 0) {
            throw new InsufficientFundsException("Insufficient balance");
        }
        account.setBalance(account.getBalance().subtract(amount));
        return accountRepository.save(account);
    }

    @Transactional
    public void deleteAccount(Long id) {
        if (!accountRepository.existsById(id)) {
            throw new AccountNotFoundException("Account " + id + " not found");
        }
        accountRepository.deleteById(id);
    }

    private void validatePositive(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException("Amount must be greater than zero");
        }
    }

    private void validateNonNegative(BigDecimal value, String message) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidAmountException(message);
        }
    }

    public static class AccountNotFoundException extends RuntimeException {
        public AccountNotFoundException(String message) { super(message); }
    }

    public static class DuplicateAccountException extends RuntimeException {
        public DuplicateAccountException(String message) { super(message); }
    }

    public static class InsufficientFundsException extends RuntimeException {
        public InsufficientFundsException(String message) { super(message); }
    }

    public static class InvalidAmountException extends RuntimeException {
        public InvalidAmountException(String message) { super(message); }
    }
}