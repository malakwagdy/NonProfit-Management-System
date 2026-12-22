package com.example.nonprofitmanagementsystem.donation;

public class OnlineDonationStrategy implements DonationStrategy {
    private final PaymentGateway gateway;

    public OnlineDonationStrategy(PaymentGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public boolean validateDonation(Donation donation) {
        if (!(donation instanceof OnlineDonation online)) return false;
        String platform = online.getPaymentPlatform();
        return online.getAmount() > 0
                && platform != null && gateway.getGatewayName().equalsIgnoreCase(platform.trim())
                && online.getTransactionId() != null && !online.getTransactionId().isBlank();
    }

    @Override
    public boolean processDonation(Donation donation) {
        if (!(donation instanceof OnlineDonation online)
                || online.getStatus() != DonationStatus.PENDING) return false;

        if (!validateDonation(online)
                || !gateway.verifyPayment(online.getTransactionId().trim(), online.getAmount())) {
            online.updateStatus(DonationStatus.REJECTED);
            return false;
        }
        online.updateStatus(DonationStatus.VALIDATED);
        online.setPaymentReference(gateway.getGatewayName() + " - " + online.getTransactionId().trim());
        online.updateStatus(DonationStatus.PROCESSED);
        return true;
    }

    @Override
    public DonationType getSupportedType() {
        return DonationType.ONLINE;
    }
}
