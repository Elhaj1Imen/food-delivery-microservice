package com.pi.OrderService;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;


@Entity
@Table(name = "orders")
@Data @NoArgsConstructor @AllArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int quantite;
    private Long idMenu;
    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    private String statusReason;   // motif donné par Restaurant (OK ou raison du refus)

    private Long consumerId;
    private Long restaurantId;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "idOrder")          // clé étrangère dans OrderLineItems
    private List<OrderLineItems> lineItems = new ArrayList<>();

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "delivery_info_id")
    private DeliveryInfo deliveryInfo;

    public String getStatusReason() {
        return statusReason;
    }

    public void setStatusReason(String statusReason) {
        this.statusReason = statusReason;
    }

    public int getQuantite() {
        return quantite;
    }

    public Long getId() {
        return id;
    }

    public Long getIdMenu() {
        return idMenu;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Long getConsumerId() {
        return consumerId;
    }

    public List<OrderLineItems> getLineItems() {
        return lineItems;
    }

    public Long getRestaurantId() {
        return restaurantId;
    }

    public DeliveryInfo getDeliveryInfo() {
        return deliveryInfo;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public void setIdMenu(Long idMenu) {
        this.idMenu = idMenu;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public void setConsumerId(Long consumerId) {
        this.consumerId = consumerId;
    }

    public void setRestaurantId(Long restaurantId) {
        this.restaurantId = restaurantId;
    }

    public void setLineItems(List<OrderLineItems> lineItems) {
        this.lineItems = lineItems;
    }

    public void setDeliveryInfo(DeliveryInfo deliveryInfo) {
        this.deliveryInfo = deliveryInfo;
    }
}