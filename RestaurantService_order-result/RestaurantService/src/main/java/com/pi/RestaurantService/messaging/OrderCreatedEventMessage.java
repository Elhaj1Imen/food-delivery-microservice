package com.pi.RestaurantService.messaging;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Message reçu d'Order sur "order-topic" (mêmes champs que côté Order). */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderCreatedEventMessage {
    private Long orderId;
    private Long restaurantId;
    private List<Long> menuIds;
    private String status;          // état de la commande au moment de l'envoi (created)
}
