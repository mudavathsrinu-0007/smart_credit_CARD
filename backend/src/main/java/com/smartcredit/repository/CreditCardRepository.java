package com.smartcredit.repository;

import com.smartcredit.entity.CreditCard;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CreditCardRepository extends JpaRepository<CreditCard, Long> {

    Optional<CreditCard> findByCardNumberFingerprint(String cardNumberFingerprint);

    @Query("SELECT c FROM CreditCard c JOIN FETCH c.customer WHERE c.customer.id = :customerId ORDER BY c.createdAt DESC")
    List<CreditCard> findByCustomerIdOrderByCreatedAtDesc(@Param("customerId") Long customerId);

    boolean existsByCardNumberFingerprint(String cardNumberFingerprint);

    boolean existsByApplicationId(Long applicationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CreditCard c JOIN FETCH c.customer WHERE c.id = :id")
    Optional<CreditCard> findWithLockById(@Param("id") Long id);
}
