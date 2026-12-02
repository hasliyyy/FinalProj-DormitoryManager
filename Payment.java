import java.time.LocalDate;     //used for validity period of payment

public class Payment implements java.io.Serializable {
    private String paymentId;
    private String residentId;
    private double amount;
    private LocalDate datePaid;
    private LocalDate validUntil;

    public Payment(String paymentId, String residentId, double amount, LocalDate datePaid, LocalDate validUntil) {
        this.paymentId = paymentId;
        this.residentId = residentId;
        this.amount = amount;
        this.datePaid = datePaid;
        this.validUntil = validUntil;
    }

    // Getters
    public String getPaymentId() {
        return paymentId;
    }

    public String getResidentId() {
        return residentId;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDate getDatePaid() {
        return datePaid;
    }

    public boolean isValid() {
        return !LocalDate.now().isAfter(validUntil);
    }

    public LocalDate getValidUntil() {
        return validUntil;
    }

    @Override
    public String toString() {
        return "Payment ID: " + paymentId +
               "\nResident ID: " + residentId +
               "\nAmount: " + amount +
               "\nDate paid: " + datePaid +
               "\nValid Until: " + validUntil;
    }
}
