package kasiKotas.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class OrderTrackingDTO {

    private String orderNumber;
    private String status;
    private LocalDateTime orderDate;
    private Double totalAmount;
    private String deliveryMethod;
    private List<OrderTrackingItemDTO> items;

    @Data
    @Builder
    public static class OrderTrackingItemDTO {
        private String productName;
        private Integer quantity;
        private Double priceAtTimeOfOrder;
    }
}
