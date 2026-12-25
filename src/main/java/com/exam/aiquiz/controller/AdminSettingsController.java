package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.AiConnectionTestResultDTO;
import com.exam.aiquiz.dto.AiTestConnectionRequestDTO;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.AiConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminSettingsController {

    private final AiConfigService aiConfigService;

    @GetMapping("/admin/settings")
    public String showAiSettings(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        model.addAttribute("adminName", userDetails != null ? userDetails.getFullName() : "Quản trị viên");
        model.addAttribute("aiConfigured", aiConfigService.isAiConfigured());
        model.addAttribute("hasDatabaseKey", aiConfigService.hasDatabaseApiKey());
        model.addAttribute("maskedApiKey", aiConfigService.getMaskedApiKey());
        model.addAttribute("currentProvider", aiConfigService.getEffectiveProvider());
        model.addAttribute("currentBaseUrl", aiConfigService.getEffectiveBaseUrl());
        model.addAttribute("currentModel", aiConfigService.getEffectiveModel());
        model.addAttribute("keySource", aiConfigService.getKeySource());
        model.addAttribute("lastUpdatedAt", aiConfigService.getLastUpdatedAt());

        return "admin/settings";
    }

    @PostMapping("/admin/settings/ai")
    public String saveAiSettings(
            @RequestParam(value = "provider", required = false) String provider,
            @RequestParam(value = "apiKey", required = false) String apiKey,
            @RequestParam(value = "model", required = false) String model,
            @RequestParam(value = "baseUrl", required = false) String baseUrl,
            RedirectAttributes redirectAttributes) {
        try {
            if ((provider == null || provider.isBlank()) && (baseUrl == null || baseUrl.isBlank())) {
                aiConfigService.saveGeminiSettings(apiKey, model);
            } else {
                aiConfigService.saveAiSettings(provider, apiKey, model, baseUrl);
            }
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã lưu cấu hình AI thành công! Cấu hình đã có hiệu lực ngay lập tức mà không cần khởi động lại server.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/settings";
    }

    @PostMapping("/admin/settings/ai/clear")
    public String clearDatabaseApiKey(RedirectAttributes redirectAttributes) {
        aiConfigService.clearDatabaseApiKey();
        redirectAttributes.addFlashAttribute("successMessage",
                "Đã xóa API Key khỏi cơ sở dữ liệu. Hệ thống sẽ dùng biến môi trường/.env hoặc Ollama nếu đã chọn.");
        return "redirect:/admin/settings";
    }

    @PostMapping(
            value = "/api/admin/settings/ai/test",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @ResponseBody
    public ResponseEntity<AiConnectionTestResultDTO> testAiConnection(
            @RequestBody(required = false) AiTestConnectionRequestDTO request) {

        String candidateProvider = request != null ? request.getProvider() : null;
        String candidateKey = request != null ? request.getApiKey() : null;
        String candidateModel = request != null ? request.getModel() : null;
        String candidateBaseUrl = request != null ? request.getBaseUrl() : null;

        AiConnectionTestResultDTO result = ((candidateProvider == null || candidateProvider.isBlank())
                && (candidateBaseUrl == null || candidateBaseUrl.isBlank()))
                ? aiConfigService.testGeminiConnection(candidateKey, candidateModel)
                : aiConfigService.testAiConnection(candidateProvider, candidateKey, candidateModel, candidateBaseUrl);
        return ResponseEntity.ok(result);
    }

    @PostMapping(
            value = "/api/admin/settings/ai/models",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @ResponseBody
    public ResponseEntity<java.util.Map<String, Object>> listAiModels(
            @RequestBody(required = false) AiTestConnectionRequestDTO request) {
        try {
            String candidateProvider = request != null ? request.getProvider() : null;
            String candidateKey = request != null ? request.getApiKey() : null;
            String candidateBaseUrl = request != null ? request.getBaseUrl() : null;
            java.util.List<String> models = aiConfigService.listAvailableModels(candidateProvider, candidateKey, candidateBaseUrl);
            return ResponseEntity.ok(java.util.Map.of("success", true, "models", models));
        } catch (BusinessRuleException ex) {
            return ResponseEntity.badRequest().body(java.util.Map.of("success", false, "message", ex.getMessage()));
        }
    }
}
