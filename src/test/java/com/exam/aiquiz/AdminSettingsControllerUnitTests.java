package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.controller.AdminSettingsController;
import com.exam.aiquiz.dto.AiConnectionTestResultDTO;
import com.exam.aiquiz.entity.Role;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.enums.UserStatus;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.AiConfigService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AdminSettingsControllerUnitTests {

    @Mock
    private AiConfigService aiConfigService;

    private MockMvc mockMvc;
    private CustomUserDetails adminDetails;

    @BeforeEach
    void setUp() {
        User admin = User.builder()
                .id(1L)
                .username("admin")
                .fullName("Quản Trị Viên")
                .email("admin@eduquiz.vn")
                .role(new Role(RoleName.ROLE_ADMIN, "Quản trị viên"))
                .status(UserStatus.ACTIVE)
                .build();
        adminDetails = new CustomUserDetails(admin);

        HandlerMethodArgumentResolver authPrincipalResolver = new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return parameter.hasParameterAnnotation(AuthenticationPrincipal.class);
            }

            @Override
            public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                          NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
                return adminDetails;
            }
        };

        AdminSettingsController controller = new AdminSettingsController(aiConfigService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(authPrincipalResolver)
                .build();
    }

    @Test
    @DisplayName("GET /admin/settings trả về masked key, tuyệt đối không đưa key thật vào model")
    void testShowAiSettings_MaskedKeyOnly() throws Exception {
        when(aiConfigService.isAiConfigured()).thenReturn(true);
        when(aiConfigService.hasDatabaseApiKey()).thenReturn(true);
        when(aiConfigService.getMaskedApiKey()).thenReturn("AIzaSy••••••••abcd");
        when(aiConfigService.getEffectiveModel()).thenReturn("gemini-2.5-flash");
        when(aiConfigService.getKeySource()).thenReturn("Cơ sở dữ liệu (Cài đặt Admin)");

        mockMvc.perform(get("/admin/settings"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/settings"))
                .andExpect(model().attribute("aiConfigured", true))
                .andExpect(model().attribute("maskedApiKey", "AIzaSy••••••••abcd"))
                .andExpect(model().attribute("currentModel", "gemini-2.5-flash"))
                .andExpect(model().attributeDoesNotExist("apiKey", "effectiveApiKey"));
    }

    @Test
    @DisplayName("POST /admin/settings/ai lưu key hợp lệ -> redirect kèm flash successMessage")
    void testSaveAiSettings_Success() throws Exception {
        mockMvc.perform(post("/admin/settings/ai")
                        .param("apiKey", "AIzaSyNewValidKey1234")
                        .param("model", "gemini-2.5-flash"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/settings"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(aiConfigService).saveGeminiSettings("AIzaSyNewValidKey1234", "gemini-2.5-flash");
    }

    @Test
    @DisplayName("POST /admin/settings/ai với key không hợp lệ -> redirect kèm flash errorMessage")
    void testSaveAiSettings_ValidationError() throws Exception {
        doThrow(new BusinessRuleException("API Key không hợp lệ"))
                .when(aiConfigService).saveGeminiSettings("your_google_gemini_api_key_here", "gemini-2.5-flash");

        mockMvc.perform(post("/admin/settings/ai")
                        .param("apiKey", "your_google_gemini_api_key_here")
                        .param("model", "gemini-2.5-flash"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/settings"))
                .andExpect(flash().attribute("errorMessage", "API Key không hợp lệ"));
    }

    @Test
    @DisplayName("POST /api/admin/settings/ai/test trả JSON kết quả ping Gemini")
    void testTestAiConnection_ReturnsJson() throws Exception {
        when(aiConfigService.testGeminiConnection("AIzaSyProbeKey", "gemini-2.5-flash"))
                .thenReturn(AiConnectionTestResultDTO.builder()
                        .success(true)
                        .statusCode(200)
                        .model("gemini-2.5-flash")
                        .reply("OK")
                        .message("Kết nối Google Gemini API thành công!")
                        .latencyMs(125)
                        .build());

        mockMvc.perform(post("/api/admin/settings/ai/test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"apiKey\":\"AIzaSyProbeKey\",\"model\":\"gemini-2.5-flash\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.reply").value("OK"));
    }
}
