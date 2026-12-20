package com.antony.orders.api.controller;

import com.antony.orders.domain.service.CRUDOrderService;
import com.antony.orders.domain.service.dto.OrderResponseDTO;
import com.antony.orders.domain.service.dto.OrderRequestDTO;
import com.antony.orders.domain.service.dto.OrderUpdateRequestDTO;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final CRUDOrderService service;

    public OrderController(CRUDOrderService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<OrderResponseDTO> create(@RequestBody OrderRequestDTO body) {
        OrderResponseDTO created = service.createOrder(body);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public ResponseEntity<Page<OrderResponseDTO>> findAll() {
        return ResponseEntity.ok(service.getOrders());
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponseDTO> findById(@PathVariable String id) {
        return ResponseEntity.ok(service.getOrderPerId(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<OrderResponseDTO> update(@PathVariable String id, @RequestBody OrderUpdateRequestDTO body) {
        return ResponseEntity.ok(service.updateOrder(id, body));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<OrderResponseDTO> delete(@PathVariable String id) {
        return ResponseEntity.ok(service.deleteOrder(id));
    }

    @PatchMapping("/{id}/confirm")
    public ResponseEntity<OrderResponseDTO> confirm(@PathVariable String id) {
        return ResponseEntity.ok(service.confirmOrder(id));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<OrderResponseDTO> cancel(@PathVariable String id) {
        return ResponseEntity.ok(service.cancelOrder(id));
    }}
