package com.exam.aiquiz.service;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.enums.DifficultyLevel;

import java.util.List;
import java.util.Map;

public interface StudentPracticeService {

    List<PracticeSubjectOptionDTO> getAvailableSubjectsForPractice();

    List<PracticeChapterOptionDTO> getAvailableChaptersForSubject(Long subjectId, DifficultyLevel difficulty);

    PracticeSessionTakeDTO createPracticeSession(Long studentId, PracticeConfigRequestDTO req);

    PracticeSessionTakeDTO getPracticeTakeDetail(Long sessionId, Long studentId);

    PracticeSessionResultDTO submitPracticeSession(Long sessionId, Long studentId, Map<Long, List<Long>> answersByQuestion);

    PracticeSessionResultDTO getPracticeResult(Long sessionId, Long studentId);

    List<PracticeSessionSummaryDTO> getPracticeHistory(Long studentId);
}
