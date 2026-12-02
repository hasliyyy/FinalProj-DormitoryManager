import java.time.LocalDate;

public class Assignment implements java.io.Serializable {
    private String assignmentId;
    private String residentId;
    private String roomNo;
    private LocalDate dateAssigned;
    private LocalDate dateCheckedOut;

    public Assignment(String assignmentId, String residentId, String roomNo, LocalDate dateAssigned) {
        this.assignmentId = assignmentId;
        this.residentId = residentId;
        this.roomNo = roomNo;
        this.dateAssigned = dateAssigned;
        this.dateCheckedOut = null;
    }

    public boolean isActive() {
        return dateCheckedOut == null;
    }

    public void checkOut() {
        this.dateCheckedOut = LocalDate.now();
    }

    public String getAssignmentId() { return assignmentId; }
    public String getResidentId() { return residentId; }
    public String getRoomNo() { return roomNo; }
    public LocalDate getDateAssigned() { return dateAssigned; }
    public LocalDate getDateCheckedOut() { return dateCheckedOut; }
}