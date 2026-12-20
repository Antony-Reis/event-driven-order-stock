package com.antony.stock.api.controller;

import com.antony.stock.domain.service.CRUDProductService;
import com.antony.stock.domain.service.dto.ProductResponseDTO;
import com.antony.stock.domain.service.dto.ProductRequestDTO;
import com.antony.stock.domain.service.dto.ProductUpdateRequestDTO;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final CRUDProductService service;

    public ProductController(CRUDProductService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ProductResponseDTO> create(@RequestBody ProductRequestDTO body) {
        ProductResponseDTO created = service.createProduct(body);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public ResponseEntity<Page<ProductResponseDTO>> findAll() {
        return ResponseEntity.ok(service.getProducts());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> findById(@PathVariable String id) {
        return ResponseEntity.ok(service.getProductPerId(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> update(@PathVariable String id, @RequestBody ProductUpdateRequestDTO body) {
        return ResponseEntity.ok(service.updateProduct(id, body));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> delete(@PathVariable String id) {
        return ResponseEntity.ok(service.deleteProduct(id));
    }
}
