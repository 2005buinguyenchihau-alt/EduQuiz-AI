package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.controller.TeacherQuestionController;
import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.Role;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.OptionLabel;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.ChapterService;
import com.exam.aiquiz.service.QuestionService;
import com.exam.aiquiz.service.SubjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class QuestionControllerUnitTests {

    private MockMvc mockMvc;

    @Mock
    private QuestionService questionService;

    @Mock
    private SubjectService subjectService;

    @Mock
    private ChapterService chapterService;

    @InjectMocks
    private TeacherQuestionController teacherQuestionController;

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

        mockMvc = MockMvcBuilders.standaloneSetup(teacherQuestionController)
                .setCustomArgumentResolvers(authPrincipalResolver)
                .build();
    }

    @Test
    @DisplayName("1. GET /teacher/questions - Trả về view danh sách và model attributes")
    void testListQuestions_Success() throws Exception {
        when(questionService.searchQuestions(any(), eq(101L))).thenReturn(new PageImpl<>(List.of()));
        when(subjectService.getSubjectsByTeacher(101L)).thenReturn(List.of());

        mockMvc.perform(get("/teacher/questions"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/question/list"))
                .andExpect(model().attributeExists("questionsPage", "filter", "subjects", "questionTypes", "difficultyLevels", "teacherName"));

        verify(questionService, times(1)).searchQuestions(any(), eq(101L));
    }

    @Test
    @DisplayName("2. GET /teacher/questions/create - Trả về form tạo câu hỏi rỗng")
    void testShowCreateForm_Success() throws Exception {
        when(subjectService.getSubjectsByTeacher(101L)).thenReturn(List.of());

        mockMvc.perform(get("/teacher/questions/create"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/question/form"))
                .andExpect(model().attributeExists("questionForm", "isEdit", "subjects", "questionTypes", "difficultyLevels"))
                .andExpect(model().attribute("isEdit", false));
    }

    @Test
    @DisplayName("3. POST /teacher/questions/create - Hợp lệ -> redirect đến trang chi tiết")
    void testCreateQuestion_Success() throws Exception {
        QuestionDetailResponseDTO mockCreated = QuestionDetailResponseDTO.builder().id(999L).build();
        when(questionService.createQuestion(any(QuestionFormDTO.class), eq(101L))).thenReturn(mockCreated);

        mockMvc.perform(post("/teacher/questions/create")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("subjectId", "1")
                        .param("chapterId", "10")
                        .param("questionType", "SINGLE_CHOICE")
                        .param("difficultyLevel", "EASY")
                        .param("content", "Câu hỏi trắc nghiệm hợp lệ?")
                        .param("options[0].optionLabel", "A")
                        .param("options[0].content", "Đáp án A")
                        .param("options[0].correct", "true")
                        .param("options[1].optionLabel", "B")
                        .param("options[1].content", "Đáp án B")
                        .param("options[1].correct", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/questions/999"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(questionService, times(1)).createQuestion(any(QuestionFormDTO.class), eq(101L));
    }

    @Test
    @DisplayName("4. POST /teacher/questions/create - Validation Error (Nội dung trống) -> Trả về form lỗi")
    void testCreateQuestion_ValidationError() throws Exception {
        when(subjectService.getSubjectsByTeacher(101L)).thenReturn(List.of());

        mockMvc.perform(post("/teacher/questions/create")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("subjectId", "1")
                        .param("chapterId", "10")
                        .param("questionType", "SINGLE_CHOICE")
                        .param("difficultyLevel", "EASY")
                        .param("content", "") // Trống -> Bị validation lỗi
                        .param("options[0].optionLabel", "A")
                        .param("options[0].content", "A")
                        .param("options[0].correct", "true")
                        .param("options[1].optionLabel", "B")
                        .param("options[1].content", "B")
                        .param("options[1].correct", "false"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/question/form"))
                .andExpect(model().attributeHasFieldErrors("questionForm", "content"));

        verify(questionService, never()).createQuestion(any(), any());
    }

    @Test
    @DisplayName("5. POST /teacher/questions/create - BusinessRuleException -> Trả về form kèm errorMessage")
    void testCreateQuestion_BusinessRuleError() throws Exception {
        when(subjectService.getSubjectsByTeacher(101L)).thenReturn(List.of());
        doThrow(new BusinessRuleException("Chương không thuộc môn học!"))
                .when(questionService).createQuestion(any(QuestionFormDTO.class), eq(101L));

        mockMvc.perform(post("/teacher/questions/create")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("subjectId", "1")
                        .param("chapterId", "10")
                        .param("questionType", "SINGLE_CHOICE")
                        .param("difficultyLevel", "EASY")
                        .param("content", "Câu hỏi kiểm tra vi phạm?")
                        .param("options[0].optionLabel", "A")
                        .param("options[0].content", "A")
                        .param("options[0].correct", "true")
                        .param("options[1].optionLabel", "B")
                        .param("options[1].content", "B")
                        .param("options[1].correct", "false"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/question/form"))
                .andExpect(model().attributeExists("errorMessage"));
    }

    @Test
    @DisplayName("6. GET /teacher/questions/{id} - Trả về view chi tiết câu hỏi")
    void testShowDetail_Success() throws Exception {
        QuestionDetailResponseDTO mockDetail = QuestionDetailResponseDTO.builder()
                .id(201L)
                .content("Nội dung chi tiết")
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .build();
        when(questionService.getQuestionDetail(201L, 101L)).thenReturn(mockDetail);

        mockMvc.perform(get("/teacher/questions/201"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/question/detail"))
                .andExpect(model().attributeExists("question", "teacherName"));
    }

    @Test
    @DisplayName("7. GET /teacher/questions/{id}/edit - Trả về form chỉnh sửa")
    void testShowEditForm_Success() throws Exception {
        QuestionFormDTO mockForm = QuestionFormDTO.builder()
                .id(201L)
                .subjectId(1L)
                .chapterId(10L)
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .content("Nội dung cũ")
                .build();
        when(questionService.getQuestionForEdit(201L, 101L)).thenReturn(mockForm);
        when(subjectService.getSubjectsByTeacher(101L)).thenReturn(List.of());
        when(chapterService.getChaptersBySubject(1L, 101L)).thenReturn(List.of());

        mockMvc.perform(get("/teacher/questions/201/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/question/form"))
                .andExpect(model().attributeExists("questionForm", "isEdit"))
                .andExpect(model().attribute("isEdit", true));
    }

    @Test
    @DisplayName("8. POST /teacher/questions/{id}/edit - Thành công -> redirect về chi tiết")
    void testUpdateQuestion_Success() throws Exception {
        when(questionService.updateQuestion(eq(201L), any(QuestionFormDTO.class), eq(101L)))
                .thenReturn(QuestionDetailResponseDTO.builder().id(201L).build());

        mockMvc.perform(post("/teacher/questions/201/edit")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("subjectId", "1")
                        .param("chapterId", "10")
                        .param("questionType", "SINGLE_CHOICE")
                        .param("difficultyLevel", "EASY")
                        .param("content", "Cập nhật câu hỏi?")
                        .param("options[0].optionLabel", "A")
                        .param("options[0].content", "A mới")
                        .param("options[0].correct", "true")
                        .param("options[1].optionLabel", "B")
                        .param("options[1].content", "B mới")
                        .param("options[1].correct", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/questions/201"))
                .andExpect(flash().attributeExists("successMessage"));
    }

    @Test
    @DisplayName("9. POST /teacher/questions/{id}/delete - Thành công -> redirect về danh sách")
    void testDeleteQuestion_Success() throws Exception {
        doNothing().when(questionService).deleteQuestion(201L, 101L);

        mockMvc.perform(post("/teacher/questions/201/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/questions"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(questionService, times(1)).deleteQuestion(201L, 101L);
    }

    @Test
    @DisplayName("10. POST /teacher/questions/{id}/delete - Bị chặn do đề thi -> redirect kèm flash errorMessage")
    void testDeleteQuestion_Fail_BusinessRule() throws Exception {
        doThrow(new BusinessRuleException("Không thể xóa câu hỏi đang dùng trong đề thi!"))
                .when(questionService).deleteQuestion(201L, 101L);

        mockMvc.perform(post("/teacher/questions/201/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/questions"))
                .andExpect(flash().attributeExists("errorMessage"));
    }

    @Test
    @DisplayName("11. POST /teacher/questions/{id}/toggle-status - Đổi trạng thái thành công")
    void testToggleStatus_Success() throws Exception {
        when(questionService.toggleQuestionStatus(201L, 101L)).thenReturn(false);

        mockMvc.perform(post("/teacher/questions/201/toggle-status"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/questions"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(questionService, times(1)).toggleQuestionStatus(201L, 101L);
    }

    @Test
    @DisplayName("12. POST /teacher/questions/{id}/toggle-status - Bị chặn do đề thi PUBLISHED -> redirect kèm flash errorMessage")
    void testToggleStatus_Fail_BusinessRule() throws Exception {
        doThrow(new BusinessRuleException("Không thể vô hiệu hóa câu hỏi đang dùng trong đề thi PUBLISHED!"))
                .when(questionService).toggleQuestionStatus(201L, 101L);

        mockMvc.perform(post("/teacher/questions/201/toggle-status"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/questions"))
                .andExpect(flash().attributeExists("errorMessage"));

        verify(questionService, times(1)).toggleQuestionStatus(201L, 101L);
    }

    @Test
    @DisplayName("13. POST /teacher/questions/{id}/clone - Nhân bản thành công -> redirect sang form edit bản mới")
    void testCloneQuestion_Success() throws Exception {
        when(questionService.cloneQuestion(201L, 101L))
                .thenReturn(QuestionDetailResponseDTO.builder().id(301L).build());

        mockMvc.perform(post("/teacher/questions/201/clone"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/questions/301/edit"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(questionService, times(1)).cloneQuestion(201L, 101L);
    }
}
