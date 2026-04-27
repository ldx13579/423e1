package com.exam.controller;

import com.exam.common.Result;
import com.exam.entity.ExamAnswer;
import com.exam.entity.ExamRecord;
import com.exam.service.ExamRecordService;
import com.exam.utils.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/exam")
@RequiredArgsConstructor
public class ExamRecordController {

    private final ExamRecordService examRecordService;
    private final JwtUtils jwtUtils;

    @PostMapping("/start/{paperId}")
    public Result<ExamRecord> startExam(@PathVariable Long paperId,
                                         @RequestHeader("Authorization") String token) {
        try {
            Long studentId = jwtUtils.getUserIdFromToken(token.replace("Bearer ", ""));
            ExamRecord record = examRecordService.startExam(studentId, paperId);
            return Result.success("开始考试", record);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/save-answer")
    public Result<ExamRecord> saveAnswer(@RequestParam Long recordId,
                                          @RequestParam Long questionId,
                                          @RequestParam(required = false) String studentAnswer) {
        try {
            ExamRecord record = examRecordService.saveAnswer(recordId, questionId, studentAnswer);
            return Result.success("答案已保存", record);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/submit/{recordId}")
    public Result<Map<String, Object>> submitExam(@PathVariable Long recordId) {
        try {
            Map<String, Object> result = examRecordService.submitExam(recordId);
            return Result.success("提交成功", result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/record/{recordId}")
    public Result<ExamRecord> getRecordDetail(@PathVariable Long recordId) {
        try {
            ExamRecord record = examRecordService.getRecordDetail(recordId);
            return Result.success(record);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/answers/{recordId}")
    public Result<List<ExamAnswer>> getRecordAnswers(@PathVariable Long recordId) {
        try {
            List<ExamAnswer> answers = examRecordService.getRecordAnswers(recordId);
            return Result.success(answers);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/screen-switch/{recordId}")
    public Result<Void> screenSwitch(@PathVariable Long recordId) {
        examRecordService.updateScreenSwitchCount(recordId);
        return Result.success();
    }

    @PostMapping("/grade/{recordId}")
    public Result<Map<String, Object>> autoGrade(@PathVariable Long recordId) {
        try {
            Map<String, Object> result = examRecordService.autoGrade(recordId);
            return Result.success("阅卷完成", result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/my-records")
    public Result<Map<String, Object>> getMyRecords(@RequestHeader("Authorization") String token) {
        Long studentId = jwtUtils.getUserIdFromToken(token.replace("Bearer ", ""));
        Map<String, Object> result = examRecordService.getStudentRecords(studentId);
        return Result.success(result);
    }
}
