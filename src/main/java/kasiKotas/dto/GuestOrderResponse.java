package kasiKotas.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class GuestOrderResponse {

    private String orderNumber;
    private String guestName;
    private Double totalAmount;
    private String status;
    private String trackingUrl;
    private LocalDateTime orderDate;
}
