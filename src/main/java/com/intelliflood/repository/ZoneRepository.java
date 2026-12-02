package com.intelliflood.repository;

import com.intelliflood.entity.Zone;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ZoneRepository extends JpaRepository<Zone, Long> {
    Optional<Zone> findBySlug(String slug);
    boolean existsBySlug(String slug);
    Page<Zone> findAllByOrderByCommuneAscNameAsc(Pageable pageable);
}
