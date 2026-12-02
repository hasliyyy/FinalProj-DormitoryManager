public abstract class Person implements java.io.Serializable {
    private String id;
    private String name;
    private String contact;

    public Person(String id, String name, String contact) {
        this.id = id;
        this.name = name;
        this.contact = contact;
    }

    public abstract String getRole();

    public String getDetails() {
        return "\n| ID: " + id + 
        "\n| Name: " + name + 
        "\n| Contact: " + contact;
    }

    public void updateDetails(String name, String contact) {
        this.name = name;
        this.contact = contact;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getContact() { return contact; }
}