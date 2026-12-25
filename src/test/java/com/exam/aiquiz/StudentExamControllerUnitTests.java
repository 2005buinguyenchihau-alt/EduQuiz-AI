package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.controller.ExamAutoSaveRestController;
import com.exam.aiquiz.controller.StudentExamController;
import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.Role;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.repository.SubjectRepository;
import com.exam.aiquiz.service.StudentExamService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class StudentExamControllerUnitTests {

    @Mock
    private StudentExamService studentExamService;

    @Mock
    private SubjectRepository subjectRepository;

    private MockMvc pageMockMvc;
    private MockMvc restMockMvc;
    private CustomUserDetails studentDetails;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();

        Role studentRole = new Role(RoleName.ROLE_STUDENT, "Sinh viên");
        User student = User.builder()
                .id(201L)
                .username("studentA")
                .fullName("Nguyễn Sinh Viên A")
                .email("studentA@aiquiz.edu.vn")
                .role(studentRole)
                .build();
        studentDetails = new CustomUserDetails(student);

        HandlerMethodArgumentResolver authPrincipalResolver = new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return parameter.hasParameterAnnotation(AuthenticationPrincipal.class);
            }

            @Override
            public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                          NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
                return studentDetails;
            }
        };

        StudentExamController pageController = new StudentExamController(studentExamService, subjectRepository);
        pageMockMvc = MockMvcBuilders.standaloneSetup(pageController)
                .setCustomArgumentResolvers(authPrincipalResolver)
                .build();

        ExamAutoSaveRestController restController = new ExamAutoSaveRestController(studentExamService);
        restMockMvc = MockMvcBuilders.standaloneSetup(restController)
                .setCustomArgumentResolvers(authPrincipalResolver)
                .build();
    }

    // =========================================================================
    // I. KIỂM THỬ MVC PAGE CONTROLLER
    // =========================================================================

    @Test
    @DisplayName("GET /student/exams trả về danh sách đề thi và view student/exams/list")
    void testListExams_Success() throws Exception {
        StudentExamCardDTO card = StudentExamCardDTO.builder()
                .id(10L)
                .title("Kiểm tra Java")
                .subjectCode("INT101")
                .subjectName("Lập trình Java")
                .durationMinutes(45)
                .totalQuestions(20)
                .canTake(true)
                .build();

        when(studentExamService.getPublishedExamsForStudent(eq(201L), any(), any()))
                .thenReturn(List.of(card));

        pageMockMvc.perform(get("/student/exams"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/exams/list"))
                .andExpect(model().attributeExists("exams"))
                .andExpect(model().attribute("studentName", "Nguyễn Sinh Viên A"));
    }

    @Test
    @DisplayName("POST /student/exams/{id}/start thành công chuyển hướng đến phòng thi")
    void testStartExam_Success() throws Exception {
        ExamTakeResponseDTO takeDTO = ExamTakeResponseDTO.builder()
                .attemptId(501L)
                .examId(10L)
                .examTitle("Kiểm tra Java")
                .durationMinutes(45)
                .remainingSeconds(2700L)
                .build();

        when(studentExamService.startOrResumeExam(10L, 201L)).thenReturn(takeDTO);

        pageMockMvc.perform(post("/student/exams/10/start"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/attempts/501/take"));
    }

    @Test
    @DisplayName("POST /student/exams/{id}/start khi có lỗi nghiệp vụ chuyển hướng về danh sách kèm thông báo")
    void testStartExam_BusinessRuleException_RedirectsToList() throws Exception {
        when(studentExamService.startOrResumeExam(10L, 201L))
                .thenThrow(new BusinessRuleException("Bạn đã hoàn thành bài thi này!"));

        pageMockMvc.perform(post("/student/exams/10/start"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/exams"))
                .andExpect(flash().attributeExists("errorMessage"));
    }

    @Test
    @DisplayName("GET /student/attempts/{id}/take thành công trả về view phòng thi student/exams/take")
    void testTakeExam_Success() throws Exception {
        ExamTakeResponseDTO takeDTO = ExamTakeResponseDTO.builder()
                .attemptId(501L)
                .examId(10L)
                .examTitle("Kiểm tra Java")
                .durationMinutes(45)
                .remainingSeconds(2700L)
                .questions(List.of())
                .build();

        when(studentExamService.getExamTakeDetail(501L, 201L)).thenReturn(takeDTO);

        pageMockMvc.perform(get("/student/attempts/501/take"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/exams/take"))
                .andExpect(model().attributeExists("examTake"))
                .andExpect(model().attribute("studentName", "Nguyễn Sinh Viên A"));
    }

    @Test
    @DisplayName("POST /student/attempts/{id}/submit thành công chuyển hướng sang trang xem kết quả")
    void testSubmitExam_Success() throws Exception {
        SubmitExamResponseDTO result = SubmitExamResponseDTO.builder()
                .attemptId(501L)
                .examId(10L)
                .examTitle("Kiểm tra Java")
                .totalScore(8.5)
                .correctCount(17)
                .totalQuestions(20)
                .passScore(5.0)
                .passed(true)
                .message("Nộp bài thi thành công!")
                .build();

        when(studentExamService.submitExam(501L, 201L)).thenReturn(result);

        pageMockMvc.perform(post("/student/attempts/501/submit"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/attempts/501/result"))
                .andExpect(flash().attributeExists("submitResult"))
                .andExpect(flash().attributeExists("successMessage"));
    }

    @Test
    @DisplayName("GET /student/attempts/{id}/result thành công trả về view student/exams/result")
    void testViewExamResult_Success() throws Exception {
        ExamResultResponseDTO resultDTO = ExamResultResponseDTO.builder()
                .attemptId(501L)
                .examId(10L)
                .examTitle("Kiểm tra Java")
                .totalScore(8.5)
                .passed(true)
                .build();

        when(studentExamService.getExamResult(501L, 201L)).thenReturn(resultDTO);

        pageMockMvc.perform(get("/student/attempts/501/result"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/exams/result"))
                .andExpect(model().attributeExists("result"))
                .andExpect(model().attribute("studentName", "Nguyễn Sinh Viên A"));
    }

    @Test
    @DisplayName("GET /student/attempts/{id}/result lỗi nghiệp vụ chuyển hướng về danh sách bài thi")
    void testViewExamResult_BusinessRuleException() throws Exception {
        when(studentExamService.getExamResult(501L, 201L))
                .thenThrow(new BusinessRuleException("Bài thi vẫn đang trong thời gian làm bài!"));

        pageMockMvc.perform(get("/student/attempts/501/result"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/exams"))
                .andExpect(flash().attributeExists("errorMessage"));
    }

    @Test
    @DisplayName("GET /student/history trả về view student/exams/history và danh sách lịch sử")
    void testViewExamHistory_Success() throws Exception {
        when(studentExamService.getStudentAttemptHistory(eq(201L), any()))
                .thenReturn(List.of());

        pageMockMvc.perform(get("/student/history"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/exams/history"))
                .andExpect(model().attributeExists("history"))
                .andExpect(model().attributeExists("subjects"));
    }

    // =========================================================================
    // II. KIỂM THỬ REST CONTROLLER AUTO-SAVE ĐÁP ÁN
    // =========================================================================

    @Test
    @DisplayName("POST /api/student/attempts/{id}/answers lưu đáp án tự động thành công")
    void testAutoSaveAnswer_Success() throws Exception {
        AutoSaveAnswerRequestDTO req = AutoSaveAnswerRequestDTO.builder()
                .questionId(101L)
                .selectedOptionIds(List.of(11L))
                .build();

        AutoSaveResponseDTO responseDTO = AutoSaveResponseDTO.builder()
                .saved(true)
                .savedAt("10:30:15")
                .remainingSeconds(2400L)
                .message("Đã lưu đáp án tự động thành công!")
                .build();

        when(studentExamService.saveAnswer(eq(501L), any(AutoSaveAnswerRequestDTO.class), eq(201L)))
                .thenReturn(responseDTO);

        restMockMvc.perform(post("/api/student/attempts/501/answers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(true))
                .andExpect(jsonPath("$.savedAt").value("10:30:15"))
                .andExpect(jsonPath("$.remainingSeconds").value(2400));
    }

    @Test
    @DisplayName("POST /api/student/attempts/{id}/answers báo lỗi 400 khi thiếu questionId")
    void testAutoSaveAnswer_ValidationFailed() throws Exception {
        AutoSaveAnswerRequestDTO req = AutoSaveAnswerRequestDTO.builder()
                .questionId(null)
                .selectedOptionIds(List.of(11L))
                .build();

        restMockMvc.perform(post("/api/student/attempts/501/answers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.saved").value(false))
                .andExpect(jsonPath("$.message").value("Mã câu hỏi không được để trống!"));
    }

    @Test
    @DisplayName("POST /api/student/attempts/{id}/answers báo lỗi 400 khi vi phạm nghiệp vụ (hết giờ)")
    void testAutoSaveAnswer_BusinessRuleException() throws Exception {
        AutoSaveAnswerRequestDTO req = AutoSaveAnswerRequestDTO.builder()
                .questionId(101L)
                .selectedOptionIds(List.of(11L))
                .build();

        when(studentExamService.saveAnswer(eq(501L), any(AutoSaveAnswerRequestDTO.class), eq(201L)))
                .thenThrow(new BusinessRuleException("Thời gian làm bài đã kết thúc! Không thể lưu thêm đáp án."));

        restMockMvc.perform(post("/api/student/attempts/501/answers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.saved").value(false))
                .andExpect(jsonPath("$.message").value("Thời gian làm bài đã kết thúc! Không thể lưu thêm đáp án."));
    }

    @Test
    @DisplayName("POST /api/student/attempts/{id}/answers báo lỗi 403 khi vi phạm bảo mật IDOR")
    void testAutoSaveAnswer_AccessDeniedException() throws Exception {
        AutoSaveAnswerRequestDTO req = AutoSaveAnswerRequestDTO.builder()
                .questionId(101L)
                .selectedOptionIds(List.of(11L))
                .build();

        when(studentExamService.saveAnswer(eq(501L), any(AutoSaveAnswerRequestDTO.class), eq(201L)))
                .thenThrow(new AccessDeniedException("Bạn không có quyền truy cập vào bài thi này!"));

        restMockMvc.perform(post("/api/student/attempts/501/answers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.saved").value(false))
                .andExpect(jsonPath("$.message").value("Bạn không có quyền truy cập vào bài thi này!"));
    }
}
