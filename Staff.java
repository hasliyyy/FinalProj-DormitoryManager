// this class will inherit from Person
public class Staff extends Person{
    private String position;
    public Staff(String id, String name, String contact, String position){
        super(id, name, contact);
        this.position = position;
    }

    public String getPosition(){
        return "Staff (" + position +")";
    }
    
    @Override 
    public String getRole(){
        return "Staff";
    }
}
