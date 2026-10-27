package com.exam.aiquiz;

import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.*;
import com.exam.aiquiz.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class EntityAndRepositoryTests {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private ChapterRepository chapterRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private QuestionOptionRepository questionOptionRepository;

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private ExamQuestionRepository examQuestionRepository;

    @Autowired
    private ExamAttemptRepository examAttemptRepository;

    @Autowired
    private AttemptAnswerRepository attemptAnswerRepository;

    private Role getOrCreateRole(RoleName name, String description) {
        return roleRepository.findByName(name)
                .orElseGet(() -> roleRepository.save(new Role(name, description)));
    }

    @Test
    @DisplayName("Kiểm tra CRUD Role và User")
    void testRoleAndUserCrud() {
        Role teacherRole = getOrCreateRole(RoleName.ROLE_TEACHER, "Vai trò Giảng viên");
        assertThat(teacherRole.getId()).isNotNull();

        User teacher = userRepository.save(User.builder()
                .username("gv_nguyenvanan_test")
                .passwordHash("$2a$10$dummyHashValueForTestingOnly1234567890")
                .fullName("Nguyễn Văn An")
                .email("an.nguyen.test@university.edu.vn")
                .role(teacherRole)
                .status(UserStatus.ACTIVE)
                .build());

        assertThat(teacher.getId()).isNotNull();
        assertThat(userRepository.findByUsername("gv_nguyenvanan_test")).isPresent();
        assertThat(userRepository.existsByEmail("an.nguyen.test@university.edu.vn")).isTrue();
    }

    @Test
    @DisplayName("Kiểm tra Môn học, Chương, Câu hỏi và 4 Phương án (Cascade)")
    void testSubjectChapterQuestionCascade() {
        Role teacherRole = getOrCreateRole(RoleName.ROLE_TEACHER, "Giảng viên");
        User teacher = userRepository.save(User.builder()
                .username("gv_lethib_test")
                .passwordHash("secretHash")
                .fullName("Lê Thị B")
                .email("b.le.test@university.edu.vn")
                .role(teacherRole)
                .build());

        Subject javaSubject = subjectRepository.save(Subject.builder()
                .subjectCode("IT_JAVA_TEST")
                .subjectName("Lập trình Java Nâng cao")
                .description("Môn học lập trình hướng đối tượng và Spring Boot")
                .creditHours(3)
                .teacher(teacher)
                .build());

        Chapter chapter1 = chapterRepository.save(Chapter.builder()
                .chapterNumber(1)
                .chapterTitle("Tổng quan về Spring Boot và Dependency Injection")
                .description("Nội dung cơ bản")
                .subject(javaSubject)
                .build());

        Question question = Question.builder()
                .content("Trong Spring Framework, Annotation nào dùng để đánh dấu một Bean là Service?")
                .difficultyLevel(DifficultyLevel.EASY)
                .explanation("Annotation @Service được sử dụng ở tầng nghiệp vụ Service.")
                .isAiGenerated(true)
                .isActive(true)
                .chapter(chapter1)
                .createdBy(teacher)
                .build();

        question.addOption(new QuestionOption(OptionLabel.A, "@Repository", false));
        question.addOption(new QuestionOption(OptionLabel.B, "@Service", true));
        question.addOption(new QuestionOption(OptionLabel.C, "@Controller", false));
        question.addOption(new QuestionOption(OptionLabel.D, "@Component", false));

        Question savedQuestion = questionRepository.save(question);
        assertThat(savedQuestion.getId()).isNotNull();
        assertThat(savedQuestion.getOptions()).hasSize(4);

        // Kiểm tra truy vấn
        List<QuestionOption> options = questionOptionRepository.findByQuestion_Id(savedQuestion.getId());
        assertThat(options).hasSize(4);

        Optional<QuestionOption> correctOpt = questionOptionRepository.findByQuestion_IdAndIsCorrectTrue(savedQuestion.getId());
        assertThat(correctOpt).isPresent();
        assertThat(correctOpt.get().getOptionLabel()).isEqualTo(OptionLabel.B);
    }

    @Test
    @DisplayName("Kiểm tra Đề thi, Phiên làm bài và Snapshot Audit của sinh viên")
    void testExamAndAttemptAnswerSnapshotAudit() {
        Role teacherRole = getOrCreateRole(RoleName.ROLE_TEACHER, "Giảng viên");
        Role studentRole = getOrCreateRole(RoleName.ROLE_STUDENT, "Sinh viên");

        User teacher = userRepository.save(User.builder()
                .username("gv_tranvanc_test")
                .passwordHash("hash")
                .fullName("Trần Văn C")
                .email("c.tran.test@university.edu.vn")
                .role(teacherRole)
                .build());

        User student = userRepository.save(User.builder()
                .username("sv_buid_test")
                .passwordHash("hash")
                .fullName("Bùi D")
                .email("d.bui.test@student.edu.vn")
                .role(studentRole)
                .build());

        Subject subject = subjectRepository.save(Subject.builder()
                .subjectCode("CS_NET_TEST")
                .subjectName("Mạng máy tính")
                .creditHours(3)
                .teacher(teacher)
                .build());

        Chapter chapter = chapterRepository.save(Chapter.builder()
                .chapterNumber(1)
                .chapterTitle("Mô hình OSI và TCP/IP")
                .subject(subject)
                .build());

        Question q = Question.builder()
                .content("Tầng nào trong mô hình OSI chịu trách nhiệm định tuyến (Routing)?")
                .difficultyLevel(DifficultyLevel.MEDIUM)
                .explanation("Tầng Mạng (Network Layer - Layer 3) thực hiện định tuyến IP.")
                .chapter(chapter)
                .createdBy(teacher)
                .build();
        q.addOption(new QuestionOption(OptionLabel.A, "Tầng Vận chuyển (Transport)", false));
        q.addOption(new QuestionOption(OptionLabel.B, "Tầng Mạng (Network)", true));
        q.addOption(new QuestionOption(OptionLabel.C, "Tầng Liên kết dữ liệu (Data Link)", false));
        q.addOption(new QuestionOption(OptionLabel.D, "Tầng Vật lý (Physical)", false));
        Question savedQ = questionRepository.save(q);

        Exam exam = examRepository.save(Exam.builder()
                .title("Kiểm tra Giữa kỳ Mạng máy tính")
                .description("Đề thi trắc nghiệm 45 phút")
                .durationMinutes(45)
                .totalQuestions(1)
                .status(ExamStatus.PUBLISHED)
                .subject(subject)
                .createdBy(teacher)
                .build());

        ExamQuestion eq = examQuestionRepository.save(new ExamQuestion(exam, savedQ, 1, 10.0));
        assertThat(eq.getId()).isNotNull();

        // Sinh viên bắt đầu làm bài
        ExamAttempt attempt = examAttemptRepository.save(ExamAttempt.builder()
                .exam(exam)
                .student(student)
                .startedAt(LocalDateTime.now())
                .status(AttemptStatus.IN_PROGRESS)
                .build());

        QuestionOption chosenOption = savedQ.getOptions().stream()
                .filter(o -> o.getOptionLabel() == OptionLabel.B)
                .findFirst().orElseThrow();

        // Lưu câu trả lời kèm SNAPSHOT bảo vệ dữ liệu lịch sử
        AttemptAnswer answer = AttemptAnswer.builder()
                .attempt(attempt)
                .question(savedQ)
                .selectedOption(chosenOption)
                .selectedOptionLabel(chosenOption.getOptionLabel())
                .isCorrect(chosenOption.isCorrect())
                .answeredAt(LocalDateTime.now())
                .questionContentSnapshot(savedQ.getContent())
                .selectedOptionContentSnapshot(chosenOption.getContent())
                .correctOptionLabelSnapshot(OptionLabel.B)
                .build();

        attempt.addAnswer(answer);
        attemptAnswerRepository.save(answer);

        // Xác nhận dữ liệu snapshot
        List<AttemptAnswer> savedAnswers = attemptAnswerRepository.findByAttempt_Id(attempt.getId());
        assertThat(savedAnswers).hasSize(1);
        assertThat(savedAnswers.get(0).getQuestionContentSnapshot())
                .isEqualTo("Tầng nào trong mô hình OSI chịu trách nhiệm định tuyến (Routing)?");
        assertThat(savedAnswers.get(0).getIsCorrect()).isTrue();
    }
}
