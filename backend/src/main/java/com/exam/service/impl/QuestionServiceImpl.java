package com.exam.service.impl;

import cn.hutool.core.util.RandomUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.dto.QuestionDTO;
import com.exam.entity.Question;
import com.exam.mapper.QuestionMapper;
import com.exam.service.QuestionService;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class QuestionServiceImpl extends ServiceImpl<QuestionMapper, Question> implements QuestionService {

    private final QuestionMapper questionMapper;

    @Override
    public Page<Question> getPage(Integer pageNum, Integer pageSize, Integer questionType, String knowledgePoint, Integer difficulty) {
        Page<Question> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        
        if (questionType != null) {
            wrapper.eq(Question::getQuestionType, questionType);
        }
        if (StringUtils.hasText(knowledgePoint)) {
            wrapper.like(Question::getKnowledgePoint, knowledgePoint);
        }
        if (difficulty != null) {
            wrapper.eq(Question::getDifficulty, difficulty);
        }
        wrapper.orderByDesc(Question::getCreateTime);
        
        return questionMapper.selectPage(page, wrapper);
    }

    @Override
    @Transactional
    public Boolean addQuestion(QuestionDTO questionDTO, Long creatorId) {
        Question question = new Question();
        BeanUtils.copyProperties(questionDTO, question);
        question.setCreatorId(creatorId);
        return save(question);
    }

    @Override
    @Transactional
    public Boolean updateQuestion(QuestionDTO questionDTO) {
        Question question = new Question();
        BeanUtils.copyProperties(questionDTO, question);
        return updateById(question);
    }

    @Override
    @Transactional
    public Boolean deleteQuestion(Long id) {
        return removeById(id);
    }

    @Override
    public List<Question> getRandomQuestions(Integer questionType, String knowledgePoint, Integer difficulty, Integer count) {
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        
        if (questionType != null) {
            wrapper.eq(Question::getQuestionType, questionType);
        }
        if (StringUtils.hasText(knowledgePoint)) {
            wrapper.like(Question::getKnowledgePoint, knowledgePoint);
        }
        if (difficulty != null) {
            wrapper.eq(Question::getDifficulty, difficulty);
        }
        
        List<Question> questions = questionMapper.selectList(wrapper);
        
        if (questions.size() <= count) {
            return questions;
        }
        
        Collections.shuffle(questions);
        return questions.subList(0, count);
    }

    @Override
    @Transactional
    public void importFromExcel(MultipartFile file, Long creatorId) throws Exception {
        List<Question> questions = parseExcel(file);
        for (Question question : questions) {
            question.setCreatorId(creatorId);
        }
        saveBatch(questions);
    }

    private List<Question> parseExcel(MultipartFile file) throws IOException {
        List<Question> questions = new ArrayList<>();
        Workbook workbook = WorkbookFactory.create(file.getInputStream());
        Sheet sheet = workbook.getSheetAt(0);

        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            Question question = new Question();
            
            Integer questionType = getCellIntegerValue(row.getCell(0));
            if (questionType == null) continue;
            question.setQuestionType(questionType);
            
            question.setContent(getCellStringValue(row.getCell(1)));
            question.setOptions(getCellStringValue(row.getCell(2)));
            question.setAnswer(getCellStringValue(row.getCell(3)));
            question.setAnalysis(getCellStringValue(row.getCell(4)));
            question.setDifficulty(getCellIntegerValue(row.getCell(5)));
            question.setKnowledgePoint(getCellStringValue(row.getCell(6)));

            questions.add(question);
        }

        workbook.close();
        return questions;
    }

    private String getCellStringValue(Cell cell) {
        if (cell == null) return "";
        cell.setCellType(CellType.STRING);
        return cell.getStringCellValue().trim();
    }

    private Integer getCellIntegerValue(Cell cell) {
        if (cell == null) return null;
        try {
            if (cell.getCellType() == CellType.NUMERIC) {
                return (int) cell.getNumericCellValue();
            }
            return Integer.parseInt(cell.getStringCellValue().trim());
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public void exportTemplate(HttpServletResponse response) throws Exception {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode("题目导入模板.xlsx", "UTF-8"));

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("题目模板");

        Row headerRow = sheet.createRow(0);
        String[] headers = {"题目类型(1:单选,2:多选,3:判断,4:填空)", "题目内容", "选项(JSON格式)", "答案", "解析", "难度(1-5)", "知识点"};
        
        CellStyle headerStyle = workbook.createCellStyle();
        headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
            sheet.setColumnWidth(i, 5000);
        }

        Row exampleRow1 = sheet.createRow(1);
        exampleRow1.createCell(0).setCellValue(1);
        exampleRow1.createCell(1).setCellValue("Java中，以下哪个是基本数据类型？");
        exampleRow1.createCell(2).setCellValue("[\"A.String\",\"B.int\",\"C.ArrayList\",\"D.HashMap\"]");
        exampleRow1.createCell(3).setCellValue("B");
        exampleRow1.createCell(4).setCellValue("int是Java的基本数据类型");
        exampleRow1.createCell(5).setCellValue(1);
        exampleRow1.createCell(6).setCellValue("Java基础");

        Row exampleRow2 = sheet.createRow(2);
        exampleRow2.createCell(0).setCellValue(3);
        exampleRow2.createCell(1).setCellValue("Java是一种面向对象的编程语言。");
        exampleRow2.createCell(2).setCellValue("");
        exampleRow2.createCell(3).setCellValue("对");
        exampleRow2.createCell(4).setCellValue("Java是面向对象的语言");
        exampleRow2.createCell(5).setCellValue(1);
        exampleRow2.createCell(6).setCellValue("Java基础");

        Row exampleRow3 = sheet.createRow(3);
        exampleRow3.createCell(0).setCellValue(4);
        exampleRow3.createCell(1).setCellValue("Java中，用____关键字定义类。");
        exampleRow3.createCell(2).setCellValue("");
        exampleRow3.createCell(3).setCellValue("class");
        exampleRow3.createCell(4).setCellValue("使用class关键字定义类");
        exampleRow3.createCell(5).setCellValue(2);
        exampleRow3.createCell(6).setCellValue("Java基础");

        workbook.write(response.getOutputStream());
        workbook.close();
    }
}
