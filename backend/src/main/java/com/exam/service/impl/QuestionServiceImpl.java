package com.exam.service.impl;

import cn.hutool.core.util.RandomUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.dto.QuestionDTO;
import com.exam.entity.*;
import com.exam.mapper.*;
import com.exam.service.NotificationService;
import com.exam.service.QuestionService;
import com.exam.utils.HashUtils;
import com.exam.utils.TextSimilarityUtils;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuestionServiceImpl extends ServiceImpl<QuestionMapper, Question> implements QuestionService {

    private final QuestionMapper questionMapper;
    private final KnowledgeTagMapper knowledgeTagMapper;
    private final QuestionTagRelMapper questionTagRelMapper;
    private final QuestionHistoryMapper questionHistoryMapper;
    private final QuestionAuditLogMapper questionAuditLogMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    private static final double DUPLICATE_THRESHOLD = 0.85;
    private static final int HAMMING_THRESHOLD = 10;

    @Override
    public Page<Question> getPage(Integer pageNum, Integer pageSize, Integer questionType, String knowledgePoint, Integer difficulty, Integer auditStatus, List<Long> tagIds) {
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
        if (auditStatus != null) {
            wrapper.eq(Question::getAuditStatus, auditStatus);
        }
        wrapper.orderByDesc(Question::getCreateTime);
        
        if (!CollectionUtils.isEmpty(tagIds)) {
            List<Long> questionIds = getQuestionIdsByTags(tagIds);
            if (CollectionUtils.isEmpty(questionIds)) {
                page.setRecords(new ArrayList<>());
                page.setTotal(0);
                return page;
            }
            wrapper.in(Question::getId, questionIds);
        }
        
        return questionMapper.selectPage(page, wrapper);
    }

    private List<Long> getQuestionIdsByTags(List<Long> tagIds) {
        LambdaQueryWrapper<QuestionTagRel> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(QuestionTagRel::getTagId, tagIds);
        List<QuestionTagRel> rels = questionTagRelMapper.selectList(wrapper);
        return rels.stream()
                .map(QuestionTagRel::getQuestionId)
                .distinct()
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Boolean addQuestion(QuestionDTO questionDTO, Long creatorId) {
        String contentHash = HashUtils.generateContentHash(questionDTO.getContent());
        String simHash = HashUtils.simHash(questionDTO.getContent());
        
        Map<String, Object> duplicateResult = checkDuplicateOptimized(questionDTO.getContent(), contentHash, simHash, null);
        if ((boolean) duplicateResult.getOrDefault("hasDuplicate", false)) {
            throw new RuntimeException("检测到相似题目，请检查是否重复添加");
        }

        Question question = new Question();
        BeanUtils.copyProperties(questionDTO, question);
        question.setCreatorId(creatorId);
        question.setAuditStatus(Question.AUDIT_STATUS_PENDING);
        question.setContentHash(contentHash);
        question.setSimHash(simHash);
        
        boolean saved = save(question);
        
        if (saved && questionDTO.getTagIds() != null && !questionDTO.getTagIds().isEmpty()) {
            saveQuestionTags(question.getId(), questionDTO.getTagIds());
        }
        
        saveHistory(question, "新增", null, creatorId);
        
        return saved;
    }

    @Override
    @Transactional
    public Boolean updateQuestion(QuestionDTO questionDTO, Long operatorId) {
        Question oldQuestion = getById(questionDTO.getId());
        if (oldQuestion == null) {
            throw new RuntimeException("题目不存在");
        }

        String contentHash = HashUtils.generateContentHash(questionDTO.getContent());
        String simHash = HashUtils.simHash(questionDTO.getContent());
        
        Map<String, Object> duplicateResult = checkDuplicateOptimized(questionDTO.getContent(), contentHash, simHash, questionDTO.getId());
        if ((boolean) duplicateResult.getOrDefault("hasDuplicate", false)) {
            throw new RuntimeException("检测到相似题目，请检查是否重复");
        }

        Question newQuestion = new Question();
        BeanUtils.copyProperties(questionDTO, newQuestion);
        newQuestion.setContentHash(contentHash);
        newQuestion.setSimHash(simHash);
        
        boolean updated = updateById(newQuestion);
        
        if (updated && questionDTO.getTagIds() != null) {
            deleteQuestionTags(questionDTO.getId());
            if (!questionDTO.getTagIds().isEmpty()) {
                saveQuestionTags(questionDTO.getId(), questionDTO.getTagIds());
            }
        }
        
        saveHistory(newQuestion, "修改", oldQuestion, operatorId);
        
        return updated;
    }

    @Override
    @Transactional
    public Boolean deleteQuestion(Long id, Long operatorId) {
        Question question = getById(id);
        if (question == null) {
            return false;
        }
        
        saveHistory(question, "删除", question, operatorId);
        
        deleteQuestionTags(id);
        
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
        wrapper.eq(Question::getAuditStatus, Question.AUDIT_STATUS_PASSED);
        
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
            String contentHash = HashUtils.generateContentHash(question.getContent());
            question.setContentHash(contentHash);
            
            Map<String, Object> duplicateResult = checkDuplicateOptimized(question.getContent(), contentHash, null);
            if ((boolean) duplicateResult.getOrDefault("hasDuplicate", false)) {
                List<Map<String, Object>> duplicates = (List<Map<String, Object>>) duplicateResult.get("duplicates");
                if (!duplicates.isEmpty()) {
                    Map<String, Object> firstDup = duplicates.get(0);
                    throw new RuntimeException("检测到重复题目: " + question.getContent().substring(0, Math.min(30, question.getContent().length())) + "... 相似度: " + String.format("%.0f%%", (double) firstDup.get("similarity") * 100));
                }
            }
        }
        
        for (Question question : questions) {
            question.setCreatorId(creatorId);
            question.setAuditStatus(Question.AUDIT_STATUS_PENDING);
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

        workbook.write(response.getOutputStream());
        workbook.close();
    }

    private Map<String, Object> checkDuplicateOptimized(String content, String contentHash, String simHash, Long excludeQuestionId) {
        Map<String, Object> result = new HashMap<>();
        result.put("hasDuplicate", false);
        result.put("duplicates", new ArrayList<>());
        
        if (!StringUtils.hasText(content)) {
            return result;
        }

        LambdaQueryWrapper<Question> exactWrapper = new LambdaQueryWrapper<>();
        exactWrapper.eq(Question::getContentHash, contentHash);
        if (excludeQuestionId != null) {
            exactWrapper.ne(Question::getId, excludeQuestionId);
        }
        
        List<Question> exactMatches = questionMapper.selectList(exactWrapper);
        
        if (!exactMatches.isEmpty()) {
            List<Map<String, Object>> duplicates = new ArrayList<>();
            for (Question q : exactMatches) {
                Map<String, Object> dupInfo = new HashMap<>();
                dupInfo.put("questionId", q.getId());
                dupInfo.put("content", q.getContent());
                dupInfo.put("similarity", 1.0);
                duplicates.add(dupInfo);
            }
            result.put("hasDuplicate", true);
            result.put("duplicates", duplicates);
            result.put("threshold", DUPLICATE_THRESHOLD);
            return result;
        }

        return checkDuplicateWithSimHash(content, simHash, excludeQuestionId);
    }

    private Map<String, Object> checkDuplicateWithSimHash(String content, String simHash, Long excludeQuestionId) {
        Map<String, Object> result = new HashMap<>();
        result.put("hasDuplicate", false);
        result.put("duplicates", new ArrayList<>());
        
        if (!StringUtils.hasText(content) || !StringUtils.hasText(simHash)) {
            return checkDuplicate(content, excludeQuestionId);
        }

        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        wrapper.isNotNull(Question::getSimHash);
        if (excludeQuestionId != null) {
            wrapper.ne(Question::getId, excludeQuestionId);
        }
        
        List<Question> allQuestions = questionMapper.selectList(wrapper);
        List<Question> candidates = new ArrayList<>();
        
        for (Question q : allQuestions) {
            if (!StringUtils.hasText(q.getSimHash())) continue;
            
            int distance = HashUtils.hammingDistance(simHash, q.getSimHash());
            if (distance <= HAMMING_THRESHOLD) {
                candidates.add(q);
            }
        }
        
        if (candidates.isEmpty()) {
            return result;
        }
        
        List<Map<String, Object>> duplicates = new ArrayList<>();
        for (Question q : candidates) {
            if (!StringUtils.hasText(q.getContent())) continue;
            
            double similarity = TextSimilarityUtils.calculateCombinedSimilarity(content, q.getContent());
            if (similarity >= DUPLICATE_THRESHOLD) {
                Map<String, Object> dupInfo = new HashMap<>();
                dupInfo.put("questionId", q.getId());
                dupInfo.put("content", q.getContent());
                dupInfo.put("similarity", similarity);
                duplicates.add(dupInfo);
            }
        }
        
        if (!duplicates.isEmpty()) {
            result.put("hasDuplicate", true);
            result.put("duplicates", duplicates);
            result.put("threshold", DUPLICATE_THRESHOLD);
        }
        
        return result;
    }

    @Override
    public Map<String, Object> checkDuplicate(String content, Long excludeQuestionId) {
        Map<String, Object> result = new HashMap<>();
        result.put("hasDuplicate", false);
        result.put("duplicates", new ArrayList<>());
        
        if (!StringUtils.hasText(content)) {
            return result;
        }

        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        if (excludeQuestionId != null) {
            wrapper.ne(Question::getId, excludeQuestionId);
        }
        
        List<Question> allQuestions = questionMapper.selectList(wrapper);
        List<Map<String, Object>> duplicates = new ArrayList<>();
        
        for (Question q : allQuestions) {
            if (!StringUtils.hasText(q.getContent())) continue;
            
            double similarity = TextSimilarityUtils.calculateCombinedSimilarity(content, q.getContent());
            if (similarity >= DUPLICATE_THRESHOLD) {
                Map<String, Object> dupInfo = new HashMap<>();
                dupInfo.put("questionId", q.getId());
                dupInfo.put("content", q.getContent());
                dupInfo.put("similarity", similarity);
                duplicates.add(dupInfo);
            }
        }
        
        if (!duplicates.isEmpty()) {
            result.put("hasDuplicate", true);
            result.put("duplicates", duplicates);
            result.put("threshold", DUPLICATE_THRESHOLD);
        }
        
        return result;
    }

    @Override
    public List<DuplicateCheckResult> batchCheckDuplicate(List<Question> questions) {
        List<DuplicateCheckResult> results = new ArrayList<>();
        
        if (CollectionUtils.isEmpty(questions)) {
            return results;
        }

        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        List<Question> existingQuestions = questionMapper.selectList(wrapper);

        for (int i = 0; i < questions.size(); i++) {
            Question newQ = questions.get(i);
            
            for (Question existingQ : existingQuestions) {
                double similarity = TextSimilarityUtils.calculateCombinedSimilarity(
                    newQ.getContent(), existingQ.getContent());
                if (similarity >= DUPLICATE_THRESHOLD) {
                    DuplicateCheckResult result = new DuplicateCheckResult();
                    result.setOriginalQuestionId(newQ.getId());
                    result.setOriginalContent(newQ.getContent());
                    result.setDuplicateQuestionId(existingQ.getId());
                    result.setDuplicateContent(existingQ.getContent());
                    result.setSimilarity(similarity);
                    result.setSuggestion("检测到与库中题目高度相似，请确认是否重复");
                    results.add(result);
                }
            }
            
            for (int j = i + 1; j < questions.size(); j++) {
                Question otherQ = questions.get(j);
                double similarity = TextSimilarityUtils.calculateCombinedSimilarity(
                    newQ.getContent(), otherQ.getContent());
                if (similarity >= DUPLICATE_THRESHOLD) {
                    DuplicateCheckResult result = new DuplicateCheckResult();
                    result.setOriginalQuestionId(newQ.getId());
                    result.setOriginalContent(newQ.getContent());
                    result.setDuplicateQuestionId(otherQ.getId());
                    result.setDuplicateContent(otherQ.getContent());
                    result.setSimilarity(similarity);
                    result.setSuggestion("导入文件内存在重复题目，请检查");
                    results.add(result);
                }
            }
        }
        
        return results;
    }

    @Override
    @Transactional
    public Boolean auditQuestion(Long questionId, Integer auditStatus, String remark, Long auditorId, String auditorName) {
        Question question = getById(questionId);
        if (question == null) {
            throw new RuntimeException("题目不存在");
        }
        
        question.setAuditStatus(auditStatus);
        question.setAuditorId(auditorId);
        question.setAuditTime(LocalDateTime.now());
        question.setAuditRemark(remark);
        
        boolean updated = updateById(question);
        
        if (updated) {
            QuestionAuditLog log = new QuestionAuditLog();
            log.setQuestionId(questionId);
            log.setAuditStatus(auditStatus);
            log.setAuditorId(auditorId);
            log.setAuditorName(auditorName);
            log.setRemark(remark);
            questionAuditLogMapper.insert(log);
            
            sendAuditNotification(question, auditStatus, remark, auditorName);
        }
        
        return updated;
    }

    private void sendAuditNotification(Question question, Integer auditStatus, String remark, String auditorName) {
        Long creatorId = question.getCreatorId();
        if (creatorId == null) {
            return;
        }
        
        String title = "题目审核结果通知";
        String statusText = auditStatus == Question.AUDIT_STATUS_PASSED ? "已通过" : "已拒绝";
        String content = String.format("您提交的题目（ID: %d）审核%s。审核人: %s。%s",
            question.getId(),
            statusText,
            auditorName != null ? auditorName : "系统",
            StringUtils.hasText(remark) ? "审核备注: " + remark : "");
        
        notificationService.sendNotification(
            creatorId,
            title,
            content,
            Notification.TYPE_AUDIT,
            "QUESTION",
            question.getId()
        );
    }

    @Override
    @Transactional
    public Boolean batchAuditQuestions(List<Long> questionIds, Integer auditStatus, String remark, Long auditorId, String auditorName) {
        if (CollectionUtils.isEmpty(questionIds)) {
            return false;
        }
        
        for (Long questionId : questionIds) {
            auditQuestion(questionId, auditStatus, remark, auditorId, auditorName);
        }
        
        return true;
    }

    @Override
    public List<QuestionHistory> getQuestionHistory(Long questionId) {
        LambdaQueryWrapper<QuestionHistory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(QuestionHistory::getQuestionId, questionId)
               .orderByDesc(QuestionHistory::getCreateTime);
        return questionHistoryMapper.selectList(wrapper);
    }

    @Override
    public List<KnowledgeTag> getAllKnowledgeTags() {
        LambdaQueryWrapper<KnowledgeTag> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(KnowledgeTag::getSortOrder)
               .orderByAsc(KnowledgeTag::getCreateTime);
        return knowledgeTagMapper.selectList(wrapper);
    }

    @Override
    @Transactional
    public Boolean addKnowledgeTag(KnowledgeTag tag, Long creatorId) {
        tag.setCreatorId(creatorId);
        return knowledgeTagMapper.insert(tag) > 0;
    }

    @Override
    public Boolean updateKnowledgeTag(KnowledgeTag tag) {
        return knowledgeTagMapper.updateById(tag) > 0;
    }

    @Override
    @Transactional
    public Boolean deleteKnowledgeTag(Long id) {
        LambdaQueryWrapper<QuestionTagRel> relWrapper = new LambdaQueryWrapper<>();
        relWrapper.eq(QuestionTagRel::getTagId, id);
        Long count = questionTagRelMapper.selectCount(relWrapper);
        if (count > 0) {
            throw new RuntimeException("该标签已被" + count + "道题目使用，无法删除");
        }
        return knowledgeTagMapper.deleteById(id) > 0;
    }

    @Override
    public List<KnowledgeTag> getTagsByQuestionId(Long questionId) {
        LambdaQueryWrapper<QuestionTagRel> relWrapper = new LambdaQueryWrapper<>();
        relWrapper.eq(QuestionTagRel::getQuestionId, questionId);
        List<QuestionTagRel> rels = questionTagRelMapper.selectList(relWrapper);
        
        if (CollectionUtils.isEmpty(rels)) {
            return new ArrayList<>();
        }
        
        List<Long> tagIds = rels.stream()
                .map(QuestionTagRel::getTagId)
                .collect(Collectors.toList());
        
        return knowledgeTagMapper.selectBatchIds(tagIds);
    }

    @Override
    public Page<Question> getPendingAuditPage(Integer pageNum, Integer pageSize) {
        Page<Question> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Question::getAuditStatus, Question.AUDIT_STATUS_PENDING)
               .orderByAsc(Question::getCreateTime);
        return questionMapper.selectPage(page, wrapper);
    }

    private void saveQuestionTags(Long questionId, List<Long> tagIds) {
        for (Long tagId : tagIds) {
            QuestionTagRel rel = new QuestionTagRel();
            rel.setQuestionId(questionId);
            rel.setTagId(tagId);
            questionTagRelMapper.insert(rel);
        }
    }

    private void deleteQuestionTags(Long questionId) {
        LambdaQueryWrapper<QuestionTagRel> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(QuestionTagRel::getQuestionId, questionId);
        questionTagRelMapper.delete(wrapper);
    }

    private void saveHistory(Question question, String operationType, Question oldQuestion, Long operatorId) {
        QuestionHistory history = new QuestionHistory();
        history.setQuestionId(question.getId());
        history.setOperationType(operationType);
        history.setOperatorId(operatorId);
        
        if (operatorId != null) {
            User user = userMapper.selectById(operatorId);
            if (user != null) {
                history.setOperatorName(user.getNickname() != null ? user.getNickname() : user.getUsername());
            }
        }
        
        if (oldQuestion != null) {
            history.setBeforeContent(JSON.toJSONString(oldQuestion));
        }
        
        if ("删除".equals(operationType)) {
            history.setAfterContent(null);
        } else {
            history.setAfterContent(JSON.toJSONString(question));
        }
        
        if ("修改".equals(operationType) && oldQuestion != null) {
            StringBuilder changeSummary = new StringBuilder();
            if (!Objects.equals(oldQuestion.getContent(), question.getContent())) {
                changeSummary.append("题目内容已修改;");
            }
            if (!Objects.equals(oldQuestion.getAnswer(), question.getAnswer())) {
                changeSummary.append("答案已修改;");
            }
            if (!Objects.equals(oldQuestion.getOptions(), question.getOptions())) {
                changeSummary.append("选项已修改;");
            }
            if (!Objects.equals(oldQuestion.getDifficulty(), question.getDifficulty())) {
                changeSummary.append("难度已修改;");
            }
            history.setChangeSummary(changeSummary.toString());
        } else {
            history.setChangeSummary(operationType + "题目");
        }
        
        questionHistoryMapper.insert(history);
    }
}
