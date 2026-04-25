package com.exam.service.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.entity.*;
import com.exam.mapper.*;
import com.exam.service.ExamRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ExamRecordServiceImpl extends ServiceImpl<ExamRecordMapper, ExamRecord> implements ExamRecordService {

    private final ExamRecordMapper examRecordMapper;
    private final ExamAnswerMapper examAnswerMapper;
    private final ExamPaperMapper examPaperMapper;
    private final QuestionMapper questionMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public ExamRecord startExam(Long studentId, Long paperId) {
        ExamPaper paper = examPaperMapper.selectById(paperId);
        if (paper == null) {
            throw new RuntimeException("试卷不存在");
        }

        LambdaQueryWrapper<ExamRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ExamRecord::getStudentId, studentId)
               .eq(ExamRecord::getPaperId, paperId)
               .eq(ExamRecord::getStatus, 1);
        ExamRecord existRecord = examRecordMapper.selectOne(wrapper);
        if (existRecord != null) {
            return existRecord;
        }

        ExamRecord record = new ExamRecord();
        record.setStudentId(studentId);
        record.setPaperId(paperId);
        record.setStartTime(LocalDateTime.now());
        record.setStatus(1);
        record.setScreenSwitchCount(0);

        examRecordMapper.insert(record);

        List<Long> questionIds = JSON.parseArray(paper.getQuestionIds(), Long.class);
        for (Long questionId : questionIds) {
            ExamAnswer answer = new ExamAnswer();
            answer.setRecordId(record.getId());
            answer.setQuestionId(questionId);
            examAnswerMapper.insert(answer);
        }

        return record;
    }

    @Override
    @Transactional
    public ExamRecord saveAnswer(Long recordId, Long questionId, String studentAnswer) {
        ExamRecord record = examRecordMapper.selectById(recordId);
        if (record == null) {
            throw new RuntimeException("考试记录不存在");
        }
        if (record.getStatus() != 1) {
            throw new RuntimeException("考试已结束");
        }

        LambdaQueryWrapper<ExamAnswer> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ExamAnswer::getRecordId, recordId)
               .eq(ExamAnswer::getQuestionId, questionId);
        ExamAnswer answer = examAnswerMapper.selectOne(wrapper);

        if (answer == null) {
            answer = new ExamAnswer();
            answer.setRecordId(recordId);
            answer.setQuestionId(questionId);
            answer.setStudentAnswer(studentAnswer);
            examAnswerMapper.insert(answer);
        } else {
            answer.setStudentAnswer(studentAnswer);
            examAnswerMapper.updateById(answer);
        }

        return record;
    }

    @Override
    @Transactional
    public Map<String, Object> submitExam(Long recordId) {
        ExamRecord record = examRecordMapper.selectById(recordId);
        if (record == null) {
            throw new RuntimeException("考试记录不存在");
        }
        if (record.getStatus() != 1) {
            throw new RuntimeException("考试已提交");
        }

        record.setEndTime(LocalDateTime.now());
        record.setStatus(2);

        Map<String, Object> gradeResult = autoGrade(recordId);
        record.setObjectiveScore((Integer) gradeResult.get("objectiveScore"));
        record.setTotalScore((Integer) gradeResult.get("objectiveScore"));

        examRecordMapper.updateById(record);

        Map<String, Object> result = new HashMap<>();
        result.put("record", record);
        result.put("gradeResult", gradeResult);
        return result;
    }

    @Override
    public ExamRecord getRecordDetail(Long recordId) {
        return examRecordMapper.selectById(recordId);
    }

    @Override
    public List<ExamAnswer> getRecordAnswers(Long recordId) {
        LambdaQueryWrapper<ExamAnswer> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ExamAnswer::getRecordId, recordId);
        return examAnswerMapper.selectList(wrapper);
    }

    @Override
    @Transactional
    public void updateScreenSwitchCount(Long recordId) {
        ExamRecord record = examRecordMapper.selectById(recordId);
        if (record != null) {
            Integer count = record.getScreenSwitchCount();
            if (count == null) {
                count = 0;
            }
            record.setScreenSwitchCount(count + 1);
            examRecordMapper.updateById(record);
        }
    }

    @Override
    @Transactional
    public Map<String, Object> autoGrade(Long recordId) {
        ExamRecord record = examRecordMapper.selectById(recordId);
        ExamPaper paper = examPaperMapper.selectById(record.getPaperId());

        LambdaQueryWrapper<ExamAnswer> answerWrapper = new LambdaQueryWrapper<>();
        answerWrapper.eq(ExamAnswer::getRecordId, recordId);
        List<ExamAnswer> answers = examAnswerMapper.selectList(answerWrapper);

        int objectiveScore = 0;
        int subjectiveCount = 0;

        Map<Long, Question> questionMap = new HashMap<>();
        List<Long> questionIds = JSON.parseArray(paper.getQuestionIds(), Long.class);
        for (Long qid : questionIds) {
            Question q = questionMapper.selectById(qid);
            if (q != null) {
                questionMap.put(q.getId(), q);
            }
        }

        int questionCount = questionIds.size();
        int scorePerQuestion = paper.getTotalScore() / questionCount;

        for (ExamAnswer answer : answers) {
            Question question = questionMap.get(answer.getQuestionId());
            if (question == null) continue;

            String studentAnswer = answer.getStudentAnswer();
            String correctAnswer = question.getAnswer();

            if (question.getQuestionType() == 4) {
                if (isFuzzyMatch(studentAnswer, correctAnswer)) {
                    answer.setScore(scorePerQuestion);
                    answer.setIsCorrect(1);
                    objectiveScore += scorePerQuestion;
                } else {
                    answer.setScore(0);
                    answer.setIsCorrect(0);
                }
            } else if (question.getQuestionType() == 1 || question.getQuestionType() == 2 || question.getQuestionType() == 3) {
                if (Objects.equals(studentAnswer, correctAnswer)) {
                    answer.setScore(scorePerQuestion);
                    answer.setIsCorrect(1);
                    objectiveScore += scorePerQuestion;
                } else {
                    answer.setScore(0);
                    answer.setIsCorrect(0);
                }
            } else {
                answer.setIsCorrect(0);
                subjectiveCount++;
            }

            examAnswerMapper.updateById(answer);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("objectiveScore", objectiveScore);
        result.put("subjectiveCount", subjectiveCount);
        result.put("totalScore", objectiveScore);
        return result;
    }

    private boolean isFuzzyMatch(String studentAnswer, String correctAnswer) {
        if (studentAnswer == null || correctAnswer == null) {
            return false;
        }

        studentAnswer = StrUtil.trimToEmpty(studentAnswer).toLowerCase();
        correctAnswer = StrUtil.trimToEmpty(correctAnswer).toLowerCase();

        if (studentAnswer.equals(correctAnswer)) {
            return true;
        }

        if (correctAnswer.contains("|") || correctAnswer.contains("；") || correctAnswer.contains(";")) {
            String[] options = correctAnswer.split("[|；;]");
            for (String option : options) {
                if (studentAnswer.contains(StrUtil.trimToEmpty(option))) {
                    return true;
                }
            }
        }

        return studentAnswer.contains(correctAnswer) || correctAnswer.contains(studentAnswer);
    }

    @Override
    public Map<String, Object> getStudentRecords(Long studentId) {
        LambdaQueryWrapper<ExamRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ExamRecord::getStudentId, studentId)
               .orderByDesc(ExamRecord::getCreateTime);
        List<ExamRecord> records = examRecordMapper.selectList(wrapper);

        Map<Long, ExamPaper> paperMap = new HashMap<>();
        for (ExamRecord record : records) {
            if (!paperMap.containsKey(record.getPaperId())) {
                ExamPaper paper = examPaperMapper.selectById(record.getPaperId());
                if (paper != null) {
                    paperMap.put(paper.getId(), paper);
                }
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("paperMap", paperMap);
        return result;
    }
}
