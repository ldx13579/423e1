package com.exam.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class QuestionAuditDTO {
    @NotNull(message = "题目ID不能为空")
    private Long questionId;
    
    @NotNull(message = "审核状态不能为空")
    private Integer auditStatus;
    
    private String remark;
}

@Data
class QuestionBatchAuditDTO {
    private List<Long> questionIds;
    
    @NotNull(message = "审核状态不能为空")
    private Integer auditStatus;
    
    private String remark;
}
