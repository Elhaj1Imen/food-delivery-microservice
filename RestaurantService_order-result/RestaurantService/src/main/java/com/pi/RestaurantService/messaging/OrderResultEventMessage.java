package com.pi.RestaurantService.messaging;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Réponse envoyée à Order sur "order-result-topic". */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderResultEventMessage {
    private Long orderId;
    private Long restaurantId;
    private boolean valid;
    private String reason;
    private String status;          // état décidé par Restaurant (accepted ou canceled)
}
