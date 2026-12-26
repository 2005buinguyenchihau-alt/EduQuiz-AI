package com.exam.aiquiz;

import com.exam.aiquiz.dto.ChapterFormDTO;
import com.exam.aiquiz.dto.ChapterResponseDTO;
import com.exam.aiquiz.dto.SubjectFormDTO;
import com.exam.aiquiz.entity.Chapter;
import com.exam.aiquiz.entity.Subject;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.impl.ChapterServiceImpl;
import com.exam.aiquiz.service.impl.SubjectServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubjectAndChapterServiceUnitTests {

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private ChapterRepository chapterRepository;

    @Mock
    private ExamRepository examRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private QuestionRepository questionRepository;

    @InjectMocks
    private SubjectServiceImpl subjectService;

    private ChapterServiceImpl chapterService;

    private User teacherA;
    private User teacherB;
    private Subject subjectA;
    private Chapter chapterA1;

    @BeforeEach
    void setUp() {
        chapterService = new ChapterServiceImpl(chapterRepository, questionRepository, subjectService);

        teacherA = User.builder().id(101L).username("teacherA").fullName("ThS. Giảng Viên A").build();
        teacherB = User.builder().id(102L).username("teacherB").fullName("ThS. Giảng Viên B").build();

        subjectA = Subject.builder()
                .id(1L)
                .subjectCode("CS101")
                .subjectName("Nhập Môn Lập Trình")
                .creditHours(3)
                .teacher(teacherA)
                .build();

        chapterA1 = Chapter.builder()
                .id(10L)
                .chapterNumber(1)
                .chapterTitle("Biến và Kiểu dữ liệu")
                .subject(subjectA)
                .build();
    }

    @Test
    @DisplayName("UNIT 1: Tạo môn học thành công với dữ liệu hợp lệ")
    void testCreateSubjectSuccess() {
        SubjectFormDTO dto = SubjectFormDTO.builder()
                .subjectCode("CS101")
                .subjectName("Nhập Môn Lập Trình")
                .creditHours(3)
                .build();

        when(subjectRepository.existsBySubjectCode("CS101")).thenReturn(false);
        when(userRepository.findById(101L)).thenReturn(Optional.of(teacherA));
        when(subjectRepository.save(any(Subject.class))).thenAnswer(invocation -> {
            Subject s = invocation.getArgument(0);
            s.setId(1L);
            return s;
        });

        Subject created = subjectService.createSubject(dto, 101L);

        assertThat(created).isNotNull();
        assertThat(created.getId()).isEqualTo(1L);
        assertThat(created.getSubjectCode()).isEqualTo("CS101");
        verify(subjectRepository).save(any(Subject.class));
    }

    @Test
    @DisplayName("UNIT 2: Tạo môn học thất bại khi trùng mã môn học")
    void testCreateSubjectDuplicateCodeFails() {
        SubjectFormDTO dto = SubjectFormDTO.builder()
                .subjectCode("CS101")
                .subjectName("Nhập Môn Lập Trình")
                .creditHours(3)
                .build();

        when(subjectRepository.existsBySubjectCode("CS101")).thenReturn(true);

        assertThatThrownBy(() -> subjectService.createSubject(dto, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("đã tồn tại trên hệ thống");

        verify(subjectRepository, never()).save(any(Subject.class));
    }

    @Test
    @DisplayName("UNIT 3: IDOR - Giảng viên B cố tình lấy thông tin môn học của Giảng viên A -> Bị từ chối (403)")
    void testGetSubjectUnauthorizedFails() {
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subjectA));

        assertThatThrownBy(() -> subjectService.getSubjectByIdAndTeacher(1L, 102L))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Bạn không có quyền truy cập hoặc quản lý môn học này");
    }

    @Test
    @DisplayName("UNIT 4: Cập nhật môn học thành công")
    void testUpdateSubjectSuccess() {
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subjectA));
        when(subjectRepository.existsBySubjectCodeAndIdNot("CS101_NEW", 1L)).thenReturn(false);
        when(subjectRepository.save(any(Subject.class))).thenAnswer(inv -> inv.getArgument(0));

        SubjectFormDTO updateDto = SubjectFormDTO.builder()
                .subjectCode("CS101_NEW")
                .subjectName("Lập Trình Cơ Bản")
                .creditHours(4)
                .build();

        Subject updated = subjectService.updateSubject(1L, updateDto, 101L);

        assertThat(updated.getSubjectCode()).isEqualTo("CS101_NEW");
        assertThat(updated.getSubjectName()).isEqualTo("Lập Trình Cơ Bản");
        assertThat(updated.getCreditHours()).isEqualTo(4);
    }

    @Test
    @DisplayName("UNIT 5: Ràng buộc xóa môn học - Thất bại khi đang có chương học liên kết")
    void testDeleteSubjectWithChaptersFails() {
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subjectA));
        when(chapterRepository.countBySubject_Id(1L)).thenReturn(3L);

        assertThatThrownBy(() -> subjectService.deleteSubject(1L, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("vì đang có 3 chương học liên kết");

        verify(subjectRepository, never()).delete(any(Subject.class));
    }

    @Test
    @DisplayName("UNIT 6: Ràng buộc xóa môn học - Thất bại khi đang có đề thi liên kết")
    void testDeleteSubjectWithExamsFails() {
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subjectA));
        when(chapterRepository.countBySubject_Id(1L)).thenReturn(0L);
        when(examRepository.countBySubject_Id(1L)).thenReturn(2L);

        assertThatThrownBy(() -> subjectService.deleteSubject(1L, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("vì đang có 2 đề thi liên kết");

        verify(subjectRepository, never()).delete(any(Subject.class));
    }

    @Test
    @DisplayName("UNIT 7: Xóa môn học thành công khi không có ràng buộc")
    void testDeleteSubjectSuccess() {
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subjectA));
        when(chapterRepository.countBySubject_Id(1L)).thenReturn(0L);
        when(examRepository.countBySubject_Id(1L)).thenReturn(0L);

        subjectService.deleteSubject(1L, 101L);

        verify(subjectRepository).delete(subjectA);
    }

    @Test
    @DisplayName("UNIT 8: IDOR - Giảng viên B cố tình tạo chương cho môn học của Giảng viên A -> Bị từ chối")
    void testCreateChapterInOthersSubjectFails() {
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subjectA));

        ChapterFormDTO chapterDto = ChapterFormDTO.builder()
                .subjectId(1L)
                .chapterNumber(1)
                .chapterTitle("Chương Hacking")
                .build();

        assertThatThrownBy(() -> chapterService.createChapter(chapterDto, 102L))
                .isInstanceOf(AccessDeniedException.class);

        verify(chapterRepository, never()).save(any(Chapter.class));
    }

    @Test
    @DisplayName("UNIT 9: Tạo chương thất bại khi trùng số thứ tự chương trong môn")
    void testCreateChapterDuplicateNumberFails() {
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subjectA));
        when(chapterRepository.existsBySubject_IdAndChapterNumber(1L, 1)).thenReturn(true);

        ChapterFormDTO chapterDto = ChapterFormDTO.builder()
                .subjectId(1L)
                .chapterNumber(1)
                .chapterTitle("Chương Trùng Số")
                .build();

        assertThatThrownBy(() -> chapterService.createChapter(chapterDto, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("đã tồn tại trong môn học");

        verify(chapterRepository, never()).save(any(Chapter.class));
    }

    @Test
    @DisplayName("UNIT 10: Tạo chương thành công với dữ liệu hợp lệ")
    void testCreateChapterSuccess() {
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subjectA));
        when(chapterRepository.existsBySubject_IdAndChapterNumber(1L, 2)).thenReturn(false);
        when(chapterRepository.save(any(Chapter.class))).thenAnswer(inv -> {
            Chapter c = inv.getArgument(0);
            c.setId(20L);
            return c;
        });

        ChapterFormDTO chapterDto = ChapterFormDTO.builder()
                .subjectId(1L)
                .chapterNumber(2)
                .chapterTitle("Cấu Trúc Điều Khiển")
                .build();

        Chapter created = chapterService.createChapter(chapterDto, 101L);

        assertThat(created).isNotNull();
        assertThat(created.getId()).isEqualTo(20L);
        assertThat(created.getChapterNumber()).isEqualTo(2);
        verify(chapterRepository).save(any(Chapter.class));
    }

    @Test
    @DisplayName("UNIT 11: IDOR - Giảng viên B cố tình cập nhật chương của Giảng viên A -> Bị từ chối")
    void testUpdateChapterUnauthorizedFails() {
        when(chapterRepository.findById(10L)).thenReturn(Optional.of(chapterA1));

        ChapterFormDTO updateDto = ChapterFormDTO.builder()
                .subjectId(1L)
                .chapterNumber(1)
                .chapterTitle("B Sửa Chương Của A")
                .build();

        assertThatThrownBy(() -> chapterService.updateChapter(10L, updateDto, 102L))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("UNIT 12: Ràng buộc xóa chương - Thất bại khi đang có câu hỏi liên kết")
    void testDeleteChapterWithQuestionsFails() {
        when(chapterRepository.findById(10L)).thenReturn(Optional.of(chapterA1));
        when(questionRepository.countByChapter_Id(10L)).thenReturn(5L);

        assertThatThrownBy(() -> chapterService.deleteChapter(10L, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("vì đang có 5 câu hỏi liên kết");

        verify(chapterRepository, never()).delete(any(Chapter.class));
    }

    @Test
    @DisplayName("UNIT 13: Xóa chương thành công khi không có câu hỏi")
    void testDeleteChapterSuccess() {
        when(chapterRepository.findById(10L)).thenReturn(Optional.of(chapterA1));
        when(questionRepository.countByChapter_Id(10L)).thenReturn(0L);

        chapterService.deleteChapter(10L, 101L);

        verify(chapterRepository).delete(chapterA1);
    }

    @Test
    @DisplayName("UNIT 14: Lấy danh sách chương trả về đúng DTO và số lượng câu hỏi")
    void testGetChaptersBySubjectReturnsDTO() {
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subjectA));
        when(chapterRepository.findBySubject_IdOrderByChapterNumberAsc(1L)).thenReturn(List.of(chapterA1));
        when(questionRepository.countByChapter_Id(10L)).thenReturn(15L);

        List<ChapterResponseDTO> list = chapterService.getChaptersBySubject(1L, 101L);

        assertThat(list).hasSize(1);
        assertThat(list.get(0).chapterNumber()).isEqualTo(1);
        assertThat(list.get(0).chapterTitle()).isEqualTo("Biến và Kiểu dữ liệu");
        assertThat(list.get(0).questionCount()).isEqualTo(15L);
        assertThat(list.get(0).subjectName()).isEqualTo("Nhập Môn Lập Trình");
    }

    @Test
    @DisplayName("UNIT 15: Chặn chuyển chương sang môn học khác khi chương đang có câu hỏi")
    void testUpdateChapterMoveSubjectWithQuestionsFails() {
        when(chapterRepository.findById(10L)).thenReturn(Optional.of(chapterA1));
        when(questionRepository.countByChapter_Id(10L)).thenReturn(3L);

        ChapterFormDTO moveDto = ChapterFormDTO.builder()
                .subjectId(2L)
                .chapterNumber(1)
                .chapterTitle("Chuyển môn không hợp lệ")
                .build();

        assertThatThrownBy(() -> chapterService.updateChapter(10L, moveDto, 101L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Không thể chuyển chương đang có 3 câu hỏi");
    }
}
