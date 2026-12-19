package com.pi.RestaurantService.messaging;

import com.pi.RestaurantService.MenuRepository;
import com.pi.RestaurantService.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class OrderEventListener {

    private static final String RESPONSE_TOPIC = "order-result-topic";

    private final RestaurantRepository restaurantRepository;
    private final MenuRepository menuRepository;
    private final KafkaTemplate<String, OrderResultEventMessage> kafkaTemplate;

    @KafkaListener(topics = "order-topic", groupId = "restaurant")
    public void consume(OrderCreatedEventMessage event) {
        System.out.println("Message reçu: " + event);

        boolean valid = true;
        String reason = "OK";

        if (event.getRestaurantId() == null
                || !restaurantRepository.existsById(event.getRestaurantId())) {
            valid = false;
            reason = "Restaurant introuvable : " + event.getRestaurantId();
        } else if (event.getMenuIds() == null || event.getMenuIds().isEmpty()) {
            valid = false;
            reason = "Aucun menu dans la commande";
        } else {
            List<Long> missing = new ArrayList<>();
            for (Long menuId : event.getMenuIds()) {
                if (menuId == null
                        || menuRepository.findByIdAndRestaurantId(menuId, event.getRestaurantId()).isEmpty()) {
                    missing.add(menuId);
                }
            }
            if (!missing.isEmpty()) {
                valid = false;
                reason = "Menus introuvables dans ce restaurant : " + missing;
            }
        }

        OrderResultEventMessage response = new OrderResultEventMessage(
                event.getOrderId(), event.getRestaurantId(), valid, reason,
                valid ? "accepted" : "canceled");
        kafkaTemplate.send(RESPONSE_TOPIC, String.valueOf(event.getOrderId()), response);
        System.out.println("Réponse envoyée: " + response);
    }
}
