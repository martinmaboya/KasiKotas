package kasiKotas.controller;

import kasiKotas.dto.GuestOrderRequest;
import kasiKotas.dto.GuestOrderResponse;
import kasiKotas.model.Order;
import kasiKotas.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders/guest")
public class GuestOrderController {

    private final OrderService orderService;

    @Autowired
    public GuestOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/place")
    public ResponseEntity<GuestOrderResponse> placeGuestOrder(
            @RequestBody GuestOrderRequest request) {

        Order savedOrder = orderService.placeGuestOrder(request);

        GuestOrderResponse response = GuestOrderResponse.builder()
                .orderNumber(savedOrder.getOrderNumber())
                .guestName(savedOrder.getGuestName())
                .totalAmount(savedOrder.getTotalAmount())
                .status(savedOrder.getStatus() != null ? savedOrder.getStatus().name() : null)
                .trackingUrl("/api/orders/track/" + savedOrder.getOrderNumber())
                .orderDate(savedOrder.getOrderDate())
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
