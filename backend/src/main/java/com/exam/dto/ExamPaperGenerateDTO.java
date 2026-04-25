package com.exam.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class ExamPaperGenerateDTO {
    @NotBlank(message = "试卷名称不能为空")
    private String paperName;
    
    @NotNull(message = "总分不能为空")
    private Integer totalScore;
    
    @NotNull(message = "考试时长不能为空")
    private Integer duration;
    
    private List<QuestionRuleDTO> questionRules;
}

@Data
class QuestionRuleDTO {
    private Integer questionType;
    private String knowledgePoint;
    private Integer difficulty;
    private Integer count;
    private Integer scorePerQuestion;
}
