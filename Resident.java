// this class will inherit from Person
import java.util.ArrayList;  // --- arraylist will be the one to store the records of payment
import java.util.List;
public class Resident extends Person {
    private boolean isStudent;
    private String roomNo;
    private PaymentStatus status;
    private List<Payment> paymentRecords = new ArrayList<>();

    public Resident(String id, String name, String contact, boolean isStudent) {
        super(id, name, contact);
        this.isStudent = isStudent;
        this.roomNo = "None";
        this.status = PaymentStatus.UNPAID;
    }

    public boolean isStudent() {
        return isStudent;
    }

    public void assignRoom(String roomNo) {
        this.roomNo = roomNo;
    }
    public void setStudent(boolean isStudent){
        this.isStudent = isStudent;
    }
    public void checkOut() {
        this.roomNo = "None";
    }

    public void recordPayment(Payment p) {
        paymentRecords.add(p);
        this.status = p.isValid() ? PaymentStatus.PAID : PaymentStatus.UNPAID;
    }

    @Override
    public String getRole() {
        return isStudent ? "Student Resident" : "Regular Resident";
    }

    @Override
    public String getDetails() {
        return super.getDetails()
                + " \n| Role: " + getRole()
                + " \n| Room: " + roomNo
                + " \n| Status: " + status;
    }

    public String getRoomNo() { 
        return roomNo; 
    }
    public PaymentStatus getStatus() {
        return status; 
    }
    public void setStatus(PaymentStatus status) {
        this.status = status;
    }
}
