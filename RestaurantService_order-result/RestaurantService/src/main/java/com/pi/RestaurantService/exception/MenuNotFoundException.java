package com.pi.RestaurantService.exception;

public class MenuNotFoundException extends RuntimeException {
    public MenuNotFoundException(Long menuId, Long restaurantId) {
        super("Menu introuvable : " + menuId + " (restaurant " + restaurantId + ")");
    }
}
