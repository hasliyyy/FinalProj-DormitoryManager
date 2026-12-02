import java.io.*;
import java.nio.file.*;

public final class DormitoryStorage {
    private static final Path FILE = Paths.get("dormitory.data");  //saves the data
    private DormitoryStorage() {}

    public static DormitoryManager load() {
        if (Files.exists(FILE)) {
            try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(FILE))) {
                return (DormitoryManager) in.readObject();
            } catch (Exception e) {
                System.err.println("Could not load saved data, starting fresh: " + e.getMessage());
            }
        }
        DormitoryManager fresh = new DormitoryManager();
        SampleData.fill(new DormitoryService(fresh));      // first run: sample data
        return fresh;
    }

    public static void save(DormitoryManager manager) {
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(FILE))) {
            out.writeObject(manager);
        } catch (IOException e) {
            System.err.println("Could not save data: " + e.getMessage());
        }
    }
}
