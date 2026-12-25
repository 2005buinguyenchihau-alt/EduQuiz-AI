package com.exam.aiquiz.dto;

import com.exam.aiquiz.entity.Chapter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChapterFormDTO {

    private Long id;

    @NotNull(message = "Môn học không được để trống")
    private Long subjectId;

    @NotNull(message = "Số thứ tự chương không được để trống")
    @Min(value = 1, message = "Số thứ tự chương phải từ 1 trở lên")
    @Max(value = 100, message = "Số thứ tự chương tối đa là 100")
    private Integer chapterNumber;

    @NotBlank(message = "Tên chương không được để trống")
    @Size(min = 2, max = 200, message = "Tên chương phải từ 2 đến 200 ký tự")
    private String chapterTitle;

    @Size(max = 1000, message = "Mô tả không được vượt quá 1000 ký tự")
    private String description;

    public static ChapterFormDTO fromEntity(Chapter chapter) {
        if (chapter == null) {
            return null;
        }
        return ChapterFormDTO.builder()
                .id(chapter.getId())
                .subjectId(chapter.getSubject() != null ? chapter.getSubject().getId() : null)
                .chapterNumber(chapter.getChapterNumber())
                .chapterTitle(chapter.getChapterTitle())
                .description(chapter.getDescription())
                .build();
    }
}
