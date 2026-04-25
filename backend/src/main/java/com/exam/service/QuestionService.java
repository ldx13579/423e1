package com.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.QuestionDTO;
import com.exam.entity.Question;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

public interface QuestionService extends IService<Question> {
    Page<Question> getPage(Integer pageNum, Integer pageSize, Integer questionType, String knowledgePoint, Integer difficulty);
    
    Boolean addQuestion(QuestionDTO questionDTO, Long creatorId);
    
    Boolean updateQuestion(QuestionDTO questionDTO);
    
    Boolean deleteQuestion(Long id);
    
    List<Question> getRandomQuestions(Integer questionType, String knowledgePoint, Integer difficulty, Integer count);
    
    void importFromExcel(MultipartFile file, Long creatorId) throws Exception;
    
    void exportTemplate(HttpServletResponse response) throws Exception;
}
