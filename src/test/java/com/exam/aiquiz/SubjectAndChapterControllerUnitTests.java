package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.controller.TeacherChapterController;
import com.exam.aiquiz.controller.TeacherSubjectController;
import com.exam.aiquiz.dto.ChapterFormDTO;
import com.exam.aiquiz.dto.ChapterResponseDTO;
import com.exam.aiquiz.dto.SubjectFormDTO;
import com.exam.aiquiz.entity.Chapter;
import com.exam.aiquiz.entity.Role;
import com.exam.aiquiz.entity.Subject;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.service.ChapterService;
import com.exam.aiquiz.service.SubjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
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
class SubjectAndChapterControllerUnitTests {

    private MockMvc mockMvc;

    @Mock
    private SubjectService subjectService;

    @Mock
    private ChapterService chapterService;

    @InjectMocks
    private TeacherSubjectController subjectController;

    @InjectMocks
    private TeacherChapterController chapterController;

    private User teacherA;
    private CustomUserDetails teacherDetails;

    @BeforeEach
    void setUp() {
        Role teacherRole = new Role(com.exam.aiquiz.enums.RoleName.ROLE_TEACHER, "Giảng viên");
        teacherA = User.builder()
                .id(101L)
                .username("teacherA")
                .fullName("ThS. Giảng Viên A")
                .role(teacherRole)
                .build();
        teacherDetails = new CustomUserDetails(teacherA);

        // ArgumentResolver để inject teacherDetails vào @AuthenticationPrincipal trong standalone MockMvc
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

        mockMvc = MockMvcBuilders
                .standaloneSetup(subjectController, chapterController)
                .setCustomArgumentResolvers(authPrincipalResolver)
                .build();
    }

    @Test
    @DisplayName("CONTROLLER 1: GET /teacher/subjects - Hiển thị danh sách môn học")
    void testListSubjects() throws Exception {
        Subject s1 = Subject.builder().id(1L).subjectCode("CS101").subjectName("Nhập Môn").creditHours(3).build();
        when(subjectService.getSubjectsByTeacher(101L)).thenReturn(List.of(s1));

        mockMvc.perform(get("/teacher/subjects"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/subject/list"))
                .andExpect(model().attributeExists("subjects", "teacherName"));

        verify(subjectService).getSubjectsByTeacher(101L);
    }

    @Test
    @DisplayName("CONTROLLER 2: GET /teacher/subjects/create - Hiển thị form tạo môn học")
    void testShowCreateSubjectForm() throws Exception {
        mockMvc.perform(get("/teacher/subjects/create"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/subject/form"))
                .andExpect(model().attribute("isEdit", false))
                .andExpect(model().attributeExists("subjectForm"));
    }

    @Test
    @DisplayName("CONTROLLER 3: POST /teacher/subjects/create - Thành công redirect về danh sách")
    void testCreateSubjectPostSuccess() throws Exception {
        Subject s = Subject.builder().id(1L).subjectCode("CS101").subjectName("Nhập Môn").build();
        when(subjectService.createSubject(any(SubjectFormDTO.class), eq(101L))).thenReturn(s);

        mockMvc.perform(post("/teacher/subjects/create")
                .param("subjectCode", "CS101")
                .param("subjectName", "Nhập Môn Lập Trình")
                .param("creditHours", "3")
                .param("description", "Mô tả"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/subjects"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(subjectService).createSubject(any(SubjectFormDTO.class), eq(101L));
    }

    @Test
    @DisplayName("CONTROLLER 4: POST /teacher/subjects/create - Lỗi Validation (mã môn trống) -> Trả về form")
    void testCreateSubjectValidationError() throws Exception {
        mockMvc.perform(post("/teacher/subjects/create")
                .param("subjectCode", "") // Trống
                .param("subjectName", "Tên Hợp Lệ")
                .param("creditHours", "3"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/subject/form"))
                .andExpect(model().hasErrors());

        verify(subjectService, never()).createSubject(any(), any());
    }

    @Test
    @DisplayName("CONTROLLER 5: POST /teacher/subjects/{id}/delete - Xóa thành công redirect")
    void testDeleteSubjectPost() throws Exception {
        doNothing().when(subjectService).deleteSubject(1L, 101L);

        mockMvc.perform(post("/teacher/subjects/1/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/subjects"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(subjectService).deleteSubject(1L, 101L);
    }

    @Test
    @DisplayName("CONTROLLER 6: GET /teacher/chapters?subjectId=1 - Hiển thị danh sách chương")
    void testListChapters() throws Exception {
        Subject s = Subject.builder().id(1L).subjectCode("CS101").subjectName("Lập Trình").build();
        ChapterResponseDTO c1 = new ChapterResponseDTO(10L, 1, "Chương 1", "Mô tả", 1L, "Lập Trình", 5);

        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(s);
        when(chapterService.getChaptersBySubject(1L, 101L)).thenReturn(List.of(c1));

        mockMvc.perform(get("/teacher/chapters").param("subjectId", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/chapter/list"))
                .andExpect(model().attributeExists("subject", "chapters", "chapterForm"));

        verify(subjectService).getSubjectByIdAndTeacher(1L, 101L);
        verify(chapterService).getChaptersBySubject(1L, 101L);
    }

    @Test
    @DisplayName("CONTROLLER 7: POST /teacher/chapters/create - Tạo chương thành công redirect")
    void testCreateChapterPostSuccess() throws Exception {
        Chapter ch = Chapter.builder().id(10L).chapterNumber(1).chapterTitle("Chương 1").build();
        when(chapterService.createChapter(any(ChapterFormDTO.class), eq(101L))).thenReturn(ch);

        mockMvc.perform(post("/teacher/chapters/create")
                .param("subjectId", "1")
                .param("chapterNumber", "1")
                .param("chapterTitle", "Chương 1: Khởi đầu")
                .param("description", "Mô tả"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/chapters?subjectId=1"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(chapterService).createChapter(any(ChapterFormDTO.class), eq(101L));
    }

    @Test
    @DisplayName("CONTROLLER 8: POST /teacher/chapters/{id}/delete - Xóa chương redirect")
    void testDeleteChapterPostSuccess() throws Exception {
        doNothing().when(chapterService).deleteChapter(10L, 101L);

        mockMvc.perform(post("/teacher/chapters/10/delete")
                .param("subjectId", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/chapters?subjectId=1"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(chapterService).deleteChapter(10L, 101L);
    }

    @Test
    @DisplayName("CONTROLLER 9: GET /teacher/api/chapters - Trả về 200 JSON danh sách chương")
    void testGetChaptersApiJson() throws Exception {
        ChapterResponseDTO c1 = new ChapterResponseDTO(10L, 1, "Chương 1", "Mô tả", 1L, "CS101", 3);
        when(chapterService.getChaptersBySubject(1L, 101L)).thenReturn(List.of(c1));

        mockMvc.perform(get("/teacher/api/chapters")
                .param("subjectId", "1")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].chapterNumber").value(1))
                .andExpect(jsonPath("$[0].chapterTitle").value("Chương 1"))
                .andExpect(jsonPath("$[0].questionCount").value(3));

        verify(chapterService).getChaptersBySubject(1L, 101L);
    }
}
