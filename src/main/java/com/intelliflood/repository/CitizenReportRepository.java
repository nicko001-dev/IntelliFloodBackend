package com.intelliflood.repository;

import com.intelliflood.entity.CitizenReport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CitizenReportRepository extends JpaRepository<CitizenReport, Long> {
    Page<CitizenReport> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
    Page<CitizenReport> findByStatusAndZoneIdOrderByCreatedAtDesc(String status, Long zoneId, Pageable pageable);
    Page<CitizenReport> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
