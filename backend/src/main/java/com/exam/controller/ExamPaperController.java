package com.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.common.Result;
import com.exam.dto.ExamPaperGenerateDTO;
import com.exam.entity.ExamPaper;
import com.exam.entity.Question;
import com.exam.service.ExamPaperService;
import com.exam.utils.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/paper")
@RequiredArgsConstructor
public class ExamPaperController {

    private final ExamPaperService examPaperService;
    private final JwtUtils jwtUtils;

    @GetMapping("/page")
    public Result<Page<ExamPaper>> getPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize
    ) {
        Page<ExamPaper> page = examPaperService.getPage(pageNum, pageSize);
        return Result.success(page);
    }

    @PostMapping("/generate")
    public Result<ExamPaper> generatePaper(@Validated @RequestBody ExamPaperGenerateDTO generateDTO,
                                            @RequestHeader("Authorization") String token) {
        try {
            Long userId = jwtUtils.getUserIdFromToken(token.replace("Bearer ", ""));
            ExamPaper paper = examPaperService.generatePaper(generateDTO, userId);
            return Result.success("试卷生成成功", paper);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/detail/{id}")
    public Result<Map<String, Object>> getPaperDetail(@PathVariable Long id) {
        try {
            Map<String, Object> detail = examPaperService.getPaperDetail(id);
            return Result.success(detail);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/questions/{id}")
    public Result<List<Question>> getPaperQuestions(@PathVariable Long id) {
        try {
            List<Question> questions = examPaperService.getPaperQuestions(id);
            return Result.success(questions);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/questions/shuffled/{id}")
    public Result<List<Question>> getShuffledPaperQuestions(@PathVariable Long id) {
        try {
            List<Question> questions = examPaperService.getShuffledPaperQuestions(id);
            return Result.success(questions);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}
