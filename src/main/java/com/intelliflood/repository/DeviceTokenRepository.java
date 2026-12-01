package com.intelliflood.repository;

import com.intelliflood.entity.DeviceToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface DeviceTokenRepository extends JpaRepository<DeviceToken, Long> {
    Optional<DeviceToken> findByToken(String token);

    @Query("SELECT d FROM DeviceToken d WHERE d.active = true AND (d.zoneId = :zoneId OR d.zoneId IS NULL)")
    List<DeviceToken> findActiveForZone(@Param("zoneId") Long zoneId);
}
