package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.controller.AiGenerationRestController;
import com.exam.aiquiz.controller.TeacherAiQuestionController;
import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.Chapter;
import com.exam.aiquiz.entity.Question;
import com.exam.aiquiz.entity.Role;
import com.exam.aiquiz.entity.Subject;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.OptionLabel;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.repository.QuestionRepository;
import com.exam.aiquiz.repository.UserRepository;
import com.exam.aiquiz.service.*;
import com.exam.aiquiz.service.impl.AiQuestionBankServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AiQuestionBankAndControllerUnitTests {

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SubjectService subjectService;

    @Mock
    private ChapterService chapterService;

    @Mock
    private PdfExtractorService pdfExtractorService;

    @Mock
    private GeminiAiService geminiAiService;

    @Mock
    private AiQuestionBankService aiQuestionBankService;

    private AiQuestionBankServiceImpl aiQuestionBankServiceImpl;

    private MockMvc restMockMvc;
    private MockMvc pageMockMvc;

    private User teacher;
    private CustomUserDetails teacherDetails;
    private Subject subject;
    private Chapter chapter;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();

        Role teacherRole = new Role(RoleName.ROLE_TEACHER, "Giảng viên");
        teacher = User.builder()
                .id(101L)
                .username("teacherA")
                .fullName("ThS. Nguyễn Văn A")
                .email("teacherA@aiquiz.edu.vn")
                .role(teacherRole)
                .build();
        teacherDetails = new CustomUserDetails(teacher);

        subject = Subject.builder()
                .id(1L)
                .subjectCode("CS101")
                .subjectName("Lập Trình Cơ Bản")
                .teacher(teacher)
                .build();

        chapter = Chapter.builder()
                .id(10L)
                .chapterNumber(1)
                .chapterTitle("Biến và Kiểu Dữ Liệu")
                .subject(subject)
                .build();

        aiQuestionBankServiceImpl = new AiQuestionBankServiceImpl(
                questionRepository, subjectService, chapterService, userRepository
        );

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

        // REST controller setup
        AiGenerationRestController restController = new AiGenerationRestController(
                pdfExtractorService, geminiAiService, aiQuestionBankService, subjectService, chapterService
        );
        restMockMvc = MockMvcBuilders.standaloneSetup(restController)
                .setCustomArgumentResolvers(authPrincipalResolver)
                .build();

        // Page controller setup
        TeacherAiQuestionController pageController = new TeacherAiQuestionController(subjectService);
        pageMockMvc = MockMvcBuilders.standaloneSetup(pageController)
                .setCustomArgumentResolvers(authPrincipalResolver)
                .build();
    }

    // =========================================================================
    // I. KIỂM THỬ NGHIỆP VỤ LƯU CÂU HỎI AI (AiQuestionBankServiceImpl)
    // =========================================================================

    @Test
    @DisplayName("1. Lưu câu hỏi AI thành công với đầy đủ thuộc tính isAiGenerated = true")
    void testSaveAiGeneratedQuestions_Success() {
        when(userRepository.findById(101L)).thenReturn(Optional.of(teacher));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subject);
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapter);

        List<AiOptionPreviewDTO> options = List.of(
                AiOptionPreviewDTO.builder().optionLabel(OptionLabel.A).optionContent("Đáp án A đúng").isCorrect(true).build(),
                AiOptionPreviewDTO.builder().optionLabel(OptionLabel.B).optionContent("Đáp án B sai").isCorrect(false).build(),
                AiOptionPreviewDTO.builder().optionLabel(OptionLabel.C).optionContent("Đáp án C sai").isCorrect(false).build(),
                AiOptionPreviewDTO.builder().optionLabel(OptionLabel.D).optionContent("Đáp án D sai").isCorrect(false).build()
        );

        AiQuestionPreviewDTO questionDTO = AiQuestionPreviewDTO.builder()
                .content("Khái niệm biến trong lập trình là gì?")
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .explanation("Biến là vùng nhớ được đặt tên để lưu trữ dữ liệu.")
                .options(options)
                .selected(true)
                .build();

        AiSaveQuestionsRequest request = AiSaveQuestionsRequest.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questions(List.of(questionDTO))
                .build();

        int savedCount = aiQuestionBankServiceImpl.saveAiGeneratedQuestions(request, 101L);

        assertThat(savedCount).isEqualTo(1);

        ArgumentCaptor<Question> questionCaptor = ArgumentCaptor.forClass(Question.class);
        verify(questionRepository, times(1)).save(questionCaptor.capture());

        Question saved = questionCaptor.getValue();
        assertThat(saved.getContent()).isEqualTo("Khái niệm biến trong lập trình là gì?");
        assertThat(saved.isAiGenerated()).isTrue();
        assertThat(saved.isActive()).isTrue();
        assertThat(saved.getCreatedBy()).isEqualTo(teacher);
        assertThat(saved.getSubject()).isEqualTo(subject);
        assertThat(saved.getChapter()).isEqualTo(chapter);
        assertThat(saved.getOptions()).hasSize(4);
    }

    @Test
    @DisplayName("2. Không chọn câu hỏi nào (selected = false) -> ném BusinessRuleException")
    void testSaveAiGeneratedQuestions_NoSelectedQuestions() {
        when(userRepository.findById(101L)).thenReturn(Optional.of(teacher));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subject);
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapter);

        AiQuestionPreviewDTO questionDTO = AiQuestionPreviewDTO.builder()
                .content("Câu hỏi không được tích chọn")
                .selected(false)
                .build();

        AiSaveQuestionsRequest request = AiSaveQuestionsRequest.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questions(List.of(questionDTO))
                .build();

        assertThatThrownBy(() -> aiQuestionBankServiceImpl.saveAiGeneratedQuestions(request, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Vui lòng chọn ít nhất 1 câu hỏi để lưu");
    }

    @Test
    @DisplayName("3. Chương không thuộc Môn học -> ném BusinessRuleException (chống lệch dữ liệu)")
    void testSaveAiGeneratedQuestions_ChapterSubjectMismatch() {
        Subject anotherSubject = Subject.builder().id(99L).subjectName("Môn khác").build();
        Chapter mismatchedChapter = Chapter.builder().id(10L).subject(anotherSubject).build();

        when(userRepository.findById(101L)).thenReturn(Optional.of(teacher));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subject);
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(mismatchedChapter);

        AiSaveQuestionsRequest request = AiSaveQuestionsRequest.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questions(List.of(AiQuestionPreviewDTO.builder().content("Test").selected(true).build()))
                .build();

        assertThatThrownBy(() -> aiQuestionBankServiceImpl.saveAiGeneratedQuestions(request, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("không thuộc môn học");
    }

    @Test
    @DisplayName("4. Câu hỏi SINGLE_CHOICE nhưng có 2 đáp án đúng -> ném BusinessRuleException")
    void testSaveAiGeneratedQuestions_InvalidSingleChoice() {
        when(userRepository.findById(101L)).thenReturn(Optional.of(teacher));
        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subject);
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapter);

        List<AiOptionPreviewDTO> options = List.of(
                AiOptionPreviewDTO.builder().optionLabel(OptionLabel.A).optionContent("A").isCorrect(true).build(),
                AiOptionPreviewDTO.builder().optionLabel(OptionLabel.B).optionContent("B").isCorrect(true).build()
        );

        AiQuestionPreviewDTO questionDTO = AiQuestionPreviewDTO.builder()
                .content("Câu hỏi sai logic 1 đáp án")
                .questionType(QuestionType.SINGLE_CHOICE)
                .options(options)
                .selected(true)
                .build();

        AiSaveQuestionsRequest request = AiSaveQuestionsRequest.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questions(List.of(questionDTO))
                .build();

        assertThatThrownBy(() -> aiQuestionBankServiceImpl.saveAiGeneratedQuestions(request, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("phải có chính xác 1 đáp án đúng");
    }

    // =========================================================================
    // II. KIỂM THỬ CONTROLLER & REST API
    // =========================================================================

    @Test
    @DisplayName("5. GET /teacher/ai-generator - Trả về view và model attributes cần thiết")
    void testShowAiGeneratorPage_Success() throws Exception {
        when(subjectService.getSubjectsByTeacher(101L)).thenReturn(List.of(subject));

        pageMockMvc.perform(get("/teacher/ai-generator"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/ai-generator"))
                .andExpect(model().attributeExists("subjects", "questionTypes", "difficultyLevels", "teacherName"));
    }

    @Test
    @DisplayName("6. POST /api/teacher/ai/generate - Bóc tách PDF và trả về JSON danh sách câu hỏi xem trước")
    void testGenerateQuestions_RestApiSuccess() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "test.pdf", "application/pdf", "Valid pdf dummy content".getBytes());

        when(subjectService.getSubjectByIdAndTeacher(1L, 101L)).thenReturn(subject);
        when(chapterService.getChapterByIdAndTeacher(10L, 101L)).thenReturn(chapter);
        when(pdfExtractorService.extractText(any(), eq(1), eq(2))).thenReturn("Extracted clean textbook text");

        AiQuestionPreviewDTO preview = AiQuestionPreviewDTO.builder()
                .content("Câu hỏi sinh từ API?")
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.MEDIUM)
                .selected(true)
                .build();
        when(geminiAiService.generateQuestions(anyString(), eq(5), eq(DifficultyLevel.MEDIUM), eq(QuestionType.SINGLE_CHOICE)))
                .thenReturn(List.of(preview));

        restMockMvc.perform(multipart("/api/teacher/ai/generate")
                        .file(file)
                        .param("subjectId", "1")
                        .param("chapterId", "10")
                        .param("startPage", "1")
                        .param("endPage", "2")
                        .param("numQuestions", "5")
                        .param("difficultyLevel", "MEDIUM")
                        .param("questionType", "SINGLE_CHOICE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.totalGenerated").value(1))
                .andExpect(jsonPath("$.data[0].content").value("Câu hỏi sinh từ API?"));
    }

    @Test
    @DisplayName("7. POST /api/teacher/ai/generate - Thiếu tệp PDF -> trả về HTTP 400 Bad Request")
    void testGenerateQuestions_RestApiMissingFile() throws Exception {
        restMockMvc.perform(multipart("/api/teacher/ai/generate")
                        .param("subjectId", "1")
                        .param("chapterId", "10")
                        .param("startPage", "1")
                        .param("endPage", "2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Vui lòng chọn tệp tin PDF cần bóc tách!"));
    }

    @Test
    @DisplayName("8. POST /api/teacher/ai/save - Lưu hàng loạt câu hỏi thành công trả về HTTP 200")
    void testSaveQuestions_RestApiSuccess() throws Exception {
        when(aiQuestionBankService.saveAiGeneratedQuestions(any(AiSaveQuestionsRequest.class), eq(101L)))
                .thenReturn(3);

        AiSaveQuestionsRequest request = AiSaveQuestionsRequest.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questions(List.of(
                        AiQuestionPreviewDTO.builder().content("Câu 1").selected(true).build(),
                        AiQuestionPreviewDTO.builder().content("Câu 2").selected(true).build(),
                        AiQuestionPreviewDTO.builder().content("Câu 3").selected(true).build()
                ))
                .build();

        restMockMvc.perform(post("/api/teacher/ai/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.savedCount").value(3))
                .andExpect(jsonPath("$.redirectUrl").value("/teacher/questions?subjectId=1&chapterId=10"));
    }

    @Test
    @DisplayName("9. POST /api/teacher/ai/save - Danh sách câu hỏi rỗng -> trả về HTTP 400 Bad Request")
    void testSaveQuestions_RestApiEmptyList() throws Exception {
        AiSaveQuestionsRequest request = AiSaveQuestionsRequest.builder()
                .subjectId(1L)
                .chapterId(10L)
                .questions(new ArrayList<>())
                .build();

        restMockMvc.perform(post("/api/teacher/ai/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Danh sách câu hỏi không được để trống!"));
    }
}
