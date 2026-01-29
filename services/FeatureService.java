package com.demo.extract.services;


import com.demo.extract.DTO.OrderFeatures;
import com.demo.extract.DTO.OrderTimeSeries;
import org.apache.commons.math3.stat.StatUtils;
import org.apache.commons.math3.stat.descriptive.moment.*;
import org.apache.commons.math3.stat.regression.SimpleRegression;
import org.apache.ibatis.annotations.Param;

import java.util.Arrays;

public class FeatureService {
    public OrderFeatures extractFeatures(OrderTimeSeries series,Integer type) {
        // 保持原有 type=1..6 行为不变，只是把底层取数组逻辑复用到“按名称”版本。
        String featureName;
        switch (type) {
            case 1: featureName = "values"; break;
            case 2: featureName = "close"; break;
            case 3: featureName = "open"; break;
            case 4: featureName = "atr"; break;
            case 5: featureName = "TH"; break;
            case 6: featureName = "TL"; break;
            default: featureName = "values"; break;
        }
        return extractFeatures(series, featureName);
    }

    /**
     * 新增：按指标名提取特征（与旧逻辑完全一致，仅“取哪条序列”改为动态）。
     * - 当 featureName 对应原6个字段时，取值与旧版一致。
     * - 当 featureName 为新指标名时，从 OrderTimeSeries.extraFeatures 中取值。
     */
    public OrderFeatures extractFeatures(OrderTimeSeries series, String featureName) {
        double[] values = series.getSeriesByName(featureName);
        if (values == null) {
            // 兜底：与旧版 default 行为一致 -> values
            values = series.getValues();
        }

        double[] timestamps = series.getTimestamps();

        // 基础统计量
        double mean = StatUtils.mean(values);
        double std = new StandardDeviation().evaluate(values);
        double skewness = new Skewness().evaluate(values);
        double kurtosis = new Kurtosis().evaluate(values);

        // 趋势特征
        Double slope = null, intercept = null, rValue = null, pValue = null;
        if (values.length > 1) {
            SimpleRegression regression = new SimpleRegression();
            for (int i = 0; i < values.length; i++) {
                regression.addData(timestamps[i], values[i]);
            }
            slope = regression.getSlope();
            intercept = regression.getIntercept();
            rValue = regression.getR();
            pValue = regression.getSignificance();
        }

        return OrderFeatures.builder()
                .orderId(series.getOrderId())
                .count(values.length)
                .mean(mean)
                .std(std)
                .min(StatUtils.min(values))
                .max(StatUtils.max(values))
                .median(StatUtils.percentile(values, 50))
                .q25(StatUtils.percentile(values, 25))
                .q75(StatUtils.percentile(values, 75))
                .skewness(skewness)
                .kurtosis(kurtosis)
                .range(StatUtils.max(values) - StatUtils.min(values))
                .firstValue(values[0])
                .lastValue(values[values.length-1])
                .absMax(StatUtils.max(Arrays.stream(values).map(Math::abs).toArray()))
                .absMean(StatUtils.mean(Arrays.stream(values).map(Math::abs).toArray()))
                .posCount(Arrays.stream(values).filter(v -> v > 0).count())
                .negCount(Arrays.stream(values).filter(v -> v < 0).count())
                .zeroCount(Arrays.stream(values).filter(v -> v == 0).count())
                .trendSlope(slope)
                .trendIntercept(intercept)
                .trendRValue(rValue)
                .trendPValue(pValue)
                .build();
    }

    public OrderFeatures extractClose(OrderTimeSeries series) {
        double[] values = series.getClose();
        double[] timestamps = series.getTimestamps();

        // 基础统计量
        double mean = StatUtils.mean(values);
        double std = new StandardDeviation().evaluate(values);
        double skewness = new Skewness().evaluate(values);
        double kurtosis = new Kurtosis().evaluate(values);

        // 趋势特征
        Double slope = null, intercept = null, rValue = null, pValue = null;
        if (values.length > 1) {
            SimpleRegression regression = new SimpleRegression();
            for (int i = 0; i < values.length; i++) {
                regression.addData(timestamps[i], values[i]);
            }
            slope = regression.getSlope();
            intercept = regression.getIntercept();
            rValue = regression.getR();
            pValue = regression.getSignificance();
        }

        return OrderFeatures.builder()
                .orderId(series.getOrderId())
                .count(values.length)
                .mean(mean)
                .std(std)
                .min(StatUtils.min(values))
                .max(StatUtils.max(values))
                .median(StatUtils.percentile(values, 50))
                .q25(StatUtils.percentile(values, 25))
                .q75(StatUtils.percentile(values, 75))
                .skewness(skewness)
                .kurtosis(kurtosis)
                .range(StatUtils.max(values) - StatUtils.min(values))
                .firstValue(values[0])
                .lastValue(values[values.length-1])
                .absMax(StatUtils.max(Arrays.stream(values).map(Math::abs).toArray()))
                .absMean(StatUtils.mean(Arrays.stream(values).map(Math::abs).toArray()))
                .posCount(Arrays.stream(values).filter(v -> v > 0).count())
                .negCount(Arrays.stream(values).filter(v -> v < 0).count())
                .zeroCount(Arrays.stream(values).filter(v -> v == 0).count())
                .trendSlope(slope)
                .trendIntercept(intercept)
                .trendRValue(rValue)
                .trendPValue(pValue)
                .build();
    }

    public OrderFeatures extractOpen(OrderTimeSeries series) {
        double[] values = series.getOpen();
        double[] timestamps = series.getTimestamps();

        // 基础统计量
        double mean = StatUtils.mean(values);
        double std = new StandardDeviation().evaluate(values);
        double skewness = new Skewness().evaluate(values);
        double kurtosis = new Kurtosis().evaluate(values);

        // 趋势特征
        Double slope = null, intercept = null, rValue = null, pValue = null;
        if (values.length > 1) {
            SimpleRegression regression = new SimpleRegression();
            for (int i = 0; i < values.length; i++) {
                regression.addData(timestamps[i], values[i]);
            }
            slope = regression.getSlope();
            intercept = regression.getIntercept();
            rValue = regression.getR();
            pValue = regression.getSignificance();
        }

        return OrderFeatures.builder()
                .orderId(series.getOrderId())
                .count(values.length)
                .mean(mean)
                .std(std)
                .min(StatUtils.min(values))
                .max(StatUtils.max(values))
                .median(StatUtils.percentile(values, 50))
                .q25(StatUtils.percentile(values, 25))
                .q75(StatUtils.percentile(values, 75))
                .skewness(skewness)
                .kurtosis(kurtosis)
                .range(StatUtils.max(values) - StatUtils.min(values))
                .firstValue(values[0])
                .lastValue(values[values.length-1])
                .absMax(StatUtils.max(Arrays.stream(values).map(Math::abs).toArray()))
                .absMean(StatUtils.mean(Arrays.stream(values).map(Math::abs).toArray()))
                .posCount(Arrays.stream(values).filter(v -> v > 0).count())
                .negCount(Arrays.stream(values).filter(v -> v < 0).count())
                .zeroCount(Arrays.stream(values).filter(v -> v == 0).count())
                .trendSlope(slope)
                .trendIntercept(intercept)
                .trendRValue(rValue)
                .trendPValue(pValue)
                .build();
    }
}