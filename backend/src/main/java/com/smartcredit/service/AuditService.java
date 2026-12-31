package com.smartcredit.service;

import com.smartcredit.entity.AuditLog;
import com.smartcredit.entity.CreditCard;
import com.smartcredit.entity.Customer;
import com.smartcredit.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /** Records an audit entry inside the caller's active transaction so failures roll back atomically. */
    @Transactional(propagation = Propagation.MANDATORY)
    public AuditLog recordAction(Customer customer, CreditCard card, String action) {
        AuditLog entry = new AuditLog();
        entry.setCustomer(customer);
        entry.setCard(card);
        entry.setAction(action);
        entry.setCorrelationId(UUID.randomUUID().toString());
        AuditLog saved = auditLogRepository.save(entry);

        log.info("Recorded audit action={} cardId={} correlationId={}", action, card.getId(), saved.getCorrelationId());
        return saved;
    }
}
