package com.pi.RestaurantService.exception;

public class RestaurantNotFoundException extends RuntimeException {
    public RestaurantNotFoundException(Long id) {
        super("Restaurant introuvable : " + id);
    }
}
