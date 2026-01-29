package com.demo.extract.scheduler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * 手动预测客户端
 * 功能：发送POST请求获取预测数据，解析返回的JSON，提取预测方向和预测时间
 */
public class ManualPredictionClient {
    // 发送POST请求的URL
    private static final String API_URL = "http://192.168.111.92:5002/api/manual_predict";
    // JSON解析器
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    // 日期格式化
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    public static void main(String[] args) {
        try {
            System.out.println("开始发送预测请求: " + DATE_FORMAT.format(new Date()));
            
            // 发送POST请求并获取预测结果
            PredictionResult result = getPredictionResult();
            
            if (result != null) {
                System.out.println("预测请求成功，结果如下:");
                System.out.println("预测时间: " + result.getPredictionTime());
                System.out.println("预测方向: " + result.getPredictionDirection());
            }
        } catch (Exception e) {
            System.err.println("请求处理异常: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 发送POST请求获取预测结果
     */
    public static PredictionResult getPredictionResult() {
        try {
            // 创建RestTemplate实例
            RestTemplate restTemplate = new RestTemplate();
            
            // 设置请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            // 构建空的请求体（根据用户要求，不需要参数）
            Map<String, Object> requestBody = new HashMap<>();
            
            // 创建请求实体
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);
            
            // 发送请求
            ResponseEntity<String> response = restTemplate.exchange(
                    API_URL,
                    HttpMethod.POST,
                    requestEntity,
                    String.class
            );
            
            // 检查响应状态
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                System.out.println("收到响应: " + response.getBody());
                
                // 解析JSON响应
                JsonNode rootNode = OBJECT_MAPPER.readTree(response.getBody());
                
                // 提取预测时间和预测方向
                String predictionTime = rootNode.path("预测时间").asText();
                String predictionDirection = rootNode.path("预测涨跌").asText();
                
                // 如果提取到的值为空，尝试使用其他可能的字段名
                if (predictionTime.isEmpty()) {
                    predictionTime = rootNode.path("predict_time").asText();
                }
                
                if (predictionDirection.isEmpty()) {
                    predictionDirection = rootNode.path("predict_direction").asText();
                }
                
                return new PredictionResult(predictionTime, predictionDirection);
            } else {
                System.err.println("API请求失败: 状态码 " + response.getStatusCode());
            }
        } catch (Exception e) {
            System.err.println("发送POST请求异常: " + e.getMessage());
        }
        return null;
    }

    /**
     * 预测结果内部类
     */
    public static class PredictionResult {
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
        
        @Override
        public String toString() {
            return "PredictionResult{" +
                    "predictionTime='" + predictionTime + '\'' +
                    ", predictionDirection='" + predictionDirection + '\'' +
                    '}';
        }
    }
}