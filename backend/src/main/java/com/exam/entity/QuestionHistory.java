package com.exam.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("question_history")
public class QuestionHistory {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long questionId;
    
    private String operationType;
    
    private String beforeContent;
    
    private String afterContent;
    
    private String changeSummary;
    
    private Long operatorId;
    
    private String operatorName;
    
    @TableLogic
    private Integer deleted;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
