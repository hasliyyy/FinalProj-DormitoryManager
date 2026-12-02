public class DoubleRoom extends Room {
    public DoubleRoom(String roomNo, int occupantCount, double rate) {
        super(roomNo, 2, occupantCount, rate);
    }
    @Override
    public double computeCharge(Resident r) {
        double base = getRate();
        return r.isStudent() ? base * (1 - STUDENT_DISCOUNT) : base;
    }
}