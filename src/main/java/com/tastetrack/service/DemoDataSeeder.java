package com.tastetrack.service;

import com.tastetrack.model.AccountStatus;
import com.tastetrack.model.Admin;
import com.tastetrack.model.AdminResponse;
import com.tastetrack.model.AuditActionType;
import com.tastetrack.model.AuditEntry;
import com.tastetrack.model.Comment;
import com.tastetrack.model.ComplaintStatus;
import com.tastetrack.model.ComplaintTag;
import com.tastetrack.model.FeedbackPost;
import com.tastetrack.model.Hostel;
import com.tastetrack.model.MealMenu;
import com.tastetrack.model.MealType;
import com.tastetrack.model.ResidentRecord;
import com.tastetrack.model.Student;
import com.tastetrack.model.SupportVote;
import com.tastetrack.model.UserRole;
import com.tastetrack.repository.AdminRepository;
import com.tastetrack.repository.AdminResponseRepository;
import com.tastetrack.repository.AuditEntryRepository;
import com.tastetrack.repository.CommentRepository;
import com.tastetrack.repository.FeedbackPostRepository;
import com.tastetrack.repository.HostelRepository;
import com.tastetrack.repository.MealMenuRepository;
import com.tastetrack.repository.ResidentRecordRepository;
import com.tastetrack.repository.StudentRepository;
import com.tastetrack.repository.SupportVoteRepository;
import com.tastetrack.security.PasswordHasher;
import com.tastetrack.util.AppException;
import com.tastetrack.util.IdGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Seeds clearly labelled fictional demo data (25+ feedback posts, menus, residents,
 * threaded comments, support votes, and admin responses) for prototype evaluation.
 */
public class DemoDataSeeder {
    private final HostelRepository hostelRepo;
    private final AdminRepository adminRepo;
    private final StudentRepository studentRepo;
    private final ResidentRecordRepository residentRepo;
    private final MealMenuRepository menuRepo;
    private final FeedbackPostRepository postRepo;
    private final CommentRepository commentRepo;
    private final SupportVoteRepository supportRepo;
    private final AdminResponseRepository responseRepo;
    private final AuditEntryRepository auditRepo;

    public DemoDataSeeder(HostelRepository hostelRepo,
                          AdminRepository adminRepo,
                          StudentRepository studentRepo,
                          ResidentRecordRepository residentRepo,
                          MealMenuRepository menuRepo,
                          FeedbackPostRepository postRepo,
                          CommentRepository commentRepo,
                          SupportVoteRepository supportRepo,
                          AdminResponseRepository responseRepo,
                          AuditEntryRepository auditRepo) {
        this.hostelRepo = hostelRepo;
        this.adminRepo = adminRepo;
        this.studentRepo = studentRepo;
        this.residentRepo = residentRepo;
        this.menuRepo = menuRepo;
        this.postRepo = postRepo;
        this.commentRepo = commentRepo;
        this.supportRepo = supportRepo;
        this.responseRepo = responseRepo;
        this.auditRepo = auditRepo;
    }

    public synchronized void seedFictionalDemoData() {
        if (adminRepo.count() > 0 || studentRepo.count() > 0) {
            throw new AppException("Demo data can only be seeded into an empty TasteTrack workspace.");
        }
        Instant now = Instant.now();
        LocalDate today = LocalDate.now();

        // Fictional Hostels
        Hostel h1 = hostelRepo.save(new Hostel(IdGenerator.nextId("hst"), "CEDAR", "Cedar Hall (Demo)", "North Campus"));
        Hostel h2 = hostelRepo.save(new Hostel(IdGenerator.nextId("hst"), "MAPLE", "Maple Residency (Demo)", "South Campus"));

        // Fictional Hostel Admins
        Admin cedarAdmin = createAdmin("warden.cedar", "Dr. Kavita Rao (Demo Admin)", h1.getId(), "CedarAdmin123", now.minus(30, ChronoUnit.DAYS));
        createAdmin("warden.maple", "Mr. Arvind Menon (Demo Admin)", h2.getId(), "MapleAdmin123", now.minus(30, ChronoUnit.DAYS));

        // 24 Fictional Resident Register records for Cedar Hall + 3 for Maple Residency
        String[][] cedarResidents = {
                {"DEMO-CS-101", "Aarav Sharma", "C-204", "true"},
                {"DEMO-CS-102", "Priya Nair", "C-312", "true"},
                {"DEMO-CS-103", "Rohan Verma", "C-108", "true"},
                {"DEMO-CS-104", "Meera Iyer", "C-405", "true"},
                {"DEMO-CS-105", "Kabir Joshi", "C-119", "false"},
                {"DEMO-CS-106", "Ananya Deshmukh", "C-211", "true"},
                {"DEMO-CS-107", "Siddharth Patel", "C-302", "true"},
                {"DEMO-CS-108", "Ishita Chatterjee", "C-418", "true"},
                {"DEMO-CS-109", "Karthik Reddy", "C-114", "true"},
                {"DEMO-CS-110", "Sneha Kulkarni", "C-225", "true"},
                {"DEMO-CS-111", "Aditya Malhotra", "C-309", "true"},
                {"DEMO-CS-112", "Nandini Pillai", "C-422", "true"},
                {"DEMO-CS-113", "Varun Khanna", "C-116", "true"},
                {"DEMO-CS-114", "Divya Bansal", "C-208", "true"},
                {"DEMO-CS-115", "Pranav Kulkarni", "C-317", "true"},
                {"DEMO-CS-116", "Tanya Sengupta", "C-401", "true"},
                {"DEMO-CS-117", "Harshvardhan Singh", "C-120", "true"},
                {"DEMO-CS-118", "Ritika Agarwal", "C-215", "true"},
                {"DEMO-CS-119", "Devansh Gupta", "C-324", "true"},
                {"DEMO-CS-120", "Pooja Hegde", "C-410", "true"},
                {"DEMO-CS-121", "Nikhil Subramanian", "C-102", "true"},
                {"DEMO-CS-122", "Shreya Menon", "C-229", "true"},
                {"DEMO-CS-123", "Arjun Tiwari", "C-331", "true"},
                {"DEMO-CS-124", "Komal Bhardwaj", "C-414", "false"}
        };
        for (String[] r : cedarResidents) {
            createResident(r[0], r[1], h1.getId(), r[2], Boolean.parseBoolean(r[3]), now.minus(20, ChronoUnit.DAYS));
        }
        createResident("DEMO-MP-201", "Neha Kulkarni", h2.getId(), "M-102", true, now.minus(15, ChronoUnit.DAYS));
        createResident("DEMO-MP-202", "Rahul Krishnan", h2.getId(), "M-205", true, now.minus(15, ChronoUnit.DAYS));

        // 16 Fictional Students in Cedar Hall (10 Approved, 4 Pending, 1 Rejected, 1 Suspended)
        List<Student> approved = new ArrayList<>();
        approved.add(createStudent("DEMO-CS-101", "Aarav Sharma", h1.getId(), "C-204", "Student123",
                AccountStatus.APPROVED, "Verified against Cedar register and student ID card.", cedarAdmin, now.minus(18, ChronoUnit.DAYS)));
        approved.add(createStudent("DEMO-CS-102", "Priya Nair", h1.getId(), "C-312", "Student123",
                AccountStatus.APPROVED, "Verified against Cedar register and student ID card.", cedarAdmin, now.minus(17, ChronoUnit.DAYS)));
        approved.add(createStudent("DEMO-CS-104", "Meera Iyer", h1.getId(), "C-405", "Student123",
                AccountStatus.APPROVED, "In-person verification completed at warden office.", cedarAdmin, now.minus(15, ChronoUnit.DAYS)));
        approved.add(createStudent("DEMO-CS-106", "Ananya Deshmukh", h1.getId(), "C-211", "Student123",
                AccountStatus.APPROVED, "Verified against Cedar register and student ID card.", cedarAdmin, now.minus(14, ChronoUnit.DAYS)));
        approved.add(createStudent("DEMO-CS-107", "Siddharth Patel", h1.getId(), "C-302", "Student123",
                AccountStatus.APPROVED, "Verified against Cedar register and student ID card.", cedarAdmin, now.minus(12, ChronoUnit.DAYS)));
        approved.add(createStudent("DEMO-CS-108", "Ishita Chatterjee", h1.getId(), "C-418", "Student123",
                AccountStatus.APPROVED, "In-person verification completed.", cedarAdmin, now.minus(11, ChronoUnit.DAYS)));
        approved.add(createStudent("DEMO-CS-109", "Karthik Reddy", h1.getId(), "C-114", "Student123",
                AccountStatus.APPROVED, "In-person verification completed.", cedarAdmin, now.minus(10, ChronoUnit.DAYS)));
        approved.add(createStudent("DEMO-CS-110", "Sneha Kulkarni", h1.getId(), "C-225", "Student123",
                AccountStatus.APPROVED, "Verified against Cedar register.", cedarAdmin, now.minus(9, ChronoUnit.DAYS)));
        approved.add(createStudent("DEMO-CS-111", "Aditya Malhotra", h1.getId(), "C-309", "Student123",
                AccountStatus.APPROVED, "Verified against Cedar register.", cedarAdmin, now.minus(8, ChronoUnit.DAYS)));
        approved.add(createStudent("DEMO-CS-115", "Pranav Kulkarni", h1.getId(), "C-317", "Student123",
                AccountStatus.APPROVED, "Verified against Cedar register.", cedarAdmin, now.minus(7, ChronoUnit.DAYS)));

        // Pending accounts for verification queue
        createStudent("DEMO-CS-103", "Rohan Verma", h1.getId(), "C-108", "Student123",
                AccountStatus.PENDING, "Awaiting hostel administrator verification.", null, now.minus(3, ChronoUnit.HOURS));
        createStudent("DEMO-CS-112", "Nandini Pillai", h1.getId(), "C-422", "Student123",
                AccountStatus.PENDING, "Awaiting hostel administrator verification.", null, now.minus(2, ChronoUnit.HOURS));
        createStudent("DEMO-CS-113", "Varun Khanna", h1.getId(), "C-116", "Student123",
                AccountStatus.PENDING, "Awaiting hostel administrator verification.", null, now.minus(1, ChronoUnit.HOURS));
        createStudent("DEMO-CS-114", "Divya Bansal", h1.getId(), "C-208", "Student123",
                AccountStatus.PENDING, "Awaiting hostel administrator verification.", null, now.minus(30, ChronoUnit.MINUTES));

        // Rejected & Suspended
        createStudent("DEMO-CS-105", "Kabir Joshi", h1.getId(), "C-119", "Student123",
                AccountStatus.REJECTED, "Resident register marks room C-119 as vacated this semester.", cedarAdmin, now.minus(6, ChronoUnit.DAYS));
        createStudent("DEMO-CS-124", "Komal Bhardwaj", h1.getId(), "C-414", "Student123",
                AccountStatus.SUSPENDED, "Temporarily suspended pending room transfer confirmation.", cedarAdmin, now.minus(3, ChronoUnit.DAYS));

        // 7 Days of Daily Menus (28 menus) for Cedar Hall
        String[][] menuRotation = {
                {"Masala Poha, Boiled Eggs / Sprouts, Filter Coffee, Banana", "Jeera Rice, Dal Tadka, Paneer Butter Masala, Phulka, Cucumber Salad", "Veg Cutlet, Mint Chutney, Masala Chai", "Steamed Rice, Rajma Masala, Aloo Gobhi, Chapati, Gulab Jamun"},
                {"Aloo Paratha, Curd, Pickle, Ginger Tea", "Veg Pulao, Dal Fry, Mix Veg Sabzi, Buttermilk", "Samosa, Tamarind Chutney, Coffee", "Chapati, Chana Masala, Curd Rice, Papad"},
                {"Idli Sambar, Coconut Chutney, Vada, Filter Coffee", "Steamed Rice, Kadhi Pakora, Bhindi Masala, Phulka", "Bread Pakora, Tomato Ketchup, Tea", "Jeera Rice, Dal Makhani, Paneer Bhurji, Roti"},
                {"Upma, Kesari Bath, Boiled Eggs, Milk / Tea", "Plain Rice, Sambar, Aloo Matar, Chapati, Curd", "Bhel Puri, Nimbu Pani", "Veg Biryani, Raita, Mirchi Ka Salan, Fruit Custard"},
                {"Chole Bhature, Onion Salad, Sweet Lassi", "Steamed Rice, Masoor Dal, Palak Paneer, Phulka", "Poha Chivda, Banana Shake", "Chapati, Egg Curry / Malai Kofta, Dal Tadka, Rice"},
                {"Dosa, Tomato Chutney, Sambar, Filter Coffee", "Peas Pulao, Rajma, Cabbage Poriyal, Buttermilk", "Paneer Sandwich, Masala Chai", "Steamed Rice, Dal Panchmel, Bhindi Do Pyaza, Roti"},
                {"Puri Bhaji, Halwa, Tea / Coffee", "Steamed Rice, Toor Dal, Dum Aloo, Phulka, Boondi Raita", "Kanda Bhajji, Mint Chutney, Chai", "Veg Fried Rice, Manchurian, Hot & Sour Soup, Chapati"}
        };
        for (int dayOffset = 0; dayOffset < 7; dayOffset++) {
            LocalDate d = today.minusDays(dayOffset);
            String[] daySlots = menuRotation[dayOffset % menuRotation.length];
            MealType[] types = {MealType.BREAKFAST, MealType.LUNCH, MealType.SNACKS, MealType.DINNER};
            String[] notes = {"Served 07:30 - 09:30", "Served 12:30 - 14:15", "Served 17:00 - 18:00", "Served 19:45 - 21:30"};
            for (int m = 0; m < 4; m++) {
                List<String> dishes = List.of(daySlots[m].split(",\\s*"));
                saveMenu(h1.getId(), d, types[m], dishes, notes[m], cedarAdmin.getId(), now.minus(dayOffset, ChronoUnit.DAYS));
            }
        }

        // 26 Fictional Feedback Posts across the last 9 days (unique student + date + meal!)
        List<FeedbackPost> posts = new ArrayList<>();

        // Day 0 (Today)
        posts.add(createPost(h1.getId(), approved.get(0), false, today, MealType.LUNCH, "Paneer Butter Masala",
                2, 2, 2, 4, 2, false,
                "Lunch paneer gravy was overly spicy and portions ran short",
                "By 13:30 the paneer counter had very small servings left and the gravy had excess chilli oil.",
                List.of(ComplaintTag.LESS_QUANTITY, ComplaintTag.TOO_SPICY),
                ComplaintStatus.IN_PROGRESS, now.minus(3, ChronoUnit.HOURS)));
        posts.add(createPost(h1.getId(), approved.get(1), true, today, MealType.BREAKFAST, "Masala Poha",
                5, 5, 4, 5, 5, true,
                "Fresh hot poha and spotless serving counter this morning",
                "Breakfast was served right on time at 07:30. Counters were clean and sprouts were crisp and fresh.",
                List.of(),
                ComplaintStatus.ACKNOWLEDGED, now.minus(6, ChronoUnit.HOURS)));
        posts.add(createPost(h1.getId(), approved.get(2), false, today, MealType.LUNCH, "Phulka",
                3, 3, 2, 4, 3, false,
                "Phulkas turned cold quickly in the second lunch batch",
                "The second batch served around 13:20 lacked hot-case insulation and became chewy.",
                List.of(ComplaintTag.LESS_QUANTITY, ComplaintTag.OTHER),
                ComplaintStatus.OPEN, now.minus(2, ChronoUnit.HOURS)));
        posts.add(createPost(h1.getId(), approved.get(3), true, today, MealType.SNACKS, "Masala Chai",
                4, 5, 4, 5, 4, true,
                "Evening cutlets and ginger chai were well balanced",
                "Cutlets were crisp without excess oil and masala chai was brewed fresh.",
                List.of(),
                ComplaintStatus.OPEN, now.minus(45, ChronoUnit.MINUTES)));

        // Day -1
        posts.add(createPost(h1.getId(), approved.get(0), false, today.minusDays(1), MealType.LUNCH, "Buttermilk",
                2, 1, 3, 2, 2, false,
                "Buttermilk tasted sour after 13:45",
                "The final batch of buttermilk served near the end of lunch appeared unrefrigerated.",
                List.of(ComplaintTag.NOT_FRESH, ComplaintTag.HYGIENE_CONCERN),
                ComplaintStatus.RESOLVED, now.minus(1, ChronoUnit.DAYS)));
        posts.add(createPost(h1.getId(), approved.get(4), false, today.minusDays(1), MealType.DINNER, "Chana Masala",
                3, 4, 4, 4, 4, true,
                "Good chapatis and chana masala at dinner",
                "Chapatis stayed soft and chana masala had balanced spices. Curd rice was chilled properly.",
                List.of(),
                ComplaintStatus.RESOLVED, now.minus(22, ChronoUnit.HOURS)));
        posts.add(createPost(h1.getId(), approved.get(5), true, today.minusDays(1), MealType.BREAKFAST, "Aloo Paratha",
                2, 3, 2, 3, 2, false,
                "Long queue and delayed paratha replenishment at 08:30",
                "Aloo parathas ran out for 15 minutes during the 08:30 class rush.",
                List.of(ComplaintTag.LATE_SERVING, ComplaintTag.LESS_QUANTITY),
                ComplaintStatus.ACKNOWLEDGED, now.minus(28, ChronoUnit.HOURS)));
        posts.add(createPost(h1.getId(), approved.get(6), false, today.minusDays(1), MealType.SNACKS, "Samosa",
                4, 4, 4, 4, 4, true,
                "Hot samosas served promptly at 17:00",
                "Enjoyed crisp samosas and fresh tamarind chutney on schedule.",
                List.of(),
                ComplaintStatus.OPEN, now.minus(25, ChronoUnit.HOURS)));

        // Day -2
        posts.add(createPost(h1.getId(), approved.get(1), false, today.minusDays(2), MealType.LUNCH, "Kadhi Pakora",
                2, 2, 3, 2, 2, false,
                "Tray washing area smelled damp near lunch exit",
                "Water had pooled near the plate return sink during lunch peak hours.",
                List.of(ComplaintTag.HYGIENE_CONCERN),
                ComplaintStatus.RESOLVED, now.minus(2, ChronoUnit.DAYS)));
        posts.add(createPost(h1.getId(), approved.get(7), true, today.minusDays(2), MealType.DINNER, "Dal Makhani",
                5, 5, 5, 5, 5, true,
                "Best Dal Makhani and Paneer Bhurji this month",
                "Rich texture, generous portions, and warm rotis served right off the tawa.",
                List.of(),
                ComplaintStatus.ACKNOWLEDGED, now.minus(46, ChronoUnit.HOURS)));
        posts.add(createPost(h1.getId(), approved.get(8), false, today.minusDays(2), MealType.BREAKFAST, "Idli Sambar",
                3, 3, 4, 4, 3, false,
                "Sambar was slightly watery compared to usual",
                "Idlis were fluffy, though the sambar needed more vegetables and lentils.",
                List.of(ComplaintTag.OTHER),
                ComplaintStatus.OPEN, now.minus(54, ChronoUnit.HOURS)));

        // Day -3
        posts.add(createPost(h1.getId(), approved.get(2), true, today.minusDays(3), MealType.DINNER, "Veg Biryani",
                4, 4, 5, 4, 4, true,
                "Aromatic veg biryani and chilled raita",
                "Loved the spice balance and fruit custard dessert.",
                List.of(),
                ComplaintStatus.RESOLVED, now.minus(3, ChronoUnit.DAYS)));
        posts.add(createPost(h1.getId(), approved.get(9), false, today.minusDays(3), MealType.LUNCH, "Aloo Matar",
                2, 2, 2, 3, 2, false,
                "Aloo matar repeated three times in ten days",
                "Menu variety has dipped at weekday lunch; please rotate seasonal vegetables.",
                List.of(ComplaintTag.REPETITIVE_MENU, ComplaintTag.LESS_QUANTITY),
                ComplaintStatus.IN_PROGRESS, now.minus(74, ChronoUnit.HOURS)));
        posts.add(createPost(h1.getId(), approved.get(3), false, today.minusDays(3), MealType.SNACKS, "Bhel Puri",
                4, 4, 4, 5, 4, true,
                "Fresh bhel and clean gloves used at snacks counter",
                "Staff wore food-grade gloves while mixing bhel and served quickly.",
                List.of(),
                ComplaintStatus.OPEN, now.minus(70, ChronoUnit.HOURS)));

        // Day -4
        posts.add(createPost(h1.getId(), approved.get(4), true, today.minusDays(4), MealType.BREAKFAST, "Chole Bhature",
                5, 4, 5, 4, 5, true,
                "Chole bhature Sunday special was awesome",
                "Hot fluffy bhature and sweet lassi made everyone's morning.",
                List.of(),
                ComplaintStatus.OPEN, now.minus(4, ChronoUnit.DAYS)));
        posts.add(createPost(h1.getId(), approved.get(5), false, today.minusDays(4), MealType.DINNER, "Malai Kofta",
                2, 2, 3, 2, 2, false,
                "Undercooked rice in the late dinner batch",
                "Rice served at 21:00 had hard grains in the middle.",
                List.of(ComplaintTag.NOT_FRESH, ComplaintTag.LATE_SERVING),
                ComplaintStatus.RESOLVED, now.minus(94, ChronoUnit.HOURS)));
        posts.add(createPost(h1.getId(), approved.get(6), true, today.minusDays(4), MealType.LUNCH, "Palak Paneer",
                3, 4, 3, 4, 4, true,
                "Fresh spinach gravy, slightly salty",
                "Good paneer cubes and hygiene; salt can be toned down slightly.",
                List.of(),
                ComplaintStatus.OPEN, now.minus(98, ChronoUnit.HOURS)));

        // Day -5
        posts.add(createPost(h1.getId(), approved.get(7), false, today.minusDays(5), MealType.BREAKFAST, "Dosa",
                3, 4, 2, 4, 3, false,
                "Dosa counter slow — only two griddles running",
                "Dosas were crisp, but waiting time exceeded 20 minutes before 9am classes.",
                List.of(ComplaintTag.LATE_SERVING),
                ComplaintStatus.RESOLVED, now.minus(5, ChronoUnit.DAYS)));
        posts.add(createPost(h1.getId(), approved.get(8), false, today.minusDays(5), MealType.LUNCH, "Rajma",
                2, 2, 3, 3, 2, false,
                "Excess red chilli in afternoon rajma",
                "Many students found the rajma too spicy for lunch.",
                List.of(ComplaintTag.TOO_SPICY),
                ComplaintStatus.RESOLVED, now.minus(122, ChronoUnit.HOURS)));
        posts.add(createPost(h1.getId(), approved.get(9), true, today.minusDays(5), MealType.DINNER, "Bhindi Do Pyaza",
                4, 4, 4, 5, 4, true,
                "Clean dinner service and fresh bhindi",
                "Well-cooked vegetables and warm rotis throughout the 8pm rush.",
                List.of(),
                ComplaintStatus.OPEN, now.minus(118, ChronoUnit.HOURS)));

        // Day -6
        posts.add(createPost(h1.getId(), approved.get(0), false, today.minusDays(6), MealType.DINNER, "Veg Fried Rice",
                2, 2, 3, 2, 2, false,
                "Manchurian balls tasted stale and oily",
                "Evening dinner Manchurian appeared reheated from earlier oil.",
                List.of(ComplaintTag.NOT_FRESH, ComplaintTag.HYGIENE_CONCERN),
                ComplaintStatus.REOPENED, now.minus(6, ChronoUnit.DAYS)));
        posts.get(posts.size() - 1).setRecurrenceNote("Oily Manchurian texture appeared again on weekend dinner.");
        postRepo.save(posts.get(posts.size() - 1));

        posts.add(createPost(h1.getId(), approved.get(1), false, today.minusDays(6), MealType.LUNCH, "Dum Aloo",
                3, 3, 3, 4, 3, false,
                "Boondi raita was fresh, dum aloo too salty",
                "Portions were adequate and serving area clean, gravy needed less salt.",
                List.of(ComplaintTag.TOO_SPICY),
                ComplaintStatus.ACKNOWLEDGED, now.minus(146, ChronoUnit.HOURS)));
        posts.add(createPost(h1.getId(), approved.get(2), true, today.minusDays(6), MealType.BREAKFAST, "Puri Bhaji",
                4, 5, 4, 4, 4, true,
                "Warm puri bhaji and fresh halwa",
                "Great weekend breakfast spread, served hot.",
                List.of(),
                ComplaintStatus.OPEN, now.minus(150, ChronoUnit.HOURS)));

        // Day -7 & -8
        posts.add(createPost(h1.getId(), approved.get(3), false, today.minusDays(7), MealType.LUNCH, "Dal Tadka",
                3, 3, 2, 4, 3, false,
                "Dal bowl sizes feel smaller this week",
                "Servers are using smaller ladles at the dal station.",
                List.of(ComplaintTag.LESS_QUANTITY),
                ComplaintStatus.IN_PROGRESS, now.minus(7, ChronoUnit.DAYS)));
        posts.add(createPost(h1.getId(), approved.get(4), false, today.minusDays(8), MealType.DINNER, "Roti",
                4, 4, 4, 4, 4, true,
                "Consistent dinner quality and timely service",
                "No waiting lines and food stayed warm until 21:15.",
                List.of(),
                ComplaintStatus.RESOLVED, now.minus(8, ChronoUnit.DAYS)));
        posts.add(createPost(h1.getId(), approved.get(5), true, today.minusDays(8), MealType.SNACKS, "Kanda Bhajji",
                5, 5, 4, 5, 5, true,
                "Crisp onion pakoras on a rainy evening",
                "Freshly fried in clean oil and served hot with mint chutney.",
                List.of(),
                ComplaintStatus.OPEN, now.minus(190, ChronoUnit.HOURS)));

        // Support Votes (never self-support, unique per student+post)
        addSupports(h1.getId(), posts.get(0), List.of(approved.get(1), approved.get(2), approved.get(3), approved.get(4), approved.get(5), approved.get(6)), now);
        addSupports(h1.getId(), posts.get(2), List.of(approved.get(0), approved.get(1), approved.get(4), approved.get(7)), now);
        addSupports(h1.getId(), posts.get(4), List.of(approved.get(1), approved.get(2), approved.get(3), approved.get(8), approved.get(9)), now);
        addSupports(h1.getId(), posts.get(6), List.of(approved.get(0), approved.get(2), approved.get(7)), now);
        addSupports(h1.getId(), posts.get(8), List.of(approved.get(0), approved.get(4), approved.get(6)), now);
        addSupports(h1.getId(), posts.get(12), List.of(approved.get(0), approved.get(1), approved.get(3), approved.get(5)), now);
        addSupports(h1.getId(), posts.get(15), List.of(approved.get(0), approved.get(2), approved.get(8)), now);
        addSupports(h1.getId(), posts.get(17), List.of(approved.get(0), approved.get(1), approved.get(4), approved.get(9)), now);
        addSupports(h1.getId(), posts.get(20), List.of(approved.get(1), approved.get(2), approved.get(5), approved.get(6), approved.get(7)), now);
        addSupports(h1.getId(), posts.get(23), List.of(approved.get(0), approved.get(1), approved.get(8)), now);

        // Threaded Comments & Replies (plus 2 reported comments for moderation queue)
        Comment c1 = saveComment(posts.get(0), null, approved.get(1), false,
                "Agreed — I arrived at 13:40 and they had to dilute the remaining gravy.", now.minus(150, ChronoUnit.MINUTES));
        saveComment(posts.get(0), c1.getId(), approved.get(0), false,
                "Hopefully tomorrow's batch size is adjusted for the 13:30 rush.", now.minus(120, ChronoUnit.MINUTES));
        saveComment(posts.get(0), null, approved.get(3), true,
                "Reducing chilli oil slightly would also help students with sensitive stomachs.", now.minus(95, ChronoUnit.MINUTES));

        Comment c4 = saveComment(posts.get(2), null, approved.get(4), false,
                "Confirmed — the hot-case lid on the right counter wasn't latched properly.", now.minus(70, ChronoUnit.MINUTES));
        saveComment(posts.get(2), c4.getId(), approved.get(2), false,
                "Thanks for noting that! Hopefully maintenance checks the latch.", now.minus(50, ChronoUnit.MINUTES));

        saveComment(posts.get(4), null, approved.get(2), false,
                "Glad the chilled batch change resolved this today.", now.minus(16, ChronoUnit.HOURS));
        saveComment(posts.get(6), null, approved.get(7), false,
                "Adding a second tawa during 08:15-08:45 would eliminate the bottleneck.", now.minus(24, ChronoUnit.HOURS));
        saveComment(posts.get(12), null, approved.get(1), true,
                "Maybe swap Aloo Matar with Mixed Veg or Cabbage Matar on Thursdays.", now.minus(65, ChronoUnit.HOURS));
        saveComment(posts.get(20), null, approved.get(6), false,
                "Happened again near 20:45 — fresh oil rotation needs stricter logging.", now.minus(5, ChronoUnit.DAYS));

        // Two reported comments so Comment Moderation queue is populated
        Comment rep1 = saveComment(posts.get(0), null, approved.get(8), false,
                "Stop complaining every single day or eat outside, nobody cares.", now.minus(80, ChronoUnit.MINUTES));
        rep1.setReported(true);
        rep1.setReportReason("Dismissive and hostile tone toward residents reporting hygiene/portion issues.");
        rep1.setReportedByStudentRecordId(approved.get(1).getId());
        commentRepo.save(rep1);

        Comment rep2 = saveComment(posts.get(20), null, approved.get(9), false,
                "Message me at room C-225 or 98XXXXXX12 for private mess boycott group.", now.minus(4, ChronoUnit.DAYS));
        rep2.setReported(true);
        rep2.setReportReason("Contains personal room/phone contact information.");
        rep2.setReportedByStudentRecordId(approved.get(3).getId());
        commentRepo.save(rep2);

        // Official Administrative Responses
        saveAdminResponse(posts.get(0), cedarAdmin, ComplaintStatus.ACKNOWLEDGED,
                "Acknowledged — reviewing portion logs from the 13:30 lunch rush.", now.minus(110, ChronoUnit.MINUTES));
        saveAdminResponse(posts.get(0), cedarAdmin, ComplaintStatus.IN_PROGRESS,
                "Spoke with the mess supervisor. Increasing paneer batch by 15% and reducing chilli spice level from tomorrow.", now.minus(85, ChronoUnit.MINUTES));
        saveAdminResponse(posts.get(1), cedarAdmin, ComplaintStatus.ACKNOWLEDGED,
                "Thank you for sharing positive feedback with the morning kitchen team!", now.minus(4, ChronoUnit.HOURS));
        saveAdminResponse(posts.get(4), cedarAdmin, ComplaintStatus.RESOLVED,
                "Insulated dispenser repaired and staff instructed to keep buttermilk chilled in two smaller batches.", now.minus(18, ChronoUnit.HOURS));
        saveAdminResponse(posts.get(5), cedarAdmin, ComplaintStatus.RESOLVED,
                "Shared appreciation with the dinner cooking staff.", now.minus(15, ChronoUnit.HOURS));
        saveAdminResponse(posts.get(6), cedarAdmin, ComplaintStatus.ACKNOWLEDGED,
                "Adding a second live paratha counter between 08:15 and 09:00.", now.minus(20, ChronoUnit.HOURS));
        saveAdminResponse(posts.get(8), cedarAdmin, ComplaintStatus.RESOLVED,
                "Plumbing drain cleared near plate return area and rubber mats installed.", now.minus(38, ChronoUnit.HOURS));
        saveAdminResponse(posts.get(12), cedarAdmin, ComplaintStatus.IN_PROGRESS,
                "Drafting revised cyclic weekday menu with student mess committee this Friday.", now.minus(60, ChronoUnit.HOURS));
        saveAdminResponse(posts.get(15), cedarAdmin, ComplaintStatus.RESOLVED,
                "Adjusted steamer timer and water ratio for late dinner rice batches.", now.minus(80, ChronoUnit.HOURS));
        saveAdminResponse(posts.get(17), cedarAdmin, ComplaintStatus.RESOLVED,
                "Activated third dosa griddle during 08:00-09:15 peak breakfast hours.", now.minus(4, ChronoUnit.DAYS));
        saveAdminResponse(posts.get(18), cedarAdmin, ComplaintStatus.RESOLVED,
                "Standardized spice measurement spoons with kitchen supervisor.", now.minus(110, ChronoUnit.HOURS));
        saveAdminResponse(posts.get(23), cedarAdmin, ComplaintStatus.IN_PROGRESS,
                "Switching to standard 120ml ladle at dal serving counter.", now.minus(6, ChronoUnit.DAYS));

        // Initial Audit Entries
        recordAudit(h1.getId(), AuditActionType.FIRST_RUN_ADMIN_CREATED, UserRole.ADMIN,
                cedarAdmin.getId(), cedarAdmin.getFullName(), "DemoSeed", h1.getId(),
                "Seeded fictional demo dataset (24 residents, 16 students, 28 menus, 26 feedback posts).", now.minus(10, ChronoUnit.DAYS));
        recordAudit(h1.getId(), AuditActionType.STUDENT_APPROVED, UserRole.ADMIN,
                cedarAdmin.getId(), cedarAdmin.getFullName(), "Student", approved.get(0).getId(),
                "Approved DEMO-CS-101 (Aarav Sharma) after in-person ID verification.", now.minus(18, ChronoUnit.DAYS));
        recordAudit(h1.getId(), AuditActionType.STUDENT_APPROVED, UserRole.ADMIN,
                cedarAdmin.getId(), cedarAdmin.getFullName(), "Student", approved.get(1).getId(),
                "Approved DEMO-CS-102 (Priya Nair) after in-person ID verification.", now.minus(17, ChronoUnit.DAYS));
        recordAudit(h1.getId(), AuditActionType.ADMIN_RESPONSE_POSTED, UserRole.ADMIN,
                cedarAdmin.getId(), cedarAdmin.getFullName(), "FeedbackPost", posts.get(4).getId(),
                "Resolved buttermilk freshness issue with dispenser repair note.", now.minus(18, ChronoUnit.HOURS));
        recordAudit(h1.getId(), AuditActionType.COMMENT_REPORTED, UserRole.STUDENT,
                approved.get(1).getId(), approved.get(1).getFullName(), "Comment", rep1.getId(),
                "Flagged hostile comment for moderator review.", now.minus(75, ChronoUnit.MINUTES));
    }

    private void addSupports(String hostelId, FeedbackPost post, List<Student> supporters, Instant now) {
        for (int i = 0; i < supporters.size(); i++) {
            Student st = supporters.get(i);
            if (!st.getId().equals(post.getAuthorStudentRecordId())) {
                supportRepo.save(new SupportVote(IdGenerator.nextId("sup"), post.getId(), hostelId, st.getId(),
                        now.minus(i + 1, ChronoUnit.HOURS)));
            }
        }
    }

    private Comment saveComment(FeedbackPost post, String parentId, Student author, boolean hideName, String body, Instant ts) {
        Comment c = new Comment();
        c.setId(IdGenerator.nextId("cmt"));
        c.setPostId(post.getId());
        c.setHostelId(post.getHostelId());
        c.setParentCommentId(parentId);
        c.setAuthorStudentRecordId(author.getId());
        c.setHideDisplayName(hideName);
        c.setPublicAuthorLabel(hideName ? FeedbackService.ANONYMOUS_PUBLIC_LABEL : author.getFullName());
        c.setBody(body);
        c.setCreatedAt(ts);
        c.setUpdatedAt(ts);
        return commentRepo.save(c);
    }

    private void saveAdminResponse(FeedbackPost post, Admin admin, ComplaintStatus status, String msg, Instant ts) {
        AdminResponse r = new AdminResponse();
        r.setId(IdGenerator.nextId("rsp"));
        r.setPostId(post.getId());
        r.setHostelId(post.getHostelId());
        r.setAdminId(admin.getId());
        r.setAdminName(admin.getFullName());
        r.setResultingStatus(status);
        r.setMessage(msg);
        r.setCreatedAt(ts);
        responseRepo.save(r);
    }

    private void recordAudit(String hostelId, AuditActionType action, UserRole role, String actorId,
                             String actorName, String targetType, String targetId, String details, Instant ts) {
        AuditEntry aud = new AuditEntry();
        aud.setId(IdGenerator.nextId("aud"));
        aud.setHostelId(hostelId);
        aud.setActionType(action);
        aud.setActorRole(role);
        aud.setActorId(actorId);
        aud.setActorName(actorName);
        aud.setTargetEntityType(targetType);
        aud.setTargetEntityId(targetId);
        aud.setDetails(details);
        aud.setTimestamp(ts);
        auditRepo.save(aud);
    }

    private Admin createAdmin(String username, String fullName, String hostelId, String password, Instant now) {
        PasswordHasher.HashedPassword hashed = PasswordHasher.hash(password.toCharArray());
        Admin admin = new Admin();
        admin.setId(IdGenerator.nextId("adm"));
        admin.setUsername(username);
        admin.setFullName(fullName);
        admin.setHostelId(hostelId);
        admin.setPasswordSalt(hashed.saltBase64());
        admin.setPasswordHash(hashed.hashBase64());
        admin.setCreatedAt(now);
        return adminRepo.save(admin);
    }

    private ResidentRecord createResident(String sid, String name, String hostelId, String room, boolean active, Instant now) {
        ResidentRecord r = new ResidentRecord();
        r.setId(IdGenerator.nextId("res"));
        r.setStudentId(sid);
        r.setFullName(name);
        r.setHostelId(hostelId);
        r.setRoomNumber(room);
        r.setActiveResident(active);
        r.setUpdatedAt(now);
        return residentRepo.save(r);
    }

    private Student createStudent(String sid, String name, String hostelId, String room, String password,
                                  AccountStatus status, String reason, Admin verifiedBy, Instant timestamp) {
        PasswordHasher.HashedPassword hashed = PasswordHasher.hash(password.toCharArray());
        Student s = new Student();
        s.setId(IdGenerator.nextId("stu"));
        s.setStudentId(sid);
        s.setFullName(name);
        s.setHostelId(hostelId);
        s.setRoomNumber(room);
        s.setPasswordSalt(hashed.saltBase64());
        s.setPasswordHash(hashed.hashBase64());
        s.setStatus(status);
        s.setStatusReason(reason);
        s.setInPersonVerified(status == AccountStatus.APPROVED);
        if (verifiedBy != null) {
            s.setVerifiedByAdminId(verifiedBy.getId());
            s.setVerifiedByAdminName(verifiedBy.getFullName());
            s.setVerifiedAt(timestamp);
        }
        s.setCreatedAt(timestamp);
        s.setUpdatedAt(timestamp);
        return studentRepo.save(s);
    }

    private void saveMenu(String hostelId, LocalDate date, MealType mealType, List<String> dishes,
                          String notes, String adminId, Instant now) {
        MealMenu m = new MealMenu();
        m.setId(IdGenerator.nextId("mnu"));
        m.setHostelId(hostelId);
        m.setDate(date);
        m.setMealType(mealType);
        m.setDishes(dishes);
        m.setNotes(notes);
        m.setUpdatedByAdminId(adminId);
        m.setUpdatedAt(now);
        menuRepo.save(m);
    }

    private FeedbackPost createPost(String hostelId, Student author, boolean hideName,
                                    LocalDate date, MealType meal, String dish,
                                    int taste, int quality, int quantity, int hygiene, int overall,
                                    boolean positive, String title, String desc,
                                    List<ComplaintTag> tags, ComplaintStatus status, Instant createdAt) {
        FeedbackPost p = new FeedbackPost();
        p.setId(IdGenerator.nextId("fbk"));
        p.setHostelId(hostelId);
        p.setAuthorStudentRecordId(author.getId());
        p.setHideDisplayName(hideName);
        p.setPublicAuthorLabel(hideName ? FeedbackService.ANONYMOUS_PUBLIC_LABEL : author.getFullName());
        p.setMealDate(date);
        p.setMealType(meal);
        p.setSelectedDish(dish);
        p.setTasteRating(taste);
        p.setQualityRating(quality);
        p.setQuantityRating(quantity);
        p.setHygieneRating(hygiene);
        p.setOverallRating(overall);
        p.setPositiveFeedback(positive);
        p.setTitle(title);
        p.setDescription(desc);
        p.setTags(tags);
        p.setStatus(status);
        p.setCreatedAt(createdAt);
        p.setUpdatedAt(createdAt);
        return postRepo.save(p);
    }
}
