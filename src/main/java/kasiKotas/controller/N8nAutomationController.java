package kasiKotas.controller;

import kasiKotas.service.DailyOrderLimitService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Endpoints called by n8n automation workflows.
 *
 * Authentication is done via a static shared secret in the
 * X-N8N-Secret header — no JWT needed, so tokens never expire
 * and n8n workflows run unattended.
 *
 * Set N8N_SECRET in Render environment variables.
 * Use the same value in the n8n HTTP Request node header.
 */
@RestController
@RequestMapping("/api/automation")
public class N8nAutomationController {

    private final DailyOrderLimitService dailyOrderLimitService;

    @Value("${n8n.secret}")
    private String n8nSecret;

    public N8nAutomationController(DailyOrderLimitService dailyOrderLimitService) {
        this.dailyOrderLimitService = dailyOrderLimitService;
    }

    /**
     * Resets the daily order limit back to its configured max.
     * Called by n8n every night at midnight.
     *
     * POST /api/automation/reset-daily-limit
     * Header: X-N8N-Secret: <secret>
     * Body:   { "limitValue": 50 }
     */
    @PostMapping("/reset-daily-limit")
    public ResponseEntity<Map<String, Object>> resetDailyLimit(
            @RequestHeader(value = "X-N8N-Secret", required = false) String secret,
            @RequestBody Map<String, Object> body) {

        if (!n8nSecret.equals(secret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Unauthorized"));
        }

        Object limitRaw = body.get("limitValue");
        if (!(limitRaw instanceof Number)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "limitValue is required and must be a number"));
        }

        int limitValue = ((Number) limitRaw).intValue();
        if (limitValue <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "limitValue must be greater than zero"));
        }

        dailyOrderLimitService.setOrderLimit(limitValue);

        return ResponseEntity.ok(Map.of(
                "message", "Daily order limit reset successfully",
                "limitValue", limitValue
        ));
    }
}
