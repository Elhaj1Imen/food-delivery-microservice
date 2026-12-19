package com.pi.OrderService;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Écoute la réponse de Restaurant. */
@Component
@RequiredArgsConstructor
public class OrderResponseListener {

    private final OrderService orderService;

    @KafkaListener(topics = "order-result-topic", groupId = "order")
    public void consume(OrderResultEventMessage response) {
        System.out.println("Réponse reçue de Restaurant: " + response);
        orderService.handleRestaurantResponse(response);
    }
}
