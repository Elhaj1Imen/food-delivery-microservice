package com.pi.CourtierService;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourtierRepository extends JpaRepository<Courtier, String> {

    List<Courtier> findByDisponible(boolean disponible);
}
