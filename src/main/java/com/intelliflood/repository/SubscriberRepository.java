package com.intelliflood.repository;

import com.intelliflood.entity.Subscriber;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SubscriberRepository extends JpaRepository<Subscriber, Long> {
    Optional<Subscriber> findByPhone(String phone);
    Optional<Subscriber> findByToken(String token);
    List<Subscriber> findByZoneIdAndActiveTrue(Long zoneId);
}
