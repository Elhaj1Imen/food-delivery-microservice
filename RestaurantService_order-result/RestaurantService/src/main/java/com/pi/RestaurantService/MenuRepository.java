package com.pi.RestaurantService;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MenuRepository extends JpaRepository<Menu, Long> {

    List<Menu> findByRestaurantId(Long restaurantId);

    Optional<Menu> findByIdAndRestaurantId(Long id, Long restaurantId);

    boolean existsByRestaurantIdAndNomIgnoreCase(Long restaurantId, String nom);
}
