package com.smartcredit.repository;

import com.smartcredit.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByCardIdOrderByCreatedAtDesc(Long cardId);
}
