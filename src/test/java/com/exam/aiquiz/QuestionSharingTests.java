package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.*;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.ChapterService;
import com.exam.aiquiz.service.ExamService;
import com.exam.aiquiz.service.QuestionService;
import com.exam.aiquiz.service.SubjectService;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class QuestionSharingTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private QuestionService questionService;

    @Autowired
    private SubjectService subjectService;

    @Autowired
    private ChapterService chapterService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private ExamService examService;

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private ExamVariantRepository examVariantRepository;

    @Autowired
    private ExamVariantQuestionRepository examVariantQuestionRepository;

    private User teacherA;
    private User teacherB;
    private CustomUserDetails teacherADetails;
    private CustomUserDetails teacherBDetails;

    private Subject subjectA;
    private Chapter chapterA1;
    private Subject subjectB;
    private Chapter chapterB1;
    private Subject subjectB2;
    private Chapter chapterB2_1;

    private Question qSharedActiveAi;
    private Question qSharedInactive;
    private Question qPrivateActive;
    private Question qTeacherBOwn;
    private String uniqueToken;

    @BeforeEach
    void setUp() {
        long suffix = System.nanoTime();
        uniqueToken = "SHARE_TOK_" + suffix;

        Role teacherRole = roleRepository.findByName(RoleName.ROLE_TEACHER)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_TEACHER, "Giảng viên")));

        teacherA = userRepository.save(User.builder()
                .username("share_tva_" + suffix)
                .passwordHash("hashedA")
                .fullName("ThS. Chia Sẻ A")
                .email("share_a_" + suffix + "@eduquiz.vn")
                .role(teacherRole)
                .status(UserStatus.ACTIVE)
                .build());

        teacherB = userRepository.save(User.builder()
                .username("share_tvb_" + suffix)
                .passwordHash("hashedB")
                .fullName("TS. Tái Sử Dụng B")
                .email("share_b_" + suffix + "@eduquiz.vn")
                .role(teacherRole)
                .status(UserStatus.ACTIVE)
                .build());

        teacherADetails = new CustomUserDetails(teacherA);
        teacherBDetails = new CustomUserDetails(teacherB);

        subjectA = subjectService.createSubject(SubjectFormDTO.builder()
                .subjectCode("SH_A_" + suffix)
                .subjectName("Môn Chia Sẻ A")
                .creditHours(3)
                .build(), teacherA.getId());
        chapterA1 = chapterService.createChapter(ChapterFormDTO.builder()
                .subjectId(subjectA.getId())
                .chapterNumber(1)
                .chapterTitle("Chương A1")
                .build(), teacherA.getId());

        subjectB = subjectService.createSubject(SubjectFormDTO.builder()
                .subjectCode("SH_B1_" + suffix)
                .subjectName("Môn Đích B1")
                .creditHours(3)
                .build(), teacherB.getId());
        chapterB1 = chapterService.createChapter(ChapterFormDTO.builder()
                .subjectId(subjectB.getId())
                .chapterNumber(1)
                .chapterTitle("Chương B1")
                .build(), teacherB.getId());

        subjectB2 = subjectService.createSubject(SubjectFormDTO.builder()
                .subjectCode("SH_B2_" + suffix)
                .subjectName("Môn Đích B2")
                .creditHours(3)
                .build(), teacherB.getId());
        chapterB2_1 = chapterService.createChapter(ChapterFormDTO.builder()
                .subjectId(subjectB2.getId())
                .chapterNumber(1)
                .chapterTitle("Chương B2-1")
                .build(), teacherB.getId());

        qSharedActiveAi = saveQuestion(subjectA, chapterA1, teacherA,
                uniqueToken + " Câu hỏi chia sẻ công khai AI",
                true, true, true);

        qSharedInactive = saveQuestion(subjectA, chapterA1, teacherA,
                uniqueToken + " Câu hỏi chia sẻ nhưng ngừng hoạt động",
                true, false, false);

        qPrivateActive = saveQuestion(subjectA, chapterA1, teacherA,
                uniqueToken + " Câu hỏi riêng tư của A",
                false, true, false);

        qTeacherBOwn = saveQuestion(subjectB, chapterB1, teacherB,
                uniqueToken + " Câu hỏi riêng của B",
                false, true, true);
    }

    private Question saveQuestion(Subject subject, Chapter chapter, User creator,
                                  String content, boolean shared, boolean active, boolean aiGenerated) {
        Question q = Question.builder()
                .content(content)
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.MEDIUM)
                .explanation("Giải thích cho: " + content)
                .isShared(shared)
                .isActive(active)
                .isAiGenerated(aiGenerated)
                .subject(subject)
                .chapter(chapter)
                .createdBy(creator)
                .build();
        q.addOption(QuestionOption.builder().optionLabel(OptionLabel.A).content("Đáp án đúng").isCorrect(true).build());
        q.addOption(QuestionOption.builder().optionLabel(OptionLabel.B).content("Đáp án sai").isCorrect(false).build());
        return questionRepository.saveAndFlush(q);
    }

    @Test
    @DisplayName("1. Specification lọc MINE, SHARED, includeSharedBank, isAiGenerated và isShared chính xác")
    void testSpecificationScopesAndFilters() {
        // MINE scope của B: chỉ thấy câu của B
        QuestionFilterDTO mineFilter = QuestionFilterDTO.builder()
                .bankScope("MINE")
                .keyword(uniqueToken)
                .build();
        Page<QuestionResponseDTO> minePage = questionService.searchQuestions(mineFilter, teacherB.getId());
        assertThat(minePage.getContent())
                .extracting(QuestionResponseDTO::getId)
                .containsExactly(qTeacherBOwn.getId());

        // SHARED scope cho B: chỉ thấy câu isShared=true && isActive=true (qSharedActiveAi)
        // Không bao giờ trả về qSharedInactive hoặc qPrivateActive, kể cả truyền isActive=false
        QuestionFilterDTO sharedFilter = QuestionFilterDTO.builder()
                .bankScope("SHARED")
                .keyword(uniqueToken)
                .isActive(false)
                .isShared(false)
                .build();
        Page<QuestionResponseDTO> sharedPage = questionService.searchQuestions(sharedFilter, teacherB.getId());
        assertThat(sharedPage.getContent())
                .extracting(QuestionResponseDTO::getId)
                .containsExactly(qSharedActiveAi.getId());

        QuestionResponseDTO sharedDto = sharedPage.getContent().get(0);
        assertThat(sharedDto.isShared()).isTrue();
        assertThat(sharedDto.isOwner()).isFalse();
        assertThat(sharedDto.isCanEdit()).isFalse();
        assertThat(sharedDto.isCanDelete()).isFalse();
        assertThat(sharedDto.isCanManageStatus()).isFalse();
        assertThat(sharedDto.isCanClone()).isTrue();

        // includeSharedBank=true cho B: thấy câu của B + câu shared active của A
        QuestionFilterDTO combinedFilter = QuestionFilterDTO.builder()
                .bankScope("MINE")
                .includeSharedBank(true)
                .keyword(uniqueToken)
                .build();
        Page<QuestionResponseDTO> combinedPage = questionService.searchQuestions(combinedFilter, teacherB.getId());
        assertThat(combinedPage.getContent())
                .extracting(QuestionResponseDTO::getId)
                .containsExactlyInAnyOrder(qTeacherBOwn.getId(), qSharedActiveAi.getId());

        // Lọc isAiGenerated=false trong MINE của A
        QuestionFilterDTO aiFalseFilter = QuestionFilterDTO.builder()
                .bankScope("MINE")
                .isAiGenerated(false)
                .keyword(uniqueToken)
                .build();
        Page<QuestionResponseDTO> aiFalsePage = questionService.searchQuestions(aiFalseFilter, teacherA.getId());
        assertThat(aiFalsePage.getContent())
                .extracting(QuestionResponseDTO::getId)
                .containsExactlyInAnyOrder(qSharedInactive.getId(), qPrivateActive.getId());

        // Lọc isShared=true trong MINE của A
        QuestionFilterDTO sharedOnlyMine = QuestionFilterDTO.builder()
                .bankScope("MINE")
                .isShared(true)
                .keyword(uniqueToken)
                .build();
        Page<QuestionResponseDTO> sharedOnlyMinePage = questionService.searchQuestions(sharedOnlyMine, teacherA.getId());
        assertThat(sharedOnlyMinePage.getContent())
                .extracting(QuestionResponseDTO::getId)
                .containsExactlyInAnyOrder(qSharedActiveAi.getId(), qSharedInactive.getId());
    }

    @Test
    @DisplayName("2. IDOR: Non-owner chỉ xem chi tiết câu hỏi khi isShared=true && isActive=true; bị chặn sửa/xóa/toggle")
    void testIdorRulesForDetailEditDeleteToggle() {
        // Non-owner xem chi tiết câu shared + active -> thành công, canEdit=false, canDelete=false, owner=false
        QuestionDetailResponseDTO detail = questionService.getQuestionDetail(qSharedActiveAi.getId(), teacherB.getId());
        assertThat(detail.getId()).isEqualTo(qSharedActiveAi.getId());
        assertThat(detail.isShared()).isTrue();
        assertThat(detail.isOwner()).isFalse();
        assertThat(detail.isCanEdit()).isFalse();
        assertThat(detail.isCanDelete()).isFalse();
        assertThat(detail.isCanManageStatus()).isFalse();
        assertThat(detail.isCanClone()).isTrue();

        // Non-owner xem câu shared nhưng INACTIVE -> AccessDeniedException
        assertThatThrownBy(() -> questionService.getQuestionDetail(qSharedInactive.getId(), teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);

        // Non-owner xem câu PRIVATE -> AccessDeniedException
        assertThatThrownBy(() -> questionService.getQuestionDetail(qPrivateActive.getId(), teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);

        // Non-owner KHÔNG thể edit / update / delete / toggleStatus / toggleShare / clone(2-arg) dù câu hỏi đang shared
        assertThatThrownBy(() -> questionService.getQuestionForEdit(qSharedActiveAi.getId(), teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);

        QuestionFormDTO maliciousForm = QuestionFormDTO.builder()
                .subjectId(subjectB.getId())
                .chapterId(chapterB1.getId())
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .content("Cố tình sửa")
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("1").isCorrect(true).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("2").isCorrect(false).build()
                ))
                .build();
        assertThatThrownBy(() -> questionService.updateQuestion(qSharedActiveAi.getId(), maliciousForm, teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> questionService.deleteQuestion(qSharedActiveAi.getId(), teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> questionService.toggleQuestionStatus(qSharedActiveAi.getId(), teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> questionService.toggleQuestionShare(qSharedActiveAi.getId(), teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> questionService.cloneQuestion(qSharedActiveAi.getId(), teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("3. Clone câu hỏi dùng chung sang môn & chương của Giảng viên B + kiểm tra IDOR môn đích")
    void testCloneToSubjectChapter_SuccessAndIdorProtection() {
        // B clone câu hỏi shared+active của A về môn subjectB2 / chapterB2_1 của B
        QuestionDetailResponseDTO cloned = questionService.cloneToSubjectChapter(
                qSharedActiveAi.getId(), subjectB2.getId(), chapterB2_1.getId(), teacherB.getId());

        assertThat(cloned.getId()).isNotNull().isNotEqualTo(qSharedActiveAi.getId());
        assertThat(cloned.getSubjectId()).isEqualTo(subjectB2.getId());
        assertThat(cloned.getChapterId()).isEqualTo(chapterB2_1.getId());
        assertThat(cloned.isOwner()).isTrue();
        assertThat(cloned.isCanEdit()).isTrue();
        assertThat(cloned.isCanDelete()).isTrue();
        assertThat(cloned.isShared()).isFalse();
        assertThat(cloned.getContent()).contains("(Bản sao)");
        assertThat(cloned.getOptions()).hasSize(2);

        // B cố clone vào môn của A -> AccessDeniedException
        assertThatThrownBy(() -> questionService.cloneToSubjectChapter(
                qSharedActiveAi.getId(), subjectA.getId(), chapterA1.getId(), teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);

        // B cố clone vào cặp môn B1 + chương B2-1 (lệch môn) -> BusinessRuleException
        assertThatThrownBy(() -> questionService.cloneToSubjectChapter(
                qSharedActiveAi.getId(), subjectB.getId(), chapterB2_1.getId(), teacherB.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("không thuộc môn học");

        // B cố clone câu hỏi shared nhưng INACTIVE -> AccessDeniedException
        assertThatThrownBy(() -> questionService.cloneToSubjectChapter(
                qSharedInactive.getId(), subjectB.getId(), chapterB1.getId(), teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);

        // B cố clone câu hỏi PRIVATE -> AccessDeniedException
        assertThatThrownBy(() -> questionService.cloneToSubjectChapter(
                qPrivateActive.getId(), subjectB.getId(), chapterB1.getId(), teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("4. Owner tạo/sửa/toggleShare câu hỏi với isShared hoạt động chính xác")
    void testOwnerCreateUpdateToggleShare() {
        QuestionFormDTO createForm = QuestionFormDTO.builder()
                .subjectId(subjectA.getId())
                .chapterId(chapterA1.getId())
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.EASY)
                .content("Câu mới chia sẻ ngay")
                .isActive(true)
                .isShared(true)
                .options(List.of(
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("Đúng").isCorrect(true).build(),
                        QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("Sai").isCorrect(false).build()
                ))
                .build();

        QuestionDetailResponseDTO created = questionService.createQuestion(createForm, teacherA.getId());
        assertThat(created.isShared()).isTrue();

        QuestionFormDTO editForm = questionService.getQuestionForEdit(created.getId(), teacherA.getId());
        assertThat(editForm.isShared()).isTrue();

        boolean afterFirstToggle = questionService.toggleQuestionShare(created.getId(), teacherA.getId());
        assertThat(afterFirstToggle).isFalse();

        boolean afterSecondToggle = questionService.toggleQuestionShare(created.getId(), teacherA.getId());
        assertThat(afterSecondToggle).isTrue();
    }

    @Test
    @DisplayName("5. MockMvc UI & Security: Kho dùng chung, trang chi tiết non-owner và chặn IDOR POST")
    void testMockMvcSharedBankUiAndSecurity() throws Exception {
        // Teacher B xem Kho dùng chung (lọc theo keyword để test chính xác trên UI)
        mockMvc.perform(get("/teacher/questions")
                        .param("bankScope", "SHARED")
                        .param("keyword", uniqueToken)
                        .with(user(teacherBDetails)))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/question/list"))
                .andExpect(content().string(Matchers.containsString("Kho dùng chung")))
                .andExpect(content().string(Matchers.containsString(qSharedActiveAi.getContent())))
                .andExpect(content().string(Matchers.containsString("Về kho tôi")))
                .andExpect(content().string(Matchers.not(Matchers.containsString(qSharedInactive.getContent()))))
                .andExpect(content().string(Matchers.not(Matchers.containsString(qPrivateActive.getContent()))))
                .andExpect(content().string(Matchers.not(Matchers.containsString("/questions/" + qSharedActiveAi.getId() + "/edit"))))
                .andExpect(content().string(Matchers.not(Matchers.containsString("/questions/" + qSharedActiveAi.getId() + "/toggle-status"))));

        // Teacher B xem chi tiết câu hỏi shared+active -> 200, thấy nút nhân bản về môn của tôi, KHÔNG thấy Chỉnh sửa / Xóa
        mockMvc.perform(get("/teacher/questions/" + qSharedActiveAi.getId())
                        .with(user(teacherBDetails)))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/question/detail"))
                .andExpect(content().string(Matchers.containsString("Chia sẻ dùng chung")))
                .andExpect(content().string(Matchers.containsString("Nhân bản về môn học của tôi")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("/questions/" + qSharedActiveAi.getId() + "/edit"))))
                .andExpect(content().string(Matchers.not(Matchers.containsString("/questions/" + qSharedActiveAi.getId() + "/delete"))));

        // Teacher B cố xem câu hỏi inactive hoặc private -> 403 Forbidden
        mockMvc.perform(get("/teacher/questions/" + qSharedInactive.getId()).with(user(teacherBDetails)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/teacher/questions/" + qPrivateActive.getId()).with(user(teacherBDetails)))
                .andExpect(status().isForbidden());

        // Teacher B cố gọi các endpoint ghi trên câu hỏi của A -> 403 Forbidden
        mockMvc.perform(get("/teacher/questions/" + qSharedActiveAi.getId() + "/edit").with(user(teacherBDetails)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/teacher/questions/" + qSharedActiveAi.getId() + "/delete").with(csrf()).with(user(teacherBDetails)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/teacher/questions/" + qSharedActiveAi.getId() + "/toggle-status").with(csrf()).with(user(teacherBDetails)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/teacher/questions/" + qSharedActiveAi.getId() + "/toggle-share").with(csrf()).with(user(teacherBDetails)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/teacher/questions/" + qSharedActiveAi.getId() + "/clone").with(csrf()).with(user(teacherBDetails)))
                .andExpect(status().isForbidden());

        // Teacher B clone câu hỏi shared về môn subjectB2 / chapterB2_1 của mình
        MvcResult cloneResult = mockMvc.perform(post("/teacher/questions/" + qSharedActiveAi.getId() + "/clone-to-bank")
                        .param("targetSubjectId", subjectB2.getId().toString())
                        .param("targetChapterId", chapterB2_1.getId().toString())
                        .with(csrf())
                        .with(user(teacherBDetails)))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"))
                .andReturn();

        String redirectedUrl = cloneResult.getResponse().getRedirectedUrl();
        assertThat(redirectedUrl).matches("/teacher/questions/\\d+/edit");

        // Teacher B cố clone về môn của A qua HTTP POST -> 403 Forbidden
        mockMvc.perform(post("/teacher/questions/" + qSharedActiveAi.getId() + "/clone-to-bank")
                        .param("targetSubjectId", subjectA.getId().toString())
                        .param("targetChapterId", chapterA1.getId().toString())
                        .with(csrf())
                        .with(user(teacherBDetails)))
                .andExpect(status().isForbidden());

        // Teacher A tạo câu hỏi với shared=true qua form POST
        mockMvc.perform(post("/teacher/questions/create")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("subjectId", subjectA.getId().toString())
                        .param("chapterId", chapterA1.getId().toString())
                        .param("questionType", "SINGLE_CHOICE")
                        .param("difficultyLevel", "EASY")
                        .param("content", uniqueToken + " Tạo qua form có chia sẻ")
                        .param("active", "true")
                        .param("shared", "true")
                        .param("options[0].optionLabel", "A")
                        .param("options[0].content", "Đáp án A")
                        .param("options[0].correct", "true")
                        .param("options[1].optionLabel", "B")
                        .param("options[1].content", "Đáp án B")
                        .param("options[1].correct", "false")
                        .with(csrf())
                        .with(user(teacherADetails)))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));
    }

    @Test
    @DisplayName("6. Cross-module ExamServiceImpl: Chọn câu hỏi dùng chung liên môn/liên GV và chặn IDOR câu riêng tư/ngừng hoạt động")
    void testCrossCourseAvailableAndAddManualQuestionsWithIdor() {
        Exam examB = examService.createExam(ExamFormDTO.builder()
                .title("Đề thi tái sử dụng " + uniqueToken)
                .subjectId(subjectB.getId())
                .durationMinutes(30)
                .passScore(5.0)
                .build(), teacherB.getId());

        List<AvailableQuestionDTO> available = examService.getAvailableQuestionsForExam(
                examB.getId(), null, null, uniqueToken, teacherB.getId());

        assertThat(available)
                .extracting(AvailableQuestionDTO::getId)
                .containsExactlyInAnyOrder(qTeacherBOwn.getId(), qSharedActiveAi.getId());

        AvailableQuestionDTO sharedAvailable = available.stream()
                .filter(a -> a.getId().equals(qSharedActiveAi.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(sharedAvailable.isShared()).isTrue();
        assertThat(sharedAvailable.getOwnerName()).isEqualTo(teacherA.getFullName());
        assertThat(sharedAvailable.isOwnedByCurrentTeacher()).isFalse();

        // Teacher B thêm thành công câu hỏi của B + câu hỏi shared+active của A
        examService.addManualQuestions(examB.getId(), List.of(qTeacherBOwn.getId(), qSharedActiveAi.getId()), teacherB.getId());
        ExamDetailResponseDTO examDetail = examService.getExamDetail(examB.getId(), teacherB.getId());
        assertThat(examDetail.getTotalQuestions()).isEqualTo(2);

        // Teacher B cố thêm câu hỏi private hoặc shared-inactive của A -> AccessDeniedException
        assertThatThrownBy(() -> examService.addManualQuestions(
                examB.getId(), List.of(qPrivateActive.getId()), teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> examService.addManualQuestions(
                examB.getId(), List.of(qSharedInactive.getId()), teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("7. Cross-module ExamVariantQuestion protection: QuestionServiceImpl chặn xóa/sửa/tắt câu hỏi đang dùng trong ExamVariant")
    void testExamVariantProtectionInQuestionService() {
        Exam examA = examService.createExam(ExamFormDTO.builder()
                .title("Đề đa mã bảo vệ câu hỏi " + uniqueToken)
                .subjectId(subjectA.getId())
                .durationMinutes(30)
                .passScore(5.0)
                .build(), teacherA.getId());

        ExamVariant variant = examVariantRepository.saveAndFlush(ExamVariant.builder()
                .exam(examA)
                .variantCode("101")
                .build());
        examVariantQuestionRepository.saveAndFlush(ExamVariantQuestion.builder()
                .variant(variant)
                .question(qSharedActiveAi)
                .questionOrder(1)
                .points(10.0)
                .build());

        // Đang ở DRAFT variant: không thể xóa, nhưng vẫn có thể sửa
        QuestionDetailResponseDTO draftDetail = questionService.getQuestionDetail(qSharedActiveAi.getId(), teacherA.getId());
        assertThat(draftDetail.isCanDelete()).isFalse();
        assertThat(draftDetail.isCanEdit()).isTrue();
        assertThat(draftDetail.getExamUsageCount()).isEqualTo(1L);

        assertThatThrownBy(() -> questionService.deleteQuestion(qSharedActiveAi.getId(), teacherA.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("đang được sử dụng");

        // Chuyển đề sang PUBLISHED -> không thể sửa và không thể tắt kích hoạt
        examA.setStatus(ExamStatus.PUBLISHED);
        examRepository.saveAndFlush(examA);

        QuestionDetailResponseDTO publishedDetail = questionService.getQuestionDetail(qSharedActiveAi.getId(), teacherA.getId());
        assertThat(publishedDetail.isCanEdit()).isFalse();
        assertThat(publishedDetail.isCanDelete()).isFalse();

        QuestionFormDTO editForm = questionService.getQuestionForEdit(qSharedActiveAi.getId(), teacherA.getId());
        assertThatThrownBy(() -> questionService.updateQuestion(qSharedActiveAi.getId(), editForm, teacherA.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("PUBLISHED");

        assertThatThrownBy(() -> questionService.toggleQuestionStatus(qSharedActiveAi.getId(), teacherA.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("PUBLISHED");

        // Chủ sở hữu vẫn có thể toggleShare bình thường
        boolean toggledShare = questionService.toggleQuestionShare(qSharedActiveAi.getId(), teacherA.getId());
        assertThat(toggledShare).isFalse();
    }
}
