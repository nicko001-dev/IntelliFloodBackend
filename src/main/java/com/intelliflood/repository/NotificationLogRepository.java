package com.intelliflood.repository;

import com.intelliflood.entity.NotificationLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
    Page<NotificationLog> findByAlertIdOrderByCreatedAtDesc(Long alertId, Pageable pageable);
    Page<NotificationLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
