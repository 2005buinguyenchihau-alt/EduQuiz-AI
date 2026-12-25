package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.controller.AiAssistantRestController;
import com.exam.aiquiz.dto.AiChatRequestDTO;
import com.exam.aiquiz.entity.Role;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.repository.UserRepository;
import com.exam.aiquiz.service.AiAssistantService;
import com.exam.aiquiz.service.StudentExamService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AiAssistantRestControllerUnitTests {

    @Mock
    private AiAssistantService aiAssistantService;

    @Mock
    private StudentExamService studentExamService;

    @Mock
    private UserRepository userRepository;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        AiAssistantRestController controller = new AiAssistantRestController(
                aiAssistantService, studentExamService, userRepository);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("1. POST /api/ai/assistant/chat với ROLE_TEACHER thành công trả về HTTP 200")
    void testChat_TeacherSuccess() throws Exception {
        Authentication auth = new TestingAuthenticationToken("teacher", "pass", "ROLE_TEACHER");
        when(aiAssistantService.chat("Gợi ý câu hỏi", RoleName.ROLE_TEACHER))
                .thenReturn("Đây là câu hỏi gợi ý...");

        mockMvc.perform(post("/api/ai/assistant/chat")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AiChatRequestDTO("Gợi ý câu hỏi"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.reply").value("Đây là câu hỏi gợi ý..."))
                .andExpect(jsonPath("$.role").value("ROLE_TEACHER"));
    }

    @Test
    @DisplayName("2. POST /api/ai/assistant/chat với ROLE_STUDENT thành công")
    void testChat_StudentSuccess() throws Exception {
        Authentication auth = new TestingAuthenticationToken("student1", "pass", "ROLE_STUDENT");
        when(aiAssistantService.chat("Giải thích JOIN", RoleName.ROLE_STUDENT))
                .thenReturn("JOIN dùng để kết hợp bản ghi giữa hai bảng.");

        mockMvc.perform(post("/api/ai/assistant/chat")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AiChatRequestDTO("Giải thích JOIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.role").value("ROLE_STUDENT"));
    }

    @Test
    @DisplayName("3. POST /api/ai/assistant/chat với ROLE_ADMIN thành công")
    void testChat_AdminSuccess() throws Exception {
        Authentication auth = new TestingAuthenticationToken("admin", "pass", "ROLE_ADMIN");
        when(aiAssistantService.chat("Kiểm tra cấu hình", RoleName.ROLE_ADMIN))
                .thenReturn("Vui lòng kiểm tra biến GEMINI_API_KEY.");

        mockMvc.perform(post("/api/ai/assistant/chat")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AiChatRequestDTO("Kiểm tra cấu hình"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.role").value("ROLE_ADMIN"));
    }

    @Test
    @DisplayName("4. Tin nhắn rỗng -> trả về HTTP 400 Bad Request, không văng lỗi 500")
    void testChat_BlankMessageReturns400() throws Exception {
        Authentication auth = new TestingAuthenticationToken("teacher", "pass", "ROLE_TEACHER");

        mockMvc.perform(post("/api/ai/assistant/chat")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AiChatRequestDTO(""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    @DisplayName("5. Thiếu GEMINI_API_KEY (BusinessRuleException) -> trả về HTTP 400 thông báo thân thiện")
    void testChat_MissingApiKeyHandledGracefully() throws Exception {
        Authentication auth = new TestingAuthenticationToken("teacher", "pass", "ROLE_TEACHER");
        when(aiAssistantService.chat(anyString(), eq(RoleName.ROLE_TEACHER)))
                .thenThrow(new BusinessRuleException("Trợ lý AI chưa được cấu hình Google Gemini API Key"));

        mockMvc.perform(post("/api/ai/assistant/chat")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AiChatRequestDTO("Xin chào"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Trợ lý AI chưa được cấu hình Google Gemini API Key"));
    }

    @Test
    @DisplayName("6. Lỗi bất ngờ không mong muốn -> trả về HTTP 503 thân thiện, tuyệt đối không văng 500")
    void testChat_UnexpectedExceptionHandledWithout500() throws Exception {
        Authentication auth = new TestingAuthenticationToken("student1", "pass", "ROLE_STUDENT");
        when(aiAssistantService.chat(anyString(), eq(RoleName.ROLE_STUDENT)))
                .thenThrow(new RuntimeException("Connection reset"));

        mockMvc.perform(post("/api/ai/assistant/chat")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AiChatRequestDTO("Hỏi bài"))))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Trợ lý AI tạm thời gián đoạn. Vui lòng thử lại sau."));
    }

    @Test
    @DisplayName("7. Sinh viên đang có bài thi IN_PROGRESS -> chặn HTTP 403 Forbidden và không gọi AI service")
    void testChat_BlockedWhenStudentHasActiveExamAttempt() throws Exception {
        User student = User.builder()
                .id(201L)
                .username("student1")
                .passwordHash("hash")
                .fullName("Sinh Viên 1")
                .role(new Role(RoleName.ROLE_STUDENT, "Sinh viên"))
                .build();
        CustomUserDetails principal = new CustomUserDetails(student);
        Authentication auth = new TestingAuthenticationToken(principal, "pass", "ROLE_STUDENT");

        when(studentExamService.hasActiveInProgressAttempt(201L)).thenReturn(true);

        mockMvc.perform(post("/api/ai/assistant/chat")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AiChatRequestDTO("Giải hộ câu 1"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("đang trong thời gian làm bài thi")));

        verify(aiAssistantService, never()).chat(anyString(), eq(RoleName.ROLE_STUDENT));
    }
}
