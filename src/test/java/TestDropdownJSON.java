import app.services.ConfigService;
import app.services.DataInitializationService;
import app.config.HibernateUtil;
import app.entities.Config;
import org.hibernate.Session;
import org.hibernate.query.Query;
import java.util.List;

public class TestDropdownJSON {
    public static void main(String[] args) {
        try {
            System.out.println("=== Testing Dropdown JSON Storage ===\n");
            
            // Initialize database
            DataInitializationService initService = new DataInitializationService();
            initService.initializeDefaultData();
            
            // Query the database directly
            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                Query<Config> query = session.createQuery(
                    "FROM Config WHERE category = 'form_dropdown_values' ORDER BY key", Config.class);
                List<Config> configs = query.getResultList();
                
                System.out.println("Dropdown entries in database:");
                System.out.println("==============================");
                for (Config config : configs) {
                    System.out.println("Category: " + config.getCategory());
                    System.out.println("Key: " + config.getKey());
                    System.out.println("Value (JSON): " + config.getValue());
                    System.out.println("---");
                }
                
                System.out.println("\nTotal dropdown entries: " + configs.size());
            }
            
            // Test retrieval
            ConfigService configService = new ConfigService();
            System.out.println("\n=== Testing Retrieval ===");
            String[] dropdownTypes = {"examiner", "reviewer", "language", "degree", "field_of_study"};
            for (String type : dropdownTypes) {
                List<String> values = configService.getDropdownValues(type);
                System.out.println(type + ": " + values);
            }
            
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (HibernateUtil.getSessionFactory() != null) {
                HibernateUtil.getSessionFactory().close();
            }
        }
    }
}
