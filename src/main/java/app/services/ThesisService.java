package app.services;

import app.entities.ThesisRecord;
import app.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;
import java.util.List;
import java.util.ArrayList;
import java.time.LocalDate;
import java.util.Random;

public class ThesisService {
    
    public List<ThesisRecord> getAll() {
        // Database disabled - using sample data only
        System.out.println("📊 Using sample data (database disabled)");
        return createSampleDataFallback();
        
        /*
        // Database code commented out
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<ThesisRecord> query = session.createQuery("FROM ThesisRecord", ThesisRecord.class);
            List<ThesisRecord> records = query.getResultList();
            
            // If no records exist, create sample data
            if (records.isEmpty()) {
                records = createAndSaveSampleData();
            }
            
            return records;
        } catch (Exception e) {
            System.err.println("Error fetching thesis records: " + e.getMessage());
            e.printStackTrace();
            // Fallback to sample data if database is not available
            return createSampleDataFallback();
        }
        */
    }
    
    public void save(ThesisRecord record) {
        // Database disabled - save operation simulated
        System.out.println("💾 Save simulated (database disabled): " + record.getStudentName());
        
        /*
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction transaction = session.beginTransaction();
            session.saveOrUpdate(record);
            transaction.commit();
        } catch (Exception e) {
            System.err.println("Error saving thesis record: " + e.getMessage());
            e.printStackTrace();
        }
        */
    }
    
    public void delete(ThesisRecord record) {
        // Database disabled - delete operation simulated
        System.out.println("🗑️ Delete simulated (database disabled): " + record.getStudentName());
        
        /*
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction transaction = session.beginTransaction();
            session.delete(record);
            transaction.commit();
        } catch (Exception e) {
            System.err.println("Error deleting thesis record: " + e.getMessage());
            e.printStackTrace();
        }
        */
    }
    
    public List<ThesisRecord> searchByKeyword(String keyword) {
        // Database disabled - using in-memory search on sample data
        System.out.println("🔍 Search simulated (database disabled): " + keyword);
        List<ThesisRecord> allRecords = createSampleDataFallback();
        String lowerKeyword = keyword.toLowerCase();
        
        return allRecords.stream()
            .filter(record -> 
                record.getStudentName().toLowerCase().contains(lowerKeyword) ||
                record.getTopic().toLowerCase().contains(lowerKeyword) ||
                record.getSupervisor().toLowerCase().contains(lowerKeyword) ||
                record.getExaminer().toLowerCase().contains(lowerKeyword) ||
                record.getStatus().toLowerCase().contains(lowerKeyword)
            )
            .collect(java.util.stream.Collectors.toList());
        
        /*
        // Database code commented out
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "FROM ThesisRecord WHERE LOWER(studentName) LIKE LOWER(:keyword) " +
                        "OR LOWER(topic) LIKE LOWER(:keyword) " +
                        "OR LOWER(supervisor) LIKE LOWER(:keyword) " +
                        "OR LOWER(examiner) LIKE LOWER(:keyword) " +
                        "OR LOWER(status) LIKE LOWER(:keyword)";
            
            Query<ThesisRecord> query = session.createQuery(hql, ThesisRecord.class);
            query.setParameter("keyword", "%" + keyword + "%");
            return query.getResultList();
        } catch (Exception e) {
            System.err.println("Error searching thesis records: " + e.getMessage());
            return new ArrayList<>();
        }
        */
    }
    
    /*
    // Database method commented out
    private List<ThesisRecord> createAndSaveSampleData() {
        List<ThesisRecord> sampleData = createSampleDataFallback();
        
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction transaction = session.beginTransaction();
            for (ThesisRecord record : sampleData) {
                session.save(record);
            }
            transaction.commit();
        } catch (Exception e) {
            System.err.println("Error creating sample data: " + e.getMessage());
        }
        
        return sampleData;
    }
    */
    
    private List<ThesisRecord> createSampleDataFallback() {
        List<ThesisRecord> data = new ArrayList<>();
        String[] topics = {
            "Machine Learning Applications in Healthcare",
            "Sustainable Energy Systems Analysis",
            "Blockchain Security Framework Development",
            "IoT Network Optimization Strategies",
            "Artificial Intelligence in Autonomous Vehicles",
            "Cloud Computing Architecture Design",
            "Data Mining Techniques for Social Media",
            "Mobile Application Development Frameworks",
            "Cybersecurity in Financial Systems",
            "Virtual Reality in Education Technology"
        };
        
        String[] studentNames = {
            "John Smith", "Emma Johnson", "Michael Brown", "Sarah Davis", "David Wilson",
            "Lisa Miller", "James Garcia", "Maria Rodriguez", "Robert Martinez", "Jennifer Lopez",
            "William Anderson", "Jessica Taylor", "Daniel Thomas", "Ashley Jackson", "Christopher White"
        };
        
        String[] supervisors = {
            "Dr. Anderson", "Prof. Johnson", "Dr. Williams", "Prof. Brown", "Dr. Davis",
            "Prof. Miller", "Dr. Wilson", "Prof. Moore", "Dr. Taylor", "Prof. Thomas"
        };
        
        String[] examiners = {
            "Dr. Clark", "Prof. Lewis", "Dr. Walker", "Prof. Hall", "Dr. Allen",
            "Prof. Young", "Dr. King", "Prof. Wright", "Dr. Lopez", "Prof. Hill"
        };
        
        String[] statuses = {"In Progress", "Completed", "Under Review", "Approved", "Revision Required"};
        String[] grades = {"A", "B+", "B", "C+", "C", "Pending"};
        
        Random random = new Random();
        for (int i = 0; i < 47; i++) {
            ThesisRecord record = new ThesisRecord();
            record.setStudentName(studentNames[i % studentNames.length]);
            record.setStudentId("STU" + String.format("%03d", i + 1));
            record.setTopic(topics[i % topics.length]);
            record.setSupervisor(supervisors[i % supervisors.length]);
            record.setExaminer(examiners[i % examiners.length]);
            record.setStartDate(LocalDate.now().minusDays(random.nextInt(365)));
            record.setDeadline(LocalDate.now().plusDays(random.nextInt(180)));
            record.setStatus(statuses[random.nextInt(statuses.length)]);
            record.setProgress(random.nextInt(101)); // 0-100%
            record.setGrade(grades[random.nextInt(grades.length)]);
            data.add(record);
        }
        
        return data;
    }
}
