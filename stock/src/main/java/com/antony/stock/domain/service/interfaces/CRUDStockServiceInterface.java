package com.antony.stock.domain.service.interfaces;

import com.antony.stock.domain.service.dto.StockRequestDTO;
import com.antony.stock.domain.service.dto.StockResponseDTO;
import com.antony.stock.domain.service.dto.StockUpdateRequestDTO;
import org.springframework.data.domain.Page;

public interface CRUDStockServiceInterface {
    StockResponseDTO createStock(StockRequestDTO body);

    StockResponseDTO updateStock(String id, StockUpdateRequestDTO body);

    StockResponseDTO deleteStock(String id);

    Page<StockResponseDTO> getStocks();

    StockResponseDTO getStockPerId(String id);
}
