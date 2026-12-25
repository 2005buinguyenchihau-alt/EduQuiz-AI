package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.dto.AiOptionPreviewDTO;
import com.exam.aiquiz.dto.AiQuestionPreviewDTO;
import com.exam.aiquiz.dto.AiSaveQuestionsRequest;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.OptionLabel;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.QuestionRepository;
import com.exam.aiquiz.repository.UserRepository;
import com.exam.aiquiz.service.AiQuestionBankService;
import com.exam.aiquiz.service.ChapterService;
import com.exam.aiquiz.service.SubjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiQuestionBankServiceImpl implements AiQuestionBankService {

    private final QuestionRepository questionRepository;
    private final SubjectService subjectService;
    private final ChapterService chapterService;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public int saveAiGeneratedQuestions(AiSaveQuestionsRequest request, Long teacherId) {
        if (teacherId == null) {
            throw new BusinessRuleException("Không tìm thấy thông tin giảng viên!");
        }

        User teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin giảng viên!"));

        // 1. Kiểm tra IDOR: Xác minh Subject & Chapter thuộc về giảng viên
        Subject subject = subjectService.getSubjectByIdAndTeacher(request.getSubjectId(), teacherId);
        Chapter chapter = chapterService.getChapterByIdAndTeacher(request.getChapterId(), teacherId);

        if (!chapter.getSubject().getId().equals(subject.getId())) {
            throw new BusinessRuleException("Chương '" + chapter.getChapterTitle()
                    + "' không thuộc môn học '" + subject.getSubjectName() + "'!");
        }

        // 2. Lọc danh sách câu hỏi được chọn
        List<AiQuestionPreviewDTO> selectedQuestions = request.getQuestions() != null
                ? request.getQuestions().stream().filter(AiQuestionPreviewDTO::isSelected).toList()
                : List.of();

        if (selectedQuestions.isEmpty()) {
            throw new BusinessRuleException("Vui lòng chọn ít nhất 1 câu hỏi để lưu vào Ngân hàng câu hỏi!");
        }

        int savedCount = 0;
        for (int i = 0; i < selectedQuestions.size(); i++) {
            AiQuestionPreviewDTO qDto = selectedQuestions.get(i);
            validateQuestion(qDto, i + 1);

            QuestionType qType = qDto.getQuestionType() != null ? qDto.getQuestionType() : QuestionType.SINGLE_CHOICE;
            DifficultyLevel diff = qDto.getDifficultyLevel() != null ? qDto.getDifficultyLevel() : DifficultyLevel.MEDIUM;

            Question question = Question.builder()
                    .content(qDto.getContent().trim())
                    .questionType(qType)
                    .difficultyLevel(diff)
                    .explanation(qDto.getExplanation() != null ? qDto.getExplanation().trim() : null)
                    .isAiGenerated(true)
                    .isActive(true)
                    .subject(subject)
                    .chapter(chapter)
                    .createdBy(teacher)
                    .build();

            for (AiOptionPreviewDTO optDto : qDto.getOptions()) {
                QuestionOption opt = QuestionOption.builder()
                        .optionLabel(optDto.getOptionLabel())
                        .content(optDto.getOptionContent().trim())
                        .isCorrect(optDto.isCorrect())
                        .build();
                question.addOption(opt);
            }

            questionRepository.save(question);
            savedCount++;
        }

        log.info("Giảng viên ID {} lưu thành công {} câu hỏi AI vào môn '{}' - chương '{}'",
                teacherId, savedCount, subject.getSubjectCode(), chapter.getChapterTitle());

        return savedCount;
    }

    private void validateQuestion(AiQuestionPreviewDTO q, int index) {
        if (q.getContent() == null || q.getContent().trim().isEmpty()) {
            throw new BusinessRuleException("Câu hỏi số " + index + " có nội dung bị để trống!");
        }

        List<AiOptionPreviewDTO> options = q.getOptions();
        if (options == null || options.size() < 2) {
            throw new BusinessRuleException("Câu hỏi số " + index + " phải có ít nhất 2 đáp án lựa chọn!");
        }

        OptionLabel[] allowedLabels = OptionLabel.values();
        for (int i = 0; i < options.size(); i++) {
            AiOptionPreviewDTO opt = options.get(i);
            if (opt.getOptionContent() == null || opt.getOptionContent().trim().isEmpty()) {
                throw new BusinessRuleException("Câu hỏi số " + index + ", đáp án thứ " + (i + 1) + " có nội dung bị để trống!");
            }
            if (opt.getOptionLabel() == null) {
                opt.setOptionLabel(allowedLabels[Math.min(i, allowedLabels.length - 1)]);
            }
        }

        long correctCount = options.stream().filter(AiOptionPreviewDTO::isCorrect).count();
        QuestionType type = q.getQuestionType() != null ? q.getQuestionType() : QuestionType.SINGLE_CHOICE;

        switch (type) {
            case SINGLE_CHOICE -> {
                if (correctCount != 1) {
                    throw new BusinessRuleException("Câu hỏi số " + index + " (1 đáp án đúng) phải có chính xác 1 đáp án đúng (hiện có "
                            + correctCount + " đáp án đúng)!");
                }
            }
            case MULTIPLE_CHOICE -> {
                if (correctCount < 2) {
                    throw new BusinessRuleException("Câu hỏi số " + index + " (nhiều đáp án đúng) phải có từ 2 đáp án đúng trở lên (hiện có "
                            + correctCount + " đáp án đúng)!");
                }
            }
            case TRUE_FALSE -> {
                if (options.size() != 2) {
                    throw new BusinessRuleException("Câu hỏi Đúng / Sai (câu số " + index + ") phải có chính xác 2 phương án lựa chọn!");
                }
                if (correctCount != 1) {
                    throw new BusinessRuleException("Câu hỏi Đúng / Sai (câu số " + index + ") phải có chính xác 1 đáp án đúng!");
                }
            }
        }
    }
}
