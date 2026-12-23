package com.example.nonprofitmanagementsystem.donation;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class OnlineDonationStrategy implements DonationStrategy {
    private final List<PaymentGateway> gateways;
    private final Set<String> processedPayments = new HashSet<>();

    public OnlineDonationStrategy(List<PaymentGateway> gateways) {
        if (gateways.isEmpty()) throw new IllegalArgumentException("At least one payment gateway is required.");
        this.gateways = List.copyOf(gateways);
    }

    private PaymentGateway findGateway(String platform) {
        if (platform == null) return null;
        for (PaymentGateway gateway : gateways) {
            if (gateway.getGatewayName().equalsIgnoreCase(platform.trim())) return gateway;
        }
        return null;
    }

    @Override
    public boolean validateDonation(Donation donation) {
        if (!(donation instanceof OnlineDonation online)) return false;
        return online.getAmount() > 0
                && findGateway(online.getPaymentPlatform()) != null
                && online.getTransactionId() != null && !online.getTransactionId().isBlank();
    }

    @Override
    public boolean processDonation(Donation donation) {
        if (!(donation instanceof OnlineDonation online)
                || online.getStatus() != DonationStatus.PENDING) return false;

        if (!validateDonation(online)) {
            online.updateStatus(DonationStatus.REJECTED);
            return false;
        }

        PaymentGateway gateway = findGateway(online.getPaymentPlatform());
        String transactionId = online.getTransactionId().trim();
        String reference = gateway.getGatewayName() + " - " + transactionId;
        if (processedPayments.contains(reference) || !gateway.verifyPayment(transactionId, online.getAmount())) {
            online.updateStatus(DonationStatus.REJECTED);
            return false;
        }

        processedPayments.add(reference);
        online.updateStatus(DonationStatus.VALIDATED);
        online.setPaymentPlatform(gateway.getGatewayName()); // "stripe" is stored as "Stripe"
        online.setPaymentReference(reference);
        online.updateStatus(DonationStatus.PROCESSED);
        return true;
    }

    @Override
    public DonationType getSupportedType() {
        return DonationType.ONLINE;
    }
}
