package com.pi.RestaurantService;

import com.pi.RestaurantService.exception.DuplicateResourceException;
import com.pi.RestaurantService.exception.MenuNotFoundException;
import com.pi.RestaurantService.exception.RestaurantNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;
    private final MenuRepository menuRepository;

    // ---------- Restaurants ----------

    @Transactional
    public Restaurant createRestaurant(Restaurant restaurant) {
        if (restaurantRepository.existsByNomIgnoreCaseAndVilleIgnoreCase(
                restaurant.getNom(), restaurant.getVille())) {
            throw new DuplicateResourceException("Le restaurant '" + restaurant.getNom()
                    + "' existe déjà dans la ville " + restaurant.getVille());
        }
        restaurant.setId(null);
        if (restaurant.getMenus() == null) {
            restaurant.setMenus(new ArrayList<>());
        }
        restaurant.getMenus().forEach(m -> {
            m.setId(null);
            m.setRestaurant(restaurant);
        });
        return restaurantRepository.save(restaurant);
    }

    @Transactional
    public Restaurant updateRestaurant(Long id, Restaurant data) {
        Restaurant restaurant = findById(id);
        boolean sameIdentity = restaurant.getNom().equalsIgnoreCase(data.getNom())
                && restaurant.getVille().equalsIgnoreCase(data.getVille());
        if (!sameIdentity && restaurantRepository.existsByNomIgnoreCaseAndVilleIgnoreCase(
                data.getNom(), data.getVille())) {
            throw new DuplicateResourceException("Le restaurant '" + data.getNom()
                    + "' existe déjà dans la ville " + data.getVille());
        }
        restaurant.setNumero(data.getNumero());
        restaurant.setNom(data.getNom());
        restaurant.setRue(data.getRue());
        restaurant.setCite(data.getCite());
        restaurant.setVille(data.getVille());
        return restaurantRepository.save(restaurant);
    }

    @Transactional
    public void deleteRestaurant(Long id) {
        restaurantRepository.delete(findById(id));
    }

    public Restaurant findById(Long id) {
        return restaurantRepository.findById(id)
                .orElseThrow(() -> new RestaurantNotFoundException(id));
    }

    public List<Restaurant> findAll(String ville, String cite) {
        if (ville != null && cite != null) {
            return restaurantRepository.findByVilleIgnoreCaseAndCiteIgnoreCase(ville, cite);
        }
        if (ville != null) {
            return restaurantRepository.findByVilleIgnoreCase(ville);
        }
        if (cite != null) {
            return restaurantRepository.findByCiteIgnoreCase(cite);
        }
        return restaurantRepository.findAll();
    }

    // ---------- Menus ----------

    @Transactional
    public Menu addMenu(Long restaurantId, Menu menu) {
        Restaurant restaurant = findById(restaurantId);
        if (menuRepository.existsByRestaurantIdAndNomIgnoreCase(restaurantId, menu.getNom())) {
            throw new DuplicateResourceException("Le menu '" + menu.getNom()
                    + "' existe déjà pour le restaurant " + restaurantId);
        }
        menu.setId(null);
        menu.setRestaurant(restaurant);
        return menuRepository.save(menu);
    }

    public List<Menu> findMenus(Long restaurantId) {
        findById(restaurantId);
        return menuRepository.findByRestaurantId(restaurantId);
    }

    public Menu findMenu(Long restaurantId, Long menuId) {
        findById(restaurantId);
        return menuRepository.findByIdAndRestaurantId(menuId, restaurantId)
                .orElseThrow(() -> new MenuNotFoundException(menuId, restaurantId));
    }

    @Transactional
    public Menu updateMenu(Long restaurantId, Long menuId, Menu data) {
        Menu menu = findMenu(restaurantId, menuId);
        if (!menu.getNom().equalsIgnoreCase(data.getNom())
                && menuRepository.existsByRestaurantIdAndNomIgnoreCase(restaurantId, data.getNom())) {
            throw new DuplicateResourceException("Le menu '" + data.getNom()
                    + "' existe déjà pour le restaurant " + restaurantId);
        }
        menu.setNom(data.getNom());
        menu.setPrix(data.getPrix());
        return menuRepository.save(menu);
    }

    @Transactional
    public void deleteMenu(Long restaurantId, Long menuId) {
        menuRepository.delete(findMenu(restaurantId, menuId));
    }
}
