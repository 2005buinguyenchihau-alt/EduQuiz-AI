package com.exam.aiquiz;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.AttemptStatus;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.enums.OptionLabel;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.impl.StudentExamServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StudentExamServiceUnitTests {

    @Mock
    private ExamRepository examRepository;

    @Mock
    private ExamQuestionRepository examQuestionRepository;

    @Mock
    private ExamAttemptRepository examAttemptRepository;

    @Mock
    private AttemptAnswerRepository attemptAnswerRepository;

    @Mock
    private ExamViolationLogRepository examViolationLogRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private StudentExamServiceImpl studentExamService;

    private User studentA;
    private User studentB;
    private Subject subject;
    private Exam publishedExam;
    private Question singleChoiceQ;
    private Question multiChoiceQ;
    private Question trueFalseQ;
    private QuestionOption optA1, optA2, optB1, optB2, optB3, optC1, optC2;

    @BeforeEach
    void setUp() {
        studentA = User.builder().id(201L).username("studentA").fullName("Nguyễn Sinh Viên A").build();
        studentB = User.builder().id(202L).username("studentB").fullName("Trần Sinh Viên B").build();

        subject = Subject.builder()
                .id(1L)
                .subjectCode("INT101")
                .subjectName("Lập trình Java")
                .build();

        publishedExam = Exam.builder()
                .id(10L)
                .title("Kiểm tra giữa kỳ Java")
                .subject(subject)
                .status(ExamStatus.PUBLISHED)
                .durationMinutes(45)
                .totalQuestions(3)
                .passScore(5.0)
                .shuffleQuestions(true)
                .startTime(LocalDateTime.now().minusHours(1))
                .endTime(LocalDateTime.now().plusHours(2))
                .build();

        // Single Choice Question (3.0 pts)
        optA1 = QuestionOption.builder().id(11L).optionLabel(OptionLabel.A).content("String").isCorrect(true).build();
        optA2 = QuestionOption.builder().id(12L).optionLabel(OptionLabel.B).content("int").isCorrect(false).build();
        singleChoiceQ = Question.builder()
                .id(101L)
                .content("Kiểu dữ liệu nào là tham chiếu?")
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .options(new ArrayList<>(List.of(optA1, optA2)))
                .build();

        // Multiple Choice Question (4.0 pts)
        optB1 = QuestionOption.builder().id(21L).optionLabel(OptionLabel.A).content("public").isCorrect(true).build();
        optB2 = QuestionOption.builder().id(22L).optionLabel(OptionLabel.B).content("protected").isCorrect(true).build();
        optB3 = QuestionOption.builder().id(23L).optionLabel(OptionLabel.C).content("friend").isCorrect(false).build();
        multiChoiceQ = Question.builder()
                .id(102L)
                .content("Các từ khóa phạm vi truy cập trong Java là?")
                .questionType(QuestionType.MULTIPLE_CHOICE)
                .difficultyLevel(DifficultyLevel.MEDIUM)
                .options(new ArrayList<>(List.of(optB1, optB2, optB3)))
                .build();

        // True False Question (3.0 pts)
        optC1 = QuestionOption.builder().id(31L).optionLabel(OptionLabel.A).content("Đúng").isCorrect(true).build();
        optC2 = QuestionOption.builder().id(32L).optionLabel(OptionLabel.B).content("Sai").isCorrect(false).build();
        trueFalseQ = Question.builder()
                .id(103L)
                .content("Java hỗ trợ đa kế thừa lớp trực tiếp.")
                .questionType(QuestionType.TRUE_FALSE)
                .difficultyLevel(DifficultyLevel.EASY)
                .options(new ArrayList<>(List.of(optC1, optC2)))
                .build();
    }

    // =========================================================================
    // 1. DANH SÁCH BÀI THI CHO SINH VIÊN
    // =========================================================================

    @Test
    @DisplayName("Lấy danh sách đề thi PUBLISHED cho sinh viên và kiểm tra canTake")
    void getPublishedExamsForStudent_Success() {
        when(examRepository.findByStatus(ExamStatus.PUBLISHED)).thenReturn(List.of(publishedExam));
        when(examAttemptRepository.findFirstByExam_IdAndStudent_IdOrderByStartedAtDesc(10L, 201L))
                .thenReturn(Optional.empty());

        List<StudentExamCardDTO> result = studentExamService.getPublishedExamsForStudent(201L, 1L, "Java");

        assertNotNull(result);
        assertEquals(1, result.size());
        StudentExamCardDTO card = result.get(0);
        assertEquals(10L, card.getId());
        assertEquals("INT101", card.getSubjectCode());
        assertTrue(card.isCanTake());
        assertNull(card.getStudentAttemptStatus());
    }

    // =========================================================================
    // 2. KHỞI TẠO HOẶC TIẾP TỤC BÀI THI (startOrResumeExam)
    // =========================================================================

    @Test
    @DisplayName("startOrResumeExam ném ResourceNotFoundException khi không tìm thấy examId")
    void startOrResumeExam_ExamNotFound_ThrowsException() {
        when(examRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                studentExamService.startOrResumeExam(999L, 201L)
        );
    }

    @Test
    @DisplayName("startOrResumeExam ném BusinessRuleException khi đề thi ở trạng thái DRAFT")
    void startOrResumeExam_DraftStatus_ThrowsException() {
        publishedExam.setStatus(ExamStatus.DRAFT);
        when(examRepository.findById(10L)).thenReturn(Optional.of(publishedExam));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                studentExamService.startOrResumeExam(10L, 201L)
        );
        assertTrue(ex.getMessage().contains("chưa được công bố"));
    }

    @Test
    @DisplayName("startOrResumeExam ném BusinessRuleException khi chưa đến giờ mở thi")
    void startOrResumeExam_BeforeStartTime_ThrowsException() {
        publishedExam.setStartTime(LocalDateTime.now().plusHours(1));
        when(examRepository.findById(10L)).thenReturn(Optional.of(publishedExam));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                studentExamService.startOrResumeExam(10L, 201L)
        );
        assertTrue(ex.getMessage().contains("chưa đến giờ mở"));
    }

    @Test
    @DisplayName("startOrResumeExam ném BusinessRuleException khi đã quá hạn kết thúc bài thi")
    void startOrResumeExam_AfterEndTime_ThrowsException() {
        publishedExam.setEndTime(LocalDateTime.now().minusMinutes(5));
        when(examRepository.findById(10L)).thenReturn(Optional.of(publishedExam));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                studentExamService.startOrResumeExam(10L, 201L)
        );
        assertTrue(ex.getMessage().contains("kết thúc"));
    }

    @Test
    @DisplayName("startOrResumeExam chặn khi sinh viên đã SUBMITTED bài thi")
    void startOrResumeExam_AlreadySubmitted_ThrowsException() {
        when(examRepository.findById(10L)).thenReturn(Optional.of(publishedExam));
        ExamAttempt submittedAttempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.SUBMITTED)
                .build();
        when(examAttemptRepository.findFirstByExam_IdAndStudent_IdOrderByStartedAtDesc(10L, 201L))
                .thenReturn(Optional.of(submittedAttempt));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                studentExamService.startOrResumeExam(10L, 201L)
        );
        assertTrue(ex.getMessage().contains("đã hoàn thành và nộp"));
    }

    @Test
    @DisplayName("startOrResumeExam tự động cập nhật TIMEOUT khi attempt cũ đã quá thời gian làm bài")
    void startOrResumeExam_AttemptExpired_UpdatesTimeoutAndThrowsException() {
        when(examRepository.findById(10L)).thenReturn(Optional.of(publishedExam));
        ExamAttempt expiredAttempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now().minusMinutes(50)) // 50 > 45 minutes
                .build();
        when(examAttemptRepository.findFirstByExam_IdAndStudent_IdOrderByStartedAtDesc(10L, 201L))
                .thenReturn(Optional.of(expiredAttempt));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                studentExamService.startOrResumeExam(10L, 201L)
        );
        assertTrue(ex.getMessage().contains("Thời gian làm bài của bạn đã kết thúc"));
        assertEquals(AttemptStatus.TIMEOUT, expiredAttempt.getStatus());
        verify(examAttemptRepository).save(expiredAttempt);
    }

    @Test
    @DisplayName("startOrResumeExam tạo lượt thi mới thành công khi chưa từng làm bài")
    void startOrResumeExam_CreateNewAttempt_Success() {
        when(examRepository.findById(10L)).thenReturn(Optional.of(publishedExam));
        when(examAttemptRepository.findFirstByExam_IdAndStudent_IdOrderByStartedAtDesc(10L, 201L))
                .thenReturn(Optional.empty());
        when(userRepository.findById(201L)).thenReturn(Optional.of(studentA));

        ExamAttempt savedAttempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now())
                .build();
        when(examAttemptRepository.save(any(ExamAttempt.class))).thenReturn(savedAttempt);

        ExamQuestion eq1 = ExamQuestion.builder().exam(publishedExam).question(singleChoiceQ).questionOrder(1).points(3.0).build();
        when(examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(10L)).thenReturn(List.of(eq1));

        ExamTakeResponseDTO response = studentExamService.startOrResumeExam(10L, 201L);

        assertNotNull(response);
        assertEquals(501L, response.getAttemptId());
        assertEquals("Kiểm tra giữa kỳ Java", response.getExamTitle());
        assertEquals(1, response.getQuestions().size());
        assertTrue(response.getRemainingSeconds() > 0);
    }

    // =========================================================================
    // 3. CHI TIẾT PHÒNG THI & BẢO VỆ ĐÁP ÁN (getExamTakeDetail)
    // =========================================================================

    @Test
    @DisplayName("getExamTakeDetail kiểm tra IDOR: sinh viên B không thể xem bài thi của sinh viên A")
    void getExamTakeDetail_IdorCheck_ThrowsAccessDeniedException() {
        ExamAttempt attemptA = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA) // Owner is 201L
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now())
                .build();
        when(examAttemptRepository.findById(501L)).thenReturn(Optional.of(attemptA));

        assertThrows(AccessDeniedException.class, () ->
                studentExamService.getExamTakeDetail(501L, 202L) // Student B (202L) requests
        );
    }

    @Test
    @DisplayName("getExamTakeDetail không bao giờ để lộ isCorrect hoặc explanation")
    void getExamTakeDetail_NeverExposesIsCorrectOrExplanation() {
        ExamAttempt attempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now())
                .build();
        when(examAttemptRepository.findById(501L)).thenReturn(Optional.of(attempt));

        ExamQuestion eq1 = ExamQuestion.builder().exam(publishedExam).question(singleChoiceQ).questionOrder(1).points(3.0).build();
        when(examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(10L)).thenReturn(List.of(eq1));

        ExamTakeResponseDTO dto = studentExamService.getExamTakeDetail(501L, 201L);

        assertNotNull(dto);
        assertEquals(1, dto.getQuestions().size());
        var qTake = dto.getQuestions().get(0);
        assertEquals(101L, qTake.getQuestionId());
        assertEquals(2, qTake.getOptions().size());
        // Verify that options only have id, label, content (isCorrect does not exist in ExamOptionTakeDTO)
        assertEquals(OptionLabel.A, qTake.getOptions().get(0).getOptionLabel());
        assertEquals("String", qTake.getOptions().get(0).getOptionContent());
    }

    // =========================================================================
    // 4. CƠ CHẾ AUTO-SAVE ĐÁP ÁN (saveAnswer)
    // =========================================================================

    @Test
    @DisplayName("saveAnswer kiểm tra IDOR: chặn sinh viên khác lưu đáp án")
    void saveAnswer_IdorCheck_ThrowsAccessDeniedException() {
        ExamAttempt attempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now())
                .build();
        when(examAttemptRepository.findById(501L)).thenReturn(Optional.of(attempt));

        AutoSaveAnswerRequestDTO request = AutoSaveAnswerRequestDTO.builder()
                .questionId(101L)
                .selectedOptionIds(List.of(11L))
                .build();

        assertThrows(AccessDeniedException.class, () ->
                studentExamService.saveAnswer(501L, request, 202L)
        );
    }

    @Test
    @DisplayName("saveAnswer chặn lưu khi đã hết giờ làm bài kèm 10 giây buffer mạng")
    void saveAnswer_ExpiredBuffer_SetsTimeoutAndThrowsException() {
        ExamAttempt attempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now().minusMinutes(46)) // > 45 mins + 10s
                .build();
        when(examAttemptRepository.findById(501L)).thenReturn(Optional.of(attempt));

        AutoSaveAnswerRequestDTO request = AutoSaveAnswerRequestDTO.builder()
                .questionId(101L)
                .selectedOptionIds(List.of(11L))
                .build();

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                studentExamService.saveAnswer(501L, request, 201L)
        );
        assertTrue(ex.getMessage().contains("Thời gian làm bài đã kết thúc"));
        assertEquals(AttemptStatus.TIMEOUT, attempt.getStatus());
        verify(examAttemptRepository).save(attempt);
    }

    @Test
    @DisplayName("saveAnswer câu SINGLE_CHOICE: chặn khi chọn nhiều hơn 1 phương án")
    void saveAnswer_SingleChoice_MultipleOptions_ThrowsException() {
        ExamAttempt attempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now())
                .build();
        when(examAttemptRepository.findById(501L)).thenReturn(Optional.of(attempt));

        ExamQuestion eq = ExamQuestion.builder().exam(publishedExam).question(singleChoiceQ).build();
        when(examQuestionRepository.findByExam_IdAndQuestion_Id(10L, 101L)).thenReturn(Optional.of(eq));

        AutoSaveAnswerRequestDTO request = AutoSaveAnswerRequestDTO.builder()
                .questionId(101L)
                .selectedOptionIds(List.of(11L, 12L)) // 2 options for single choice
                .build();

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                studentExamService.saveAnswer(501L, request, 201L)
        );
        assertTrue(ex.getMessage().contains("chỉ được chọn duy nhất 1 phương án"));
    }

    @Test
    @DisplayName("saveAnswer câu SINGLE_CHOICE lưu thành công và ghi đè lựa chọn cũ")
    void saveAnswer_SingleChoice_Success() {
        ExamAttempt attempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now())
                .build();
        when(examAttemptRepository.findById(501L)).thenReturn(Optional.of(attempt));

        ExamQuestion eq = ExamQuestion.builder().exam(publishedExam).question(singleChoiceQ).build();
        when(examQuestionRepository.findByExam_IdAndQuestion_Id(10L, 101L)).thenReturn(Optional.of(eq));

        AutoSaveAnswerRequestDTO request = AutoSaveAnswerRequestDTO.builder()
                .questionId(101L)
                .selectedOptionIds(List.of(11L))
                .build();

        AutoSaveResponseDTO res = studentExamService.saveAnswer(501L, request, 201L);

        assertTrue(res.isSaved());
        assertNotNull(res.getSavedAt());
        assertTrue(res.getRemainingSeconds() > 0);
        verify(attemptAnswerRepository).deleteByAttempt_IdAndQuestion_Id(501L, 101L);
        verify(attemptAnswerRepository).save(any(AttemptAnswer.class));
    }

    @Test
    @DisplayName("saveAnswer câu MULTIPLE_CHOICE lưu nhiều phương án thành công")
    void saveAnswer_MultipleChoice_Success() {
        ExamAttempt attempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now())
                .build();
        when(examAttemptRepository.findById(501L)).thenReturn(Optional.of(attempt));

        ExamQuestion eq = ExamQuestion.builder().exam(publishedExam).question(multiChoiceQ).build();
        when(examQuestionRepository.findByExam_IdAndQuestion_Id(10L, 102L)).thenReturn(Optional.of(eq));

        AutoSaveAnswerRequestDTO request = AutoSaveAnswerRequestDTO.builder()
                .questionId(102L)
                .selectedOptionIds(List.of(21L, 22L))
                .build();

        AutoSaveResponseDTO res = studentExamService.saveAnswer(501L, request, 201L);

        assertTrue(res.isSaved());
        verify(attemptAnswerRepository).deleteByAttempt_IdAndQuestion_Id(501L, 102L);
        verify(attemptAnswerRepository, times(2)).save(any(AttemptAnswer.class));
    }

    // =========================================================================
    // 5. CHẤM ĐIỂM & NỘP BÀI (submitExam)
    // =========================================================================

    @Test
    @DisplayName("submitExam tính điểm chính xác cho SINGLE_CHOICE, TRUE_FALSE và MULTIPLE_CHOICE")
    void submitExam_Grading_CalculatesScoreCorrectly() {
        ExamAttempt attempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now().minusMinutes(20))
                .build();
        when(examAttemptRepository.findById(501L)).thenReturn(Optional.of(attempt));

        ExamQuestion eq1 = ExamQuestion.builder().exam(publishedExam).question(singleChoiceQ).points(3.0).build();
        ExamQuestion eq2 = ExamQuestion.builder().exam(publishedExam).question(trueFalseQ).points(3.0).build();
        ExamQuestion eq3 = ExamQuestion.builder().exam(publishedExam).question(multiChoiceQ).points(4.0).build();

        when(examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(10L))
                .thenReturn(List.of(eq1, eq2, eq3));

        // Batch answers for attempt 501L (eliminates N+1 query)
        AttemptAnswer ans1 = AttemptAnswer.builder().question(singleChoiceQ).selectedOption(optA1).build();
        AttemptAnswer ans2 = AttemptAnswer.builder().question(trueFalseQ).selectedOption(optC2).build();
        AttemptAnswer ans3_1 = AttemptAnswer.builder().question(multiChoiceQ).selectedOption(optB1).build();
        AttemptAnswer ans3_2 = AttemptAnswer.builder().question(multiChoiceQ).selectedOption(optB2).build();
        when(attemptAnswerRepository.findByAttempt_Id(501L)).thenReturn(List.of(ans1, ans2, ans3_1, ans3_2));

        SubmitExamResponseDTO result = studentExamService.submitExam(501L, 201L);

        assertNotNull(result);
        assertEquals(7.0, result.getTotalScore());
        assertEquals(2, result.getCorrectCount());
        assertEquals(3, result.getTotalQuestions());
        assertTrue(result.isPassed()); // 7.0 >= 5.0 passScore
        assertEquals(AttemptStatus.SUBMITTED, attempt.getStatus());
        assertNotNull(attempt.getSubmittedAt());
        verify(examAttemptRepository).save(attempt);
    }

    // =========================================================================
    // 6. XEM KẾT QUẢ & LỊCH SỬ THI (getExamResult & getStudentAttemptHistory)
    // =========================================================================

    @Test
    @DisplayName("getExamResult thành công trả về đầy đủ đáp án đúng và lời giải thích")
    void getExamResult_Success() {
        ExamAttempt attempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.SUBMITTED)
                .startedAt(LocalDateTime.now().minusMinutes(30))
                .submittedAt(LocalDateTime.now().minusMinutes(5))
                .totalScore(7.0)
                .correctCount(2)
                .build();
        when(examAttemptRepository.findById(501L)).thenReturn(Optional.of(attempt));

        ExamQuestion eq1 = ExamQuestion.builder().exam(publishedExam).question(singleChoiceQ).points(3.0).questionOrder(1).build();
        when(examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(10L)).thenReturn(List.of(eq1));

        AttemptAnswer ans1 = AttemptAnswer.builder().question(singleChoiceQ).selectedOption(optA1).build();
        when(attemptAnswerRepository.findByAttempt_Id(501L)).thenReturn(List.of(ans1));

        ExamResultResponseDTO result = studentExamService.getExamResult(501L, 201L);

        assertNotNull(result);
        assertEquals(501L, result.getAttemptId());
        assertEquals(7.0, result.getTotalScore());
        assertEquals(1, result.getQuestions().size());
        var qResult = result.getQuestions().get(0);
        assertTrue(qResult.isCorrect());
        assertEquals(2, qResult.getOptions().size());
        assertTrue(qResult.getOptions().get(0).isSelectedByStudent());
        assertTrue(qResult.getOptions().get(0).isCorrectOption());
        assertFalse(qResult.getOptions().get(1).isSelectedByStudent());
    }

    @Test
    @DisplayName("getExamResult ném BusinessRuleException khi bài thi vẫn đang IN_PROGRESS và chưa hết giờ")
    void getExamResult_InProgressNotExpired_ThrowsException() {
        ExamAttempt attempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now().minusMinutes(10)) // 10 < 45 mins
                .build();
        when(examAttemptRepository.findById(501L)).thenReturn(Optional.of(attempt));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                studentExamService.getExamResult(501L, 201L)
        );
        assertTrue(ex.getMessage().contains("vẫn đang trong thời gian làm bài"));
    }

    @Test
    @DisplayName("getExamResult kiểm tra IDOR: sinh viên B không thể xem kết quả bài thi của sinh viên A")
    void getExamResult_IdorCheck_ThrowsAccessDeniedException() {
        ExamAttempt attempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.SUBMITTED)
                .build();
        when(examAttemptRepository.findById(501L)).thenReturn(Optional.of(attempt));

        assertThrows(AccessDeniedException.class, () ->
                studentExamService.getExamResult(501L, 202L)
        );
    }

    @Test
    @DisplayName("getStudentAttemptHistory trả về danh sách lịch sử thi của sinh viên")
    void getStudentAttemptHistory_Success() {
        ExamAttempt attempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.SUBMITTED)
                .startedAt(LocalDateTime.now().minusHours(1))
                .submittedAt(LocalDateTime.now().minusMinutes(20))
                .totalScore(8.0)
                .correctCount(16)
                .build();
        when(examAttemptRepository.findByStudent_IdOrderByStartedAtDesc(201L)).thenReturn(List.of(attempt));

        List<StudentAttemptHistoryDTO> history = studentExamService.getStudentAttemptHistory(201L, null);

        assertNotNull(history);
        assertEquals(1, history.size());
        assertEquals(501L, history.get(0).getAttemptId());
        assertEquals("INT101", history.get(0).getSubjectCode());
        assertEquals(8.0, history.get(0).getTotalScore());
        assertTrue(history.get(0).isPassed());
    }

    @Test
    @DisplayName("startOrResumeExam xử lý an toàn DataIntegrityViolationException khi có race condition tạo 2 lượt thi")
    void startOrResumeExam_RaceCondition_ResumesExistingAttempt() {
        when(examRepository.findById(10L)).thenReturn(Optional.of(publishedExam));
        when(userRepository.findByIdForUpdate(201L)).thenReturn(Optional.of(studentA));

        ExamAttempt racedAttempt = ExamAttempt.builder()
                .id(777L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now().minusSeconds(1))
                .build();

        when(examAttemptRepository.findFirstByExam_IdAndStudent_IdOrderByStartedAtDesc(10L, 201L))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(racedAttempt));
        when(examAttemptRepository.save(any(ExamAttempt.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("Duplicate uk_attempt_exam_student_lock"));

        ExamQuestion eq1 = ExamQuestion.builder().exam(publishedExam).question(singleChoiceQ).questionOrder(1).points(3.0).build();
        when(examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(10L)).thenReturn(List.of(eq1));

        ExamTakeResponseDTO dto = studentExamService.startOrResumeExam(10L, 201L);

        assertNotNull(dto);
        assertEquals(777L, dto.getAttemptId());
    }

    @Test
    @DisplayName("recordViolation tăng violationCount, lưu ExamViolationLog và chặn IDOR")
    void recordViolation_IncrementsCountAndChecksOwner() {
        ExamAttempt attempt = ExamAttempt.builder()
                .id(501L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now())
                .violationCount(0)
                .build();
        when(examAttemptRepository.findById(501L)).thenReturn(Optional.of(attempt));

        ViolationReportRequestDTO req = ViolationReportRequestDTO.builder()
                .violationType("TAB_HIDDEN")
                .details("Chuyển tab")
                .build();

        ViolationReportResponseDTO res = studentExamService.recordViolation(501L, req, 201L);

        assertTrue(res.isRecorded());
        assertEquals(1, res.getViolationCount());
        assertEquals(1, attempt.getViolationCount());
        verify(examViolationLogRepository, times(1)).save(any(ExamViolationLog.class));

        assertThrows(AccessDeniedException.class, () ->
                studentExamService.recordViolation(501L, req, 202L));
    }

    @Test
    @DisplayName("hasActiveInProgressAttempt chỉ trả true khi bài thi đang IN_PROGRESS và còn trong thời hạn")
    void hasActiveInProgressAttempt_ChecksDeadline() {
        ExamAttempt activeAttempt = ExamAttempt.builder()
                .id(501L).exam(publishedExam).student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now().minusMinutes(5))
                .build();
        when(examAttemptRepository.findByStudent_IdAndStatus(201L, AttemptStatus.IN_PROGRESS))
                .thenReturn(List.of(activeAttempt));
        assertTrue(studentExamService.hasActiveInProgressAttempt(201L));

        ExamAttempt expiredAttempt = ExamAttempt.builder()
                .id(502L).exam(publishedExam).student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now().minusMinutes(90))
                .build();
        when(examAttemptRepository.findByStudent_IdAndStatus(201L, AttemptStatus.IN_PROGRESS))
                .thenReturn(List.of(expiredAttempt));
        assertFalse(studentExamService.hasActiveInProgressAttempt(201L));
    }

    @Test
    @DisplayName("startOrResumeExam giữ nguyên violationCount sau F5 và buildExamResultResponseDTO trả đủ nhật ký vi phạm")
    void resumePreservesViolationCount_AndResultIncludesViolationLogs() {
        when(examRepository.findById(10L)).thenReturn(Optional.of(publishedExam));
        when(userRepository.findByIdForUpdate(201L)).thenReturn(Optional.of(studentA));

        ExamAttempt resumedAttempt = ExamAttempt.builder()
                .id(555L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now().minusMinutes(2))
                .violationCount(4)
                .build();
        ExamQuestion eq1 = ExamQuestion.builder().exam(publishedExam).question(singleChoiceQ).questionOrder(1).points(3.0).build();
        when(examAttemptRepository.findFirstByExam_IdAndStudent_IdOrderByStartedAtDesc(10L, 201L))
                .thenReturn(Optional.of(resumedAttempt));
        when(examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(10L)).thenReturn(List.of(eq1));
        when(attemptAnswerRepository.findByAttempt_Id(555L)).thenReturn(List.of());

        ExamTakeResponseDTO takeDto = studentExamService.startOrResumeExam(10L, 201L);
        assertEquals(4, takeDto.getViolationCount());

        ExamAttempt submittedAttempt = ExamAttempt.builder()
                .id(555L)
                .exam(publishedExam)
                .student(studentA)
                .status(AttemptStatus.SUBMITTED)
                .startedAt(LocalDateTime.now().minusMinutes(5))
                .submittedAt(LocalDateTime.now())
                .totalScore(10.0)
                .correctCount(1)
                .violationCount(2)
                .build();
        ExamViolationLog v1 = ExamViolationLog.builder()
                .attempt(submittedAttempt)
                .violationType("TAB_HIDDEN")
                .details("Chuyển tab lần 1")
                .occurredAt(LocalDateTime.now().minusMinutes(1))
                .build();
        when(examViolationLogRepository.findByAttempt_IdOrderByOccurredAtDesc(555L)).thenReturn(List.of(v1));

        ExamResultResponseDTO resultDto = studentExamService.buildExamResultResponseDTO(submittedAttempt);
        assertEquals(2, resultDto.getViolationCount());
        assertEquals(1, resultDto.getViolations().size());
        assertEquals("TAB_HIDDEN", resultDto.getViolations().get(0).getViolationType());
    }
}
