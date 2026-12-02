public final class SampleData {
    private SampleData() {}

    public static void fill(DormitoryService s) {
        try {
            String[][] rooms = {{"101","4","1500"},{"102","4","1500"},{"103","2","1800"},{"104","2","2200"},
                    {"201","4","1500"},{"202","4","1500"},{"203","2","1800"},{"204","2","2200"}};
            for (String[] x : rooms) s.addRoom(x[0], Integer.parseInt(x[1]), Double.parseDouble(x[2]));
            String[][] res = {{"Oliveros Hasliy","S","0917-123-4567","101"},{"Maria Santos","S","0918-234-5678","101"},
                    {"Bryan Vohn","S","0919-345-6789","101"},{"Jose Rizal Park","N","0920-456-7890","101"},
                    {"Ethan Baloso","S","0921-567-8901","102"},{"Ashtoinne Kyle","N","0922-678-9012","102"},
                    {"Jex Ramos","S","0923-789-0123","103"},{"Dwight Ramos","S","0924-890-1234","201"},
                    {"Lorenzo Bautista","N","0925-901-2345",""},{"Crystal Nier","S","0926-012-3456","104"}};
            for (String[] x : res) {
                Resident r = s.addResident(x[0], x[2], x[1].equals("S"));
                if (!x[3].isEmpty()) s.assign(r, s.findRoom(x[3]));
            }
            for (String id : new String[]{"R-001", "R-002", "R-004", "R-005"}) {
                Resident r = s.findResident(id);
                s.recordPayment(r, s.calculateRent(r), 1);
            }
        } catch (DormitoryException e) { throw new IllegalStateException(e); }
    }
}
