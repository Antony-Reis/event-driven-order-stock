package com.antony.stock.domain.service.interfaces;

import com.antony.stock.domain.service.dto.ProductRequestDTO;
import com.antony.stock.domain.service.dto.ProductResponseDTO;
import com.antony.stock.domain.service.dto.ProductUpdateRequestDTO;
import org.springframework.data.domain.Page;

public interface CRUDProductServiceInterface {
    ProductResponseDTO createProduct(ProductRequestDTO body);

    ProductResponseDTO updateProduct(String id, ProductUpdateRequestDTO body);

    ProductResponseDTO deleteProduct(String id);

    Page<ProductResponseDTO> getProducts();

    ProductResponseDTO getProductPerId(String id);
}
