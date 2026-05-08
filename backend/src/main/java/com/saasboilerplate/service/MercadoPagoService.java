package com.saasboilerplate.service;

import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.preference.PreferenceBackUrlsRequest;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.preference.Preference;
import com.saasboilerplate.dto.request.WebhookNotification;
import com.saasboilerplate.model.Subscription;
import com.saasboilerplate.model.SubscriptionPlan;
import com.saasboilerplate.model.SubscriptionStatus;
import com.saasboilerplate.model.User;
import com.saasboilerplate.repository.SubscriptionRepository;
import com.saasboilerplate.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MercadoPagoService {

    @Value("${application.mercado-pago.notification-url}")
    private String notificationUrl;

    @Value("${application.mercado-pago.success-url}")
    private String successUrl;

    @Value("${application.mercado-pago.failure-url}")
    private String failureUrl;

    @Value("${application.mercado-pago.pending-url}")
    private String pendingUrl;

    @Value("${application.mercado-pago.webhook-secret}")
    private String webhookSecret;

    @Value("${application.mercado-pago.sandbox:true}")
    private boolean sandbox;

    private final UserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;

    public String createPreference(User user, SubscriptionPlan plan) throws MPException, MPApiException {
        PreferenceItemRequest item = PreferenceItemRequest.builder()
                .title(plan.getTitle())
                .quantity(1)
                .unitPrice(plan.getPrice())
                .currencyId("ARS")
                .build();

        PreferenceBackUrlsRequest backUrls = PreferenceBackUrlsRequest.builder()
                .success(successUrl)
                .failure(failureUrl)
                .pending(pendingUrl)
                .build();

        PreferenceRequest request = PreferenceRequest.builder()
                .items(List.of(item))
                .backUrls(backUrls)
                .autoReturn("approved")
                .notificationUrl(notificationUrl)
                .externalReference(user.getId() + ":" + plan.name())
                .build();

        PreferenceClient client = new PreferenceClient();
        Preference preference = client.create(request);

        return sandbox ? preference.getSandboxInitPoint() : preference.getInitPoint();
    }

    public boolean verifyWebhookSignature(String xSignature, String xRequestId, String dataId) {
        try {
            String ts = null;
            String v1 = null;
            for (String part : xSignature.split(",")) {
                String trimmed = part.trim();
                if (trimmed.startsWith("ts=")) ts = trimmed.substring(3);
                if (trimmed.startsWith("v1=")) v1 = trimmed.substring(3);
            }
            if (ts == null || v1 == null) return false;

            String manifest = "id:" + dataId + ";request-id:" + xRequestId + ";ts:" + ts + ";";
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8));
            String computed = HexFormat.of().formatHex(hash);
            return computed.equals(v1);
        } catch (Exception e) {
            log.error("Error verificando firma webhook de Mercado Pago", e);
            return false;
        }
    }

    @Transactional
    public void processPaymentNotification(WebhookNotification notification) {
        if (!"payment".equals(notification.type())) return;
        if (notification.data() == null || notification.data().id() == null) return;

        try {
            PaymentClient paymentClient = new PaymentClient();
            com.mercadopago.resources.payment.Payment payment =
                    paymentClient.get(Long.parseLong(notification.data().id()));

            if (!"approved".equals(payment.getStatus())) {
                log.info("Pago {} con estado '{}', ignorando", payment.getId(), payment.getStatus());
                return;
            }

            String externalReference = payment.getExternalReference();
            if (externalReference == null || !externalReference.contains(":")) {
                log.warn("Referencia externa inválida en pago {}: '{}'", payment.getId(), externalReference);
                return;
            }

            String[] parts = externalReference.split(":", 2);
            UUID userId = UUID.fromString(parts[0]);
            SubscriptionPlan plan = SubscriptionPlan.valueOf(parts[1]);

            User user = userRepository.findById(userId).orElseThrow(
                    () -> new IllegalArgumentException("Usuario no encontrado: " + userId)
            );

            Subscription subscription = Subscription.builder()
                    .user(user)
                    .plan(plan)
                    .status(SubscriptionStatus.ACTIVE)
                    .mercadoPagoPaymentId(String.valueOf(payment.getId()))
                    .startDate(LocalDateTime.now())
                    .endDate(LocalDateTime.now().plusMonths(1))
                    .build();

            subscriptionRepository.save(subscription);
            log.info("Suscripción {} creada para usuario {} con plan {}", subscription.getId(), userId, plan);

        } catch (Exception e) {
            log.error("Error procesando notificación de pago {}: {}", notification.data().id(), e.getMessage(), e);
        }
    }
}
