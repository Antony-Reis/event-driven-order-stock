package com.antony.stock.domain.service;

import com.antony.stock.domain.service.dto.ProductRequestDTO;
import com.antony.stock.domain.service.dto.ProductResponseDTO;
import com.antony.stock.domain.service.dto.ProductUpdateRequestDTO;
import com.antony.stock.exception.ResourceNotFoundException;
import com.antony.stock.infra.persistence.entity.OutboxEntity;
import com.antony.stock.infra.persistence.entity.ProductEntity;
import com.antony.stock.infra.persistence.repository.OutboxRepository;
import com.antony.stock.infra.persistence.repository.ProductRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CRUDProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OutboxRepository outboxRepository;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private CRUDProductService service;

    @Test
    @DisplayName("createProduct: deve salvar produto e gravar evento no outbox")
    void createProduct_success() {
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(inv -> {
            ProductEntity entity = inv.getArgument(0);
            ReflectionTestUtils.setField(entity, "id", "prod-1");
            return entity;
        });
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"id\":\"prod-1\"}");

        ProductResponseDTO response = service.createProduct(
                new ProductRequestDTO("Teclado", "RGB ABNT2", new BigDecimal("299.90")));

        assertEquals("prod-1", response.id());
        assertEquals("Teclado", response.name());
        assertTrue(response.active());
        verify(productRepository).save(any(ProductEntity.class));
        verify(outboxRepository).save(any(OutboxEntity.class));
    }

    @Test
    @DisplayName("createProduct: deve lançar IllegalArgumentException quando body é nulo")
    void createProduct_nullBody_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> service.createProduct(null));
        verifyNoInteractions(productRepository, outboxRepository);
    }

    @Test
    @DisplayName("updateProduct: deve atualizar descrição, preço e active e gravar outbox")
    void updateProduct_success() {
        ProductEntity product = existingProduct("prod-1");
        when(productRepository.findById("prod-1")).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"id\":\"prod-1\"}");

        ProductResponseDTO response = service.updateProduct("prod-1",
                new ProductUpdateRequestDTO("Teclado Pro", "Switch Red", new BigDecimal("349.90"), true));

        assertEquals("Switch Red", response.description());
        assertEquals(new BigDecimal("349.90"), response.price());
        verify(outboxRepository).save(any(OutboxEntity.class));
    }

    @Test
    @DisplayName("updateProduct: deve lançar erro para body nulo ou produto inexistente")
    void updateProduct_errors() {
        assertThrows(IllegalArgumentException.class, () -> service.updateProduct("prod-1", null));

        when(productRepository.findById("prod-404")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.updateProduct("prod-404", new ProductUpdateRequestDTO(null, "Nova", null, null)));
    }

    @Test
    @DisplayName("deleteProduct: deve desativar produto (soft delete) e gravar outbox")
    void deleteProduct_success() {
        ProductEntity product = existingProduct("prod-1");
        when(productRepository.findById("prod-1")).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"id\":\"prod-1\"}");

        ProductResponseDTO response = service.deleteProduct("prod-1");

        assertFalse(response.active());
        verify(outboxRepository).save(any(OutboxEntity.class));
    }

    @Test
    @DisplayName("deleteProduct: deve lançar ResourceNotFoundException quando produto não existe")
    void deleteProduct_notFound_throwsNotFound() {
        when(productRepository.findById("prod-404")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.deleteProduct("prod-404"));
        verifyNoInteractions(outboxRepository);
    }

    @Test
    @DisplayName("getProducts e getProductPerId: sucesso e erros de busca")
    void getProductsAndById_successAndErrors() {
        ProductEntity product = existingProduct("prod-1");
        when(productRepository.findAll(PageRequest.of(0, 20))).thenReturn(new PageImpl<>(List.of(product)));
        when(productRepository.findById("prod-1")).thenReturn(Optional.of(product));
        when(productRepository.findById("prod-404")).thenReturn(Optional.empty());

        Page<ProductResponseDTO> page = service.getProducts();
        assertEquals(1, page.getTotalElements());

        ProductResponseDTO found = service.getProductPerId("prod-1");
        assertEquals("prod-1", found.id());

        assertThrows(IllegalArgumentException.class, () -> service.getProductPerId(" "));
        assertThrows(ResourceNotFoundException.class, () -> service.getProductPerId("prod-404"));
    }

    private ProductEntity existingProduct(String id) {
        ProductEntity product = new ProductEntity("Teclado", "Switch Blue", new BigDecimal("299.90"));
        ReflectionTestUtils.setField(product, "id", id);
        return product;
    }
}
