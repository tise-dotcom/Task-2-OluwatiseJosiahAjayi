package com.example.advanced_bank_api.controller;

import com.example.advanced_bank_api.model.AccountEntity;
import com.example.advanced_bank_api.service.AccountService;
import com.example.advanced_bank_api.service.DuplicateAccountException;
import com.example.advanced_bank_api.service.AccountNotFoundException;
import com.example.advanced_bank_api.service.InsufficientFundsException;
import com.example.advanced_bank_api.service.InvalidAmountException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/accounts")
public class AccountController {

    public record CreateAccountRequest(
            @NotBlank String ownerName,
            @NotBlank @Email String email,
            @NotNull @DecimalMin(value = "0.0", inclusive = true) BigDecimal initialDeposit
    ) {}

    public record AmountRequest(
            @NotNull @DecimalMin(value = "0.01", inclusive = true) BigDecimal amount
    ) {}

    public record AccountResponse(Long id, String ownerName, String email, BigDecimal balance) {
        static AccountResponse from(AccountEntity e) {
            return new AccountResponse(e.getId(), e.getOwnerName(), e.getEmail(), e.getBalance());
        }
    }

    public record ErrorResponse(String error) {}

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest req) {
        AccountEntity created = accountService.createAccount(req.ownerName(), req.email(), req.initialDeposit());
        return ResponseEntity.created(URI.create("/accounts/" + created.getId())).body(AccountResponse.from(created));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getAccount(@PathVariable Long id) {
        return ResponseEntity.ok(AccountResponse.from(accountService.getAccount(id)));
    }

    @PostMapping("/{id}/deposit")
    public ResponseEntity<AccountResponse> deposit(@PathVariable Long id, @Valid @RequestBody AmountRequest req) {
        return ResponseEntity.ok(AccountResponse.from(accountService.deposit(id, req.amount())));
    }

    @PostMapping("/{id}/withdraw")
    public ResponseEntity<AccountResponse> withdraw(@PathVariable Long id, @Valid @RequestBody AmountRequest req) {
        return ResponseEntity.ok(AccountResponse.from(accountService.withdraw(id, req.amount())));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAccount(@PathVariable Long id) {
        accountService.deleteAccount(id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(AccountNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(AccountNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(ex.getMessage()));
    }

    @ExceptionHandler(DuplicateAccountException.class)
    public ResponseEntity<ErrorResponse> handleConflict(DuplicateAccountException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse(ex.getMessage()));
    }

    @ExceptionHandler({InvalidAmountException.class, InsufficientFundsException.class, MethodArgumentNotValidException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception ex) {
        String msg = ex instanceof MethodArgumentNotValidException manv && manv.getBindingResult().getFieldError() != null
                ? manv.getBindingResult().getFieldError().getDefaultMessage()
                : ex.getMessage();
        return ResponseEntity.badRequest().body(new ErrorResponse(msg));
    }
}
