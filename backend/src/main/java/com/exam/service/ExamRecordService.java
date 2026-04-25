package com.exam.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.entity.ExamAnswer;
import com.exam.entity.ExamRecord;

import java.util.List;
import java.util.Map;

public interface ExamRecordService extends IService<ExamRecord> {
    ExamRecord startExam(Long studentId, Long paperId);
    
    ExamRecord saveAnswer(Long recordId, Long questionId, String studentAnswer);
    
    Map<String, Object> submitExam(Long recordId);
    
    ExamRecord getRecordDetail(Long recordId);
    
    List<ExamAnswer> getRecordAnswers(Long recordId);
    
    void updateScreenSwitchCount(Long recordId);
    
    Map<String, Object> autoGrade(Long recordId);
    
    Map<String, Object> getStudentRecords(Long studentId);
}
