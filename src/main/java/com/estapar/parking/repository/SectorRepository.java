package com.estapar.parking.repository;

import com.estapar.parking.domain.Sector;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface SectorRepository extends JpaRepository<Sector, Long> {

    @Query("select s from Sector s where s.name = :name")
    Optional<Sector> findByName(String name);
}
