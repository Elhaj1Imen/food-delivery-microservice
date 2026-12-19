package com.pi.OrderService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<Order> createOrder(@RequestBody Order order) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(order));
    }

    @PutMapping("/{id}/cancel")
    public Order cancelOrder(@PathVariable Long id) {
        return orderService.cancelOrder(id);
    }

    @PutMapping("/{id}")
    public Order reviseOrder(@PathVariable Long id, @RequestBody Order order) {
        return orderService.reviseOrder(id, order);
    }

    @GetMapping("/{id}")
    public Order getOrder(@PathVariable Long id) {
        return orderService.findById(id);
    }

    @GetMapping
    public List<Order> getAll() {
        return orderService.findAll();
    }

    @PutMapping("/{id}/accept")
    public Order acceptOrder(@PathVariable Long id) {
        return orderService.acceptOrder(id);
    }

    @PutMapping("/{id}/ready")
    public Order readyOrder(@PathVariable Long id) {
        return orderService.readyOrder(id);
    }
}