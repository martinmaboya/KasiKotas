package kasiKotas.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GuestOrderRequest {

    private String guestName;
    private String guestPhone;
    private String guestEmail;
    private String deliveryAddress;
    private String deliveryMethod;
    private String promoCode;
    private String scheduledDeliveryTime;
    private List<GuestOrderItemRequest> items;
}
