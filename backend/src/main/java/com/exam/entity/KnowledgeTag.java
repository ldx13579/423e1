package com.exam.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("knowledge_tag")
public class KnowledgeTag {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private String tagName;
    
    private String description;
    
    private Long parentId;
    
    private Integer sortOrder;
    
    private Long creatorId;
    
    @TableLogic
    private Integer deleted;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
