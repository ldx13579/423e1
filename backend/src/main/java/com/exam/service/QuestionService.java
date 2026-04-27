package com.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.QuestionDTO;
import com.exam.entity.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;

public interface QuestionService extends IService<Question> {
    Page<Question> getPage(Integer pageNum, Integer pageSize, Integer questionType, String knowledgePoint, Integer difficulty, Integer auditStatus, List<Long> tagIds);
    
    Boolean addQuestion(QuestionDTO questionDTO, Long creatorId);
    
    Boolean updateQuestion(QuestionDTO questionDTO, Long operatorId);
    
    Boolean deleteQuestion(Long id, Long operatorId);
    
    List<Question> getRandomQuestions(Integer questionType, String knowledgePoint, Integer difficulty, Integer count);
    
    void importFromExcel(MultipartFile file, Long creatorId) throws Exception;
    
    void exportTemplate(HttpServletResponse response) throws Exception;
    
    Map<String, Object> checkDuplicate(String content, Long excludeQuestionId);
    
    List<DuplicateCheckResult> batchCheckDuplicate(List<Question> questions);
    
    Boolean auditQuestion(Long questionId, Integer auditStatus, String remark, Long auditorId, String auditorName);
    
    Boolean batchAuditQuestions(List<Long> questionIds, Integer auditStatus, String remark, Long auditorId, String auditorName);
    
    List<QuestionHistory> getQuestionHistory(Long questionId);
    
    List<KnowledgeTag> getAllKnowledgeTags();
    
    Boolean addKnowledgeTag(KnowledgeTag tag, Long creatorId);
    
    Boolean updateKnowledgeTag(KnowledgeTag tag);
    
    Boolean deleteKnowledgeTag(Long id);
    
    List<KnowledgeTag> getTagsByQuestionId(Long questionId);
    
    Page<Question> getPendingAuditPage(Integer pageNum, Integer pageSize);
}
