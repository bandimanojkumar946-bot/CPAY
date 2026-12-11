
package com.cpay.capy.controller;

import com.cpay.capy.entity.Order;
import com.cpay.capy.repository.OrderRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = "*")
public class OrderController {

    private final OrderRepository orderRepository;

    public OrderController(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    // CREATE ORDER
    @PostMapping
    public ResponseEntity<?> createOrder(
            @RequestBody(required = false)
            Map<String, Object> request) {

        if (request == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Request body is required."));
        }

        try {
            String merchant = String.valueOf(
                    request.getOrDefault("merchant", "")
            ).trim();

            String description = String.valueOf(
                    request.getOrDefault("description", "")
            ).trim();

            Object amountValue = request.get("amount");

            if (merchant.isBlank() ||
                    description.isBlank() ||
                    amountValue == null) {

                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "message",
                                "Merchant, description and amount are required."
                        ));
            }

            if (merchant.length() > 150 ||
                    description.length() > 255) {

                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "message",
                                "Merchant or description is too long."
                        ));
            }

            BigDecimal amount = new BigDecimal(
                    String.valueOf(amountValue)
            );

            if (amount.compareTo(BigDecimal.ZERO) <= 0 ||
                    amount.scale() > 2 ||
                    amount.precision() > 12) {

                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "message",
                                "Invalid order amount."
                        ));
            }

            Order order = new Order();

            order.setMerchant(merchant);
            order.setDescription(description);
            order.setAmount(amount);
            order.setStatus("PENDING");

            Order savedOrder = orderRepository.save(order);

            Map<String, Object> response = new LinkedHashMap<>();

            response.put("success", true);
            response.put("message",
                    "Order created. Payment pending.");
            response.put("orderId", savedOrder.getOrderId());
            response.put("merchant", savedOrder.getMerchant());
            response.put("description", savedOrder.getDescription());
            response.put("amount", savedOrder.getAmount());
            response.put("status", savedOrder.getStatus());
            response.put("createdAt", savedOrder.getCreatedAt());

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(response);

        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid amount."));
        }
    }

    // GET ALL ORDERS
    @GetMapping
    public ResponseEntity<?> getOrders() {

        List<Order> orders = orderRepository.findAll();

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("success", true);
        response.put("orders", orders);

        return ResponseEntity.ok(response);
    }
}
