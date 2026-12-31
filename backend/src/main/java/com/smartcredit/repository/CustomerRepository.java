package com.smartcredit.repository;

import com.smartcredit.entity.Customer;
import com.smartcredit.enums.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByDocumentTypeAndDocumentFingerprint(DocumentType documentType, String documentFingerprint);
}
