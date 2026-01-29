package com.demo.extract.services;

import com.demo.extract.DTO.OrderTimeSeries;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class PearsonCorrelationCalculator {

    /**
     * 新增：按指标名计算部分皮尔逊相关系数（与 computePartial 逻辑一致，只是数据来源改为动态指标）。
     * - 当 featureName 对应原 6 个字段时，取值与旧版 type=1..6 一致。
     * - 当 featureName 为新指标名时，从 OrderTimeSeries.extraFeatures 中取值。
     */
    public static double computePartialByName(OrderTimeSeries s1, OrderTimeSeries s2, double ratio, String featureName) {
        double[] a1 = s1 != null ? s1.getSeriesByName(featureName) : null;
        double[] a2 = s2 != null ? s2.getSeriesByName(featureName) : null;

        if (a1 == null || a2 == null) {
            // 与旧版 default 行为一致：回退到 values
            return computePartial(s1, s2, ratio, 1);
        }

        int split1 = (int) Math.round(a1.length * ratio);
        int split2 = (int) Math.round(a2.length * ratio);

        split1 = Math.max(1, split1);
        split2 = Math.max(1, split2);

        int len = Math.min(split1, split2);
        len = Math.min(len, Math.min(a1.length, a2.length));
        if (len <= 1) {
            return 0.0;
        }

        double mean1 = 0.0;
        double mean2 = 0.0;
        for (int i = 0; i < len; i++) {
            mean1 += a1[i];
            mean2 += a2[i];
        }
        mean1 /= len;
        mean2 /= len;

        double numerator = 0.0;
        double denom1 = 0.0;
        double denom2 = 0.0;
        for (int i = 0; i < len; i++) {
            double x = a1[i] - mean1;
            double y = a2[i] - mean2;
            numerator += x * y;
            denom1 += x * x;
            denom2 += y * y;
        }
        if (denom1 == 0.0 || denom2 == 0.0) {
            return 0.0;
        }
        return numerator / (Math.sqrt(denom1) * Math.sqrt(denom2));
    }

    /**
     * 计算两个OrderTimeSeries的完整皮尔逊相关系数
     * @param s1 第一个时间序列
     * @param s2 第二个时间序列
     * @param type 特征类型 (1: values, 2: close, 3: open, 4: atr, 5: TH, 6: TL, 其他: 默认使用values)
     * @return 皮尔逊相关系数值 (-1到1之间)
     */
    public static double compute(OrderTimeSeries s1, OrderTimeSeries s2, Integer type) {
        List<Double> data1 = getDataByType(s1, type);
        List<Double> data2 = getDataByType(s2, type);

        // 确保两个序列长度相同
        int minLength = Math.min(data1.size(), data2.size());
        data1 = data1.subList(0, minLength);
        data2 = data2.subList(0, minLength);

        // 计算平均值
        double mean1 = calculateMean(data1);
        double mean2 = calculateMean(data2);

        // 计算分子和分母
        double numerator = 0.0;
        double denominator1 = 0.0;
        double denominator2 = 0.0;

        for (int i = 0; i < minLength; i++) {
            double x = data1.get(i) - mean1;
            double y = data2.get(i) - mean2;

            numerator += x * y;
            denominator1 += x * x;
            denominator2 += y * y;
        }

        // 避免除以零
        if (denominator1 == 0 || denominator2 == 0) {
            return 0.0;
        }

        return numerator / (Math.sqrt(denominator1) * Math.sqrt(denominator2));
    }

    /**
     * 计算两个OrderTimeSeries的部分皮尔逊相关系数（按比例截取数据）
     * @param s1 第一个时间序列（目标序列）
     * @param s2 第二个时间序列（参考序列）
     * @param ratio 截取比例 (0.0-1.0)
     * @param type 特征类型 (1: values, 2: close, 3: open, 4: atr, 5: TH, 6: TL, 其他: 默认使用values)
     * @return 皮尔逊相关系数值 (-1到1之间)
     */
    public static double computePartial(OrderTimeSeries s1, OrderTimeSeries s2, double ratio, Integer type) {
        // 计算目标序列和参考序列的截取点
        List<Double> fullData1 = getDataByType(s1, type);
        List<Double> fullData2 = getDataByType(s2, type);

        int splitPointS1 = (int) Math.round(fullData1.size() * ratio);
        int splitPointS2 = (int) Math.round(fullData2.size() * ratio);

        // 确保截取点至少为1
        splitPointS1 = Math.max(1, splitPointS1);
        splitPointS2 = Math.max(1, splitPointS2);

        // 截取数据
        List<Double> data1 = fullData1.subList(0, splitPointS1);
        List<Double> data2 = fullData2.subList(0, splitPointS2);

        // 确保两个序列长度相同
        int minLength = Math.min(data1.size(), data2.size());
        data1 = data1.subList(0, minLength);
        data2 = data2.subList(0, minLength);

        // 计算平均值
        double mean1 = calculateMean(data1);
        double mean2 = calculateMean(data2);

        // 计算分子和分母
        double numerator = 0.0;
        double denominator1 = 0.0;
        double denominator2 = 0.0;

        for (int i = 0; i < minLength; i++) {
            double x = data1.get(i) - mean1;
            double y = data2.get(i) - mean2;

            numerator += x * y;
            denominator1 += x * x;
            denominator2 += y * y;
        }

        // 避免除以零
        if (denominator1 == 0 || denominator2 == 0) {
            return 0.0;
        }

        return numerator / (Math.sqrt(denominator1) * Math.sqrt(denominator2));
    }

    /**
     * 计算收盘价的部分皮尔逊相关系数
     */
    public static double computePartialClose(OrderTimeSeries s1, OrderTimeSeries s2, double ratio) {
        return computePartial(s1, s2, ratio, 2);
    }

    /**
     * 计算开盘价的部分皮尔逊相关系数
     */
    public static double computePartialOpen(OrderTimeSeries s1, OrderTimeSeries s2, double ratio) {
        return computePartial(s1, s2, ratio, 3);
    }

    /**
     * 计算ATR的部分皮尔逊相关系数
     */
    public static double computePartialAtr(OrderTimeSeries s1, OrderTimeSeries s2, double ratio) {
        return computePartial(s1, s2, ratio, 4);
    }

    /**
     * 计算TH的部分皮尔逊相关系数
     */
    public static double computePartialTH(OrderTimeSeries s1, OrderTimeSeries s2, double ratio) {
        return computePartial(s1, s2, ratio, 5);
    }

    /**
     * 计算TL的部分皮尔逊相关系数
     */
    public static double computePartialTL(OrderTimeSeries s1, OrderTimeSeries s2, double ratio) {
        return computePartial(s1, s2, ratio, 6);
    }

    /**
     * 计算列表的平均值
     */
    private static double calculateMean(List<Double> data) {
        return data.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    /**
     * 根据类型获取相应的数据
     */
    private static List<Double> getDataByType(OrderTimeSeries series, Integer type) {
        if (series == null) {
            throw new IllegalArgumentException("OrderTimeSeries cannot be null");
        }

        switch (type) {
            case 1:
                return Arrays.stream(series.getValues())
                        .boxed()
                        .collect(Collectors.toList());
            case 2:
                return Arrays.stream(series.getClose())
                        .boxed()
                        .collect(Collectors.toList());
            case 3:
                return Arrays.stream(series.getOpen())
                        .boxed()
                        .collect(Collectors.toList());
            case 4:
                return Arrays.stream(series.getAtr())
                        .boxed()
                        .collect(Collectors.toList());
            case 5:
                return Arrays.stream(series.getTH())
                        .boxed()
                        .collect(Collectors.toList());
            case 6:
                return Arrays.stream(series.getTL())
                        .boxed()
                        .collect(Collectors.toList());
            default:
                return Arrays.stream(series.getValues())
                        .boxed()
                        .collect(Collectors.toList());
        }
    }
}