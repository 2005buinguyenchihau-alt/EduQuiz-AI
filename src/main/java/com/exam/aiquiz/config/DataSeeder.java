package com.exam.aiquiz.config;

import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.*;
import com.exam.aiquiz.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final ChapterRepository chapterRepository;
    private final QuestionRepository questionRepository;
    private final ExamRepository examRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Khởi chạy DemoDataSeeder: Kiểm tra dữ liệu mẫu hệ thống...");

        // 1. Khởi tạo Vai trò & Người dùng mẫu (Admin, Giảng viên, Sinh viên)
        Role adminRole = getOrCreateRole(RoleName.ROLE_ADMIN, "Quản trị viên toàn quyền hệ thống");
        Role teacherRole = getOrCreateRole(RoleName.ROLE_TEACHER, "Giảng viên quản lý môn học, câu hỏi, đề thi");
        Role studentRole = getOrCreateRole(RoleName.ROLE_STUDENT, "Sinh viên tham gia thi trực tuyến");

        User admin = createUserIfNotExists("admin", "Admin@123", "Quản Trị Viên Hệ Thống", "admin@eduquiz.vn", adminRole, UserStatus.ACTIVE);
        User teacher1 = createUserIfNotExists("teacher", "Teacher@123", "ThS. Nguyễn Văn Giảng", "teacher@eduquiz.vn", teacherRole, UserStatus.ACTIVE);
        User teacher2 = createUserIfNotExists("teacher2", "Teacher@123", "TS. Lê Thị Hoa", "teacher2@eduquiz.vn", teacherRole, UserStatus.ACTIVE);

        User student1 = createUserIfNotExists("student1", "Student@123", "Trần Văn Sinh Viên 1", "student1@eduquiz.vn", studentRole, UserStatus.ACTIVE);
        User student2 = createUserIfNotExists("student2", "Student@123", "Lê Thị Sinh Viên 2", "student2@eduquiz.vn", studentRole, UserStatus.ACTIVE);
        User student3 = createUserIfNotExists("student3", "Student@123", "Phạm Văn Hoàng", "student3@eduquiz.vn", studentRole, UserStatus.ACTIVE);
        User student4 = createUserIfNotExists("student4", "Student@123", "Đỗ Thị Mai", "student4@eduquiz.vn", studentRole, UserStatus.ACTIVE);
        User student5 = createUserIfNotExists("student5", "Student@123", "Vũ Quốc Bảo", "student5@eduquiz.vn", studentRole, UserStatus.ACTIVE);

        createUserIfNotExists("locked_user", "Locked@123", "Tài Khoản Thử Nghiệm Bị Khóa", "locked@eduquiz.vn", studentRole, UserStatus.LOCKED);

        // 2. Kiểm tra Idempotent cho Môn học & Ngân hàng câu hỏi
        if (questionRepository.count() >= 60) {
            ensureSecondDemoPublishedExam(teacher1);
            refreshDemoPublishedExamWindow();
            log.info("DemoDataSeeder: Ngân hàng câu hỏi đã có {} câu, bỏ qua quá trình sinh dữ liệu mẫu.", questionRepository.count());
            return;
        }

        log.info("DemoDataSeeder: Đang khởi tạo dữ liệu mẫu phong phú (Môn học, Chương, Ngân hàng câu hỏi, Đề thi, Lượt thi)...");

        // 3. Khởi tạo 2 môn học CNTT
        Subject subjectDb = createSubjectIfNotExists("CS201", "Cơ Sở Dữ Liệu", "Môn học nền tảng về mô hình dữ liệu quan hệ, SQL và chuẩn hóa", teacher1);
        Subject subjectJava = createSubjectIfNotExists("CS301", "Lập Trình Java Web", "Môn học chuyên sâu về Spring Boot 3, Spring Security 6 và Thymeleaf", teacher1);

        // 4. Khởi tạo các Chương mục
        Chapter chDb1 = createChapterIfNotExists(subjectDb, 1, "Mô Hình ERD & Quan Hệ", "Thực thể, quan hệ, khóa chính, khóa ngoại");
        Chapter chDb2 = createChapterIfNotExists(subjectDb, 2, "Ngôn Ngữ SQL & Chuẩn Hóa", "SELECT, JOIN, GROUP BY và các dạng chuẩn 1NF, 2NF, 3NF");
        Chapter chDb3 = createChapterIfNotExists(subjectDb, 3, "Giao Dịch (Transaction) & Chỉ Mục", "Tính chất ACID, Indexing B-Tree và tối ưu truy vấn");

        Chapter chJv1 = createChapterIfNotExists(subjectJava, 1, "Kiến Trúc Spring Boot & IoC", "Inversion of Control, Dependency Injection, Beans");
        Chapter chJv2 = createChapterIfNotExists(subjectJava, 2, "Spring Data JPA & Hibernate", "Entity, Repository, JPQL và quan hệ ORM");
        Chapter chJv3 = createChapterIfNotExists(subjectJava, 3, "Spring Security 6 & REST API", "Authentication, Authorization, FilterChain, CSRF");
        Chapter chJv4 = createChapterIfNotExists(subjectJava, 4, "Thymeleaf & Frontend Integration", "Render giao diện động, Bootstrap 5.3 và Fetch API");

        // 5. Khởi tạo Ngân hàng câu hỏi mẫu phong phú (EASY, MEDIUM, HARD / SINGLE, MULTIPLE, TRUE_FALSE / AI & Thủ công)
        List<Question> seededQuestions = new ArrayList<>();

        // --- CƠ SỞ DỮ LIỆU: Chương 1 ---
        seededQuestions.add(createQ(subjectDb, chDb1, teacher1, "Khóa chính (Primary Key) trong cơ sở dữ liệu quan hệ có đặc điểm gì?", QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY, false, "Khóa chính bắt buộc phải duy nhất và không được phép chứa giá trị NULL.", List.of(
                opt(OptionLabel.A, "Duy nhất và không được chứa giá trị NULL", true),
                opt(OptionLabel.B, "Có thể chứa giá trị NULL nếu là kiểu chuỗi", false),
                opt(OptionLabel.C, "Chỉ duy nhất một cột trong bảng được làm khóa chính", false),
                opt(OptionLabel.D, "Có thể trùng lặp giữa các dòng", false)
        )));

        seededQuestions.add(createQ(subjectDb, chDb1, teacher1, "Một bảng trong hệ cơ sở dữ liệu quan hệ có thể có tối đa bao nhiêu Khóa ngoại (Foreign Key)?", QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY, false, "Một bảng có thể tham chiếu đến nhiều bảng khác nhau nên có thể có nhiều khóa ngoại.", List.of(
                opt(OptionLabel.A, "Chỉ duy nhất 1 khóa ngoại", false),
                opt(OptionLabel.B, "Tối đa 2 khóa ngoại", false),
                opt(OptionLabel.C, "Nhiều khóa ngoại tùy theo số lượng bảng liên kết", true),
                opt(OptionLabel.D, "Không thể có khóa ngoại nếu đã có khóa chính", false)
        )));

        seededQuestions.add(createQ(subjectDb, chDb1, teacher1, "Những phát biểu nào sau đây là ĐÚNG về mô hình Thực thể - Liên kết (ERD)?", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.MEDIUM, true, "ERD mô tả thế giới thực bằng Thực thể, Thuộc tính và Mối quan hệ.", List.of(
                opt(OptionLabel.A, "Thực thể đại diện cho một đối tượng có thể phân biệt được trong thế giới thực", true),
                opt(OptionLabel.B, "Thuộc tính đa trị được biểu diễn bằng hình elip nét đôi", true),
                opt(OptionLabel.C, "Mối quan hệ bắt buộc phải luôn là quan hệ 1 - 1", false),
                opt(OptionLabel.D, "Khóa chính của thực thể yếu luôn độc lập với thực thể chủ", false)
        )));

        seededQuestions.add(createQ(subjectDb, chDb1, teacher1, "Trong mô hình quan hệ, một bảng có thể tồn tại mà không cần chỉ định khóa chính.", QuestionType.TRUE_FALSE, DifficultyLevel.EASY, false, "Về mặt kỹ thuật SQL có thể tạo bảng không khóa chính, dù thiết kế chuẩn khuyến nghị luôn có khóa chính.", List.of(
                opt(OptionLabel.A, "Đúng", true),
                opt(OptionLabel.B, "Sai", false)
        )));

        // --- CƠ SỞ DỮ LIỆU: Chương 2 ---
        seededQuestions.add(createQ(subjectDb, chDb2, teacher1, "Mệnh đề nào trong SQL dùng để lọc dữ liệu sau khi đã thực hiện gom nhóm GROUP BY?", QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY, false, "WHERE lọc trước khi nhóm, còn HAVING lọc kết quả sau khi gom nhóm.", List.of(
                opt(OptionLabel.A, "WHERE", false),
                opt(OptionLabel.B, "HAVING", true),
                opt(OptionLabel.C, "ORDER BY", false),
                opt(OptionLabel.D, "GROUP FILTER", false)
        )));

        seededQuestions.add(createQ(subjectDb, chDb2, teacher1, "Phép kết nào trả về toàn bộ bản ghi của bảng bên trái cùng với bản ghi khớp từ bảng bên phải?", QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY, false, "LEFT JOIN trả về toàn bộ dữ liệu bảng bên trái và dữ liệu tương ứng bảng bên phải (hoặc NULL nếu không khớp).", List.of(
                opt(OptionLabel.A, "INNER JOIN", false),
                opt(OptionLabel.B, "LEFT OUTER JOIN", true),
                opt(OptionLabel.C, "RIGHT OUTER JOIN", false),
                opt(OptionLabel.D, "CROSS JOIN", false)
        )));

        seededQuestions.add(createQ(subjectDb, chDb2, teacher1, "Những điều kiện nào bắt buộc để một lược đồ quan hệ đạt dạng chuẩn 3 (3NF)?", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.HARD, false, "Đạt 3NF khi đã đạt 2NF và không có thuộc tính không khóa nào phụ thuộc bắc cầu vào khóa chính.", List.of(
                opt(OptionLabel.A, "Đã đạt dạng chuẩn 2 (2NF)", true),
                opt(OptionLabel.B, "Mọi thuộc tính không khóa không phụ thuộc bắc cầu vào khóa chính", true),
                opt(OptionLabel.C, "Phải có ít nhất 3 khóa ngoại", false),
                opt(OptionLabel.D, "Mọi thuộc tính đều phải là kiểu số nguyên", false)
        )));

        seededQuestions.add(createQ(subjectDb, chDb2, teacher1, "Lệnh DELETE không có mệnh đề WHERE sẽ xóa toàn bộ dữ liệu nhưng vẫn giữ lại cấu trúc bảng.", QuestionType.TRUE_FALSE, DifficultyLevel.EASY, false, "DELETE xóa toàn bộ dòng nhưng bảng vẫn tồn tại; DROP TABLE mới xóa cả cấu trúc.", List.of(
                opt(OptionLabel.A, "Đúng", true),
                opt(OptionLabel.B, "Sai", false)
        )));

        // --- CƠ SỞ DỮ LIỆU: Chương 3 ---
        seededQuestions.add(createQ(subjectDb, chDb3, teacher1, "Chữ cái 'I' trong nguyên lý ACID của hệ quản trị cơ sở dữ liệu đại diện cho tính chất gì?", QuestionType.SINGLE_CHOICE, DifficultyLevel.MEDIUM, false, "ACID bao gồm: Atomicity, Consistency, Isolation, Durability.", List.of(
                opt(OptionLabel.A, "Integrity (Tính toàn vẹn)", false),
                opt(OptionLabel.B, "Isolation (Tính cô lập)", true),
                opt(OptionLabel.C, "Indexing (Tính đánh chỉ mục)", false),
                opt(OptionLabel.D, "Immutability (Tính bất biến)", false)
        )));

        seededQuestions.add(createQ(subjectDb, chDb3, teacher1, "Cấu trúc dữ liệu nào thường được sử dụng phổ biến nhất để xây dựng chỉ mục (Index) trong MySQL InnoDB?", QuestionType.SINGLE_CHOICE, DifficultyLevel.MEDIUM, true, "B-Tree (và biến thể B+Tree) là cấu trúc chuẩn cho chỉ mục cây cân bằng trong RDBMS.", List.of(
                opt(OptionLabel.A, "B-Tree / B+Tree", true),
                opt(OptionLabel.B, "Binary Search Tree", false),
                opt(OptionLabel.C, "Red-Black Tree", false),
                opt(OptionLabel.D, "Linked List", false)
        )));

        seededQuestions.add(createQ(subjectDb, chDb3, teacher1, "Những trường hợp nào nên cân nhắc tạo Index trên cột của bảng?", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.HARD, true, "Index giúp tăng tốc truy vấn tìm kiếm, gom nhóm và kết bảng nhưng làm chậm thao tác ghi.", List.of(
                opt(OptionLabel.A, "Cột thường xuyên xuất hiện trong mệnh đề WHERE", true),
                opt(OptionLabel.B, "Cột thường xuyên được dùng làm tiêu chí JOIN giữa các bảng", true),
                opt(OptionLabel.C, "Cột có dữ liệu thay đổi liên tục hàng nghìn lần mỗi giây", false),
                opt(OptionLabel.D, "Cột chỉ chứa 2 giá trị phân biệt như giới tính (low cardinality)", false)
        )));

        seededQuestions.add(createQ(subjectDb, chDb3, teacher1, "Giao dịch (Transaction) đã COMMIT thành công thì không thể khôi phục lại trạng thái cũ bằng lệnh ROLLBACK.", QuestionType.TRUE_FALSE, DifficultyLevel.EASY, false, "Khi đã COMMIT, dữ liệu đã được ghi bền vững vào cơ sở dữ liệu (Durability).", List.of(
                opt(OptionLabel.A, "Đúng", true),
                opt(OptionLabel.B, "Sai", false)
        )));

        // --- LẬP TRÌNH JAVA WEB: Chương 1 ---
        seededQuestions.add(createQ(subjectJava, chJv1, teacher1, "Nguyên lý Inversion of Control (IoC) trong Spring Framework giúp đạt được điều gì?", QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY, false, "IoC chuyển giao việc quản lý vòng đời và phụ thuộc của đối tượng cho Spring Container.", List.of(
                opt(OptionLabel.A, "Chuyển quyền quản lý và khởi tạo đối tượng cho Spring IoC Container", true),
                opt(OptionLabel.B, "Tự động biên dịch mã nguồn Java sang mã máy", false),
                opt(OptionLabel.C, "Loại bỏ hoàn toàn sự cần thiết của Garbage Collector", false),
                opt(OptionLabel.D, "Chỉ dùng để kết nối trực tiếp đến cơ sở dữ liệu", false)
        )));

        seededQuestions.add(createQ(subjectJava, chJv1, teacher1, "Scope mặc định của một Spring Bean khi không chỉ định rõ là gì?", QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY, false, "Mặc định Spring Bean có scope là Singleton.", List.of(
                opt(OptionLabel.A, "Prototype", false),
                opt(OptionLabel.B, "Singleton", true),
                opt(OptionLabel.C, "Request", false),
                opt(OptionLabel.D, "Session", false)
        )));

        seededQuestions.add(createQ(subjectJava, chJv1, teacher1, "Những annotation nào sau đây là biến thể chuyên biệt của @Component trong Spring?", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.MEDIUM, false, "@Service, @Repository và @Controller đều kế thừa ngữ nghĩa từ @Component.", List.of(
                opt(OptionLabel.A, "@Service", true),
                opt(OptionLabel.B, "@Repository", true),
                opt(OptionLabel.C, "@Controller", true),
                opt(OptionLabel.D, "@Entity", false)
        )));

        seededQuestions.add(createQ(subjectJava, chJv1, teacher1, "Constructor Injection được khuyến nghị sử dụng hơn Field Injection (@Autowired trên thuộc tính) trong Spring Boot.", QuestionType.TRUE_FALSE, DifficultyLevel.MEDIUM, false, "Constructor injection giúp kiểm thử dễ dàng, đảm bảo tính bất biến (final) và ngăn lỗi NullPointer.", List.of(
                opt(OptionLabel.A, "Đúng", true),
                opt(OptionLabel.B, "Sai", false)
        )));

        // --- LẬP TRÌNH JAVA WEB: Chương 2 ---
        seededQuestions.add(createQ(subjectJava, chJv2, teacher1, "Chiến lược FetchType nào giúp tránh tải dữ liệu liên kết không cần thiết trong JPA/Hibernate?", QuestionType.SINGLE_CHOICE, DifficultyLevel.MEDIUM, false, "FetchType.LAZY chỉ truy vấn dữ liệu khi được gọi đến (on demand).", List.of(
                opt(OptionLabel.A, "FetchType.EAGER", false),
                opt(OptionLabel.B, "FetchType.LAZY", true),
                opt(OptionLabel.C, "FetchType.IMMEDIATE", false),
                opt(OptionLabel.D, "FetchType.STATIC", false)
        )));

        seededQuestions.add(createQ(subjectJava, chJv2, teacher1, "Vấn đề 'N+1 Select' trong Hibernate thường được giải quyết hiệu quả bằng phương pháp nào?", QuestionType.SINGLE_CHOICE, DifficultyLevel.HARD, true, "Sử dụng JOIN FETCH trong JPQL hoặc @EntityGraph giúp lấy toàn bộ dữ liệu chỉ với 1 câu lệnh SQL.", List.of(
                opt(OptionLabel.A, "Sử dụng JOIN FETCH trong JPQL hoặc @EntityGraph", true),
                opt(OptionLabel.B, "Chuyển tất cả quan hệ sang FetchType.EAGER", false),
                opt(OptionLabel.C, "Tăng dung lượng bộ nhớ Heap JVM", false),
                opt(OptionLabel.D, "Bỏ khóa ngoại trong cơ sở dữ liệu", false)
        )));

        seededQuestions.add(createQ(subjectJava, chJv2, teacher1, "Những annotation nào sau đây thuộc đặc tả Jakarta Persistence (JPA)?", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.EASY, false, "@Entity, @Table, @Id là annotation chuẩn của JPA.", List.of(
                opt(OptionLabel.A, "@Entity", true),
                opt(OptionLabel.B, "@Table", true),
                opt(OptionLabel.C, "@Id", true),
                opt(OptionLabel.D, "@Autowired", false)
        )));

        seededQuestions.add(createQ(subjectJava, chJv2, teacher1, "Annotation @Transactional(readOnly = true) giúp tối ưu hóa hiệu năng bằng cách vô hiệu hóa dirty checking trong Hibernate session.", QuestionType.TRUE_FALSE, DifficultyLevel.MEDIUM, false, "Khi readOnly = true, Hibernate không cần snapshot để kiểm tra thay đổi dirty check.", List.of(
                opt(OptionLabel.A, "Đúng", true),
                opt(OptionLabel.B, "Sai", false)
        )));

        // --- LẬP TRÌNH JAVA WEB: Chương 3 ---
        seededQuestions.add(createQ(subjectJava, chJv3, teacher1, "Trong Spring Security 6, cách tiếp cận cấu hình bảo mật được khuyến nghị là gì?", QuestionType.SINGLE_CHOICE, DifficultyLevel.MEDIUM, false, "Spring Security 6 loại bỏ WebSecurityConfigurerAdapter và sử dụng SecurityFilterChain bean.", List.of(
                opt(OptionLabel.A, "Kế thừa WebSecurityConfigurerAdapter", false),
                opt(OptionLabel.B, "Định nghĩa một Bean SecurityFilterChain", true),
                opt(OptionLabel.C, "Cấu hình bằng tệp web.xml truyền thống", false),
                opt(OptionLabel.D, "Dùng Filter cứng trong Servlet Container", false)
        )));

        seededQuestions.add(createQ(subjectJava, chJv3, teacher1, "Thuật toán mã hóa mật khẩu một chiều được khuyến nghị mặc định trong Spring Security là gì?", QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY, false, "BCryptPasswordEncoder tích hợp muối ngẫu nhiên (salt) chống tấn công từ điển.", List.of(
                opt(OptionLabel.A, "MD5", false),
                opt(OptionLabel.B, "SHA-1", false),
                opt(OptionLabel.C, "BCrypt", true),
                opt(OptionLabel.D, "Base64", false)
        )));

        seededQuestions.add(createQ(subjectJava, chJv3, teacher1, "Những biện pháp nào giúp phòng chống lỗ hổng Insecure Direct Object References (IDOR)?", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.HARD, true, "Kiểm tra quyền sở hữu đối tượng và phân quyền nghiêm ngặt tại Service/Controller.", List.of(
                opt(OptionLabel.A, "Kiểm tra người dùng hiện tại có thực sự sở hữu bản ghi tài nguyên hay không", true),
                opt(OptionLabel.B, "Sử dụng UUID thay vì ID số tăng tuần tự", true),
                opt(OptionLabel.C, "Chỉ cần ẩn nút bấm trên giao diện HTML là đủ", false),
                opt(OptionLabel.D, "Bỏ qua xác thực ở các API nội bộ", false)
        )));

        seededQuestions.add(createQ(subjectJava, chJv3, teacher1, "Tấn công CSRF (Cross-Site Request Forgery) có thể được phòng chống bằng cơ chế CSRF Token.", QuestionType.TRUE_FALSE, DifficultyLevel.EASY, false, "CSRF Token bảo vệ các yêu cầu thay đổi trạng thái (POST/PUT/DELETE) khỏi bị giả mạo.", List.of(
                opt(OptionLabel.A, "Đúng", true),
                opt(OptionLabel.B, "Sai", false)
        )));

        // --- LẬP TRÌNH JAVA WEB: Chương 4 ---
        seededQuestions.add(createQ(subjectJava, chJv4, teacher1, "Trong Thymeleaf, cú pháp nào được sử dụng để tạo liên kết URL an toàn có gắn context-path?", QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY, false, "@{...} là cú pháp chuẩn của Thymeleaf cho link expression.", List.of(
                opt(OptionLabel.A, "${...}", false),
                opt(OptionLabel.B, "@{...}", true),
                opt(OptionLabel.C, "*{...}", false),
                opt(OptionLabel.D, "#{...}", false)
        )));

        seededQuestions.add(createQ(subjectJava, chJv4, teacher1, "Cú pháp nào trong Thymeleaf được sử dụng để đọc thông báo đa ngôn ngữ từ message bundle?", QuestionType.SINGLE_CHOICE, DifficultyLevel.MEDIUM, false, "#{...} dùng cho i18n message expressions.", List.of(
                opt(OptionLabel.A, "#{...}", true),
                opt(OptionLabel.B, "${...}", false),
                opt(OptionLabel.C, "@{...}", false),
                opt(OptionLabel.D, "~{...}", false)
        )));

        seededQuestions.add(createQ(subjectJava, chJv4, teacher1, "Những cú pháp điều kiện nào sau đây là hợp lệ trong Thymeleaf?", QuestionType.MULTIPLE_CHOICE, DifficultyLevel.MEDIUM, true, "th:if và th:unless là 2 cú pháp kiểm tra điều kiện cốt lõi của Thymeleaf.", List.of(
                opt(OptionLabel.A, "th:if", true),
                opt(OptionLabel.B, "th:unless", true),
                opt(OptionLabel.C, "th:switch và th:case", true),
                opt(OptionLabel.D, "th:while", false)
        )));

        seededQuestions.add(createQ(subjectJava, chJv4, teacher1, "Thymeleaf tự động escape các ký tự đặc biệt HTML khi dùng th:text để ngăn chặn tấn công XSS.", QuestionType.TRUE_FALSE, DifficultyLevel.EASY, false, "th:text tự động escape; chỉ khi dùng th:utext mới render HTML thô.", List.of(
                opt(OptionLabel.A, "Đúng", true),
                opt(OptionLabel.B, "Sai", false)
        )));

        // Bổ sung thêm câu hỏi để đạt trên 60 câu đa dạng
        generateAdditionalQuestions(subjectDb, chDb1, chDb2, chDb3, subjectJava, chJv1, chJv2, chJv3, chJv4, teacher1, seededQuestions);

        log.info("DemoDataSeeder: Đã khởi tạo thành công {} câu hỏi vào Ngân hàng câu hỏi.", seededQuestions.size());

        // 6. Khởi tạo 3 Đề thi mẫu
        // Đề 1: DRAFT (Bản nháp)
        Exam examDraft = createExamIfNotExists(
                "Đề thi Thử nghiệm Nâng cao Cơ sở dữ liệu",
                "Đề thi nháp dành cho giảng viên thử nghiệm bộ câu hỏi mới",
                subjectDb,
                teacher1,
                ExamStatus.DRAFT,
                45,
                5.0,
                null,
                null
        );

        // Đề 2: PUBLISHED (Đang mở trong khung giờ hiện tại - phục vụ demo sinh viên làm bài ngay)
        LocalDateTime now = LocalDateTime.now();
        Exam examPublished = createExamIfNotExists(
                "Kiểm tra Giữa kỳ Lập trình Java Web",
                "Đề thi chính thức giữa kỳ môn CS301. Sinh viên có 45 phút hoàn thành 20 câu hỏi trắc nghiệm.",
                subjectJava,
                teacher1,
                ExamStatus.PUBLISHED,
                45,
                5.0,
                now.minusDays(1),
                now.plusDays(90)
        );

        // Đề 3: CLOSED (Đã đóng - phục vụ demo biểu đồ thống kê phổ điểm)
        Exam examClosed = createExamIfNotExists(
                "Thi Kết thúc Học phần Cơ sở dữ liệu",
                "Đề thi học kỳ môn CS201 đã hoàn tất khảo thí. Dùng để xem báo cáo thống kê phổ điểm.",
                subjectDb,
                teacher1,
                ExamStatus.CLOSED,
                60,
                5.0,
                now.minusDays(14),
                now.minusDays(2)
        );

        // Gán câu hỏi vào Đề thi
        attachQuestionsToExam(examPublished, seededQuestions, 20);
        attachQuestionsToExam(examClosed, seededQuestions, 20);
        attachQuestionsToExam(examDraft, seededQuestions, 10);
        ensureSecondDemoPublishedExam(teacher1);

        // 7. Khởi tạo 16 lượt thi mẫu với phổ điểm rải đều ở cả 5 khoảng [0-2) đến [8-10] cho Đề thi CLOSED
        seedCompletedExamAttempts(examClosed, List.of(student1, student2, student3, student4, student5));

        log.info("DemoDataSeeder: Hoàn tất khởi tạo dữ liệu mẫu EduQuiz AI.");
    }

    private void ensureSecondDemoPublishedExam(User teacher) {
        if (teacher == null) {
            return;
        }
        String secondDemoTitle = "Kiểm tra Thực hành Cơ sở dữ liệu & SQL";
        List<Exam> existing = examRepository.findByCreatedBy_Id(teacher.getId());
        for (Exam e : existing) {
            if (secondDemoTitle.equalsIgnoreCase(e.getTitle())) {
                return;
            }
        }
        List<Subject> subjects = subjectRepository.findByTeacher_Id(teacher.getId());
        Subject cs201 = subjects.stream()
                .filter(s -> "CS201".equalsIgnoreCase(s.getSubjectCode()))
                .findFirst()
                .orElse(subjects.isEmpty() ? null : subjects.get(0));
        if (cs201 == null) {
            return;
        }
        List<Question> dbQuestions = questionRepository.findBySubject_IdAndIsActiveTrue(cs201.getId());
        if (dbQuestions.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        Exam secondExam = createExamIfNotExists(
                secondDemoTitle,
                "Đề thi mở dự phòng cho demo phòng thi trực tuyến môn Cơ sở dữ liệu (15 câu, tổng điểm chuẩn 10.00).",
                cs201,
                teacher,
                ExamStatus.PUBLISHED,
                30,
                5.0,
                now.minusDays(1),
                now.plusDays(90)
        );
        attachQuestionsToExam(secondExam, dbQuestions, 15);
    }

    private void refreshDemoPublishedExamWindow() {
        LocalDateTime now = LocalDateTime.now();
        List<Exam> publishedExams = examRepository.findByStatus(ExamStatus.PUBLISHED);
        for (Exam exam : publishedExams) {
            if ("Kiểm tra Giữa kỳ Lập trình Java Web".equalsIgnoreCase(exam.getTitle())
                    && exam.getEndTime() != null
                    && exam.getEndTime().isBefore(now.plusDays(1))) {
                exam.setEndTime(now.plusDays(90));
                examRepository.save(exam);
                log.info("DemoDataSeeder: Gia hạn khung giờ mở cho đề thi demo '{}' đến {}.",
                        exam.getTitle(), exam.getEndTime());
            }
        }
    }

    private Role getOrCreateRole(RoleName name, String description) {
        return roleRepository.findByName(name).orElseGet(() -> roleRepository.save(new Role(name, description)));
    }

    private User createUserIfNotExists(String username, String rawPassword, String fullName, String email, Role role, UserStatus status) {
        return userRepository.findByUsername(username).orElseGet(() -> userRepository.save(User.builder()
                .username(username)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .fullName(fullName)
                .email(email)
                .role(role)
                .status(status)
                .build()));
    }

    private Subject createSubjectIfNotExists(String code, String name, String desc, User teacher) {
        return subjectRepository.findBySubjectCode(code).orElseGet(() -> subjectRepository.save(Subject.builder()
                .subjectCode(code)
                .subjectName(name)
                .description(desc)
                .teacher(teacher)
                .build()));
    }

    private Chapter createChapterIfNotExists(Subject subject, int number, String title, String desc) {
        return chapterRepository.findBySubject_IdAndChapterNumber(subject.getId(), number).orElseGet(() ->
                chapterRepository.save(Chapter.builder()
                        .subject(subject)
                        .chapterNumber(number)
                        .chapterTitle(title)
                        .description(desc)
                        .build()));
    }

    private Question createQ(Subject subject, Chapter chapter, User teacher, String content, QuestionType type,
                             DifficultyLevel diff, boolean isAi, String explanation, List<QuestionOption> options) {
        Question q = Question.builder()
                .subject(subject)
                .chapter(chapter)
                .createdBy(teacher)
                .content(content)
                .questionType(type)
                .difficultyLevel(diff)
                .isAiGenerated(isAi)
                .isActive(true)
                .explanation(explanation)
                .build();

        for (QuestionOption opt : options) {
            q.addOption(opt);
        }

        return questionRepository.save(q);
    }

    private QuestionOption opt(OptionLabel label, String content, boolean correct) {
        return QuestionOption.builder()
                .optionLabel(label)
                .content(content)
                .isCorrect(correct)
                .build();
    }

    private void generateAdditionalQuestions(Subject sbDb, Chapter chDb1, Chapter chDb2, Chapter chDb3,
                                             Subject sbJv, Chapter chJv1, Chapter chJv2, Chapter chJv3, Chapter chJv4,
                                             User teacher, List<Question> list) {
        // Sinh tiếp các câu hỏi có nội dung phong phú
        String[] dbTopics = {"Khóa ngoại", "Thực thể yếu", "Phép chiếu Project", "Phép chọn Select", "B-Tree Index", "Hash Index", "Deadlock", "Isolation Level Serializable", "Read Committed", "Star Schema"};
        for (int i = 0; i < dbTopics.length; i++) {
            Chapter ch = (i % 3 == 0) ? chDb1 : ((i % 3 == 1) ? chDb2 : chDb3);
            DifficultyLevel diff = (i % 3 == 0) ? DifficultyLevel.EASY : ((i % 3 == 1) ? DifficultyLevel.MEDIUM : DifficultyLevel.HARD);
            QuestionType qt = (i % 4 == 0) ? QuestionType.MULTIPLE_CHOICE : ((i % 4 == 1) ? QuestionType.TRUE_FALSE : QuestionType.SINGLE_CHOICE);
            boolean isAi = (i % 2 == 0);

            list.add(createQ(sbDb, ch, teacher,
                    "Phân tích vai trò và đặc tính của '" + dbTopics[i] + "' trong thiết kế hệ CSDL quan hệ?",
                    qt, diff, isAi,
                    "Lời giải thích chi tiết: Khái niệm " + dbTopics[i] + " là nền tảng cốt lõi giúp tối ưu hóa hiệu năng và bảo đảm tính nhất quán dữ liệu.",
                    buildDummyOptions(qt)));
        }

        String[] jvTopics = {"Spring ApplicationContext", "BeanPostProcessor", "Transactional Propagation REQUIRED", "Hibernate 1st Level Cache", "Hibernate 2nd Level Cache", "Spring Data Pageable", "JWT Authentication", "Role-based Access Control (RBAC)", "Thymeleaf Fragment layout", "Spring Boot Actuator", "ExceptionHandler ControllerAdvice", "HikariCP Connection Pool", "Spring Profiles", "Flyway Migration", "Docker Spring Boot", "RESTful Idempotency"};
        for (int i = 0; i < jvTopics.length; i++) {
            Chapter ch = (i % 4 == 0) ? chJv1 : ((i % 4 == 1) ? chJv2 : ((i % 4 == 2) ? chJv3 : chJv4));
            DifficultyLevel diff = (i % 3 == 0) ? DifficultyLevel.EASY : ((i % 3 == 1) ? DifficultyLevel.MEDIUM : DifficultyLevel.HARD);
            QuestionType qt = (i % 4 == 0) ? QuestionType.MULTIPLE_CHOICE : ((i % 4 == 1) ? QuestionType.TRUE_FALSE : QuestionType.SINGLE_CHOICE);
            boolean isAi = (i % 2 == 1);

            list.add(createQ(sbJv, ch, teacher,
                    "Cơ chế hoạt động và ứng dụng thực tiễn của '" + jvTopics[i] + "' trong dự án Spring Boot hiện đại?",
                    qt, diff, isAi,
                    "Lời giải thích: " + jvTopics[i] + " là tính năng trọng yếu giúp ứng dụng module hóa cao, bảo mật chặt chẽ và dễ mở rộng.",
                    buildDummyOptions(qt)));
        }
    }

    private List<QuestionOption> buildDummyOptions(QuestionType type) {
        if (type == QuestionType.TRUE_FALSE) {
            return List.of(
                    opt(OptionLabel.A, "Đúng", true),
                    opt(OptionLabel.B, "Sai", false)
            );
        } else if (type == QuestionType.MULTIPLE_CHOICE) {
            return List.of(
                    opt(OptionLabel.A, "Đặc tính kỹ thuật A (Chính xác)", true),
                    opt(OptionLabel.B, "Đặc tính kỹ thuật B (Chính xác)", true),
                    opt(OptionLabel.C, "Đặc tính kỹ thuật C (Không chính xác)", false),
                    opt(OptionLabel.D, "Đặc tính kỹ thuật D (Không chính xác)", false)
            );
        } else {
            return List.of(
                    opt(OptionLabel.A, "Phương án chuẩn A mang lại hiệu năng cao nhất", true),
                    opt(OptionLabel.B, "Phương án B có rủi ro gây thắt cổ chai hệ thống", false),
                    opt(OptionLabel.C, "Phương án C không tương thích với cấu trúc tiêu chuẩn", false),
                    opt(OptionLabel.D, "Phương án D vi phạm nguyên tắc thiết kế sạch", false)
            );
        }
    }

    private Exam createExamIfNotExists(String title, String desc, Subject subject, User teacher,
                                       ExamStatus status, int duration, double passScore,
                                       LocalDateTime start, LocalDateTime end) {
        List<Exam> existing = examRepository.findByCreatedBy_Id(teacher.getId());
        for (Exam e : existing) {
            if (e.getTitle().equalsIgnoreCase(title)) {
                return e;
            }
        }

        Exam exam = Exam.builder()
                .title(title)
                .description(desc)
                .subject(subject)
                .createdBy(teacher)
                .status(status)
                .durationMinutes(duration)
                .passScore(passScore)
                .totalQuestions(0)
                .shuffleQuestions(true)
                .startTime(start)
                .endTime(end)
                .build();

        return examRepository.save(exam);
    }

    private void attachQuestionsToExam(Exam exam, List<Question> allQuestions, int count) {
        List<ExamQuestion> current = examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(exam.getId());
        if (!current.isEmpty()) {
            return;
        }

        List<Question> subjectQuestions = allQuestions.stream()
                .filter(q -> q.getSubject().getId().equals(exam.getSubject().getId()))
                .toList();

        int target = Math.min(count, subjectQuestions.size());
        if (target == 0) {
            return;
        }
        java.math.BigDecimal totalPts = new java.math.BigDecimal("10.00");
        java.math.BigDecimal basePoint = totalPts.divide(java.math.BigDecimal.valueOf(target), 2, java.math.RoundingMode.HALF_UP);
        java.math.BigDecimal allocated = java.math.BigDecimal.ZERO;

        for (int i = 0; i < target; i++) {
            Question q = subjectQuestions.get(i);
            double pts = (i < target - 1)
                    ? basePoint.doubleValue()
                    : totalPts.subtract(allocated).doubleValue();
            if (i < target - 1) {
                allocated = allocated.add(basePoint);
            }
            ExamQuestion eq = ExamQuestion.builder()
                    .exam(exam)
                    .question(q)
                    .questionOrder(i + 1)
                    .points(pts)
                    .build();
            examQuestionRepository.save(eq);
        }

        exam.setTotalQuestions(target);
        examRepository.save(exam);
    }

    private void seedCompletedExamAttempts(Exam exam, List<User> students) {
        long existingAttempts = examAttemptRepository.countByExam_Id(exam.getId());
        if (existingAttempts >= 15) {
            return;
        }

        // 16 điểm số rải đều 5 khoảng để biểu đồ hiển thị tuyệt đẹp:
        // [0-2): 1.0, 1.5
        // [2-4): 2.5, 3.0, 3.5
        // [4-6): 4.5, 5.0, 5.5, 5.5
        // [6-8): 6.5, 7.0, 7.5, 7.5
        // [8-10]: 8.5, 9.0, 9.5
        double[] sampleScores = {1.0, 1.5, 2.5, 3.0, 3.5, 4.5, 5.0, 5.5, 5.5, 6.5, 7.0, 7.5, 7.5, 8.5, 9.0, 9.5};
        AttemptStatus[] statuses = {
                AttemptStatus.TIMEOUT, AttemptStatus.SUBMITTED, AttemptStatus.SUBMITTED, AttemptStatus.SUBMITTED,
                AttemptStatus.SUBMITTED, AttemptStatus.SUBMITTED, AttemptStatus.SUBMITTED, AttemptStatus.SUBMITTED,
                AttemptStatus.SUBMITTED, AttemptStatus.SUBMITTED, AttemptStatus.SUBMITTED, AttemptStatus.SUBMITTED,
                AttemptStatus.SUBMITTED, AttemptStatus.SUBMITTED, AttemptStatus.SUBMITTED, AttemptStatus.SUBMITTED
        };

        LocalDateTime baseTime = LocalDateTime.now().minusDays(5);
        List<ExamQuestion> examQuestions = examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(exam.getId());

        for (int i = 0; i < sampleScores.length; i++) {
            User student = students.get(i % students.size());
            double score = sampleScores[i];
            AttemptStatus status = statuses[i];

            int correctCount = (int) Math.round((score / 10.0) * exam.getTotalQuestions());
            LocalDateTime started = baseTime.plusHours(i * 3);
            LocalDateTime submitted = started.plusMinutes(25 + (i * 2));

            ExamAttempt attempt = ExamAttempt.builder()
                    .exam(exam)
                    .student(student)
                    .startedAt(started)
                    .submittedAt(submitted)
                    .totalScore(score)
                    .correctCount(correctCount)
                    .status(status)
                    .build();

            ExamAttempt savedAttempt = examAttemptRepository.save(attempt);

            // Ghi nhận snapshot một vài câu hỏi cho mỗi lượt thi
            if (!examQuestions.isEmpty()) {
                Question firstQ = examQuestions.get(0).getQuestion();
                if (!firstQ.getOptions().isEmpty()) {
                    QuestionOption opt = firstQ.getOptions().get(0);
                    AttemptAnswer ans = AttemptAnswer.builder()
                            .attempt(savedAttempt)
                            .question(firstQ)
                            .selectedOption(opt)
                            .selectedOptionLabel(opt.getOptionLabel())
                            .isCorrect(opt.isCorrect())
                            .answeredAt(started.plusMinutes(2))
                            .questionContentSnapshot(firstQ.getContent())
                            .selectedOptionContentSnapshot(opt.getContent())
                            .build();
                    attemptAnswerRepository.save(ans);
                }
            }
        }

        log.info("DemoDataSeeder: Đã tạo 16 lượt thi mẫu phong phú cho Đề thi ID={} ('{}').", exam.getId(), exam.getTitle());
    }
}
