package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.ChapterFormDTO;
import com.exam.aiquiz.dto.ChapterResponseDTO;
import com.exam.aiquiz.dto.SubjectFormDTO;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.enums.UserStatus;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.ChapterService;
import com.exam.aiquiz.service.SubjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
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
class SubjectAndChapterModuleTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SubjectService subjectService;

    @Autowired
    private ChapterService chapterService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private ChapterRepository chapterRepository;

    @Autowired
    private QuestionRepository questionRepository;

    private User teacherA;
    private User teacherB;
    private CustomUserDetails teacherADetails;
    private CustomUserDetails teacherBDetails;

    @BeforeEach
    void setUp() {
        Role teacherRole = roleRepository.findByName(RoleName.ROLE_TEACHER)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_TEACHER, "Giảng viên")));

        teacherA = userRepository.save(User.builder()
                .username("teacher_unit_a_" + System.currentTimeMillis())
                .passwordHash("hashedPassA")
                .fullName("Giảng Viên A")
                .email("teacher_a_" + System.currentTimeMillis() + "@test.edu.vn")
                .role(teacherRole)
                .status(UserStatus.ACTIVE)
                .build());

        teacherB = userRepository.save(User.builder()
                .username("teacher_unit_b_" + System.currentTimeMillis())
                .passwordHash("hashedPassB")
                .fullName("Giảng Viên B")
                .email("teacher_b_" + System.currentTimeMillis() + "@test.edu.vn")
                .role(teacherRole)
                .status(UserStatus.ACTIVE)
                .build());

        teacherADetails = new CustomUserDetails(teacherA);
        teacherBDetails = new CustomUserDetails(teacherB);
    }

    @Test
    @DisplayName("1. Tạo môn học thành công với dữ liệu hợp lệ")
    void testCreateSubjectSuccess() {
        SubjectFormDTO dto = SubjectFormDTO.builder()
                .subjectCode("CS_TEST_101")
                .subjectName("Cấu Trúc Dữ Liệu & Giải Thuật")
                .description("Môn học nền tảng")
                .creditHours(4)
                .build();

        Subject created = subjectService.createSubject(dto, teacherA.getId());

        assertThat(created.getId()).isNotNull();
        assertThat(created.getSubjectCode()).isEqualTo("CS_TEST_101");
        assertThat(created.getTeacher().getId()).isEqualTo(teacherA.getId());
        assertThat(subjectRepository.existsBySubjectCode("CS_TEST_101")).isTrue();
    }

    @Test
    @DisplayName("2. Tạo môn học với mã môn trùng lặp -> Ném BusinessRuleException")
    void testCreateSubjectDuplicateCodeFails() {
        SubjectFormDTO dto1 = SubjectFormDTO.builder()
                .subjectCode("DUPLICATE_CODE")
                .subjectName("Môn học 1")
                .creditHours(3)
                .build();
        subjectService.createSubject(dto1, teacherA.getId());

        SubjectFormDTO dto2 = SubjectFormDTO.builder()
                .subjectCode("DUPLICATE_CODE")
                .subjectName("Môn học 2")
                .creditHours(3)
                .build();

        assertThatThrownBy(() -> subjectService.createSubject(dto2, teacherB.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("đã tồn tại trên hệ thống");
    }

    @Test
    @DisplayName("3. Cập nhật thông tin môn học thành công")
    void testUpdateSubjectSuccess() {
        SubjectFormDTO createDto = SubjectFormDTO.builder()
                .subjectCode("OLD_CODE")
                .subjectName("Tên Ban Đầu")
                .creditHours(2)
                .build();
        Subject created = subjectService.createSubject(createDto, teacherA.getId());

        SubjectFormDTO updateDto = SubjectFormDTO.builder()
                .subjectCode("NEW_CODE")
                .subjectName("Tên Đã Cập Nhật")
                .creditHours(3)
                .description("Mô tả mới")
                .build();

        Subject updated = subjectService.updateSubject(created.getId(), updateDto, teacherA.getId());

        assertThat(updated.getSubjectCode()).isEqualTo("NEW_CODE");
        assertThat(updated.getSubjectName()).isEqualTo("Tên Đã Cập Nhật");
        assertThat(updated.getCreditHours()).isEqualTo(3);
    }

    @Test
    @DisplayName("4. Giảng viên B cố tình cập nhật môn học của Giảng viên A -> Ném AccessDeniedException")
    void testUpdateSubjectUnauthorizedFails() {
        SubjectFormDTO createDto = SubjectFormDTO.builder()
                .subjectCode("OWNER_A_CODE")
                .subjectName("Môn của A")
                .creditHours(3)
                .build();
        Subject subjectA = subjectService.createSubject(createDto, teacherA.getId());

        SubjectFormDTO maliciousDto = SubjectFormDTO.builder()
                .subjectCode("HACK_CODE")
                .subjectName("B chiếm quyền")
                .creditHours(3)
                .build();

        assertThatThrownBy(() -> subjectService.updateSubject(subjectA.getId(), maliciousDto, teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("5. Xóa môn học đang có chương học liên kết -> Bị chặn toàn vẹn (BusinessRuleException)")
    void testDeleteSubjectWithChaptersFails() {
        SubjectFormDTO createDto = SubjectFormDTO.builder()
                .subjectCode("SUB_WITH_CH")
                .subjectName("Môn Học Có Chương")
                .creditHours(3)
                .build();
        Subject subject = subjectService.createSubject(createDto, teacherA.getId());

        ChapterFormDTO chapterDto = ChapterFormDTO.builder()
                .subjectId(subject.getId())
                .chapterNumber(1)
                .chapterTitle("Chương 1")
                .build();
        chapterService.createChapter(chapterDto, teacherA.getId());

        assertThatThrownBy(() -> subjectService.deleteSubject(subject.getId(), teacherA.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("vì đang có 1 chương học liên kết");
    }

    @Test
    @DisplayName("6. Tạo chương thuộc môn học thành công")
    void testCreateChapterSuccess() {
        Subject subject = subjectService.createSubject(SubjectFormDTO.builder()
                .subjectCode("MATH_101")
                .subjectName("Toán Rời Rạc")
                .creditHours(3)
                .build(), teacherA.getId());

        ChapterFormDTO chapterDto = ChapterFormDTO.builder()
                .subjectId(subject.getId())
                .chapterNumber(1)
                .chapterTitle("Logic Mệnh Đề và Tập Hợp")
                .description("Cơ bản về logic toán")
                .build();

        Chapter chapter = chapterService.createChapter(chapterDto, teacherA.getId());

        assertThat(chapter.getId()).isNotNull();
        assertThat(chapter.getChapterNumber()).isEqualTo(1);
        assertThat(chapter.getSubject().getId()).isEqualTo(subject.getId());
    }

    @Test
    @DisplayName("7. Giảng viên B cố tình tạo chương vào môn học của Giảng viên A -> Bị từ chối quyền")
    void testCreateChapterInOthersSubjectFails() {
        Subject subjectA = subjectService.createSubject(SubjectFormDTO.builder()
                .subjectCode("SUB_A_EXCLUSIVE")
                .subjectName("Môn Học Độc Quyền Của A")
                .creditHours(3)
                .build(), teacherA.getId());

        ChapterFormDTO chapterDto = ChapterFormDTO.builder()
                .subjectId(subjectA.getId())
                .chapterNumber(1)
                .chapterTitle("Chương do B cố tình chèn")
                .build();

        assertThatThrownBy(() -> chapterService.createChapter(chapterDto, teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("8. Không cho sửa hoặc xóa chương của giảng viên khác")
    void testUpdateOrDeleteChapterUnauthorizedFails() {
        Subject subjectA = subjectService.createSubject(SubjectFormDTO.builder()
                .subjectCode("SUB_A_CHAP_TEST")
                .subjectName("Môn A")
                .creditHours(3)
                .build(), teacherA.getId());

        Chapter chapter = chapterService.createChapter(ChapterFormDTO.builder()
                .subjectId(subjectA.getId())
                .chapterNumber(1)
                .chapterTitle("Chương 1 của A")
                .build(), teacherA.getId());

        // B cố tình sửa
        ChapterFormDTO updateDto = ChapterFormDTO.builder()
                .subjectId(subjectA.getId())
                .chapterNumber(1)
                .chapterTitle("B đã sửa")
                .build();

        assertThatThrownBy(() -> chapterService.updateChapter(chapter.getId(), updateDto, teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);

        // B cố tình xóa
        assertThatThrownBy(() -> chapterService.deleteChapter(chapter.getId(), teacherB.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("9. Xóa chương đang chứa câu hỏi -> Bị chặn toàn vẹn (BusinessRuleException)")
    void testDeleteChapterWithQuestionsFails() {
        Subject subject = subjectService.createSubject(SubjectFormDTO.builder()
                .subjectCode("SUB_Q_TEST")
                .subjectName("Môn Có Câu Hỏi")
                .creditHours(3)
                .build(), teacherA.getId());

        Chapter chapter = chapterService.createChapter(ChapterFormDTO.builder()
                .subjectId(subject.getId())
                .chapterNumber(1)
                .chapterTitle("Chương Chứa Câu Hỏi")
                .build(), teacherA.getId());

        // Thêm câu hỏi vào chương
        Question q = Question.builder()
                .content("Câu hỏi thử nghiệm ràng buộc?")
                .difficultyLevel(DifficultyLevel.EASY)
                .chapter(chapter)
                .createdBy(teacherA)
                .isActive(true)
                .build();
        questionRepository.save(q);

        assertThatThrownBy(() -> chapterService.deleteChapter(chapter.getId(), teacherA.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("vì đang có 1 câu hỏi liên kết");
    }

    @Test
    @DisplayName("10. API GET /teacher/api/chapters - Trả về 200 OK với giảng viên sở hữu")
    void testGetChaptersApiSuccess() throws Exception {
        Subject subject = subjectService.createSubject(SubjectFormDTO.builder()
                .subjectCode("API_SUB_1")
                .subjectName("Môn API")
                .creditHours(3)
                .build(), teacherA.getId());

        chapterService.createChapter(ChapterFormDTO.builder()
                .subjectId(subject.getId())
                .chapterNumber(1)
                .chapterTitle("Chương 1 API")
                .build(), teacherA.getId());

        mockMvc.perform(get("/teacher/api/chapters")
                .param("subjectId", subject.getId().toString())
                .with(user(teacherADetails)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].chapterTitle").value("Chương 1 API"))
                .andExpect(jsonPath("$[0].chapterNumber").value(1));
    }

    @Test
    @DisplayName("11. API GET /teacher/api/chapters - Trả về 403 Forbidden nếu giảng viên không sở hữu môn học")
    void testGetChaptersApiForbiddenForOtherTeacher() throws Exception {
        Subject subjectA = subjectService.createSubject(SubjectFormDTO.builder()
                .subjectCode("API_SUB_A_ONLY")
                .subjectName("Môn Riêng Của A")
                .creditHours(3)
                .build(), teacherA.getId());

        mockMvc.perform(get("/teacher/api/chapters")
                .param("subjectId", subjectA.getId().toString())
                .with(user(teacherBDetails)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("12. Giao diện MVC /teacher/subjects - Hiển thị danh sách môn học của Teacher")
    void testTeacherSubjectListMvc() throws Exception {
        subjectService.createSubject(SubjectFormDTO.builder()
                .subjectCode("MVC_SUB_TEST")
                .subjectName("Môn MVC Test")
                .creditHours(3)
                .build(), teacherA.getId());

        mockMvc.perform(get("/teacher/subjects")
                .with(user(teacherADetails)))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/subject/list"))
                .andExpect(model().attributeExists("subjects", "teacherName"));
    }

    @Test
    @DisplayName("13. Submit form tạo môn học qua POST /teacher/subjects/create có CSRF -> Redirect")
    void testCreateSubjectPostMvcSuccess() throws Exception {
        mockMvc.perform(post("/teacher/subjects/create")
                .param("subjectCode", "POST_TEST_CODE")
                .param("subjectName", "Môn Học Gửi Bằng POST")
                .param("creditHours", "3")
                .param("description", "Mô tả test")
                .with(csrf())
                .with(user(teacherADetails)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/subjects"))
                .andExpect(flash().attributeExists("successMessage"));

        assertThat(subjectRepository.existsBySubjectCode("POST_TEST_CODE")).isTrue();
    }
}
