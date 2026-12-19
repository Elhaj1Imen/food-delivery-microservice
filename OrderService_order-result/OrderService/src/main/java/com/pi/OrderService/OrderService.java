package com.pi.OrderService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final String ORDER_TOPIC = "order-topic";

    private final OrderRepository orderRepository;
    private final KafkaTemplate<String, OrderCreatedEventMessage> kafkaTemplate;

    // Étapes 2 et 3 : enregistrement avec l'état created, puis message asynchrone vers Restaurant.
    // (pas de @Transactional ici : la commande doit être validée en base AVANT l'envoi du message)
    public Order createOrder(Order order) {
        order.setId(null);
        order.setStatus(OrderStatus.created);
        order.setStatusReason(null);
        Order savedOrder = orderRepository.save(order);
        sendOrderRequest(savedOrder);
        return savedOrder;
    }

    public void sendOrderRequest(Order order) {
        List<Long> menuIds = new ArrayList<>();
        if (order.getIdMenu() != null) {
            menuIds.add(order.getIdMenu());
        }
        if (order.getLineItems() != null) {
            for (OrderLineItems item : order.getLineItems()) {
                if (item.getIdMenu() != null && !menuIds.contains(item.getIdMenu())) {
                    menuIds.add(item.getIdMenu());
                }
            }
        }
        OrderCreatedEventMessage event =
                new OrderCreatedEventMessage(order.getId(), order.getRestaurantId(), menuIds,
                        order.getStatus().name());
        kafkaTemplate.send(ORDER_TOPIC, String.valueOf(order.getId()), event);
    }

    // Étape 4 : traitement de la réponse de Restaurant
    public void handleRestaurantResponse(OrderResultEventMessage response) {
        orderRepository.findById(response.getOrderId()).ifPresent(order -> {
            if (order.getStatus() != OrderStatus.created) {
                return; // déjà traitée (ou annulée par l'utilisateur) : on ne touche à rien
            }
            order.setStatus(response.isValid() ? OrderStatus.accepted : OrderStatus.canceled);
            order.setStatusReason(response.getReason());
            orderRepository.save(order);
        });
    }

    public Order cancelOrder(Long id) {
        Order order = findById(id);
        if (order.getStatus() == OrderStatus.ready) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Une commande prête ne peut plus être annulée");
        }
        order.setStatus(OrderStatus.canceled);
        return orderRepository.save(order);
    }

    public Order reviseOrder(Long id, Order data) {
        Order order = findById(id);
        if (order.getStatus() == OrderStatus.canceled) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Une commande annulée ne peut pas être modifiée");
        }
        order.setConsumerId(data.getConsumerId());
        order.setRestaurantId(data.getRestaurantId());
        order.getLineItems().clear();
        order.getLineItems().addAll(data.getLineItems());
        order.setDeliveryInfo(data.getDeliveryInfo());
        return orderRepository.save(order);
    }

    public Order findById(Long id) {
        return orderRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable : " + id));
    }

    public List<Order> findAll() {
        return orderRepository.findAll();
    }
    public Order acceptOrder(Long id) {
        Order order = findById(id);
        if (order.getStatus() != OrderStatus.created) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Seule une commande créée peut être acceptée");
        }
        order.setStatus(OrderStatus.accepted);
        return orderRepository.save(order);
    }

    public Order readyOrder(Long id) {
        Order order = findById(id);
        if (order.getStatus() != OrderStatus.accepted) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Seule une commande acceptée peut être marquée comme prête");
        }
        order.setStatus(OrderStatus.ready);
        return orderRepository.save(order);
    }
}