package com.antony.orders.domain.service.interfaces;

import com.antony.orders.domain.service.dto.StockProductResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface StockProductQueryServiceInterface {
    Page<StockProductResponseDTO> getStocks(Pageable pageable);

    StockProductResponseDTO getStockById(String stockId);

    Page<StockProductResponseDTO> getStocksByName(String name,Pageable pageable);
}
