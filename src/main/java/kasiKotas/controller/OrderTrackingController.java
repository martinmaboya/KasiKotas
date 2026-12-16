package kasiKotas.controller;

import kasiKotas.dto.OrderTrackingDTO;
import kasiKotas.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderTrackingController {

    private final OrderService orderService;

    @Autowired
    public OrderTrackingController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/track/{orderNumber}")
    public ResponseEntity<OrderTrackingDTO> trackOrder(
            @PathVariable String orderNumber) {

        OrderTrackingDTO dto = orderService.trackByOrderNumber(orderNumber);
        return ResponseEntity.ok(dto);
    }
}
