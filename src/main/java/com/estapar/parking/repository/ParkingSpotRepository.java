package com.estapar.parking.repository;

import com.estapar.parking.domain.ParkingSpot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface ParkingSpotRepository extends JpaRepository<ParkingSpot, Long> {

    @Query("select v from ParkingSpot v where v.latitude = :latitude and v.longitude = :longitude")
    Optional<ParkingSpot> findByLatitudeAndLongitude(Double latitude, Double longitude);
}
