import java.time.LocalDate;
import java.util.List;

public class DormitoryService {
    private final DormitoryManager backend;

    public DormitoryService(DormitoryManager backend) { this.backend = backend; }
    public DormitoryManager getBackend() { return backend; }

    // ---------- small display helpers ----------
    public static boolean hasRoom(Resident r) { return !"None".equals(r.getRoomNo()); }
    public static String roomLabel(Resident r) { return hasRoom(r) ? r.getRoomNo() : "Unassigned"; }
    public static String typeOf(Resident r) { return r.isStudent() ? "Student" : "Non-Student"; }
    public static String paymentState(Payment p) { return p.isValid() ? "Valid" : "Expired"; }

    public List<Resident> getResidents() { return backend.getResidents(); }
    public List<Room> getRooms() { return backend.getRooms(); }

    // ---------- residents ----------
    public Resident addResident(String name, String contact, boolean student) throws DormitoryException {
        if (name == null || name.isBlank()) throw new DormitoryException("Name is required.");
        int max = 0;
        for (Resident r : getResidents()) {
            try { max = Math.max(max, Integer.parseInt(r.getId().replaceAll("\\D", ""))); }
            catch (NumberFormatException ignored) { }
        }
        Resident r = new Resident(String.format("R-%03d", max + 1), name.trim(), contact.trim(), student);
        backend.addResident(r);
        return r;
    }
    public void updateResident(Resident r, String name, String contact, boolean student) throws DormitoryException {
        if (name == null || name.isBlank()) throw new DormitoryException("Name is required.");
        backend.updateResident(r.getId(), new String[]{name.trim(), contact.trim()});
        r.setStudent(student);
    }
    public void removeResident(Resident r) {
        if (hasRoom(r)) backend.checkOut(r.getId());      // free the bed first
        backend.removeResident(r.getId());
    }
    public Resident findResident(String q) {
        q = q.trim(); if (q.isEmpty()) return null;
        for (Resident r : getResidents()) if (r.getId().equalsIgnoreCase(q) || r.getName().equalsIgnoreCase(q)) return r;
        Resident hit = null; String l = q.toLowerCase();
        for (Resident r : getResidents())
            if (r.getName().toLowerCase().contains(l)) { if (hit != null) return null; hit = r; }
        return hit;
    }

    // ---------- rooms ----------
    public Room addRoom(String number, int capacity, double rate) throws DormitoryException {
        if (number == null || number.isBlank()) throw new DormitoryException("Room number is required.");
        if (findRoom(number) != null) throw new DormitoryException("That room already exists.");
        if (rate < 0) throw new DormitoryException("Rate cannot be negative.");
        Room m;
        if (capacity == 2) m = new DoubleRoom(number.trim(), 0, rate);
        else if (capacity == 4) m = new QuadrupleRoom(number.trim(), 0, rate);
        else throw new DormitoryException("Rooms are either Double (2 beds) or Quadruple (4 beds).");
        backend.addRoom(m);
        return m;
    }
    public void updateRoom(Room m, int capacity) throws DormitoryException {
        if (capacity < 1 || capacity > 4) throw new DormitoryException("Capacity must be between 1 and 4.");
        int occ = m.getOccupantCount();
        if (capacity < occ) throw new DormitoryException("Capacity cannot be lower than the current occupants (" + occ + ").");
        backend.updateRoom(m.getRoomNo(), capacity, capacity - occ, occ);
    }
    public void removeRoom(Room m) throws DormitoryException {
        if (m.getOccupantCount() > 0)
            throw new DormitoryException("Room " + m.getRoomNo() + " still has " + m.getOccupantCount()
                    + " resident(s). Transfer or check them out first.");
        backend.removeRoom(m.getRoomNo());
    }
    public Room findRoom(String number) {
        for (Room m : getRooms()) if (m.getRoomNo().equalsIgnoreCase(number.trim())) return m;
        return null;
    }

    // ---------- assignment ----------
    public void assign(Resident r, Room m) throws DormitoryException {
        if (hasRoom(r)) throw new DormitoryException(r.getName() + " is already in Room " + r.getRoomNo() + ". Use Transfer Room.");
        requireSpace(m);
        if (!backend.assignRoom(r.getId(), m.getRoomNo()))
            throw new DormitoryException("Could not assign " + r.getName() + " to Room " + m.getRoomNo() + ".");
    }
    public Room transfer(Resident r, Room m) throws DormitoryException {
        if (!hasRoom(r)) throw new DormitoryException(r.getName() + " has no room yet. Use Assign Room.");
        if (r.getRoomNo().equalsIgnoreCase(m.getRoomNo())) throw new DormitoryException(r.getName() + " is already in Room " + m.getRoomNo() + ".");
        requireSpace(m);
        Room old = findRoom(r.getRoomNo());
        if (!backend.transferResident(r.getId(), m.getRoomNo()))
            throw new DormitoryException("Could not transfer " + r.getName() + " to Room " + m.getRoomNo() + ".");
        return old;
    }
    public Room checkOut(Resident r) throws DormitoryException {
        if (!hasRoom(r)) throw new DormitoryException(r.getName() + " has no room to check out of.");
        Room old = findRoom(r.getRoomNo());
        backend.checkOut(r.getId());
        return old;
    }
    private void requireSpace(Room m) throws DormitoryException {
        if (!m.hasVacancy()) throw new DormitoryException("Room " + m.getRoomNo() + " is full (" + m.getCapacity() + "/" + m.getCapacity() + ").");
    }

    // ---------- payments ----------
    /** Uses the backend's rent calculation (room rate, minus the student discount). 0 if no room. */
    public double calculateRent(Resident r) { return Math.max(0, backend.calculateRent(r.getId(), 0)); }

    public void recordPayment(Resident r, double amount, int months) throws DormitoryException {
        if (amount <= 0) throw new DormitoryException("Amount must be greater than zero.");
        if (months < 1) throw new DormitoryException("Months covered must be at least 1.");
        backend.recordPayment(r.getId(), amount, LocalDate.now().plusMonths(months));
    }
    public void markUnpaid(Resident r) throws DormitoryException {
        if ("Unpaid".equals(getPaymentStatus(r))) throw new DormitoryException(r.getName() + " is already Unpaid.");
        r.setStatus(PaymentStatus.UNPAID);
    }
    public List<Payment> getPaymentHistory(Resident r) { return backend.viewPaymentHistory(r.getId()); }
    public Payment getLatestPayment(Resident r) {
        List<Payment> h = getPaymentHistory(r);
        return h.isEmpty() ? null : h.get(h.size() - 1);
    }
    /** Paid only if the backend says PAID and the latest payment has not expired yet. */
    public String getPaymentStatus(Resident r) {
        Payment p = getLatestPayment(r);
        return r.getStatus() == PaymentStatus.PAID && p != null && p.isValid() ? "Paid" : "Unpaid";
    }
}
