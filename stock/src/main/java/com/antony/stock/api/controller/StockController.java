package com.antony.stock.api.controller;

import com.antony.stock.domain.service.CRUDStockService;
import com.antony.stock.domain.service.dto.StockResponseDTO;
import com.antony.stock.domain.service.dto.StockRequestDTO;
import com.antony.stock.domain.service.dto.StockUpdateRequestDTO;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/stocks")
public class StockController {

    private final CRUDStockService service;

    public StockController(CRUDStockService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<StockResponseDTO> create(@RequestBody StockRequestDTO body) {
        StockResponseDTO created = service.createStock(body);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public ResponseEntity<Page<StockResponseDTO>> findAll() {
        return ResponseEntity.ok(service.getStocks());
    }

    @GetMapping("/{id}")
    public ResponseEntity<StockResponseDTO> findById(@PathVariable String id) {
        return ResponseEntity.ok(service.getStockPerId(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<StockResponseDTO> update(@PathVariable String id, @RequestBody StockUpdateRequestDTO body) {
        return ResponseEntity.ok(service.updateStock(id, body));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<StockResponseDTO> delete(@PathVariable String id) {
        return ResponseEntity.ok(service.deleteStock(id));
    }
}
