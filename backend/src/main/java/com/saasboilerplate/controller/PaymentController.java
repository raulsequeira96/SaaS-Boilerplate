package com.saasboilerplate.controller;

import com.saasboilerplate.dto.request.CreatePreferenceRequest;
import com.saasboilerplate.dto.request.WebhookNotification;
import com.saasboilerplate.dto.response.ApiResponse;
import com.saasboilerplate.model.User;
import com.saasboilerplate.service.MercadoPagoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final MercadoPagoService mercadoPagoService;

    @PostMapping("/preference")
    public ResponseEntity<ApiResponse<String>> createPreference(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreatePreferenceRequest request
    ) {
        try {
            String checkoutUrl = mercadoPagoService.createPreference(user, request.plan());
            return ResponseEntity.ok(ApiResponse.ok(checkoutUrl));
        } catch (Exception e) {
            log.error("Error creando preferencia de pago para usuario {}: {}", user.getId(), e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Error al generar el link de pago"));
        }
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> handleWebhook(
            @RequestHeader(value = "x-signature", required = false) String xSignature,
            @RequestHeader(value = "x-request-id", required = false) String xRequestId,
            @RequestParam(value = "data.id", required = false) String dataId,
            @RequestBody WebhookNotification notification
    ) {
        if (xSignature != null && xRequestId != null && dataId != null) {
            if (!mercadoPagoService.verifyWebhookSignature(xSignature, xRequestId, dataId)) {
                log.warn("Firma de webhook inválida, rechazando notificación");
                return ResponseEntity.status(401).build();
            }
        }

        try {
            mercadoPagoService.processPaymentNotification(notification);
        } catch (Exception e) {
            log.error("Error procesando webhook de Mercado Pago: {}", e.getMessage(), e);
        }

        return ResponseEntity.ok().build();
    }
}
