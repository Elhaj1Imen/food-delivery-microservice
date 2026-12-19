package com.pi.OrderService;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Message envoyé par Order vers Restaurant sur "order-topic". */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderCreatedEventMessage {
    private Long orderId;
    private Long restaurantId;
    private List<Long> menuIds;
    private String status;          // état de la commande au moment de l'envoi (created)
}
