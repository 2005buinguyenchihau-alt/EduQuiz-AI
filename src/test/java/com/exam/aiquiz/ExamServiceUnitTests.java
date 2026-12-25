package com.exam.aiquiz;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.ChapterService;
import com.exam.aiquiz.service.SubjectService;
import com.exam.aiquiz.service.impl.ExamServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExamServiceUnitTests {

    @Mock
    private ExamRepository examRepository;

    @Mock
    private ExamQuestionRepository examQuestionRepository;

    @Mock
    private ExamAttemptRepository examAttemptRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private SubjectService subjectService;

    @Mock
    private ChapterService chapterService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ExamServiceImpl examService;

    private User teacherA;
    private User teacherB;
    private Subject subjectCS;
    private Chapter chapter1;
    private Chapter chapter2;
    private Exam draftExam;

    @BeforeEach
    void setUp() {
        Role teacherRole = new Role(RoleName.ROLE_TEACHER, "Giảng viên");
        teacherA = User.builder().id(101L).username("teacherA").role(teacherRole).build();
        teacherB = User.builder().id(102L).username("teacherB").role(teacherRole).build();

        subjectCS = Subject.builder()
                .id(1L)
                .subjectCode("CS101")
                .subjectName("Lập Trình Cơ Bản")
                .teacher(teacherA)
                .build();

        chapter1 = Chapter.builder().id(10L).chapterNumber(1).chapterTitle("Biến và Kiểu").subject(subjectCS).build();
        chapter2 = Chapter.builder().id(20L).chapterNumber(2).chapterTitle("Cấu trúc điều khiển").subject(subjectCS).build();

        draftExam = Exam.builder()
                .id(100L)
                .title("Đề thi Giữa kỳ")
                .subject(subjectCS)
                .createdBy(teacherA)
                .durationMinutes(45)
                .passScore(5.0)
                .status(ExamStatus.DRAFT)
                .totalQuestions(0)
                .examQuestions(new ArrayList<>())
                .build();
    }

    // =========================================================================
    // 1. TẠO & SỬA ĐỀ THI
    // =========================================================================

    @Test
    @DisplayName("1. Tạo đề thi thành công ở trạng thái DRAFT")
    void testCreateExam_Success() {
        when(userRepository.findById(101L)).thenReturn(Optional.of(teacherA));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subjectCS);
        when(examRepository.save(any(Exam.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExamFormDTO dto = ExamFormDTO.builder()
                .title("Kiểm tra 15 phút")
                .subjectId(1L)
                .durationMinutes(15)
                .passScore(5.0)
                .build();

        Exam created = examService.createExam(dto, 101L);

        assertThat(created.getTitle()).isEqualTo("Kiểm tra 15 phút");
        assertThat(created.getStatus()).isEqualTo(ExamStatus.DRAFT);
        assertThat(created.getTotalQuestions()).isEqualTo(0);
        assertThat(created.getCreatedBy()).isEqualTo(teacherA);
        assertThat(created.getSubject()).isEqualTo(subjectCS);
    }

    @Test
    @DisplayName("2. Tạo đề thi với thời gian bắt đầu sau thời gian kết thúc -> ném BusinessRuleException")
    void testCreateExam_InvalidTimeRange() {
        when(userRepository.findById(101L)).thenReturn(Optional.of(teacherA));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subjectCS);

        LocalDateTime now = LocalDateTime.now();
        ExamFormDTO dto = ExamFormDTO.builder()
                .title("Đề thi sai giờ")
                .subjectId(1L)
                .durationMinutes(30)
                .startTime(now.plusDays(2))
                .endTime(now.plusDays(1))
                .build();

        assertThatThrownBy(() -> examService.createExam(dto, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Thời gian bắt đầu");
    }

    @Test
    @DisplayName("3. Chỉnh sửa đề thi đang PUBLISHED hoặc CLOSED -> ném BusinessRuleException")
    void testUpdateExam_NotDraft_ThrowsException() {
        draftExam.setStatus(ExamStatus.PUBLISHED);
        when(examRepository.findById(100L)).thenReturn(Optional.of(draftExam));

        ExamFormDTO dto = ExamFormDTO.builder().title("Sửa đề").subjectId(1L).durationMinutes(60).build();

        assertThatThrownBy(() -> examService.updateExam(100L, dto, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Không thể chỉnh sửa");
    }

    // =========================================================================
    // 2. XÓA ĐỀ THI & BẢO VỆ DỮ LIỆU
    // =========================================================================

    @Test
    @DisplayName("4. Xóa đề thi DRAFT khi chưa có sinh viên thi -> thành công")
    void testDeleteExam_Success() {
        when(examRepository.findById(100L)).thenReturn(Optional.of(draftExam));
        when(examAttemptRepository.countByExam_Id(100L)).thenReturn(0L);

        examService.deleteExam(100L, 101L);

        verify(examRepository, times(1)).delete(draftExam);
    }

    @Test
    @DisplayName("5. Xóa đề thi khi đã có sinh viên làm bài -> ném BusinessRuleException")
    void testDeleteExam_HasAttempts_ThrowsException() {
        when(examRepository.findById(100L)).thenReturn(Optional.of(draftExam));
        when(examAttemptRepository.countByExam_Id(100L)).thenReturn(3L);

        assertThatThrownBy(() -> examService.deleteExam(100L, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("đã có sinh viên làm bài");
    }

    // =========================================================================
    // 3. THÊM / XÓA CÂU HỎI THỦ CÔNG
    // =========================================================================

    @Test
    @DisplayName("6. Thêm câu hỏi thủ công thành công và tự động cân bằng điểm 10.0")
    void testAddManualQuestions_Success() {
        when(examRepository.findById(100L)).thenReturn(Optional.of(draftExam));

        Question q1 = Question.builder().id(11L).content("Câu 1").subject(subjectCS).isActive(true).build();
        Question q2 = Question.builder().id(12L).content("Câu 2").subject(subjectCS).isActive(true).build();

        when(questionRepository.findById(11L)).thenReturn(Optional.of(q1));
        when(questionRepository.findById(12L)).thenReturn(Optional.of(q2));

        examService.addManualQuestions(100L, List.of(11L, 12L), 101L);

        assertThat(draftExam.getTotalQuestions()).isEqualTo(2);
        assertThat(draftExam.getExamQuestions()).hasSize(2);
        assertThat(draftExam.getExamQuestions().get(0).getPoints()).isEqualTo(5.0);
        assertThat(draftExam.getExamQuestions().get(1).getPoints()).isEqualTo(5.0);
        verify(examRepository, times(1)).save(draftExam);
    }

    @Test
    @DisplayName("7. Thêm câu hỏi không thuộc môn học của đề thi -> ném BusinessRuleException")
    void testAddManualQuestions_MismatchedSubject() {
        when(examRepository.findById(100L)).thenReturn(Optional.of(draftExam));

        Subject anotherSubject = Subject.builder().id(99L).subjectName("Môn khác").build();
        Question mismatchedQuestion = Question.builder().id(88L).content("Câu lệch").subject(anotherSubject).isActive(true).build();

        when(questionRepository.findById(88L)).thenReturn(Optional.of(mismatchedQuestion));

        assertThatThrownBy(() -> examService.addManualQuestions(100L, List.of(88L), 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("không thuộc môn học");
    }

    @Test
    @DisplayName("8. Xóa câu hỏi khỏi đề thi -> tính lại thứ tự và chia lại điểm số")
    void testRemoveQuestionFromExam_Success() {
        when(examRepository.findById(100L)).thenReturn(Optional.of(draftExam));

        Question q1 = Question.builder().id(11L).content("Câu 1").build();
        Question q2 = Question.builder().id(12L).content("Câu 2").build();
        ExamQuestion eq1 = ExamQuestion.builder().id(1L).exam(draftExam).question(q1).questionOrder(1).points(5.0).build();
        ExamQuestion eq2 = ExamQuestion.builder().id(2L).exam(draftExam).question(q2).questionOrder(2).points(5.0).build();

        draftExam.addExamQuestion(eq1);
        draftExam.addExamQuestion(eq2);
        draftExam.setTotalQuestions(2);

        when(examQuestionRepository.findByExam_IdAndQuestion_Id(100L, 11L)).thenReturn(Optional.of(eq1));

        examService.removeQuestionFromExam(100L, 11L, 101L);

        assertThat(draftExam.getTotalQuestions()).isEqualTo(1);
        assertThat(draftExam.getExamQuestions()).hasSize(1);
        assertThat(draftExam.getExamQuestions().get(0).getQuestionOrder()).isEqualTo(1);
        assertThat(draftExam.getExamQuestions().get(0).getPoints()).isEqualTo(10.0);
        verify(examQuestionRepository, times(1)).delete(eq1);
    }

    // =========================================================================
    // 4. BỐC CÂU HỎI THEO MA TRẬN
    // =========================================================================

    @Test
    @DisplayName("9. Bốc câu hỏi theo ma trận thành công khi kho có đủ câu hỏi")
    void testGenerateQuestionsByMatrix_Success() {
        when(examRepository.findById(100L)).thenReturn(Optional.of(draftExam));
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapter1);

        Question qA = Question.builder().id(1L).content("A").difficultyLevel(DifficultyLevel.EASY).isActive(true).build();
        Question qB = Question.builder().id(2L).content("B").difficultyLevel(DifficultyLevel.EASY).isActive(true).build();
        Question qC = Question.builder().id(3L).content("C").difficultyLevel(DifficultyLevel.EASY).isActive(true).build();

        when(questionRepository.findByChapter_IdAndDifficultyLevelAndIsActiveTrue(10L, DifficultyLevel.EASY))
                .thenReturn(new ArrayList<>(List.of(qA, qB, qC)));

        ExamMatrixRuleDTO rule = ExamMatrixRuleDTO.builder()
                .chapterId(10L)
                .difficultyLevel(DifficultyLevel.EASY)
                .questionCount(2)
                .build();

        ExamMatrixRequestDTO request = ExamMatrixRequestDTO.builder()
                .examId(100L)
                .rules(List.of(rule))
                .build();

        examService.generateQuestionsByMatrix(request, 101L);

        assertThat(draftExam.getTotalQuestions()).isEqualTo(2);
        assertThat(draftExam.getExamQuestions()).hasSize(2);
        assertThat(draftExam.getExamQuestions().get(0).getPoints()).isEqualTo(5.0);
        verify(examQuestionRepository, times(1)).deleteByExam_Id(100L);
    }

    @Test
    @DisplayName("10. Bốc ma trận khi kho không đủ câu hỏi -> ném BusinessRuleException có thông báo chi tiết")
    void testGenerateQuestionsByMatrix_InsufficientQuestions_ThrowsException() {
        when(examRepository.findById(100L)).thenReturn(Optional.of(draftExam));
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapter1);

        Question qA = Question.builder().id(1L).content("A").difficultyLevel(DifficultyLevel.HARD).isActive(true).build();

        when(questionRepository.findByChapter_IdAndDifficultyLevelAndIsActiveTrue(10L, DifficultyLevel.HARD))
                .thenReturn(new ArrayList<>(List.of(qA)));

        ExamMatrixRuleDTO rule = ExamMatrixRuleDTO.builder()
                .chapterId(10L)
                .difficultyLevel(DifficultyLevel.HARD)
                .questionCount(5) // Yêu cầu 5 nhưng kho chỉ có 1
                .build();

        ExamMatrixRequestDTO request = ExamMatrixRequestDTO.builder()
                .examId(100L)
                .rules(List.of(rule))
                .build();

        assertThatThrownBy(() -> examService.generateQuestionsByMatrix(request, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Kho câu hỏi không đủ đáp ứng ma trận đề thi")
                .hasMessageContaining("hiện chỉ có 1 câu khả dụng (yêu cầu 5 câu)");
    }

    // =========================================================================
    // 5. QUẢN LÝ VÒNG ĐỜI TRẠNG THÁI (PUBLISH / CLOSE)
    // =========================================================================

    @Test
    @DisplayName("11. Phát hành đề thi thành công (DRAFT -> PUBLISHED)")
    void testPublishExam_Success() {
        Question q = Question.builder().id(1L).isActive(true).build();
        ExamQuestion eq = ExamQuestion.builder().id(1L).exam(draftExam).question(q).build();
        draftExam.addExamQuestion(eq);
        draftExam.setTotalQuestions(1);

        when(examRepository.findById(100L)).thenReturn(Optional.of(draftExam));

        examService.publishExam(100L, 101L);

        assertThat(draftExam.getStatus()).isEqualTo(ExamStatus.PUBLISHED);
        verify(examRepository, times(1)).save(draftExam);
    }

    @Test
    @DisplayName("12. Phát hành đề thi chưa có câu hỏi nào -> ném BusinessRuleException")
    void testPublishExam_ZeroQuestions_ThrowsException() {
        draftExam.setTotalQuestions(0);
        when(examRepository.findById(100L)).thenReturn(Optional.of(draftExam));

        assertThatThrownBy(() -> examService.publishExam(100L, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Đề thi chưa có câu hỏi nào");
    }

    @Test
    @DisplayName("13. Đóng đề thi thành công (PUBLISHED -> CLOSED)")
    void testCloseExam_Success() {
        draftExam.setStatus(ExamStatus.PUBLISHED);
        when(examRepository.findById(100L)).thenReturn(Optional.of(draftExam));

        examService.closeExam(100L, 101L);

        assertThat(draftExam.getStatus()).isEqualTo(ExamStatus.CLOSED);
        verify(examRepository, times(1)).save(draftExam);
    }

    // =========================================================================
    // 6. BẢO VỆ PHÂN QUYỀN CHỐNG IDOR
    // =========================================================================

    @Test
    @DisplayName("14. Giảng viên B thao tác đề thi của Giảng viên A -> ném AccessDeniedException")
    void testIdorProtection_ThrowsAccessDenied() {
        when(examRepository.findById(100L)).thenReturn(Optional.of(draftExam));

        assertThatThrownBy(() -> examService.getExamDetail(100L, 102L)) // teacherB ID = 102
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Bạn không có quyền truy cập");
    }

    @Test
    @DisplayName("15. rebalanceExamPoints đảm bảo tổng điểm chính xác 10.00 với 3 câu, 7 câu và 10 câu")
    void testRebalanceExamPoints_ExactTenTotal() {
        for (int count : List.of(3, 7, 10)) {
            Exam exam = Exam.builder()
                    .id(200L + count)
                    .title("Đề " + count + " câu")
                    .subject(subjectCS)
                    .createdBy(teacherA)
                    .status(ExamStatus.DRAFT)
                    .examQuestions(new ArrayList<>())
                    .build();
            List<Long> qIds = new ArrayList<>();
            for (int i = 1; i <= count; i++) {
                long qId = 1000L + i;
                qIds.add(qId);
                Question q = Question.builder()
                        .id(qId)
                        .content("Câu " + i)
                        .subject(subjectCS)
                        .isActive(true)
                        .build();
                when(questionRepository.findById(qId)).thenReturn(Optional.of(q));
            }
            when(examRepository.findById(exam.getId())).thenReturn(Optional.of(exam));
            when(examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(exam.getId())).thenReturn(List.of());

            examService.addManualQuestions(exam.getId(), qIds, 101L);

            double sum = exam.getExamQuestions().stream().mapToDouble(ExamQuestion::getPoints).sum();
            assertThat(Math.round(sum * 100.0) / 100.0)
                    .as("Tổng điểm đề %d câu phải bằng 10.00", count)
                    .isEqualTo(10.0);
            if (count == 3) {
                assertThat(exam.getExamQuestions()).extracting(ExamQuestion::getPoints)
                        .containsExactly(3.33, 3.33, 3.34);
            } else if (count == 7) {
                assertThat(exam.getExamQuestions().get(6).getPoints()).isEqualTo(1.42);
            }
        }
    }
}
