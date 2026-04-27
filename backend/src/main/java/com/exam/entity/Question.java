package com.exam.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("question")
public class Question {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Integer questionType;
    
    private String content;
    
    private String options;
    
    private String answer;
    
    private String analysis;
    
    private Integer difficulty;
    
    private String knowledgePoint;
    
    private String contentHash;
    
    private String simHash;
    
    private Long creatorId;
    
    private Integer auditStatus;
    
    private Long auditorId;
    
    private LocalDateTime auditTime;
    
    private String auditRemark;
    
    @TableLogic
    private Integer deleted;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    
    public static final int AUDIT_STATUS_PENDING = 0;
    public static final int AUDIT_STATUS_PASSED = 1;
    public static final int AUDIT_STATUS_REJECTED = 2;
}
