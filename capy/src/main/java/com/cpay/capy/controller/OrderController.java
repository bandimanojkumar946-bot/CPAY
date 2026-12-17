
package com.cpay.capy.controller;

import com.cpay.capy.entity.Order;
import com.cpay.capy.entity.User;
import com.cpay.capy.repository.OrderRepository;
import com.cpay.capy.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = "*")
public class OrderController {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    public OrderController(
            OrderRepository orderRepository,
            UserRepository userRepository) {

        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    // CREATE ORDER FOR LOGGED-IN USER
    @PostMapping
    public ResponseEntity<?> createOrder(
            @RequestBody(required = false) Map<String, Object> request,
            Authentication authentication) {

        if (request == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Request body is required."));
        }

        try {
            Object amountValue = request.get("amount");

            String merchant = request.get("merchant") == null
                    ? "" : String.valueOf(request.get("merchant")).trim();

            String description = request.get("description") == null
                    ? "" : String.valueOf(request.get("description")).trim();

            if (amountValue == null ||
                    merchant.isBlank() || description.isBlank()) {

                return ResponseEntity.badRequest()
                        .body(Map.of("message",
                                "Merchant, description and amount are required."));
            }

            if (merchant.length() > 150 ||
                    description.length() > 255) {

                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Invalid order details."));
            }

            BigDecimal amount = new BigDecimal(
                    String.valueOf(amountValue)
            );

            if (amount.compareTo(BigDecimal.ZERO) <= 0 ||
                    amount.scale() > 2 ||
                    amount.precision() > 12) {

                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Invalid order amount."));
            }

            User user = getAuthenticatedUser(authentication);

            Order order = new Order();
            order.setUserId(user.getId());
            order.setMerchant(merchant);
            order.setDescription(description);
            order.setAmount(amount);
            order.setStatus("PENDING");

            Order savedOrder = orderRepository.save(order);

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("success", true);
            response.put("message", "Order created. Payment pending.");
            response.put("orderId", savedOrder.getOrderId());
            response.put("userId", savedOrder.getUserId());
            response.put("merchant", savedOrder.getMerchant());
            response.put("description", savedOrder.getDescription());
            response.put("amount", savedOrder.getAmount());
            response.put("status", savedOrder.getStatus());
            response.put("createdAt", savedOrder.getCreatedAt());

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid order amount."));
        }
    }

    // GET ORDERS FOR LOGGED-IN USER ONLY
    @GetMapping
    public ResponseEntity<?> getOrders(Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        List<Order> orders =
                orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("orders", orders);

        return ResponseEntity.ok(response);
    }

    // GET LOGGED-IN USER FROM JWT
    private User getAuthenticatedUser(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please login first."
            );
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Authenticated user not found."
                        ));
    }
}
