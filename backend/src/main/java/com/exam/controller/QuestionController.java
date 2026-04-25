package com.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.common.Result;
import com.exam.dto.QuestionDTO;
import com.exam.entity.Question;
import com.exam.service.QuestionService;
import com.exam.utils.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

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
            @RequestParam(required = false) Integer difficulty
    ) {
        Page<Question> page = questionService.getPage(pageNum, pageSize, questionType, knowledgePoint, difficulty);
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
    public Result<Boolean> updateQuestion(@Validated @RequestBody QuestionDTO questionDTO) {
        try {
            Boolean result = questionService.updateQuestion(questionDTO);
            return Result.success("更新成功", result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/delete/{id}")
    public Result<Boolean> deleteQuestion(@PathVariable Long id) {
        try {
            Boolean result = questionService.deleteQuestion(id);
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
}
