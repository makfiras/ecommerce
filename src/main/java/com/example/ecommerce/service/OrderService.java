package com.example.ecommerce.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.example.ecommerce.exception.InvalidRequestException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.model.Order;
import com.example.ecommerce.model.Product;
import com.example.ecommerce.repository.OrderRepository;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ClientService clientService;
    private final ProductService productService;

    public OrderService(OrderRepository orderRepository,
                        ClientService clientService,
                        ProductService productService) {
        this.orderRepository = orderRepository;
        this.clientService = clientService;
        this.productService = productService;
    }

    public Order createOrder(Order request) {

        // Step 1: validate the request (400 Bad Request)
        String clientId = request.getClientId();
        if (clientId == null || clientId.isBlank()) {
            throw new InvalidRequestException("clientId is required");
        }

        List<String> productIds = request.getProductIds();
        if (productIds == null || productIds.isEmpty()) {
            throw new InvalidRequestException("productIds must contain at least one product id");
        }
        if (productIds.stream().anyMatch(id -> id == null || id.isBlank())) {
            throw new InvalidRequestException("productIds must not contain empty values");
        }
        if (new HashSet<>(productIds).size() != productIds.size()) {
            throw new InvalidRequestException("productIds must not contain duplicates");
        }

        // Step 2: check that the client exists (404 Not Found)
        clientService.getClientById(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found: " + clientId));

        // Steps 3 and 4: fetch each product and add up the prices (404 Not Found)
        double total = 0;
        for (String productId : productIds) {
            Product product = productService.getProductById(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));
            total += product.getPrice();
        }

        // Step 5: build a NEW order so id and totalAmount sent by the caller are ignored
        Order order = new Order();
        order.setClientId(clientId);
        order.setProductIds(new ArrayList<>(productIds));
        order.setTotalAmount(total);

        // Steps 5 and 6: save and return
        return orderRepository.save(order);
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    public Optional<Order> getOrderById(String id) {
        return orderRepository.findById(id);
    }
}