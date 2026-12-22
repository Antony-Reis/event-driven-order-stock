package com.antony.orders.domain.factory;

import com.antony.orders.domain.factory.dto.ProductEventDTO;
import com.antony.orders.domain.factory.dto.StockEventDTO;
import com.antony.orders.domain.factory.interfaces.ProductEventHandler;
import com.antony.orders.domain.factory.interfaces.StockEventHandler;
import com.antony.orders.domain.factory.strategy.ProductCreateHandler;
import com.antony.orders.domain.factory.strategy.ProductDeleteHandler;
import com.antony.orders.domain.factory.strategy.ProductUpdateHandler;
import com.antony.orders.domain.factory.strategy.StockCreateHandler;
import com.antony.orders.domain.factory.strategy.StockDeleteHandler;
import com.antony.orders.domain.factory.strategy.StockUpdateHandler;
import com.antony.orders.domain.factory.utils.ProductEventType;
import com.antony.orders.domain.factory.utils.StockEventType;
import org.springframework.stereotype.Component;

@Component
public class EventHandlerFactory {
    private final ProductCreateHandler productCreateHandler;
    private final ProductUpdateHandler productUpdateHandler;
    private final ProductDeleteHandler productDeleteHandler;
    private final StockCreateHandler stockCreateHandler;
    private final StockUpdateHandler stockUpdateHandler;
    private final StockDeleteHandler stockDeleteHandler;

    public EventHandlerFactory(ProductCreateHandler productCreateHandler,
                               ProductUpdateHandler productUpdateHandler,
                               ProductDeleteHandler productDeleteHandler,
                               StockCreateHandler stockCreateHandler,
                               StockUpdateHandler stockUpdateHandler,
                               StockDeleteHandler stockDeleteHandler) {
        this.productCreateHandler = productCreateHandler;
        this.productUpdateHandler = productUpdateHandler;
        this.productDeleteHandler = productDeleteHandler;
        this.stockCreateHandler = stockCreateHandler;
        this.stockUpdateHandler = stockUpdateHandler;
        this.stockDeleteHandler = stockDeleteHandler;
    }

    public ProductEventHandler getProductHandler(ProductEventType eventType) {
        return switch (eventType) {
            case product_created -> productCreateHandler;
            case product_updated -> productUpdateHandler;
            case product_deleted -> productDeleteHandler;
        };
    }

    public StockEventHandler getStockHandler(StockEventType eventType) {
        return switch (eventType) {
            case stock_created -> stockCreateHandler;
            case stock_updated -> stockUpdateHandler;
            case stock_deleted -> stockDeleteHandler;
        };
    }

    public void productHandler(ProductEventType eventType, ProductEventDTO eventDTO) {
        getProductHandler(eventType).handle(eventDTO);
    }

    public void stockHandler(StockEventType eventType, StockEventDTO eventDTO) {
        getStockHandler(eventType).handle(eventDTO);
    }
}
