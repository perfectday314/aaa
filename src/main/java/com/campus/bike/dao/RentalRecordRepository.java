package com.campus.bike.dao;

import com.campus.bike.entity.RentalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RentalRecordRepository extends JpaRepository<RentalRecord, Long> {
    List<RentalRecord> findByUserId(Long userId);
    List<RentalRecord> findByUserIdOrderByCreateTimeDesc(Long userId);

    @Query("SELECT r FROM RentalRecord r WHERE r.user.id = ?1 AND r.status = 'ACTIVE'")
    Optional<RentalRecord> findActiveRentalByUserId(Long userId);

    @Query("SELECT r FROM RentalRecord r WHERE r.bicycle.id = ?1 AND r.status = 'ACTIVE'")
    Optional<RentalRecord> findActiveRentalByBikeId(Long bikeId);

    List<RentalRecord> findByCreateTimeBetween(LocalDateTime start, LocalDateTime end);
}