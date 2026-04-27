package com.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.common.Result;
import com.exam.dto.QuestionAuditDTO;
import com.exam.dto.QuestionDTO;
import com.exam.entity.*;
import com.exam.service.QuestionService;
import com.exam.utils.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/question")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;
    private final JwtUtils jwtUtils;

    @GetMapping("/page")
    public Result<Page<Question>> getPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer questionType,
            @RequestParam(required = false) String knowledgePoint,
            @RequestParam(required = false) Integer difficulty,
            @RequestParam(required = false) Integer auditStatus,
            @RequestParam(required = false) String tagIds
    ) {
        List<Long> tagIdList = null;
        if (StringUtils.hasText(tagIds)) {
            tagIdList = Arrays.stream(tagIds.split(","))
                    .map(Long::parseLong)
                    .collect(Collectors.toList());
        }
        Page<Question> page = questionService.getPage(pageNum, pageSize, questionType, knowledgePoint, difficulty, auditStatus, tagIdList);
        return Result.success(page);
    }

    @PostMapping("/add")
    public Result<Boolean> addQuestion(@Validated @RequestBody QuestionDTO questionDTO,
                                        @RequestHeader("Authorization") String token) {
        try {
            Long userId = jwtUtils.getUserIdFromToken(token.replace("Bearer ", ""));
            Boolean result = questionService.addQuestion(questionDTO, userId);
            return Result.success("添加成功", result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    public Result<Boolean> updateQuestion(@Validated @RequestBody QuestionDTO questionDTO,
                                            @RequestHeader("Authorization") String token) {
        try {
            Long userId = jwtUtils.getUserIdFromToken(token.replace("Bearer ", ""));
            Boolean result = questionService.updateQuestion(questionDTO, userId);
            return Result.success("更新成功", result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/delete/{id}")
    public Result<Boolean> deleteQuestion(@PathVariable Long id,
                                           @RequestHeader("Authorization") String token) {
        try {
            Long userId = jwtUtils.getUserIdFromToken(token.replace("Bearer ", ""));
            Boolean result = questionService.deleteQuestion(id, userId);
            return Result.success("删除成功", result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/import")
    public Result<Boolean> importQuestions(@RequestParam("file") MultipartFile file,
                                            @RequestHeader("Authorization") String token) {
        try {
            Long userId = jwtUtils.getUserIdFromToken(token.replace("Bearer ", ""));
            questionService.importFromExcel(file, userId);
            return Result.success("导入成功", true);
        } catch (Exception e) {
            return Result.error("导入失败: " + e.getMessage());
        }
    }

    @GetMapping("/export/template")
    public void exportTemplate(HttpServletResponse response) {
        try {
            questionService.exportTemplate(response);
        } catch (Exception e) {
            throw new RuntimeException("导出失败: " + e.getMessage());
        }
    }

    @GetMapping("/check-duplicate")
    public Result<Map<String, Object>> checkDuplicate(
            @RequestParam String content,
            @RequestParam(required = false) Long excludeQuestionId) {
        Map<String, Object> result = questionService.checkDuplicate(content, excludeQuestionId);
        return Result.success(result);
    }

    @PostMapping("/audit")
    public Result<Boolean> auditQuestion(@Validated @RequestBody QuestionAuditDTO auditDTO,
                                          @RequestHeader("Authorization") String token) {
        try {
            String tokenStr = token.replace("Bearer ", "");
            Long auditorId = jwtUtils.getUserIdFromToken(tokenStr);
            String auditorName = jwtUtils.getUsernameFromToken(tokenStr);
            
            Boolean result = questionService.auditQuestion(
                auditDTO.getQuestionId(),
                auditDTO.getAuditStatus(),
                auditDTO.getRemark(),
                auditorId,
                auditorName
            );
            return Result.success("审核成功", result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/batch-audit")
    public Result<Boolean> batchAuditQuestions(@RequestBody Map<String, Object> params,
                                                 @RequestHeader("Authorization") String token) {
        try {
            String tokenStr = token.replace("Bearer ", "");
            Long auditorId = jwtUtils.getUserIdFromToken(tokenStr);
            String auditorName = jwtUtils.getUsernameFromToken(tokenStr);
            
            @SuppressWarnings("unchecked")
            List<Long> questionIds = (List<Long>) params.get("questionIds");
            Integer auditStatus = (Integer) params.get("auditStatus");
            String remark = (String) params.get("remark");
            
            Boolean result = questionService.batchAuditQuestions(questionIds, auditStatus, remark, auditorId, auditorName);
            return Result.success("批量审核成功", result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/pending-audit")
    public Result<Page<Question>> getPendingAuditPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize
    ) {
        Page<Question> page = questionService.getPendingAuditPage(pageNum, pageSize);
        return Result.success(page);
    }

    @GetMapping("/history/{questionId}")
    public Result<List<QuestionHistory>> getQuestionHistory(@PathVariable Long questionId) {
        List<QuestionHistory> history = questionService.getQuestionHistory(questionId);
        return Result.success(history);
    }

    @GetMapping("/tags")
    public Result<List<KnowledgeTag>> getAllTags() {
        List<KnowledgeTag> tags = questionService.getAllKnowledgeTags();
        return Result.success(tags);
    }

    @PostMapping("/tag")
    public Result<Boolean> addTag(@RequestBody KnowledgeTag tag,
                                   @RequestHeader("Authorization") String token) {
        try {
            Long userId = jwtUtils.getUserIdFromToken(token.replace("Bearer ", ""));
            Boolean result = questionService.addKnowledgeTag(tag, userId);
            return Result.success("添加成功", result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/tag")
    public Result<Boolean> updateTag(@RequestBody KnowledgeTag tag) {
        try {
            Boolean result = questionService.updateKnowledgeTag(tag);
            return Result.success("更新成功", result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/tag/{id}")
    public Result<Boolean> deleteTag(@PathVariable Long id) {
        try {
            Boolean result = questionService.deleteKnowledgeTag(id);
            return Result.success("删除成功", result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/tags/question/{questionId}")
    public Result<List<KnowledgeTag>> getTagsByQuestionId(@PathVariable Long questionId) {
        List<KnowledgeTag> tags = questionService.getTagsByQuestionId(questionId);
        return Result.success(tags);
    }

    @GetMapping("/{id}")
    public Result<Question> getById(@PathVariable Long id) {
        Question question = questionService.getById(id);
        if (question == null) {
            return Result.error("题目不存在");
        }
        return Result.success(question);
    }
}
