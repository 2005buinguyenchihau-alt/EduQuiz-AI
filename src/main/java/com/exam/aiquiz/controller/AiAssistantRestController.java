package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.AiChatRequestDTO;
import com.exam.aiquiz.dto.AiChatResponseDTO;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.repository.UserRepository;
import com.exam.aiquiz.service.AiAssistantService;
import com.exam.aiquiz.service.StudentExamService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai/assistant")
@PreAuthorize("isAuthenticated()")
@Slf4j
public class AiAssistantRestController {

    private final AiAssistantService aiAssistantService;
    private final StudentExamService studentExamService;
    private final UserRepository userRepository;

    public AiAssistantRestController(AiAssistantService aiAssistantService) {
        this(aiAssistantService, null, null);
    }

    @Autowired
    public AiAssistantRestController(
            AiAssistantService aiAssistantService,
            StudentExamService studentExamService,
            UserRepository userRepository) {
        this.aiAssistantService = aiAssistantService;
        this.studentExamService = studentExamService;
        this.userRepository = userRepository;
    }

    @PostMapping(value = "/chat", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AiChatResponseDTO> chat(
            @Valid @RequestBody AiChatRequestDTO request,
            BindingResult bindingResult,
            Authentication authentication) {

        if (bindingResult.hasErrors()) {
            String firstError = bindingResult.getAllErrors().get(0).getDefaultMessage();
            return ResponseEntity.badRequest().body(AiChatResponseDTO.builder()
                    .success(false)
                    .message(firstError)
                    .build());
        }

        RoleName roleName = resolveRoleName(authentication);
        if (roleName == RoleName.ROLE_STUDENT && isStudentCurrentlyInActiveExam(authentication)) {
            log.warn("Chặn yêu cầu Trợ lý AI của sinh viên '{}' vì đang trong phiên thi IN_PROGRESS",
                    authentication != null ? authentication.getName() : "unknown");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(AiChatResponseDTO.builder()
                    .success(false)
                    .role(roleName.name())
                    .message("Bạn đang trong thời gian làm bài thi trực tuyến, Trợ lý AI tạm khóa để đảm bảo quy chế thi.")
                    .build());
        }

        String reply = aiAssistantService.chat(request.getMessage(), roleName);

        return ResponseEntity.ok(AiChatResponseDTO.builder()
                .success(true)
                .reply(reply)
                .role(roleName.name())
                .build());
    }

    private boolean isStudentCurrentlyInActiveExam(Authentication authentication) {
        if (studentExamService == null || authentication == null) {
            return false;
        }
        Long studentId = null;
        Object principal = authentication.getPrincipal();
        if (principal instanceof CustomUserDetails customUserDetails) {
            studentId = customUserDetails.getId();
        } else if (userRepository != null && authentication.getName() != null) {
            studentId = userRepository.findByUsername(authentication.getName())
                    .map(com.exam.aiquiz.entity.User::getId)
                    .orElse(null);
        }
        return studentId != null && studentExamService.hasActiveInProgressAttempt(studentId);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<AiChatResponseDTO> handleBusinessRuleException(BusinessRuleException ex) {
        log.warn("Trợ lý AI thông báo nghiệp vụ: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(AiChatResponseDTO.builder()
                .success(false)
                .message(ex.getMessage())
                .build());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<AiChatResponseDTO> handleUnexpectedException(Exception ex) {
        log.error("Lỗi ngoài dự kiến ở Trợ lý AI: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(AiChatResponseDTO.builder()
                .success(false)
                .message("Trợ lý AI tạm thời gián đoạn. Vui lòng thử lại sau.")
                .build());
    }

    private RoleName resolveRoleName(Authentication authentication) {
        if (authentication == null || authentication.getAuthorities() == null) {
            return RoleName.ROLE_STUDENT;
        }
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String auth = authority.getAuthority();
            if ("ROLE_ADMIN".equals(auth)) {
                return RoleName.ROLE_ADMIN;
            }
            if ("ROLE_TEACHER".equals(auth)) {
                return RoleName.ROLE_TEACHER;
            }
            if ("ROLE_STUDENT".equals(auth)) {
                return RoleName.ROLE_STUDENT;
            }
        }
        return RoleName.ROLE_STUDENT;
    }
}
