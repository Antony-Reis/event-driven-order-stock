package com.antony.stock.domain.interfaces;

import com.antony.stock.domain.utils.ProductRequestDTO;
import com.antony.stock.domain.utils.ProductResponseDTO;
import com.antony.stock.domain.utils.ProductUpdateRequestDTO;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;

public interface CRUDProductServiceInterface {
    public ResponseEntity<ProductResponseDTO> createProduct(ProductRequestDTO body);

    public ResponseEntity<ProductResponseDTO> updateProduct(String id, ProductUpdateRequestDTO body);

    public ResponseEntity<ProductResponseDTO> deleteProduct(String id);

    public Page<ProductResponseDTO> getProducts();

    public ProductResponseDTO getProductPerId(String id);
}
