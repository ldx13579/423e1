package com.exam.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("exam_record")
public class ExamRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long studentId;
    
    private Long paperId;
    
    private LocalDateTime startTime;
    
    private LocalDateTime endTime;
    
    private Integer totalScore;
    
    private Integer objectiveScore;
    
    private Integer subjectiveScore;
    
    private Integer status;
    
    private Integer screenSwitchCount;
    
    @TableLogic
    private Integer deleted;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
