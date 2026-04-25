package com.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.ExamPaperGenerateDTO;
import com.exam.entity.ExamPaper;
import com.exam.entity.Question;

import java.util.List;
import java.util.Map;

public interface ExamPaperService extends IService<ExamPaper> {
    Page<ExamPaper> getPage(Integer pageNum, Integer pageSize);
    
    ExamPaper generatePaper(ExamPaperGenerateDTO generateDTO, Long creatorId);
    
    List<Question> getPaperQuestions(Long paperId);
    
    List<Question> getShuffledPaperQuestions(Long paperId);
    
    Map<String, Object> getPaperDetail(Long paperId);
}
