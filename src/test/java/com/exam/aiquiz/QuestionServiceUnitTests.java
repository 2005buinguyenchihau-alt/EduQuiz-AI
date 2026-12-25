package com.exam.aiquiz;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.*;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.ChapterService;
import com.exam.aiquiz.service.SubjectService;
import com.exam.aiquiz.service.impl.QuestionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuestionServiceUnitTests {

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private ExamQuestionRepository examQuestionRepository;

    @Mock
    private AttemptAnswerRepository attemptAnswerRepository;

    @Mock
    private SubjectService subjectService;

    @Mock
    private ChapterService chapterService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private QuestionServiceImpl questionService;

    private User teacherA;
    private User teacherB;
    private Subject subjectA;
    private Chapter chapterA1;
    private Question questionA;

    @BeforeEach
    void setUp() {
        teacherA = User.builder()
                .id(101L)
                .username("teacherA")
                .fullName("ThS. Nguyễn Văn A")
                .email("teacherA@aiquiz.edu.vn")
                .role(new Role(RoleName.ROLE_TEACHER, "Giảng viên"))
                .build();

        teacherB = User.builder()
                .id(102L)
                .username("teacherB")
                .fullName("TS. Trần Thị B")
                .email("teacherB@aiquiz.edu.vn")
                .role(new Role(RoleName.ROLE_TEACHER, "Giảng viên"))
                .build();

        subjectA = Subject.builder()
                .id(1L)
                .subjectCode("CS101")
                .subjectName("Nhập Môn Lập Trình")
                .teacher(teacherA)
                .build();

        chapterA1 = Chapter.builder()
                .id(10L)
                .chapterNumber(1)
                .chapterTitle("Biến và Kiểu dữ liệu")
                .subject(subjectA)
                .build();

        questionA = Question.builder()
                .id(201L)
                .content("Trong Java, kiểu dữ liệu nguyên thủy nào chiếm 4 byte?")
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .explanation("int chiếm 4 byte trong bộ nhớ.")
                .isActive(true)
                .subject(subjectA)
                .chapter(chapterA1)
                .createdBy(teacherA)
                .options(new ArrayList<>())
                .build();

        questionA.addOption(QuestionOption.builder().id(1L).optionLabel(OptionLabel.A).content("int").isCorrect(true).build());
        questionA.addOption(QuestionOption.builder().id(2L).optionLabel(OptionLabel.B).content("byte").isCorrect(false).build());
        questionA.addOption(QuestionOption.builder().id(3L).optionLabel(OptionLabel.C).content("long").isCorrect(false).build());
        questionA.addOption(QuestionOption.builder().id(4L).optionLabel(OptionLabel.D).content("short").isCorrect(false).build());
    }

    // =========================================================================
    // 1. TẠO CÂU HỎI THÀNH CÔNG (SINGLE_CHOICE, MULTIPLE_CHOICE, TRUE_FALSE)
    // =========================================================================

    @Test
    @DisplayName("1. Tạo câu hỏi SINGLE_CHOICE hợp lệ thành công")
    void testCreateQuestion_SingleChoice_Success() {
        QuestionFormDTO form = QuestionFormDTO.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .content("Câu hỏi 1 đáp án đúng?")
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("Đúng").isCorrect(true).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("Sai").isCorrect(false).build()
                ))
                .build();

        when(userRepository.findById(101L)).thenReturn(Optional.of(teacherA));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subjectA);
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapterA1);
        when(questionRepository.save(any(Question.class))).thenAnswer(invocation -> {
            Question q = invocation.getArgument(0);
            q.setId(999L);
            return q;
        });

        QuestionDetailResponseDTO result = questionService.createQuestion(form, 101L);

        assertThat(result).isNotNull();
        verify(questionRepository, times(1)).save(any(Question.class));
    }

    @Test
    @DisplayName("2. Tạo câu hỏi MULTIPLE_CHOICE với 2 đáp án đúng thành công")
    void testCreateQuestion_MultipleChoice_Success() {
        QuestionFormDTO form = QuestionFormDTO.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questionType(QuestionType.MULTIPLE_CHOICE)
                .difficultyLevel(DifficultyLevel.MEDIUM)
                .content("Chọn các kiểu dữ liệu số nguyên trong Java?")
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("int").isCorrect(true).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("long").isCorrect(true).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.C).content("float").isCorrect(false).build()
                ))
                .build();

        when(userRepository.findById(101L)).thenReturn(Optional.of(teacherA));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subjectA);
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapterA1);
        when(questionRepository.save(any(Question.class))).thenAnswer(invocation -> {
            Question q = invocation.getArgument(0);
            q.setId(888L);
            return q;
        });

        QuestionDetailResponseDTO result = questionService.createQuestion(form, 101L);

        assertThat(result).isNotNull();
        verify(questionRepository, times(1)).save(any(Question.class));
    }

    @Test
    @DisplayName("3. Tạo câu hỏi TRUE_FALSE thành công")
    void testCreateQuestion_TrueFalse_Success() {
        QuestionFormDTO form = QuestionFormDTO.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questionType(QuestionType.TRUE_FALSE)
                .difficultyLevel(DifficultyLevel.EASY)
                .content("Java là ngôn ngữ lập trình hướng đối tượng?")
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("Đúng").isCorrect(true).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("Sai").isCorrect(false).build()
                ))
                .build();

        when(userRepository.findById(101L)).thenReturn(Optional.of(teacherA));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subjectA);
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapterA1);
        when(questionRepository.save(any(Question.class))).thenAnswer(invocation -> {
            Question q = invocation.getArgument(0);
            q.setId(777L);
            return q;
        });

        QuestionDetailResponseDTO result = questionService.createQuestion(form, 101L);

        assertThat(result).isNotNull();
        verify(questionRepository, times(1)).save(any(Question.class));
    }

    // =========================================================================
    // 2. VALIDATION LỖI CÁC LOẠI CÂU HỎI
    // =========================================================================

    @Test
    @DisplayName("4. SINGLE_CHOICE thất bại nếu không có đáp án đúng")
    void testCreateQuestion_SingleChoice_NoCorrectAnswer() {
        QuestionFormDTO form = QuestionFormDTO.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .content("Câu hỏi không đáp án đúng?")
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("Phương án A").isCorrect(false).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("Phương án B").isCorrect(false).build()
                ))
                .build();

        when(userRepository.findById(101L)).thenReturn(Optional.of(teacherA));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subjectA);
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapterA1);

        assertThatThrownBy(() -> questionService.createQuestion(form, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("phải có ít nhất 1 đáp án đúng");
    }

    @Test
    @DisplayName("5. SINGLE_CHOICE thất bại nếu có từ 2 đáp án đúng trở lên")
    void testCreateQuestion_SingleChoice_MultipleCorrectAnswers() {
        QuestionFormDTO form = QuestionFormDTO.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .content("Câu hỏi 1 đáp án nhưng chọn 2 đáp án đúng?")
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("Phương án A").isCorrect(true).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("Phương án B").isCorrect(true).build()
                ))
                .build();

        when(userRepository.findById(101L)).thenReturn(Optional.of(teacherA));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subjectA);
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapterA1);

        assertThatThrownBy(() -> questionService.createQuestion(form, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("chỉ được có chính xác 1 đáp án đúng");
    }

    @Test
    @DisplayName("6. MULTIPLE_CHOICE thất bại nếu không có đáp án đúng")
    void testCreateQuestion_MultipleChoice_NoCorrectAnswer() {
        QuestionFormDTO form = QuestionFormDTO.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questionType(QuestionType.MULTIPLE_CHOICE)
                .difficultyLevel(DifficultyLevel.MEDIUM)
                .content("Câu hỏi nhiều đáp án nhưng không chọn đáp án đúng nào?")
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("A").isCorrect(false).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("B").isCorrect(false).build()
                ))
                .build();

        when(userRepository.findById(101L)).thenReturn(Optional.of(teacherA));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subjectA);
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapterA1);

        assertThatThrownBy(() -> questionService.createQuestion(form, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("phải có ít nhất 1 đáp án đúng");
    }

    @Test
    @DisplayName("7. TRUE_FALSE thất bại nếu có nhiều hơn 2 phương án")
    void testCreateQuestion_TrueFalse_MoreThanTwoOptions() {
        QuestionFormDTO form = QuestionFormDTO.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questionType(QuestionType.TRUE_FALSE)
                .difficultyLevel(DifficultyLevel.EASY)
                .content("Đúng sai nhưng có 3 đáp án?")
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("Đúng").isCorrect(true).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("Sai").isCorrect(false).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.C).content("Chưa rõ").isCorrect(false).build()
                ))
                .build();

        when(userRepository.findById(101L)).thenReturn(Optional.of(teacherA));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subjectA);
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapterA1);

        assertThatThrownBy(() -> questionService.createQuestion(form, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("phải có chính xác 2 đáp án lựa chọn");
    }

    @Test
    @DisplayName("8. Thất bại nếu nội dung của một đáp án bị để trống")
    void testCreateQuestion_BlankOptionContent() {
        QuestionFormDTO form = QuestionFormDTO.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .content("Câu hỏi?")
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("").isCorrect(true).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("Đầy đủ").isCorrect(false).build()
                ))
                .build();

        when(userRepository.findById(101L)).thenReturn(Optional.of(teacherA));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subjectA);
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapterA1);

        assertThatThrownBy(() -> questionService.createQuestion(form, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Nội dung của từng đáp án không được để trống");
    }

    // =========================================================================
    // 3. TÍNH NHẤT QUÁN MÔN HỌC - CHƯƠNG MỤC
    // =========================================================================

    @Test
    @DisplayName("9. Thất bại khi Chương học không thuộc về Môn học đã chọn")
    void testCreateQuestion_ChapterNotBelongToSubject() {
        Subject subjectOther = Subject.builder()
                .id(2L)
                .subjectCode("CS102")
                .subjectName("Cấu Trúc Dữ Liệu")
                .teacher(teacherA)
                .build();

        Chapter chapterOfOtherSubject = Chapter.builder()
                .id(20L)
                .chapterNumber(1)
                .chapterTitle("Danh sách liên kết")
                .subject(subjectOther)
                .build();

        QuestionFormDTO form = QuestionFormDTO.builder()
                .subjectId(1L) // Môn CS101
                .chapterId(20L) // Nhưng chương lại thuộc môn CS102
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .content("Nội dung câu hỏi?")
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("A").isCorrect(true).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("B").isCorrect(false).build()
                ))
                .build();

        when(userRepository.findById(101L)).thenReturn(Optional.of(teacherA));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subjectA);
        when(chapterService.getChapterByIdAndTeacher(20L, 101L)).thenReturn(chapterOfOtherSubject);

        assertThatThrownBy(() -> questionService.createQuestion(form, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("không thuộc môn học");
    }

    // =========================================================================
    // 4. KIỂM SOÁT QUYỀN SỞ HỮU & BẢO MẬT IDOR
    // =========================================================================

    @Test
    @DisplayName("10. Giảng viên B không thể xem chi tiết câu hỏi của Giảng viên A (IDOR)")
    void testGetQuestionDetail_IDOR_AccessDenied() {
        when(questionRepository.findById(201L)).thenReturn(Optional.of(questionA));

        assertThatThrownBy(() -> questionService.getQuestionDetail(201L, 102L)) // Teacher B (102L)
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("không có quyền truy cập hoặc chỉnh sửa");
    }

    @Test
    @DisplayName("11. Giảng viên B không thể cập nhật câu hỏi của Giảng viên A (IDOR)")
    void testUpdateQuestion_IDOR_AccessDenied() {
        when(questionRepository.findById(201L)).thenReturn(Optional.of(questionA));

        QuestionFormDTO form = QuestionFormDTO.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questionType(QuestionType.SINGLE_CHOICE)
                .content("Thay đổi trái phép?")
                .build();

        assertThatThrownBy(() -> questionService.updateQuestion(201L, form, 102L))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("12. Giảng viên B không thể xóa câu hỏi của Giảng viên A (IDOR)")
    void testDeleteQuestion_IDOR_AccessDenied() {
        when(questionRepository.findById(201L)).thenReturn(Optional.of(questionA));

        assertThatThrownBy(() -> questionService.deleteQuestion(201L, 102L))
                .isInstanceOf(AccessDeniedException.class);
    }

    // =========================================================================
    // 5. BẢO VỆ ĐỀ THI VÀ KẾT QUẢ THI
    // =========================================================================

    @Test
    @DisplayName("13. Không thể xóa câu hỏi đã được sử dụng trong Đề thi")
    void testDeleteQuestion_Fails_WhenUsedInExam() {
        when(questionRepository.findById(201L)).thenReturn(Optional.of(questionA));
        when(examQuestionRepository.countByQuestion_Id(201L)).thenReturn(2L); // 2 đề thi đang dùng

        assertThatThrownBy(() -> questionService.deleteQuestion(201L, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("đang được sử dụng trong 2 đề thi");

        verify(questionRepository, never()).delete(any(Question.class));
    }

    @Test
    @DisplayName("14. Không thể xóa câu hỏi đã có sinh viên làm bài")
    void testDeleteQuestion_Fails_WhenHasStudentAttempts() {
        when(questionRepository.findById(201L)).thenReturn(Optional.of(questionA));
        when(examQuestionRepository.countByQuestion_Id(201L)).thenReturn(0L);
        when(attemptAnswerRepository.countByQuestion_Id(201L)).thenReturn(15L); // 15 lượt nộp bài

        assertThatThrownBy(() -> questionService.deleteQuestion(201L, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("đã có sinh viên làm bài thi liên quan");

        verify(questionRepository, never()).delete(any(Question.class));
    }

    @Test
    @DisplayName("15. Không thể sửa câu hỏi đã có sinh viên làm bài thi (Đóng băng dữ liệu)")
    void testUpdateQuestion_Fails_WhenHasStudentAttempts() {
        when(questionRepository.findById(201L)).thenReturn(Optional.of(questionA));
        when(attemptAnswerRepository.countByQuestion_Id(201L)).thenReturn(5L);

        QuestionFormDTO form = QuestionFormDTO.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .content("Sửa nội dung câu hỏi đã thi?")
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("A").isCorrect(true).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("B").isCorrect(false).build()
                ))
                .build();

        assertThatThrownBy(() -> questionService.updateQuestion(201L, form, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("đã có sinh viên làm bài thi trong hệ thống");
    }

    @Test
    @DisplayName("16. Không thể sửa câu hỏi đang thuộc đề thi đã công bố (PUBLISHED)")
    void testUpdateQuestion_Fails_WhenInPublishedExam() {
        when(questionRepository.findById(201L)).thenReturn(Optional.of(questionA));
        when(attemptAnswerRepository.countByQuestion_Id(201L)).thenReturn(0L);
        when(examQuestionRepository.findExamStatusesByQuestionId(201L)).thenReturn(List.of(ExamStatus.PUBLISHED));

        QuestionFormDTO form = QuestionFormDTO.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .content("Sửa nội dung câu hỏi trong đề mở thi?")
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("A").isCorrect(true).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("B").isCorrect(false).build()
                ))
                .build();

        assertThatThrownBy(() -> questionService.updateQuestion(201L, form, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("đang thuộc đề thi đã công bố");
    }

    @Test
    @DisplayName("17. Cập nhật câu hỏi thành công khi đề thi chỉ ở trạng thái DRAFT")
    void testUpdateQuestion_Success_WhenOnlyInDraftExam() {
        when(questionRepository.findById(201L)).thenReturn(Optional.of(questionA));
        when(attemptAnswerRepository.countByQuestion_Id(201L)).thenReturn(0L);
        when(examQuestionRepository.findExamStatusesByQuestionId(201L)).thenReturn(List.of(ExamStatus.DRAFT));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subjectA);
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapterA1);
        when(questionRepository.save(any(Question.class))).thenReturn(questionA);

        QuestionFormDTO form = QuestionFormDTO.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.HARD)
                .content("Nội dung đã được cập nhật?")
                .explanation("Giải thích mới")
                .isActive(true)
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("Phương án mới A").isCorrect(true).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("Phương án mới B").isCorrect(false).build()
                ))
                .build();

        QuestionDetailResponseDTO updated = questionService.updateQuestion(201L, form, 101L);

        assertThat(updated).isNotNull();
        verify(questionRepository, times(1)).save(questionA);
        assertThat(questionA.getContent()).isEqualTo("Nội dung đã được cập nhật?");
    }

    // =========================================================================
    // 6. NHÂN BẢN (CLONE) VÀ BẬT/TẮT TRẠNG THÁI
    // =========================================================================

    @Test
    @DisplayName("18. Nhân bản câu hỏi thành công")
    void testCloneQuestion_Success() {
        when(questionRepository.findById(201L)).thenReturn(Optional.of(questionA));
        when(questionRepository.save(any(Question.class))).thenAnswer(invocation -> {
            Question q = invocation.getArgument(0);
            q.setId(301L);
            return q;
        });

        QuestionDetailResponseDTO cloned = questionService.cloneQuestion(201L, 101L);

        assertThat(cloned).isNotNull();
        verify(questionRepository, times(1)).save(argThat(q ->
                q.getContent().contains("(Bản sao)") && q.getOptions().size() == 4
        ));
    }

    @Test
    @DisplayName("19. Bật / tắt trạng thái hoạt động thành công")
    void testToggleQuestionStatus_Success() {
        when(questionRepository.findById(201L)).thenReturn(Optional.of(questionA));
        when(examQuestionRepository.findExamStatusesByQuestionId(201L)).thenReturn(List.of());
        assertThat(questionA.isActive()).isTrue();

        boolean statusAfterFirstToggle = questionService.toggleQuestionStatus(201L, 101L);
        assertThat(statusAfterFirstToggle).isFalse();

        boolean statusAfterSecondToggle = questionService.toggleQuestionStatus(201L, 101L);
        assertThat(statusAfterSecondToggle).isTrue();
    }

    @Test
    @DisplayName("20. Cập nhật câu hỏi thất bại khi nằm đồng thời trong đề DRAFT và đề PUBLISHED")
    void testUpdateQuestion_Fails_WhenInBothDraftAndPublishedExam() {
        when(questionRepository.findById(201L)).thenReturn(Optional.of(questionA));
        when(attemptAnswerRepository.countByQuestion_Id(201L)).thenReturn(0L);
        // Câu hỏi đồng thời nằm trong 2 đề thi: 1 đề DRAFT và 1 đề PUBLISHED
        when(examQuestionRepository.findExamStatusesByQuestionId(201L))
                .thenReturn(List.of(ExamStatus.DRAFT, ExamStatus.PUBLISHED));

        QuestionFormDTO form = QuestionFormDTO.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .content("Sửa câu hỏi trong đề DRAFT + PUBLISHED?")
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("A").isCorrect(true).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("B").isCorrect(false).build()
                ))
                .build();

        assertThatThrownBy(() -> questionService.updateQuestion(201L, form, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("đang thuộc đề thi đã công bố");
    }

    @Test
    @DisplayName("21. Vô hiệu hóa câu hỏi thất bại nếu đang nằm trong đề thi PUBLISHED")
    void testToggleQuestionStatus_Fails_WhenInPublishedExam() {
        when(questionRepository.findById(201L)).thenReturn(Optional.of(questionA));
        when(examQuestionRepository.findExamStatusesByQuestionId(201L)).thenReturn(List.of(ExamStatus.PUBLISHED));
        assertThat(questionA.isActive()).isTrue();

        assertThatThrownBy(() -> questionService.toggleQuestionStatus(201L, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("đang được sử dụng trong đề thi đang mở (PUBLISHED)");
    }

    @Test
    @DisplayName("22. Vô hiệu hóa câu hỏi thành công khi nằm trong đề thi CLOSED (cho phép lưu trữ/ngừng dùng)")
    void testToggleQuestionStatus_Success_WhenInClosedExam() {
        when(questionRepository.findById(201L)).thenReturn(Optional.of(questionA));
        when(examQuestionRepository.findExamStatusesByQuestionId(201L)).thenReturn(List.of(ExamStatus.CLOSED));
        assertThat(questionA.isActive()).isTrue();

        boolean status = questionService.toggleQuestionStatus(201L, 101L);
        assertThat(status).isFalse();
        assertThat(questionA.isActive()).isFalse();
    }

    @Test
    @DisplayName("23. Lấy thống kê 4 KPI Ngân hàng câu hỏi theo giảng viên chính xác")
    void testGetQuestionStatsByTeacher_Success() {
        when(questionRepository.countByCreatedBy_Id(101L)).thenReturn(50L);
        when(questionRepository.countByCreatedBy_IdAndIsActiveTrue(101L)).thenReturn(42L);
        when(questionRepository.countByCreatedBy_IdAndIsAiGeneratedTrue(101L)).thenReturn(15L);
        when(examQuestionRepository.countDistinctQuestionsUsedByTeacher(101L)).thenReturn(20L);

        QuestionStatsDTO stats = questionService.getQuestionStatsByTeacher(101L);

        assertThat(stats.getTotalQuestions()).isEqualTo(50L);
        assertThat(stats.getActiveQuestions()).isEqualTo(42L);
        assertThat(stats.getAiGeneratedQuestions()).isEqualTo(15L);
        assertThat(stats.getLockedOrUsedQuestions()).isEqualTo(20L);
    }
}
