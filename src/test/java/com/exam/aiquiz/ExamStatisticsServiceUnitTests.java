package com.exam.aiquiz;

import com.exam.aiquiz.dto.ExamResultResponseDTO;
import com.exam.aiquiz.dto.ExamStatisticsResponseDTO;
import com.exam.aiquiz.entity.AttemptAnswer;
import com.exam.aiquiz.entity.Exam;
import com.exam.aiquiz.entity.ExamAttempt;
import com.exam.aiquiz.entity.ExamQuestion;
import com.exam.aiquiz.entity.Question;
import com.exam.aiquiz.entity.QuestionOption;
import com.exam.aiquiz.entity.Subject;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.AttemptStatus;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.enums.OptionLabel;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.AttemptAnswerRepository;
import com.exam.aiquiz.repository.ExamAttemptRepository;
import com.exam.aiquiz.repository.ExamQuestionRepository;
import com.exam.aiquiz.repository.ExamRepository;
import com.exam.aiquiz.service.StudentExamService;
import com.exam.aiquiz.service.impl.ExamStatisticsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExamStatisticsServiceUnitTests {

    @Mock
    private ExamRepository examRepository;

    @Mock
    private ExamAttemptRepository examAttemptRepository;

    @Mock
    private ExamQuestionRepository examQuestionRepository;

    @Mock
    private AttemptAnswerRepository attemptAnswerRepository;

    @Mock
    private StudentExamService studentExamService;

    @InjectMocks
    private ExamStatisticsServiceImpl examStatisticsService;

    private User teacherA;
    private User teacherB;
    private Subject subject;
    private Exam exam;

    @BeforeEach
    void setUp() {
        teacherA = User.builder().id(101L).username("teacherA").fullName("Nguyễn Thầy A").build();
        teacherB = User.builder().id(102L).username("teacherB").fullName("Trần Thầy B").build();

        subject = Subject.builder().id(1L).subjectCode("CS101").subjectName("Lập trình Java").build();

        exam = Exam.builder()
                .id(10L)
                .title("Kiểm tra Giữa kỳ Java")
                .subject(subject)
                .createdBy(teacherA)
                .status(ExamStatus.PUBLISHED)
                .durationMinutes(45)
                .totalQuestions(20)
                .passScore(5.0)
                .build();
    }

    @Test
    @DisplayName("getExamStatistics ném ResourceNotFoundException khi không tìm thấy examId")
    void getExamStatistics_ExamNotFound_ThrowsException() {
        when(examRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                examStatisticsService.getExamStatistics(999L, 101L, false, null)
        );
    }

    @Test
    @DisplayName("getExamStatistics kiểm tra IDOR: Giảng viên B không thể xem thống kê đề thi của Giảng viên A")
    void getExamStatistics_IdorCheck_ThrowsAccessDeniedException() {
        when(examRepository.findById(10L)).thenReturn(Optional.of(exam));

        assertThrows(AccessDeniedException.class, () ->
                examStatisticsService.getExamStatistics(10L, 102L, false, null)
        );
    }

    @Test
    @DisplayName("getExamStatistics cho phép Admin xem thống kê mọi đề thi dù không phải người tạo")
    void getExamStatistics_Admin_Allowed() {
        when(examRepository.findById(10L)).thenReturn(Optional.of(exam));
        when(examAttemptRepository.findByExam_IdOrderByStartedAtDesc(10L)).thenReturn(List.of());

        ExamStatisticsResponseDTO stats = examStatisticsService.getExamStatistics(10L, 999L, true, null);

        assertNotNull(stats);
        assertEquals(10L, stats.getExamId());
        assertEquals(0, stats.getTotalAttempts());
    }

    @Test
    @DisplayName("getExamStatistics xử lý an toàn khi đề thi có 0 lượt thi (không chia cho 0 / không NPE)")
    void getExamStatistics_ZeroAttempts_ReturnsSafeZeroStats() {
        when(examRepository.findById(10L)).thenReturn(Optional.of(exam));
        when(examAttemptRepository.findByExam_IdOrderByStartedAtDesc(10L)).thenReturn(List.of());

        ExamStatisticsResponseDTO stats = examStatisticsService.getExamStatistics(10L, 101L, false, null);

        assertNotNull(stats);
        assertEquals(0, stats.getTotalAttempts());
        assertEquals(0.0, stats.getAverageScore());
        assertEquals(0.0, stats.getMaxScore());
        assertEquals(0.0, stats.getMinScore());
        assertEquals(0, stats.getPassedCount());
        assertEquals(0, stats.getFailedCount());
        assertEquals(0.0, stats.getPassRate());
        assertEquals(0, stats.getScoreDistribution().getRange0To2());
        assertEquals(0, stats.getScoreDistribution().getRange2To4());
        assertEquals(0, stats.getScoreDistribution().getRange4To6());
        assertEquals(0, stats.getScoreDistribution().getRange6To8());
        assertEquals(0, stats.getScoreDistribution().getRange8To10());
        assertTrue(stats.getAttempts().isEmpty());
    }

    @Test
    @DisplayName("getExamStatistics tính toán chính xác điểm trung bình, max, min, tỷ lệ đạt và 5 khoảng phổ điểm")
    void getExamStatistics_CalculatesAveragesAndScoreDistributionCorrectly() {
        when(examRepository.findById(10L)).thenReturn(Optional.of(exam));

        User s1 = User.builder().id(201L).fullName("SV 1").username("sv1").email("sv1@edu.vn").build();
        User s2 = User.builder().id(202L).fullName("SV 2").username("sv2").email("sv2@edu.vn").build();
        User s3 = User.builder().id(203L).fullName("SV 3").username("sv3").email("sv3@edu.vn").build();
        User s4 = User.builder().id(204L).fullName("SV 4").username("sv4").email("sv4@edu.vn").build();
        User s5 = User.builder().id(205L).fullName("SV 5").username("sv5").email("sv5@edu.vn").build();

        // 5 scores in 5 buckets: 1.5 in [0-2), 3.0 in [2-4), 5.5 in [4-6), 7.0 in [6-8), 9.5 in [8-10]
        ExamAttempt a1 = ExamAttempt.builder().id(1L).student(s1).exam(exam).status(AttemptStatus.SUBMITTED).totalScore(1.5).correctCount(3).build();
        ExamAttempt a2 = ExamAttempt.builder().id(2L).student(s2).exam(exam).status(AttemptStatus.SUBMITTED).totalScore(3.0).correctCount(6).build();
        ExamAttempt a3 = ExamAttempt.builder().id(3L).student(s3).exam(exam).status(AttemptStatus.SUBMITTED).totalScore(5.5).correctCount(11).build();
        ExamAttempt a4 = ExamAttempt.builder().id(4L).student(s4).exam(exam).status(AttemptStatus.SUBMITTED).totalScore(7.0).correctCount(14).build();
        ExamAttempt a5 = ExamAttempt.builder().id(5L).student(s5).exam(exam).status(AttemptStatus.SUBMITTED).totalScore(9.5).correctCount(19).build();

        when(examAttemptRepository.findByExam_IdOrderByStartedAtDesc(10L)).thenReturn(List.of(a1, a2, a3, a4, a5));

        ExamStatisticsResponseDTO stats = examStatisticsService.getExamStatistics(10L, 101L, false, null);

        assertNotNull(stats);
        assertEquals(5, stats.getTotalAttempts());
        assertEquals(5.3, stats.getAverageScore()); // (1.5 + 3.0 + 5.5 + 7.0 + 9.5) / 5 = 26.5 / 5 = 5.3
        assertEquals(9.5, stats.getMaxScore());
        assertEquals(1.5, stats.getMinScore());
        assertEquals(3, stats.getPassedCount()); // 5.5, 7.0, 9.5 >= 5.0
        assertEquals(2, stats.getFailedCount());
        assertEquals(60.0, stats.getPassRate()); // 3/5 = 60.0%

        // Phổ điểm 5 khoảng
        assertEquals(1, stats.getScoreDistribution().getRange0To2());
        assertEquals(1, stats.getScoreDistribution().getRange2To4());
        assertEquals(1, stats.getScoreDistribution().getRange4To6());
        assertEquals(1, stats.getScoreDistribution().getRange6To8());
        assertEquals(1, stats.getScoreDistribution().getRange8To10());

        assertEquals(5, stats.getAttempts().size());
    }

    @Test
    @DisplayName("getExamStatistics lọc danh sách sinh viên theo từ khóa tìm kiếm")
    void getExamStatistics_FiltersByStudentSearchKeyword() {
        when(examRepository.findById(10L)).thenReturn(Optional.of(exam));

        User s1 = User.builder().id(201L).fullName("Nguyễn Văn An").username("vanan").email("an@edu.vn").build();
        User s2 = User.builder().id(202L).fullName("Trần Thị Bình").username("thibinh").email("binh@edu.vn").build();

        ExamAttempt a1 = ExamAttempt.builder().id(1L).student(s1).exam(exam).status(AttemptStatus.SUBMITTED).totalScore(8.0).correctCount(16).build();
        ExamAttempt a2 = ExamAttempt.builder().id(2L).student(s2).exam(exam).status(AttemptStatus.SUBMITTED).totalScore(7.0).correctCount(14).build();

        when(examAttemptRepository.findByExam_IdOrderByStartedAtDesc(10L)).thenReturn(List.of(a1, a2));

        ExamStatisticsResponseDTO stats = examStatisticsService.getExamStatistics(10L, 101L, false, "Bình");

        assertNotNull(stats);
        assertEquals(2, stats.getTotalAttempts()); // tổng lượt thi toàn đề vẫn là 2
        assertEquals(1, stats.getAttempts().size()); // nhưng danh sách hiển thị chỉ lọc 1 bản ghi
        assertEquals("Trần Thị Bình", stats.getAttempts().get(0).getStudentFullName());
    }

    @Test
    @DisplayName("getTeacherAttemptDetail thành công trả về chi tiết bài làm")
    void getTeacherAttemptDetail_Success() {
        when(examRepository.findById(10L)).thenReturn(Optional.of(exam));
        ExamAttempt attempt = ExamAttempt.builder().id(501L).exam(exam).student(teacherA).build();
        when(examAttemptRepository.findById(501L)).thenReturn(Optional.of(attempt));

        ExamResultResponseDTO detailDTO = ExamResultResponseDTO.builder().attemptId(501L).examTitle("Kiểm tra").build();
        when(studentExamService.buildExamResultResponseDTO(attempt)).thenReturn(detailDTO);

        ExamResultResponseDTO result = examStatisticsService.getTeacherAttemptDetail(10L, 501L, 101L, false);

        assertNotNull(result);
        assertEquals(501L, result.getAttemptId());
    }

    @Test
    @DisplayName("exportExamResultsToCsv bắt đầu bằng UTF-8 BOM và xuất chuẩn định dạng CSV")
    void exportExamResultsToCsv_StartsWithUtf8Bom_AndContainsCorrectRows() {
        when(examRepository.findById(10L)).thenReturn(Optional.of(exam));

        User s1 = User.builder().id(201L).fullName("Nguyễn Văn An, Thạc Sĩ").username("vanan").email("an@edu.vn").build();
        ExamAttempt a1 = ExamAttempt.builder()
                .id(1L)
                .student(s1)
                .exam(exam)
                .status(AttemptStatus.SUBMITTED)
                .startedAt(LocalDateTime.of(2026, 11, 23, 14, 0, 0))
                .submittedAt(LocalDateTime.of(2026, 11, 23, 14, 35, 0))
                .totalScore(8.5)
                .correctCount(17)
                .violationCount(3)
                .build();

        when(examAttemptRepository.findByExam_IdOrderByStartedAtDesc(10L)).thenReturn(List.of(a1));

        byte[] csvBytes = examStatisticsService.exportExamResultsToCsv(10L, 101L, false);

        assertNotNull(csvBytes);
        assertTrue(csvBytes.length >= 3);
        // Kiểm tra 3 byte đầu tiên là UTF-8 BOM (\uFEFF: 0xEF, 0xBB, 0xBF)
        assertEquals((byte) 0xEF, csvBytes[0]);
        assertEquals((byte) 0xBB, csvBytes[1]);
        assertEquals((byte) 0xBF, csvBytes[2]);

        String csvContent = new String(csvBytes, 3, csvBytes.length - 3, StandardCharsets.UTF_8);
        assertTrue(csvContent.contains("STT,Họ và tên,Tên đăng nhập,Email,Thời gian bắt đầu,Thời gian nộp bài,Trạng thái,Số câu đúng,Điểm số,Kết quả,Số lần rời màn hình"));
        assertTrue(csvContent.contains("\"Nguyễn Văn An, Thạc Sĩ\"")); // có dấu phẩy nên phải được bọc nháy kép
        assertTrue(csvContent.contains("vanan"));
        assertTrue(csvContent.contains("8.5"));
        assertTrue(csvContent.contains("Đạt"));
        assertTrue(csvContent.contains(",Đạt,3"));
    }

    @Test
    @DisplayName("getExamStatistics tổng hợp tỷ lệ làm sai theo từng câu hỏi bằng batch query (không N+1)")
    void getExamStatistics_ComputesQuestionErrorStatsSortedByWrongRate() {
        when(examRepository.findById(10L)).thenReturn(Optional.of(exam));

        User s1 = User.builder().id(201L).fullName("SV 1").username("sv1").email("sv1@edu.vn").build();
        User s2 = User.builder().id(202L).fullName("SV 2").username("sv2").email("sv2@edu.vn").build();
        ExamAttempt a1 = ExamAttempt.builder()
                .id(1L).student(s1).exam(exam).status(AttemptStatus.SUBMITTED)
                .startedAt(LocalDateTime.now().minusMinutes(20)).submittedAt(LocalDateTime.now())
                .totalScore(5.0).correctCount(1).violationCount(2).build();
        ExamAttempt a2 = ExamAttempt.builder()
                .id(2L).student(s2).exam(exam).status(AttemptStatus.SUBMITTED)
                .startedAt(LocalDateTime.now().minusMinutes(15)).submittedAt(LocalDateTime.now())
                .totalScore(5.0).correctCount(1).violationCount(0).build();

        when(examAttemptRepository.findByExam_IdOrderByStartedAtDesc(10L)).thenReturn(List.of(a1, a2));

        QuestionOption q1Ok = QuestionOption.builder().id(1001L).optionLabel(OptionLabel.A).content("Đúng").isCorrect(true).build();
        QuestionOption q1No = QuestionOption.builder().id(1002L).optionLabel(OptionLabel.B).content("Sai").isCorrect(false).build();
        Question q1 = Question.builder().id(100L).content("Câu dễ").questionType(QuestionType.SINGLE_CHOICE).options(List.of(q1Ok, q1No)).build();

        QuestionOption q2Ok = QuestionOption.builder().id(2001L).optionLabel(OptionLabel.A).content("Đúng").isCorrect(true).build();
        QuestionOption q2No = QuestionOption.builder().id(2002L).optionLabel(OptionLabel.B).content("Sai").isCorrect(false).build();
        Question q2 = Question.builder().id(200L).content("Câu khó").questionType(QuestionType.SINGLE_CHOICE).options(List.of(q2Ok, q2No)).build();

        when(examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(10L)).thenReturn(List.of(
                ExamQuestion.builder().exam(exam).question(q1).questionOrder(1).build(),
                ExamQuestion.builder().exam(exam).question(q2).questionOrder(2).build()
        ));

        when(attemptAnswerRepository.findByAttempt_IdIn(List.of(1L, 2L))).thenReturn(List.of(
                AttemptAnswer.builder().attempt(a1).question(q1).selectedOption(q1Ok).build(),
                AttemptAnswer.builder().attempt(a1).question(q2).selectedOption(q2No).build(),
                AttemptAnswer.builder().attempt(a2).question(q1).selectedOption(q1Ok).build(),
                AttemptAnswer.builder().attempt(a2).question(q2).selectedOption(q2No).build()
        ));

        ExamStatisticsResponseDTO stats = examStatisticsService.getExamStatistics(10L, 101L, false, null);

        assertEquals(2, stats.getQuestionErrorStats().size());
        assertEquals(200L, stats.getQuestionErrorStats().get(0).getQuestionId());
        assertEquals(2L, stats.getQuestionErrorStats().get(0).getWrongCount());
        assertEquals(100.0, stats.getQuestionErrorStats().get(0).getWrongRate());
        assertEquals(100L, stats.getQuestionErrorStats().get(1).getQuestionId());
        assertEquals(0.0, stats.getQuestionErrorStats().get(1).getWrongRate());
        assertEquals(2, stats.getAttempts().get(0).getViolationCount());

        verify(attemptAnswerRepository, times(1)).findByAttempt_IdIn(List.of(1L, 2L));
        verify(studentExamService, never()).buildExamResultResponseDTO(any());
    }
}
