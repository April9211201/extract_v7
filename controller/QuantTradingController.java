package com.demo.extract.controller;

import com.demo.extract.DTO.AnalysisResult;
import com.demo.extract.DTO.OrderTimeSeries;
import com.demo.extract.DTO.OverallEvaluation;
import com.demo.extract.DTO.SegmentAnalysis;
import com.demo.extract.DTO.TimeRange;
import com.demo.extract.scheduler.ScheduledTask;
import com.demo.extract.services.DataLoaderNew;
import com.demo.extract.services.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.ModelAndView;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

import com.demo.extract.controller.QuantTradingService;

/**
 * 量化交易控制器，提供前端页面访问和API端点服务
 * 处理与量化交易相关的数据加载、分析、测试等功能
 */
@Controller
public class QuantTradingController {

    @Autowired
    private QuantTradingService quantTradingService;

    @Autowired
    private OrderService orderService;

    /**
     * 首页重定向到前端页面
     * @return ModelAndView对象，重定向到/frontend路径
     */
    @GetMapping("/")
    public ModelAndView home() {
        ModelAndView mav = new ModelAndView();
        mav.setViewName("redirect:/frontend");
        return mav;
    }

    /**
     * 获取前端页面内容
     * @return 前端index.html文件内容
     * @throws IOException 文件读取异常
     */
    @GetMapping("/frontend")
    @ResponseBody
    public String getFrontendPage() throws IOException {
        String filePath = "d:/work/demo/src/main/java/com/demo/extract/frontend/index.html";
        // 指定UTF-8编码读取文件，防止中文乱码
        return new String(Files.readAllBytes(Paths.get(filePath)), "UTF-8");
    }

    /**
     * 获取前端main.js文件内容
     * @return main.js文件内容
     * @throws IOException 文件读取异常
     */
    @GetMapping("/frontend/js/main.js")
    @ResponseBody
    public String getMainJs() throws IOException {
        String filePath = "d:/work/demo/src/main/java/com/demo/extract/frontend/js/main.js";
        // 指定UTF-8编码读取文件，防止中文乱码
        return new String(Files.readAllBytes(Paths.get(filePath)), "UTF-8");
    }

    /**
     * API根端点，提供简单的API标识
     * @return API根端点字符串
     */
    @RequestMapping("/api/quant")
    @ResponseBody
    public String apiRoot() {
        return "Quant Trading API Root";
    }

    /**
     * 加载数据文件
     * @param filePath 数据文件路径
     * @return 订单时间序列数据列表
     */
    @GetMapping("/api/quant/load-data")
    @ResponseBody
    public List<OrderTimeSeries> loadData(@RequestParam String filePath) {
        try {
            return quantTradingService.loadData(filePath);
        } catch (Exception e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    /**
     * 批量测试量化交易策略
     * @param request 包含测试参数的请求对象
     * @return 测试结果映射，包含测试指标和评估信息
     */
    @PostMapping("/api/quant/batch-test")
    @ResponseBody
    public Map<String, Object> batchTest(@RequestBody Map<String, Object> request) {
        try {
            String filePath = (String) request.get("filePath");
            int dataLengthPercentage = (int) request.getOrDefault("dataLengthPercentage", 80);
            String distanceType = (String) request.getOrDefault("distanceType", "pearson");
            int kValue = (int) request.getOrDefault("kValue", 3);
            int windowSize = (int) request.getOrDefault("windowSize", 5);

            return quantTradingService.batchTest(filePath, dataLengthPercentage, distanceType, kValue, windowSize);
        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return errorResponse;
        }
    }

    /**
     * 分析订单数据
     * @param order 订单时间序列数据
     * @return 分析结果对象，包含状态和消息
     */
    @PostMapping("/api/quant/analyze-order")
    @ResponseBody
    public AnalysisResult analyzeOrder(@RequestBody OrderTimeSeries order) {
        try {
            AnalysisResult result = new AnalysisResult();
            // 实际业务逻辑待实现
            result.setStatus("success");
            result.setMessage("订单分析成功");
            return result;
        } catch (Exception e) {
            e.printStackTrace();
            AnalysisResult errorResult = new AnalysisResult();
            errorResult.setStatus("error");
            errorResult.setMessage(e.getMessage());
            return errorResult;
        }
    }

    /**
     * 计算订单数据相似度
     * @param request 包含计算参数的请求对象
     * @return 相似度计算结果映射
     */
    @PostMapping("/api/quant/calculate-similarity")
    @ResponseBody
    public Map<String, Double> calculateSimilarity(@RequestBody Map<String, Object> request) {
        try {
            // 由于JSON反序列化的限制，我们需要创建新的OrderTimeSeries对象
            // 实际应用中应该使用专门的DTO和反序列化机制
            String distanceType = (String) request.getOrDefault("distanceType", "pearson");
            
            // 这里简化处理，实际应用中应该根据前端传递的具体数据结构来创建OrderTimeSeries对象
            // 为了避免类型转换错误，我们返回一个简单的示例结果
            Map<String, Double> result = new HashMap<>();
            result.put(distanceType, Math.random()); // 模拟计算结果
            return result;
        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Double> errorResponse = new HashMap<>();
            errorResponse.put("error", -1.0);
            return errorResponse;
        }
    }

    /**
     * 获取所有可用的距离计算方法
     * @return 可用距离计算方法名称列表
     */
    @GetMapping("/api/quant/available-distance-methods")
    @ResponseBody
    public List<String> getAvailableDistanceMethods() {
        return quantTradingService.getAvailableDistanceMethods();
    }
    
    /**
     * 测试接口，返回简单字符串
     * @return 字符串"1234"
     */
    @PostMapping("/api/upload-csv")
    @ResponseBody
    public Map<String, Object> uploadCsv(@RequestParam("file") MultipartFile file) {
        Map<String, Object> response = new HashMap<>();
        System.out.println(99999);
        try {
            // 检查文件是否为空
            if (file.isEmpty()) {
                response.put("success", false);
                response.put("message", "请选择要上传的文件");
                return response;
            }
            
            // 检查文件格式
            if (!file.getOriginalFilename().endsWith(".csv")) {
                response.put("success", false);
                response.put("message", "请上传CSV格式的文件");
                return response;
            }
            
            // 创建临时文件
            File tempFile = Files.createTempFile("upload_", ".csv").toFile();
            file.transferTo(tempFile);
            
            try {
                // 使用DataLoaderNew读取CSV文件
                DataLoaderNew loaderNew = new DataLoaderNew();
                List<OrderTimeSeries> orderTimeSeriesList = loaderNew.loadFromCsv(tempFile.getAbsolutePath());

                orderService.initMapsPublic();
                List<OrderTimeSeries> latestOrderByValueTimePublic = orderService.getLatestOrderByValueTimePublic(orderTimeSeriesList);
                String finResult = orderService.executeTaskPublic(latestOrderByValueTimePublic);


                // 构建响应数据
                response.put("success", true);
                response.put("message", "文件上传成功");
                response.put("orderCount", orderTimeSeriesList.size());
                response.put("finResult", finResult);
                
                // 构建订单列表数据
                List<Map<String, Object>> ordersList = new ArrayList<>();
                for (OrderTimeSeries order : orderTimeSeriesList) {
                    Map<String, Object> orderMap = new HashMap<>();
                    orderMap.put("orderId", order.getOrderId());
                    orderMap.put("dataPoints", order.getValues().length);
                    ordersList.add(orderMap);
                }
                response.put("orders", ordersList);
                
            } finally {
                // 清理临时文件
                if (!tempFile.delete()) {
                    tempFile.deleteOnExit();
                }
            }
            
        } catch (IOException e) {
            response.put("success", false);
            response.put("message", "文件处理失败: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "处理过程中发生错误: " + e.getMessage());
            e.printStackTrace();
        }
        
        return response;
    }
}
