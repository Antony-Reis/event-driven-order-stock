package com.antony.orders.api.controller;

import com.antony.orders.domain.service.dto.StockProductResponseDTO;
import com.antony.orders.domain.service.interfaces.StockProductQueryServiceInterface;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/stocks")
public class StockProductController {

    private final StockProductQueryServiceInterface service;

    public StockProductController(StockProductQueryServiceInterface service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<Page<StockProductResponseDTO>> findAll(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(service.getStocks(pageable));
    }

    @GetMapping("/search")
    public ResponseEntity<Page<StockProductResponseDTO>> findByName(
            @RequestParam("name") String name,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(service.getStocksByName(name, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StockProductResponseDTO> findById(@PathVariable String id) {
        return ResponseEntity.ok(service.getStockById(id));
    }
}
