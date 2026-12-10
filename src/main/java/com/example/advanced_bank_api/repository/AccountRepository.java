package com.example.advanced_bank_api.repository;

import com.example.advanced_bank_api.model.AccountEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<AccountEntity, Long> {
    boolean existsByEmailIgnoreCase(String email);
}
    