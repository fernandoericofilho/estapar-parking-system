package com.estapar.parking.repository;

import com.estapar.parking.domain.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    @org.springframework.data.jpa.repository.Query("""
            select v from Vehicle v
            where v.licensePlate = :licensePlate and v.exitTime is null
            """)
    Optional<Vehicle> findByLicensePlateAndExitTimeIsNull(String licensePlate);

    @org.springframework.data.jpa.repository.Query("""
            select coalesce(sum(v.chargeAmount), 0)
            from Vehicle v
            where v.spot.sector.name = :sector
            and function('date', v.exitTime) = :date
            """)
    BigDecimal sumRevenueBySectorAndDate(String sector, LocalDate date);
}
