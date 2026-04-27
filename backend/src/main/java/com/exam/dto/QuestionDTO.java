package com.exam.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class QuestionDTO {
    private Long id;
    
    @NotNull(message = "题目类型不能为空")
    private Integer questionType;
    
    @NotBlank(message = "题目内容不能为空")
    private String content;
    
    private String options;
    
    @NotBlank(message = "参考答案不能为空")
    private String answer;
    
    private String analysis;
    
    private Integer difficulty;
    
    private String knowledgePoint;
    
    private List<Long> tagIds;
    
    private String knowledgeTags;
    
    private Long creatorId;
    
    private Integer auditStatus;
}
