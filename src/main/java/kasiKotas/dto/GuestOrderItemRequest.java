package kasiKotas.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GuestOrderItemRequest {

    private Long productId;
    private Integer quantity;
    private String customizationNotes;
    private String selectedExtrasJson;
    private String selectedSaucesJson;
}
