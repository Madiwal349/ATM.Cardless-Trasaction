package com.example.faceatm.repository;

import com.example.faceatm.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    List<Account> findByUserPhone(String phone);
    Optional<Account> findByUserPhoneAndBankName(String phone, String bankName);
}
