package com.antony.orders.domain.service.interfaces;

import com.antony.orders.domain.service.dto.OrderRequestDTO;
import com.antony.orders.domain.service.dto.OrderResponseDTO;
import com.antony.orders.domain.service.dto.OrderUpdateRequestDTO;
import org.springframework.data.domain.Page;

public interface CRUDOrderServiceInterface {
    OrderResponseDTO createOrder(OrderRequestDTO body);

    OrderResponseDTO updateOrder(String id, OrderUpdateRequestDTO body);

    OrderResponseDTO deleteOrder(String id);

    OrderResponseDTO confirmOrder(String id);

    OrderResponseDTO cancelOrder(String id);

    Page<OrderResponseDTO> getOrders();

    OrderResponseDTO getOrderPerId(String id);
}
