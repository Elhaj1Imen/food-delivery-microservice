package com.pi.RestaurantService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/restaurants")
@RequiredArgsConstructor
public class RestaurantController {

    private final RestaurantService restaurantService;

    // ---------- Restaurants ----------

    @PostMapping
    public ResponseEntity<Restaurant> createRestaurant(@Valid @RequestBody Restaurant restaurant) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(restaurantService.createRestaurant(restaurant));
    }

    @GetMapping
    public List<Restaurant> getAll(@RequestParam(required = false) String ville,
                                   @RequestParam(required = false) String cite) {
        return restaurantService.findAll(ville, cite);
    }

    @GetMapping("/{id}")
    public Restaurant getRestaurant(@PathVariable Long id) {
        return restaurantService.findById(id);
    }

    @PutMapping("/{id}")
    public Restaurant updateRestaurant(@PathVariable Long id,
                                       @Valid @RequestBody Restaurant restaurant) {
        return restaurantService.updateRestaurant(id, restaurant);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRestaurant(@PathVariable Long id) {
        restaurantService.deleteRestaurant(id);
    }

    // ---------- Menus ----------

    @PostMapping("/{restaurantId}/menus")
    public ResponseEntity<Menu> addMenu(@PathVariable Long restaurantId,
                                        @Valid @RequestBody Menu menu) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(restaurantService.addMenu(restaurantId, menu));
    }

    @GetMapping("/{restaurantId}/menus")
    public List<Menu> getMenus(@PathVariable Long restaurantId) {
        return restaurantService.findMenus(restaurantId);
    }

    @GetMapping("/{restaurantId}/menus/{menuId}")
    public Menu getMenu(@PathVariable Long restaurantId, @PathVariable Long menuId) {
        return restaurantService.findMenu(restaurantId, menuId);
    }

    @PutMapping("/{restaurantId}/menus/{menuId}")
    public Menu updateMenu(@PathVariable Long restaurantId, @PathVariable Long menuId,
                           @Valid @RequestBody Menu menu) {
        return restaurantService.updateMenu(restaurantId, menuId, menu);
    }

    @DeleteMapping("/{restaurantId}/menus/{menuId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMenu(@PathVariable Long restaurantId, @PathVariable Long menuId) {
        restaurantService.deleteMenu(restaurantId, menuId);
    }
}
