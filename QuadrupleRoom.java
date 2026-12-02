public class QuadrupleRoom extends Room {
    public QuadrupleRoom(String roomNo, int occupantCount, double rate) {
        super(roomNo, 4, occupantCount, rate);
    }
    @Override
    public double computeCharge(Resident r) {
        double base = getRate();
        return r.isStudent() ? base * (1 - STUDENT_DISCOUNT) : base;
    }
}