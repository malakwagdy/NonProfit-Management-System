package com.example.nonprofitmanagementsystem.donation;

import java.util.HashMap;
import java.util.Map;

// Simulated external API. Each sample payment and its sale share an ID.
public class PayPalClient {
    private final String clientId;
    private final String clientSecret;
    private final Map<String, String> payments = new HashMap<>();

    public PayPalClient(String clientId, String clientSecret) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        payments.put("PAY-250", "250.00");
        payments.put("PAY-4550", "45.50");
        payments.put("PAY-50", "50.00");
        payments.put("PAY-150", "150.00");
        payments.put("PAY-200", "200.00");
        payments.put("PAY-500", "500.00");
    }

    public boolean lookupPayment(String paymentId) {
        return clientId != null && !clientId.isBlank()
                && clientSecret != null && !clientSecret.isBlank()
                && payments.containsKey(paymentId);
    }

    public String getPaymentTotal(String paymentId) {
        return payments.get(paymentId);
    }

    public String refundSale(String saleId) {
        if (!lookupPayment(saleId)) return "DENIED";
        payments.remove(saleId);
        return "COMPLETED";
    }
}
