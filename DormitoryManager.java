// Methods status:
/* ----------------
addResident() - DONE
removeResident() - DONE
searchResidentId() - DONE
updateResidentId() - DONE
addRoom() - DONE
removeRoom() - DONE
searchRoom() - DONE
updateRoom() - DONE
checkRoomAvailability() - DONE
displayVacantRooms() - DONE
displayOccupiedRooms() -DONE
calculateRent() - DONE
recordPayment() - DONE
viewPaymentHistory() - DONE
assignRoom() - DONE
checkOut() - DONE
transferResident() - DONE
---------------- */
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class DormitoryManager implements java.io.Serializable {
    
    private List<Resident> residents = new ArrayList<>();
    private List<Room> rooms = new ArrayList<>();
    private List<Assignment> assignments = new ArrayList<>();
    private List<Payment> payments = new ArrayList<>();

    // ---- added for the GUI: read-only access to the lists ----
    public List<Resident> getResidents() { return java.util.Collections.unmodifiableList(residents); }
    public List<Room> getRooms() { return java.util.Collections.unmodifiableList(rooms); }

    // AddResident method
    public void addResident(Resident resident) {
        residents.add(resident);
    }
    // removeResident method
    public void removeResident(String id) {
        Resident resident = searchResident(id);
        if (resident != null) {     // this checks if theres an existing resident that matched before removing
            residents.remove(resident);
        }
    }
    // searchResident method
    public Resident searchResident(String id) {     // finds resident by searching id
        for (Resident resident: residents) {        // iterates each resident until the id matches  then return resident
            if (resident.getId().equals(id)) {
                return resident;
            }
        }
        return null;        //  if without match, return null
    }

    // updateResident method
    public void updateResident(String id, String[] details) {
        Resident resident = searchResident(id);
        if (resident != null && details.length >= 2) {      // checks if resident exist and the details array holds 2 values which are the residents name and contact number
            resident.updateDetails(details[0], details[1]);     
        }
    }

    // addRoom method
    public void addRoom(Room room) {
        rooms.add(room);
    }       // adds room to list of rooms

    // removeRoom method
    public void removeRoom(String roomNo) {     // removes room if the room is found or existing
        Room room = searchRoom(roomNo);
        if (room != null) {
            rooms.remove(room);
        }
    }

    // searchRoom method
    public Room searchRoom(String roomNo) {
        for (Room room : rooms) {       // looks through the list of rooms until it finds the matching roomNo, then it will return the room that was found
            if (room.getRoomNo().equals(roomNo)) {
                return room;
            }
        }
        return null;
    }

    // updateRoom method
    public void updateRoom(String roomNo, int capacity, int vacantBeds, int occupantCount) {        
        Room room = searchRoom(roomNo);     // searches through the room list with the matching room no
        if (room != null) {     // checks if room exist before calling update room to update details like capacity, vacant beds and occupant count
            room.updateRoom(capacity, vacantBeds, occupantCount);
        }
    }

    // checkRoomAvailability method
    public boolean checkRoomAvailability(String roomNo) {             // this method checks if a specific room exists and has an empty bed
        Room room = searchRoom(roomNo);     // searches through the room list with the matching room no
        return room != null && room.hasVacancy();       // this will return true if room is found and has vacant beds
    }

    // displayVacantRooms method
    public List<Room> displayVacantRooms() {
        List<Room> vacantList = new ArrayList<>();      // this is an empty list and will later store the vacant rooms 
        for (Room room : rooms) {     // searches through the list
            if (room.isVacant()) {       // if rooms are vacant, the vacant rooms will be added to the list(vacantList)
                vacantList.add(room);
            }
        }
        return vacantList;      // return the list of vacant rooms
    }

    // displayOccupiedRooms method
    public List<Room> displayOccupiedRooms() {      // same function but opposite to vacant rooms
        List<Room> occupiedList = new ArrayList<>();
        for (Room room : rooms) {
            if (room.isOccupied()) {
                occupiedList.add(room);
            }
        }
        return occupiedList;
    }

    // calculateRent method
    public double calculateRent(String id, double baseRent) {   // calculates rent charge based on the id and baseRent
        Resident r = searchResident(id);        // search the resident id and will return -1 if it has no match 
        if (r == null) return -1;

        if (!r.getRoomNo().equals("None")) {        // checks if the resident is currently assigned to a room (not "None").
            Room rm = searchRoom(r.getRoomNo());   // this will search the assigned room and then store it in rm 
            if (rm != null && baseRent == 0) {  // if resident is already assigned to a room and baserent is 0
                return rm.computeCharge(r);     // calculates and returns the rent usisng the room's rate and discount if applicable
            }
        }
        return r.isStudent() ? baseRent * 0.90 : baseRent;  // this will either use the baserent with discount or without depending to the resident type
    }

    // recordPayment method
    public void recordPayment(String id, double amt, LocalDate validUntil) {
        Resident r = searchResident(id);        // searches the resident by id
        if (r != null){     // checks if resident is existing 
            String payId = "PAY-" + (payments.size() + 1);      // this will generate a new payment id everytime resident pays to record how many payments are made
            Payment p = new Payment(payId, id, amt, LocalDate.now(), validUntil);   // act as receipt, localdate.now is when the resident pays 
            payments.add(p);    // saves the payment to payment history list
            r.recordPayment(p);     // links the payment to resident and change their status to paid as long as the validUntil is not expired
        }
    }

    // viewPaymentHistory method
    public List<Payment> viewPaymentHistory(String id) {        // this method collects the receipt that the resident has made and will return all the receipts 
        List<Payment> history = new ArrayList<>();
        for (Payment p : payments) {
            if (p.getResidentId().equalsIgnoreCase(id)) {
                history.add(p);
            }
        }
        return history;
    }

    // assignRoom method: can read id or name of residents
    public boolean assignRoom(String idOrName, String roomNo) { 
        Resident r = findResident(idOrName);
        Room rm = searchRoom(roomNo);

        if (r != null && rm != null && rm.hasVacancy()) {
            if (!r.getRoomNo().equals("None")) {
                checkOut(r.getId());
            }
            r.assignRoom(rm.getRoomNo());
            rm.addOccupant();
            String assignId = "ASN-" + (assignments.size() + 1);
            assignments.add(new Assignment(assignId, r.getId(), rm.getRoomNo(), LocalDate.now()));
            return true;
        }
        return false;
    }


    // checkOut method
     public boolean checkOut(String id) {
        Resident r = searchResident(id);
        if (r != null && !r.getRoomNo().equals("None")) {
            Room rm = searchRoom(r.getRoomNo());
            if (rm != null) {
                rm.removeOccupant();
            }
            for (Assignment a : assignments) {
                if (a.getResidentId().equalsIgnoreCase(id) && a.isActive()) {
                    a.checkOut();
                }
            }
            r.checkOut();
            return true;
        }
        return false;
    }

    // transferResident method
    public boolean transferResident(String id, String newRoomNo) {
        Resident r = searchResident(id);
        Room newRoom = searchRoom(newRoomNo);

        if (r != null && newRoom != null && newRoom.hasVacancy()) {
            if (!r.getRoomNo().equals("None")) {
                checkOut(id);
            }
            return assignRoom(id, newRoomNo);
        }
        return false;
    }
    private Resident findResident(String idOrName) {
        for (Resident r : residents) {
            if (r.getId().equalsIgnoreCase(idOrName) || r.getName().equalsIgnoreCase(idOrName)) {
                return r;
            }
        }
        return null;
    }
}