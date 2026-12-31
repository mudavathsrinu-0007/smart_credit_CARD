package com.smartcredit.repository;

import com.smartcredit.entity.CreditApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<CreditApplication, Long> {

    Optional<CreditApplication> findBySubmissionKey(String submissionKey);

    boolean existsBySubmissionKey(String submissionKey);

    List<CreditApplication> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
