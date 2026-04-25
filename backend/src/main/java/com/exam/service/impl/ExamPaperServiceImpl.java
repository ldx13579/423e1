package com.exam.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.dto.ExamPaperGenerateDTO;
import com.exam.entity.ExamPaper;
import com.exam.entity.Question;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.QuestionMapper;
import com.exam.service.ExamPaperService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExamPaperServiceImpl extends ServiceImpl<ExamPaperMapper, ExamPaper> implements ExamPaperService {

    private final ExamPaperMapper examPaperMapper;
    private final QuestionMapper questionMapper;

    @Override
    public Page<ExamPaper> getPage(Integer pageNum, Integer pageSize) {
        Page<ExamPaper> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<ExamPaper> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(ExamPaper::getCreateTime);
        return examPaperMapper.selectPage(page, wrapper);
    }

    @Override
    @Transactional
    public ExamPaper generatePaper(ExamPaperGenerateDTO generateDTO, Long creatorId) {
        Set<Long> selectedQuestionIds = new HashSet<>();
        int totalQuestionCount = 0;
        int calculatedTotalScore = 0;

        for (var rule : generateDTO.getQuestionRules()) {
            LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
            
            if (rule.getQuestionType() != null) {
                wrapper.eq(Question::getQuestionType, rule.getQuestionType());
            }
            if (rule.getKnowledgePoint() != null && !rule.getKnowledgePoint().isEmpty()) {
                wrapper.like(Question::getKnowledgePoint, rule.getKnowledgePoint());
            }
            if (rule.getDifficulty() != null) {
                wrapper.eq(Question::getDifficulty, rule.getDifficulty());
            }

            List<Question> questions = questionMapper.selectList(wrapper);
            
            // 过滤掉已选中的题目
            List<Question> availableQuestions = questions.stream()
                    .filter(q -> !selectedQuestionIds.contains(q.getId()))
                    .collect(Collectors.toList());
            
            if (availableQuestions.size() < rule.getCount()) {
                throw new RuntimeException("题库中符合条件的题目不足，需要" + rule.getCount() + "道，实际只有" + availableQuestions.size() + "道");
            }

            Collections.shuffle(availableQuestions);
            List<Question> selectedQuestions = availableQuestions.subList(0, rule.getCount());
            
            for (Question q : selectedQuestions) {
                selectedQuestionIds.add(q.getId());
            }
            totalQuestionCount += rule.getCount();
            
            // 计算总分
            if (rule.getScorePerQuestion() != null) {
                calculatedTotalScore += rule.getScorePerQuestion() * rule.getCount();
            }
        }

        // 检查总分是否匹配
        if (calculatedTotalScore > 0 && calculatedTotalScore != generateDTO.getTotalScore()) {
            throw new RuntimeException("题目总分计算错误，预期" + generateDTO.getTotalScore() + "分，实际" + calculatedTotalScore + "分");
        }

        List<Long> allQuestionIds = new ArrayList<>(selectedQuestionIds);
        Collections.shuffle(allQuestionIds);

        ExamPaper paper = new ExamPaper();
        paper.setPaperName(generateDTO.getPaperName());
        paper.setTotalScore(generateDTO.getTotalScore());
        paper.setDuration(generateDTO.getDuration());
        paper.setQuestionCount(totalQuestionCount);
        paper.setQuestionIds(JSON.toJSONString(allQuestionIds));
        paper.setCreatorId(creatorId);
        paper.setStatus(1);

        examPaperMapper.insert(paper);
        return paper;
    }

    @Override
    public List<Question> getPaperQuestions(Long paperId) {
        ExamPaper paper = examPaperMapper.selectById(paperId);
        if (paper == null) {
            throw new RuntimeException("试卷不存在");
        }

        List<Long> questionIds = JSON.parseArray(paper.getQuestionIds(), Long.class);
        if (CollUtil.isEmpty(questionIds)) {
            return new ArrayList<>();
        }

        // 按照存储的顺序返回题目
        List<Question> questions = questionMapper.selectBatchIds(questionIds);
        Map<Long, Question> questionMap = questions.stream()
                .collect(Collectors.toMap(Question::getId, q -> q));
        
        List<Question> orderedQuestions = new ArrayList<>();
        for (Long id : questionIds) {
            Question q = questionMap.get(id);
            if (q != null) {
                orderedQuestions.add(q);
            }
        }
        
        return orderedQuestions;
    }

    @Override
    public List<Question> getShuffledPaperQuestions(Long paperId) {
        List<Question> questions = getPaperQuestions(paperId);
        
        ExamPaper paper = examPaperMapper.selectById(paperId);
        List<Long> questionIds = JSON.parseArray(paper.getQuestionIds(), Long.class);
        
        Map<Long, Question> questionMap = questions.stream()
                .collect(Collectors.toMap(Question::getId, q -> q));
        
        List<Question> orderedQuestions = new ArrayList<>();
        for (Long id : questionIds) {
            Question q = questionMap.get(id);
            if (q != null) {
                orderedQuestions.add(shuffleOptions(q));
            }
        }
        
        return orderedQuestions;
    }

    private Question shuffleOptions(Question question) {
        if ((question.getQuestionType() == 1 || question.getQuestionType() == 2) && question.getOptions() != null) {
            try {
                JSONArray options = JSON.parseArray(question.getOptions());
                String answer = question.getAnswer();
                
                List<Map<String, Object>> optionList = new ArrayList<>();
                for (int i = 0; i < options.size(); i++) {
                    Map<String, Object> opt = new HashMap<>();
                    opt.put("content", options.getString(i));
                    opt.put("originalIndex", i);
                    optionList.add(opt);
                }
                
                Collections.shuffle(optionList);
                
                JSONArray shuffledOptions = new JSONArray();
                StringBuilder newAnswer = new StringBuilder();
                for (int i = 0; i < optionList.size(); i++) {
                    Map<String, Object> opt = optionList.get(i);
                    String newLabel = String.valueOf((char) ('A' + i));
                    shuffledOptions.add(newLabel + "." + opt.get("content"));
                    
                    String originalLabel = String.valueOf((char) ('A' + (int) opt.get("originalIndex")));
                    if (answer.contains(originalLabel)) {
                        newAnswer.append(newLabel);
                    }
                }
                
                Question copy = new Question();
                copy.setId(question.getId());
                copy.setQuestionType(question.getQuestionType());
                copy.setContent(question.getContent());
                copy.setOptions(shuffledOptions.toJSONString());
                copy.setAnswer(newAnswer.toString());
                copy.setAnalysis(question.getAnalysis());
                copy.setDifficulty(question.getDifficulty());
                copy.setKnowledgePoint(question.getKnowledgePoint());
                return copy;
            } catch (Exception e) {
                return question;
            }
        }
        return question;
    }

    @Override
    public Map<String, Object> getPaperDetail(Long paperId) {
        ExamPaper paper = examPaperMapper.selectById(paperId);
        if (paper == null) {
            throw new RuntimeException("试卷不存在");
        }

        List<Question> questions = getPaperQuestions(paperId);

        Map<String, Object> result = new HashMap<>();
        result.put("paper", paper);
        result.put("questions", questions);
        return result;
    }
}
