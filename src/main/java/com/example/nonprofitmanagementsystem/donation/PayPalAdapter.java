package com.example.nonprofitmanagementsystem.donation;

public class PayPalAdapter implements PaymentGateway {
    private final PayPalClient client;

    public PayPalAdapter(PayPalClient client) {
        this.client = client;
    }

    private double parseAmount(String total) {
        return Double.parseDouble(total);
    }

    @Override
    public boolean verifyPayment(String transactionId, double amount) {
        return client.lookupPayment(transactionId)
                && parseAmount(client.getPaymentTotal(transactionId)) == amount;
    }

    @Override
    public boolean refund(String transactionId) {
        return "COMPLETED".equals(client.refundSale(transactionId));
    }

    @Override
    public String getGatewayName() {
        return "PayPal";
    }
}
