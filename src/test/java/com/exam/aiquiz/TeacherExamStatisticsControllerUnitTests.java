package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.controller.TeacherExamStatisticsController;
import com.exam.aiquiz.dto.ExamResultResponseDTO;
import com.exam.aiquiz.dto.ExamStatisticsResponseDTO;
import com.exam.aiquiz.entity.Role;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.service.ExamStatisticsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TeacherExamStatisticsControllerUnitTests {

    @Mock
    private ExamStatisticsService examStatisticsService;

    private MockMvc mockMvc;
    private CustomUserDetails teacherDetails;

    @BeforeEach
    void setUp() {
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

        TeacherExamStatisticsController controller = new TeacherExamStatisticsController(examStatisticsService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(authPrincipalResolver)
                .build();
    }

    @Test
    @DisplayName("GET /teacher/exams/{id}/results trả về view teacher/exams/results và model stats")
    void testViewExamResults_Success() throws Exception {
        ExamStatisticsResponseDTO stats = ExamStatisticsResponseDTO.builder()
                .examId(10L)
                .examTitle("Kiểm tra Giữa kỳ")
                .totalAttempts(5)
                .averageScore(7.5)
                .build();

        when(examStatisticsService.getExamStatistics(eq(10L), eq(101L), anyBoolean(), eq(null)))
                .thenReturn(stats);

        mockMvc.perform(get("/teacher/exams/10/results"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/exams/results"))
                .andExpect(model().attributeExists("stats"))
                .andExpect(model().attribute("teacherName", "ThS. Nguyễn Văn A"));
    }

    @Test
    @DisplayName("GET /teacher/exams/{examId}/attempts/{attemptId} trả về chi tiết bài làm sinh viên")
    void testViewStudentAttempt_Success() throws Exception {
        ExamResultResponseDTO result = ExamResultResponseDTO.builder()
                .attemptId(501L)
                .examId(10L)
                .examTitle("Kiểm tra Giữa kỳ")
                .totalScore(8.5)
                .build();

        when(examStatisticsService.getTeacherAttemptDetail(eq(10L), eq(501L), eq(101L), anyBoolean()))
                .thenReturn(result);

        mockMvc.perform(get("/teacher/exams/10/attempts/501"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/exams/attempt-detail"))
                .andExpect(model().attributeExists("result"))
                .andExpect(model().attribute("examId", 10L));
    }

    @Test
    @DisplayName("GET /teacher/exams/{examId}/results/export trả về file CSV đính kèm UTF-8")
    void testExportResultsCsv_Success() throws Exception {
        byte[] csvBytes = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF, 'S', 'T', 'T'};

        when(examStatisticsService.exportExamResultsToCsv(eq(10L), eq(101L), anyBoolean()))
                .thenReturn(csvBytes);

        mockMvc.perform(get("/teacher/exams/10/results/export"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"ket-qua-de-thi-10.csv\""))
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(content().bytes(csvBytes));
    }
}
