package com.example.nonprofitmanagementsystem.donation;

public class StripeAdapter implements PaymentGateway {
    private final StripeClient client;

    public StripeAdapter(StripeClient client) {
        this.client = client;
    }

    private long toCents(double amount) {
        return Math.round(amount * 100);
    }

    @Override
    public boolean verifyPayment(String transactionId, double amount) {
        long cents = toCents(amount);
        // Reject fractional cents before comparing with the charge.
        if (amount <= 0 || amount != cents / 100.0) return false;

        return "succeeded".equals(client.retrieveChargeStatus(transactionId))
                && client.getChargeAmountInCents(transactionId) == cents;
    }

    @Override
    public boolean refund(String transactionId) {
        return client.createRefund(transactionId);
    }

    @Override
    public String getGatewayName() {
        return "Stripe";
    }
}
