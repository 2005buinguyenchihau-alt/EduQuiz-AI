package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.controller.TeacherExamController;
import com.exam.aiquiz.controller.TeacherExamRestController;
import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.Exam;
import com.exam.aiquiz.entity.Role;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.service.ChapterService;
import com.exam.aiquiz.service.ExamService;
import com.exam.aiquiz.service.SubjectService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ExamControllerUnitTests {

    @Mock
    private ExamService examService;

    @Mock
    private SubjectService subjectService;

    @Mock
    private ChapterService chapterService;

    private MockMvc pageMockMvc;
    private MockMvc restMockMvc;
    private CustomUserDetails teacherDetails;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();

        Role teacherRole = new Role(RoleName.ROLE_TEACHER, "Giảng viên");
        User teacher = User.builder()
                .id(101L)
                .username("teacherA")
                .fullName("ThS. Nguyễn Văn A")
                .email("teacherA@aiquiz.edu.vn")
                .role(teacherRole)
                .build();
        teacherDetails = new CustomUserDetails(teacher);

        HandlerMethodArgumentResolver authPrincipalResolver = new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return parameter.hasParameterAnnotation(AuthenticationPrincipal.class);
            }

            @Override
            public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                          NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
                return teacherDetails;
            }
        };

        TeacherExamController pageController = new TeacherExamController(examService, subjectService, chapterService);
        pageMockMvc = MockMvcBuilders.standaloneSetup(pageController)
                .setCustomArgumentResolvers(authPrincipalResolver)
                .build();

        TeacherExamRestController restController = new TeacherExamRestController(examService);
        restMockMvc = MockMvcBuilders.standaloneSetup(restController)
                .setCustomArgumentResolvers(authPrincipalResolver)
                .build();
    }

    // =========================================================================
    // I. KIỂM THỬ MVC PAGE CONTROLLER
    // =========================================================================

    @Test
    @DisplayName("1. GET /teacher/exams - Trả về view danh sách đề thi và model")
    void testListExams_Success() throws Exception {
        when(examService.searchExams(any(), eq(101L))).thenReturn(new PageImpl<>(List.of()));
        when(subjectService.getSubjectsByTeacher(101L)).thenReturn(List.of());

        pageMockMvc.perform(get("/teacher/exams"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/exams/list"))
                .andExpect(model().attributeExists("examsPage", "filter", "subjects", "statuses", "teacherName"));
    }

    @Test
    @DisplayName("2. GET /teacher/exams/create - Trả về form tạo đề thi mới")
    void testShowCreateForm_Success() throws Exception {
        when(subjectService.getSubjectsByTeacher(101L)).thenReturn(List.of());

        pageMockMvc.perform(get("/teacher/exams/create"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/exams/form"))
                .andExpect(model().attributeExists("examForm", "subjects", "isEdit"));
    }

    @Test
    @DisplayName("3. POST /teacher/exams/create - Thành công chuyển hướng đến trang chi tiết")
    void testCreateExam_Success() throws Exception {
        Exam created = Exam.builder().id(50L).title("Đề mới").build();
        when(examService.createExam(any(ExamFormDTO.class), eq(101L))).thenReturn(created);

        pageMockMvc.perform(post("/teacher/exams/create")
                        .param("title", "Đề kiểm tra 1 tiết")
                        .param("subjectId", "1")
                        .param("durationMinutes", "45")
                        .param("passScore", "5.0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/exams/50"))
                .andExpect(flash().attributeExists("successMessage"));
    }

    @Test
    @DisplayName("4. POST /teacher/exams/create - Lỗi validation (tiêu đề trống) -> trả về form")
    void testCreateExam_ValidationFailure() throws Exception {
        when(subjectService.getSubjectsByTeacher(101L)).thenReturn(List.of());

        pageMockMvc.perform(post("/teacher/exams/create")
                        .param("title", "") // Rỗng
                        .param("subjectId", "1")
                        .param("durationMinutes", "45"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/exams/form"))
                .andExpect(model().hasErrors());
    }

    @Test
    @DisplayName("5. GET /teacher/exams/{id} - Trả về trang chi tiết đề thi")
    void testShowExamDetail_Success() throws Exception {
        ExamDetailResponseDTO detail = ExamDetailResponseDTO.builder()
                .id(50L)
                .title("Đề kiểm tra")
                .subjectId(1L)
                .status(ExamStatus.DRAFT)
                .build();
        when(examService.getExamDetail(50L, 101L)).thenReturn(detail);
        when(chapterService.getChaptersBySubject(1L, 101L)).thenReturn(List.of());

        pageMockMvc.perform(get("/teacher/exams/50"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/exams/detail"))
                .andExpect(model().attributeExists("exam", "chapters", "difficultyLevels", "teacherName"));
    }

    @Test
    @DisplayName("6. POST /teacher/exams/{id}/publish - Phát hành đề thi thành công")
    void testPublishExam_Success() throws Exception {
        doNothing().when(examService).publishExam(50L, 101L);

        pageMockMvc.perform(post("/teacher/exams/50/publish"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/exams/50"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(examService, times(1)).publishExam(50L, 101L);
    }

    @Test
    @DisplayName("7. POST /teacher/exams/{id}/close - Đóng đề thi thành công")
    void testCloseExam_Success() throws Exception {
        doNothing().when(examService).closeExam(50L, 101L);

        pageMockMvc.perform(post("/teacher/exams/50/close"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/exams/50"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(examService, times(1)).closeExam(50L, 101L);
    }

    // =========================================================================
    // II. KIỂM THỬ REST CONTROLLER
    // =========================================================================

    @Test
    @DisplayName("8. GET /api/teacher/exams/{examId}/available-questions - Trả về danh sách câu hỏi khả dụng")
    void testGetAvailableQuestions_Success() throws Exception {
        AvailableQuestionDTO q1 = AvailableQuestionDTO.builder().id(1L).content("Q1").inExam(false).build();
        when(examService.getAvailableQuestionsForExam(50L, null, null, null, 101L))
                .thenReturn(List.of(q1));

        restMockMvc.perform(get("/api/teacher/exams/50/available-questions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].content").value("Q1"));
    }

    @Test
    @DisplayName("9. POST /api/teacher/exams/{examId}/manual-questions - Thêm câu hỏi thủ công trả về 200 OK")
    void testAddManualQuestions_Success() throws Exception {
        doNothing().when(examService).addManualQuestions(eq(50L), any(), eq(101L));

        ExamManualQuestionsRequestDTO request = ExamManualQuestionsRequestDTO.builder()
                .examId(50L)
                .questionIds(List.of(10L, 20L))
                .build();

        restMockMvc.perform(post("/api/teacher/exams/50/manual-questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("10. DELETE /api/teacher/exams/{examId}/questions/{questionId} - Xóa câu hỏi khỏi đề trả về 200 OK")
    void testRemoveQuestion_Success() throws Exception {
        doNothing().when(examService).removeQuestionFromExam(50L, 10L, 101L);

        restMockMvc.perform(delete("/api/teacher/exams/50/questions/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("11. POST /api/teacher/exams/{examId}/matrix-generate - Tạo câu hỏi theo ma trận trả về 200 OK")
    void testGenerateByMatrix_Success() throws Exception {
        doNothing().when(examService).generateQuestionsByMatrix(any(), eq(101L));

        ExamMatrixRuleDTO rule = ExamMatrixRuleDTO.builder()
                .chapterId(1L)
                .difficultyLevel(DifficultyLevel.EASY)
                .questionCount(5)
                .build();

        ExamMatrixRequestDTO request = ExamMatrixRequestDTO.builder()
                .examId(50L)
                .rules(List.of(rule))
                .build();

        restMockMvc.perform(post("/api/teacher/exams/50/matrix-generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("12. GET /api/teacher/exams/{examId}/matrix-stats - Lấy thống kê kho câu hỏi trả về 200 OK")
    void testGetMatrixStats_Success() throws Exception {
        when(examService.getMatrixAvailability(50L, 101L)).thenReturn(Map.of("totalAvailable", 25));

        restMockMvc.perform(get("/api/teacher/exams/50/matrix-stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAvailable").value(25));
    }
}
