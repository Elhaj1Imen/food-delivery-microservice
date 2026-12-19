package com.pi.RestaurantService;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {

    List<Restaurant> findByVilleIgnoreCase(String ville);

    List<Restaurant> findByCiteIgnoreCase(String cite);

    List<Restaurant> findByVilleIgnoreCaseAndCiteIgnoreCase(String ville, String cite);

    boolean existsByNomIgnoreCaseAndVilleIgnoreCase(String nom, String ville);
}
