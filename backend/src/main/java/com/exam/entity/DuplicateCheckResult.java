package com.exam.entity;

import lombok.Data;

@Data
public class DuplicateCheckResult {
    private Long originalQuestionId;
    
    private String originalContent;
    
    private Long duplicateQuestionId;
    
    private String duplicateContent;
    
    private Double similarity;
    
    private String suggestion;
}
