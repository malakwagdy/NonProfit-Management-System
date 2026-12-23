package com.example.nonprofitmanagementsystem.donation;

import java.util.HashMap;
import java.util.Map;

// Simulated external API. Charge amounts are stored in cents.
public class StripeClient {
    private final String apiKey;
    private final Map<String, Long> charges = new HashMap<>();

    public StripeClient(String apiKey) {
        this.apiKey = apiKey;
        charges.put("ch_100", 10000L);
        charges.put("ch_2999", 2999L);
        charges.put("ch_50", 5000L);
        charges.put("ch_150", 15000L);
        charges.put("ch_200", 20000L);
        charges.put("ch_500", 50000L);
    }

    public String retrieveChargeStatus(String chargeId) {
        if (apiKey == null || apiKey.isBlank() || "ch_failed".equals(chargeId)) return "failed";
        return charges.containsKey(chargeId) ? "succeeded" : "unknown";
    }

    public long getChargeAmountInCents(String chargeId) {
        return charges.getOrDefault(chargeId, -1L);
    }

    public boolean createRefund(String chargeId) {
        if (!"succeeded".equals(retrieveChargeStatus(chargeId))) return false;
        charges.remove(chargeId);
        return true;
    }
}
