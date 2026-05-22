package com.campus.bike.dao;

import com.campus.bike.entity.Bicycle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BicycleRepository extends JpaRepository<Bicycle, Long> {
    Optional<Bicycle> findByBikeNumber(String bikeNumber);
    List<Bicycle> findByStatus(Bicycle.BikeStatus status);
    boolean existsByBikeNumber(String bikeNumber);

    @Query("SELECT b FROM Bicycle b")
    List<Bicycle> findAllWithLocation();
}