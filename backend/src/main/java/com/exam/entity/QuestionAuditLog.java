package com.exam.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("question_audit_log")
public class QuestionAuditLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long questionId;
    
    private Integer auditStatus;
    
    private Long auditorId;
    
    private String auditorName;
    
    private String remark;
    
    @TableLogic
    private Integer deleted;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
