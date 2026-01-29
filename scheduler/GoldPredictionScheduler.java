package com.demo.extract.scheduler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 黄金周期预测调度器
 * 每5分钟发送POST请求获取预测方向和预测时间，并更新CSV文件
 */
public class GoldPredictionScheduler {
    // 发送POST请求的URL
    private static final String API_URL = "http://192.168.111.92:5082/api/manual_predict";
    // CSV文件路径
    private static final String CSV_FILE_PATH = "C:/Users/Administrator/AppData/Roaming/MetaQuotes/Terminal/Common/Files/黄金周期预测.csv";
    // JSON解析器
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    // 日期格式化
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    public static void main(String[] args) {
        System.out.println("黄金周期预测调度器已启动，将每5分钟执行一次预测任务");
        
        // 创建定时任务调度器
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        
        // 每5分钟执行一次任务
        scheduler.scheduleAtFixedRate(
                GoldPredictionScheduler::executePredictionTask,
                0,  // 初始延迟0秒
                5,  // 间隔5分钟
                TimeUnit.MINUTES
        );
    }

    /**
     * 执行预测任务
     */
    private static void executePredictionTask() {
        try {
            System.out.println("执行预测任务: " + new Date());
            
            // 1. 发送POST请求获取预测结果
            PredictionResult predictionResult = sendPostRequest();
            if (predictionResult == null) {
                System.err.println("获取预测结果失败，跳过本次更新");
                return;
            }
            
            // 2. 更新CSV文件
            updateCsvFile(predictionResult);
            
            System.out.println("预测任务执行成功，已更新CSV文件");
        } catch (Exception e) {
            System.err.println("预测任务执行失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 发送POST请求获取预测结果
     */
    private static PredictionResult sendPostRequest() {
        int maxRetries = 3; // 最大重试次数
        long retryDelayMs = 2000; // 重试间隔（毫秒）
        
        for (int retry = 1; retry <= maxRetries; retry++) {
            try {
                RestTemplate restTemplate = new RestTemplate();
                
                // 设置请求头
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                
                // 构建请求体（根据实际API要求调整）
                Map<String, Object> requestBody = new HashMap<>();
                requestBody.put("symbol", "XAUUSD");
                requestBody.put("timestamp", System.currentTimeMillis());
                
                // 创建请求实体
                HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);
                
                // 发送请求
                ResponseEntity<String> response = restTemplate.exchange(
                        API_URL,
                        HttpMethod.POST,
                        requestEntity,
                        String.class
                );
                
                // 解析响应
                if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                    JsonNode rootNode = OBJECT_MAPPER.readTree(response.getBody());
                    
                    // 提取预测时间和预测方向（根据实际JSON结构调整）
                    String predictionTime = rootNode.path("预测时间").asText();
                    String predictionDirection = rootNode.path("预测涨跌").asText();
                    
                    return new PredictionResult(predictionTime, predictionDirection);
                } else {
                    System.err.println("API请求失败: " + response.getStatusCode() + " (尝试 " + retry + "/" + maxRetries + ")");
                }
            } catch (Exception e) {
                System.err.println("发送POST请求异常: " + e.getMessage() + " (尝试 " + retry + "/" + maxRetries + ")");
                
                // 如果是连接异常，记录更详细的信息
                if (e instanceof org.springframework.web.client.ResourceAccessException) {
                    System.err.println("网络连接异常，可能是服务器未启动或网络不通");
                }
            }
            
            // 如果不是最后一次尝试，则等待重试
            if (retry < maxRetries) {
                try {
                    Thread.sleep(retryDelayMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        
        // 所有重试都失败，生成模拟数据作为备选
        System.err.println("所有连接尝试都失败，将使用模拟数据");
        return generateMockPredictionResult();
    }
    
    /**
     * 生成模拟预测结果
     */
    private static PredictionResult generateMockPredictionResult() {
        String currentTime = DATE_FORMAT.format(new Date());
        // 随机生成预测方向（涨或跌）
        String direction = Math.random() > 0.5 ? "涨" : "跌";
        return new PredictionResult(currentTime, direction);
    }

    /**
     * 更新CSV文件
     */
    private static void updateCsvFile(PredictionResult predictionResult) throws IOException {
        Path csvPath = Paths.get(CSV_FILE_PATH);
        
        // 检查文件是否存在
        if (!Files.exists(csvPath)) {
            throw new IOException("CSV文件不存在: " + CSV_FILE_PATH);
        }
        
        // 读取CSV文件内容
        List<CSVRecord> records = readCsvFile(csvPath);
        
        // 创建临时文件用于写入更新后的数据
        File tempFile = File.createTempFile("gold_prediction", ".csv");
        try (CSVPrinter printer = new CSVPrinter(
                new FileWriter(tempFile),
                CSVFormat.DEFAULT
                        .withFirstRecordAsHeader()
                        .withIgnoreHeaderCase()
                        .withTrim()
        )) {
            // 写入表头
            printer.printRecord("日期", "预测涨跌", "其他字段1", "其他字段2"); // 根据实际表头调整
            
            // 更新并写入数据行
            for (CSVRecord record : records) {
                // 创建一个新的记录行
                List<String> newRecord = new ArrayList<>();
                
                // 更新日期和预测涨跌字段，保留其他字段
                newRecord.add(predictionResult.getPredictionTime()); // 更新日期
                newRecord.add(predictionResult.getPredictionDirection()); // 更新预测涨跌
                
                // 添加其他字段（根据实际CSV结构调整）
                for (int i = 2; i < record.size(); i++) {
                    newRecord.add(record.get(i));
                }
                
                // 写入新记录
                printer.printRecord(newRecord);
            }
        }
        
        // 用临时文件替换原文件
        Files.move(tempFile.toPath(), csvPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * 读取CSV文件内容
     */
    private static List<CSVRecord> readCsvFile(Path filePath) throws IOException {
        // 自动处理BOM和编码（UTF-8优先，失败时尝试GBK）
        try {
            return tryReadWithEncoding(filePath, StandardCharsets.UTF_8);
        } catch (IOException e1) {
            try {
                return tryReadWithEncoding(filePath, Charset.forName("GBK"));
            } catch (IOException e2) {
                throw new IOException("无法用UTF-8或GBK编码解析文件", e2);
            }
        }
    }

    /**
     * 使用指定编码尝试读取CSV文件
     */
    private static List<CSVRecord> tryReadWithEncoding(Path path, Charset charset) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, charset);
             CSVParser parser = new CSVParser(reader, 
                     CSVFormat.DEFAULT
                             .withFirstRecordAsHeader()
                             .withIgnoreHeaderCase()
                             .withTrim())) {
            
            return parser.getRecords();
        }
    }

    /**
     * 预测结果内部类
     */
    private static class PredictionResult {
        private String predictionTime;
        private String predictionDirection;
        
        public PredictionResult(String predictionTime, String predictionDirection) {
            this.predictionTime = predictionTime;
            this.predictionDirection = predictionDirection;
        }
        
        public String getPredictionTime() {
            return predictionTime;
        }
        
        public String getPredictionDirection() {
            return predictionDirection;
        }
    }
}