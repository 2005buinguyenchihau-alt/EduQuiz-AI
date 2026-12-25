package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.AutoSaveAnswerRequestDTO;
import com.exam.aiquiz.dto.StudentMistakeQuestionDTO;
import com.exam.aiquiz.dto.StudentMistakeSummaryDTO;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.*;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.StudentExamService;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StudentMistakeNotebookTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private ChapterRepository chapterRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private ExamQuestionRepository examQuestionRepository;

    @Autowired
    private StudentExamService studentExamService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Question createQuestionWithOptions(Subject subject, Chapter chapter, User teacher,
                                               String content, QuestionType type, DifficultyLevel diff,
                                               String correctOptText, String wrongOptText) {
        Question q = Question.builder()
                .subject(subject)
                .chapter(chapter)
                .createdBy(teacher)
                .content(content)
                .questionType(type)
                .difficultyLevel(diff)
                .explanation("Giải thích cho: " + content)
                .isActive(true)
                .build();
        q.addOption(QuestionOption.builder().optionLabel(OptionLabel.A).content(correctOptText).isCorrect(true).build());
        q.addOption(QuestionOption.builder().optionLabel(OptionLabel.B).content(wrongOptText).isCorrect(false).build());
        return questionRepository.saveAndFlush(q);
    }

    @Test
    @DisplayName("Sổ tay câu sai tổng hợp đúng câu chọn sai và câu bỏ trống, bỏ qua bài IN_PROGRESS và của sinh viên khác")
    void testGetStudentMistakesAggregatesAndIsolatesProperly() {
        Role studentRole = roleRepository.findByName(RoleName.ROLE_STUDENT).orElseThrow();
        User teacher = userRepository.findByUsername("teacher").orElseThrow();

        long ts = System.nanoTime();
        User freshStudent = userRepository.saveAndFlush(User.builder()
                .username("mistake_sv_" + ts)
                .email("mistake_sv_" + ts + "@eduquiz.vn")
                .passwordHash(passwordEncoder.encode("Pass@123"))
                .fullName("SV Sổ Tay")
                .role(studentRole)
                .status(UserStatus.ACTIVE)
                .build());

        User otherStudent = userRepository.saveAndFlush(User.builder()
                .username("other_sv_" + ts)
                .email("other_sv_" + ts + "@eduquiz.vn")
                .passwordHash(passwordEncoder.encode("Pass@123"))
                .fullName("SV Khác")
                .role(studentRole)
                .status(UserStatus.ACTIVE)
                .build());

        Subject subj1 = subjectRepository.saveAndFlush(Subject.builder()
                .subjectCode("MIST101_" + System.nanoTime())
                .subjectName("Cấu trúc dữ liệu")
                .teacher(teacher)
                .build());
        Chapter ch1 = chapterRepository.saveAndFlush(Chapter.builder()
                .subject(subj1).chapterNumber(1).chapterTitle("Cây nhị phân").build());

        Subject subj2 = subjectRepository.saveAndFlush(Subject.builder()
                .subjectCode("MIST102_" + System.nanoTime())
                .subjectName("Mạng máy tính")
                .teacher(teacher)
                .build());
        Chapter ch2 = chapterRepository.saveAndFlush(Chapter.builder()
                .subject(subj2).chapterNumber(1).chapterTitle("TCP/IP").build());

        Question qWrong = createQuestionWithOptions(subj1, ch1, teacher, "Câu chọn sai?", QuestionType.SINGLE_CHOICE, DifficultyLevel.HARD, "Đúng", "Sai");
        Question qSkipped = createQuestionWithOptions(subj1, ch1, teacher, "Câu bỏ trống?", QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY, "Đúng", "Sai");
        Question qRight = createQuestionWithOptions(subj1, ch1, teacher, "Câu làm đúng?", QuestionType.SINGLE_CHOICE, DifficultyLevel.MEDIUM, "Đúng", "Sai");
        Question qInProgress = createQuestionWithOptions(subj2, ch2, teacher, "Câu đang thi chưa nộp?", QuestionType.SINGLE_CHOICE, DifficultyLevel.MEDIUM, "Đúng", "Sai");

        LocalDateTime now = LocalDateTime.now();
        Exam submittedExam = examRepository.saveAndFlush(Exam.builder()
                .title("Đề kiểm tra Sổ tay")
                .subject(subj1)
                .createdBy(teacher)
                .durationMinutes(30)
                .startTime(now.minusHours(2))
                .endTime(now.plusDays(1))
                .totalQuestions(3)
                .passScore(5.0)
                .status(ExamStatus.PUBLISHED)
                .build());

        examQuestionRepository.saveAndFlush(ExamQuestion.builder().exam(submittedExam).question(qWrong).questionOrder(1).points(3.33).build());
        examQuestionRepository.saveAndFlush(ExamQuestion.builder().exam(submittedExam).question(qSkipped).questionOrder(2).points(3.33).build());
        examQuestionRepository.saveAndFlush(ExamQuestion.builder().exam(submittedExam).question(qRight).questionOrder(3).points(3.34).build());

        Exam activeExam = examRepository.saveAndFlush(Exam.builder()
                .title("Đề đang làm dở")
                .subject(subj2)
                .createdBy(teacher)
                .durationMinutes(30)
                .startTime(now.minusHours(1))
                .endTime(now.plusDays(1))
                .totalQuestions(1)
                .passScore(5.0)
                .status(ExamStatus.PUBLISHED)
                .build());
        examQuestionRepository.saveAndFlush(ExamQuestion.builder().exam(activeExam).question(qInProgress).questionOrder(1).points(10.0).build());

        // Sinh viên làm bài 1 và nộp
        Long attemptId = studentExamService.startOrResumeExam(submittedExam.getId(), freshStudent.getId()).getAttemptId();
        Long wrongOptId = qWrong.getOptions().stream().filter(o -> !o.isCorrect()).findFirst().orElseThrow().getId();
        Long rightOptId = qRight.getOptions().stream().filter(QuestionOption::isCorrect).findFirst().orElseThrow().getId();
        studentExamService.saveAnswer(attemptId, new AutoSaveAnswerRequestDTO(qWrong.getId(), List.of(wrongOptId)), freshStudent.getId());
        studentExamService.saveAnswer(attemptId, new AutoSaveAnswerRequestDTO(qRight.getId(), List.of(rightOptId)), freshStudent.getId());
        studentExamService.submitExam(attemptId, freshStudent.getId());

        // Sinh viên bắt đầu làm bài 2 (IN_PROGRESS), chọn sai nhưng CHƯA nộp -> không được lộ đáp án trong Sổ tay
        Long inProgressId = studentExamService.startOrResumeExam(activeExam.getId(), freshStudent.getId()).getAttemptId();
        Long wrongInProgId = qInProgress.getOptions().stream().filter(o -> !o.isCorrect()).findFirst().orElseThrow().getId();
        studentExamService.saveAnswer(inProgressId, new AutoSaveAnswerRequestDTO(qInProgress.getId(), List.of(wrongInProgId)), freshStudent.getId());

        // Sinh viên khác cũng làm bài 1 nhưng không được ảnh hưởng tới freshStudent
        Long otherAttemptId = studentExamService.startOrResumeExam(submittedExam.getId(), otherStudent.getId()).getAttemptId();
        studentExamService.submitExam(otherAttemptId, otherStudent.getId());

        StudentMistakeSummaryDTO summary = studentExamService.getStudentMistakes(freshStudent.getId(), null, null);
        assertThat(summary.getTotalUniqueWrongQuestions()).isEqualTo(2);
        assertThat(summary.getWrongChoiceQuestionsCount()).isEqualTo(1);
        assertThat(summary.getUnansweredQuestionsCount()).isEqualTo(1);

        // Câu chọn sai được ưu tiên xếp trước câu bỏ trống
        StudentMistakeQuestionDTO first = summary.getQuestions().get(0);
        assertThat(first.getQuestionId()).isEqualTo(qWrong.getId());
        assertThat(first.isUnansweredLastTime()).isFalse();
        assertThat(first.getWrongCount()).isEqualTo(1);
        assertThat(first.getExplanation()).contains("Câu chọn sai?");

        StudentMistakeQuestionDTO second = summary.getQuestions().get(1);
        assertThat(second.getQuestionId()).isEqualTo(qSkipped.getId());
        assertThat(second.isUnansweredLastTime()).isTrue();

        // Lọc theo độ khó HARD chỉ còn qWrong
        StudentMistakeSummaryDTO hardOnly = studentExamService.getStudentMistakes(freshStudent.getId(), subj1.getId(), DifficultyLevel.HARD);
        assertThat(hardOnly.getTotalUniqueWrongQuestions()).isEqualTo(1);
        assertThat(hardOnly.getQuestions().get(0).getQuestionId()).isEqualTo(qWrong.getId());

        // Lọc theo môn 2 (chỉ có bài IN_PROGRESS) phải rỗng
        StudentMistakeSummaryDTO subj2Summary = studentExamService.getStudentMistakes(freshStudent.getId(), subj2.getId(), null);
        assertThat(subj2Summary.getTotalUniqueWrongQuestions()).isZero();
    }

    @Test
    @DisplayName("GET /student/mistakes chỉ cho phép STUDENT, chặn TEACHER (403) và render đúng với student1")
    void testMistakesEndpointSecurityAndRendering() throws Exception {
        User student1 = userRepository.findByUsername("student1").orElseThrow();
        User teacher = userRepository.findByUsername("teacher").orElseThrow();

        mockMvc.perform(get("/student/mistakes"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/student/mistakes").with(user(new CustomUserDetails(teacher))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/student/mistakes").with(user(new CustomUserDetails(student1))))
                .andExpect(status().isOk())
                .andExpect(view().name("student/mistakes"))
                .andExpect(model().attributeExists("mistakesSummary", "subjects", "difficulties"))
                .andExpect(content().string(Matchers.containsString("Sổ tay câu sai")))
                .andExpect(content().string(Matchers.containsString("id=\"aiFloatingWidget\"")));
    }
}
