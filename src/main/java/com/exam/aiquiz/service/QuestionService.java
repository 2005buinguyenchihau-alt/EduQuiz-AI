package com.exam.aiquiz.service;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.Subject;
import org.springframework.data.domain.Page;

import java.util.List;

public interface QuestionService {

    /**
     * Tìm kiếm, lọc và phân trang danh sách câu hỏi của giảng viên
     */
    Page<QuestionResponseDTO> searchQuestions(QuestionFilterDTO filter, Long teacherId);

    /**
     * Tìm kiếm, lọc và phân trang danh sách câu hỏi trong kho dùng chung
     */
    Page<QuestionResponseDTO> searchSharedQuestions(QuestionFilterDTO filter, Long teacherId);

    /**
     * Lấy thông tin chi tiết của một câu hỏi (bao gồm các phương án và trạng thái sử dụng trong đề thi)
     */
    QuestionDetailResponseDTO getQuestionDetail(Long questionId, Long teacherId);

    /**
     * Lấy dữ liệu câu hỏi điền vào form chỉnh sửa
     */
    QuestionFormDTO getQuestionForEdit(Long questionId, Long teacherId);

    /**
     * Tạo mới một câu hỏi kèm danh sách phương án lựa chọn
     */
    QuestionDetailResponseDTO createQuestion(QuestionFormDTO dto, Long teacherId);

    /**
     * Cập nhật câu hỏi và danh sách phương án (có kiểm tra ràng buộc đề thi & kết quả thi)
     */
    QuestionDetailResponseDTO updateQuestion(Long questionId, QuestionFormDTO dto, Long teacherId);

    /**
     * Xóa câu hỏi (ngăn chặn nếu đã được đưa vào đề thi)
     */
    void deleteQuestion(Long questionId, Long teacherId);

    /**
     * Bật / tắt nhanh trạng thái hoạt động của câu hỏi
     */
    boolean toggleQuestionStatus(Long questionId, Long teacherId);

    /**
     * Bật / tắt trạng thái chia sẻ vào kho dùng chung (chỉ chủ sở hữu)
     */
    boolean toggleQuestionShare(Long questionId, Long teacherId);

    /**
     * Nhân bản (Clone) câu hỏi thành một bản mới để cập nhật cho các đề thi tương lai
     */
    QuestionDetailResponseDTO cloneQuestion(Long questionId, Long teacherId);

    /**
     * Nhân bản câu hỏi (của bản thân hoặc câu hỏi dùng chung đang hoạt động của giảng viên khác)
     * về môn học và chương mục đích thuộc sở hữu của giảng viên hiện tại
     */
    QuestionDetailResponseDTO cloneToSubjectChapter(Long questionId, Long targetSubjectId, Long targetChapterId, Long teacherId);

    /**
     * Lấy danh sách môn học có câu hỏi đang chia sẻ công khai trong kho dùng chung
     */
    List<Subject> getSharedQuestionSubjects();

    /**
     * Đếm tổng số câu hỏi thuộc sở hữu của giảng viên
     */
    long countQuestionsByTeacher(Long teacherId);

    /**
     * Lấy thống kê tổng quan ngân hàng câu hỏi của giảng viên (tổng số, hoạt động, AI tạo, đang sử dụng/khóa)
     */
    QuestionStatsDTO getQuestionStatsByTeacher(Long teacherId);
}
