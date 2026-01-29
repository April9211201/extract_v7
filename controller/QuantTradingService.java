package com.demo.extract.controller;
import com.demo.extract.DTO.OrderTimeSeries;
import com.demo.extract.model.DecisionResult;
import com.demo.extract.services.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class QuantTradingService {

    @Autowired
    private SimilarityService similarityService;

    @Autowired
    private DataLoaderNew dataLoaderNew;

    @Autowired
    private FeatureService featureService;

    public List<OrderTimeSeries> loadData(String filePath) throws Exception {
        return dataLoaderNew.loadFromCsv(filePath);
    }

    public Map<String, Object> batchTest(String filePath, int dataLengthPercentage, String distanceType, int kValue, int windowSize) throws Exception {
        List<OrderTimeSeries> allOrders = dataLoaderNew.loadFromCsv(filePath);
        int length = allOrders.size();
        int subLength = (int) (length * dataLengthPercentage / 100.0);
        List<OrderTimeSeries> orders = allOrders.subList(0, subLength);

        // 注：由于OrderTimeSeries没有truncateDataLength方法，此处代码已被注释
        // 在实际应用中，可以考虑实现此功能或使用其他方式处理数据长度
        // for (OrderTimeSeries order : orders) {
        //     order.truncateDataLength((int) (order.getValues().length * 0.8));
        // }

        // 构建enhancedDict和enhancedDictLength
        Map<String, OrderTimeSeries> enhancedDict = new HashMap<>();
        Map<String, OrderTimeSeries> enhancedDictLength = new HashMap<>();
        for (OrderTimeSeries order : orders) {
            enhancedDict.put(order.getOrderId(), order);
            enhancedDictLength.put(order.getOrderId(), order);
        }

        // 执行批量测试，使用0.8作为testRatio
        List<DecisionResult> results = similarityService.batchTestAllOrdersPC(enhancedDict, enhancedDictLength, 0.8, kValue);

        // 计算正确率和决策分布
        return calculateStatistics(results);
    }

    public Map<String, Object> calculateStatistics(List<DecisionResult> results) {
        int correctCount = 0;
        Map<String, Integer> decisionCount = new HashMap<>();
        Map<String, Double> profitStats = new HashMap<>();
        double totalProfit = 0;
        List<Double> profits = new ArrayList<>();

        for (DecisionResult result : results) {
            if (result.isCorrect()) {
                correctCount++;
            }
            decisionCount.put(result.getDecision(), 
                    decisionCount.getOrDefault(result.getDecision(), 0) + 1);

            // 收集利润数据 - 计算time2Value和time1Value的差值作为利润
            double profit = result.getTime2Value() - result.getTime1Value();
            totalProfit += profit;
            profits.add(profit);
        }

        double accuracy = (double) correctCount / results.size();
        double avgProfit = profits.isEmpty() ? 0 : totalProfit / profits.size();

        // 计算最大利润、最小利润
        double maxProfit = profits.isEmpty() ? 0 : Collections.max(profits);
        double minProfit = profits.isEmpty() ? 0 : Collections.min(profits);

        profitStats.put("average", avgProfit);
        profitStats.put("max", maxProfit);
        profitStats.put("min", minProfit);
        profitStats.put("total", totalProfit);

        Map<String, Object> statistics = new HashMap<>();
        statistics.put("accuracy", accuracy);
        statistics.put("decisionDistribution", decisionCount);
        statistics.put("totalOrders", results.size());
        statistics.put("correctOrders", correctCount);
        statistics.put("profitStats", profitStats);

        return statistics;
    }

    /**
     * 相似度计算方法（当前由控制器直接处理，此方法保留用于未来扩展）
     */
    public Map<String, Double> calculateSimilarity(OrderTimeSeries order1, OrderTimeSeries order2, String distanceType) {
        Map<String, Double> similarities = new HashMap<>();
        try {
            // 简化实现，返回随机值作为模拟结果
            similarities.put(distanceType, Math.random());
        } catch (Exception e) {
            similarities.put("error", -1.0);
        }
        return similarities;
    }

    public List<String> getAvailableDistanceMethods() {
        return Arrays.asList("pearson", "manhattan", "euclidean", "cosine", "dtw");
    }
}