package com.pi.OrderService;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Réponse envoyée par Restaurant vers Order sur "order-result-topic". */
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
