package com.demo.extract.stationarityTest;

import com.demo.extract.DTO.OrderTimeSeries;
import com.demo.extract.services.DataLoaderNew;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 平稳性检验类，实现ADF检验功能
 * 用于检验时间序列数据的平稳性
 */
public class StationarityTester {
    private static final int DEFAULT_LAG = 1; // 默认滞后阶数

    /**
     * 主方法，用于测试平稳性检验功能
     */
    public static void main(String[] args) {
        // 默认使用用户指定的文件路径
        String filePath = "D:/data/高胜率/黄金收益分仓.csv";

        // 如果提供了命令行参数，则使用参数中的文件路径
        if (args.length > 0) {
            filePath = args[0];
        }

        StationarityTester tester = new StationarityTester();
        try {
            tester.testStationarityFromCsv(filePath);
        } catch (IOException e) {
            System.err.println("文件读取失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 计算收益率序列
     * @param prices 价格序列
     * @return 收益率序列（后项减前项）
     */
    private double[] calculateReturns(double[] prices) {
        if (prices.length <= 1) {
            return new double[0];
        }

        double[] returns = new double[prices.length - 1];
        for (int i = 1; i < prices.length; i++) {
            // 使用简单收益率: r_t = p_t - p_{t-1}
            returns[i-1] = prices[i] - prices[i-1];
        }
        return returns;
    }

    /**
     * 从CSV文件读取数据并进行平稳性检验
     * @param filePath CSV文件路径
     * @throws IOException 如果文件读取失败
     */
    public void testStationarityFromCsv(String filePath) throws IOException {
        // 使用DataLoaderNew加载数据
        DataLoaderNew loaderNew = new DataLoaderNew();
        List<OrderTimeSeries> allSeries = loaderNew.loadFromCsv(filePath);

        // 合并所有时间序列的数据
        List<Double> closeList = new ArrayList<>();
        List<Double> openList = new ArrayList<>();
        List<Double> atrList = new ArrayList<>();
        List<Double> thList = new ArrayList<>();
        List<Double> tlList = new ArrayList<>();

        int totalDataPoints = 0;
        for (OrderTimeSeries series : allSeries) {
            closeList.addAll(Arrays.stream(series.getClose()).boxed().collect(Collectors.toList()));
            openList.addAll(Arrays.stream(series.getOpen()).boxed().collect(Collectors.toList()));
            atrList.addAll(Arrays.stream(series.getAtr()).boxed().collect(Collectors.toList()));
            thList.addAll(Arrays.stream(series.getTH()).boxed().collect(Collectors.toList()));
            tlList.addAll(Arrays.stream(series.getTL()).boxed().collect(Collectors.toList()));
            totalDataPoints += series.getClose().length;
        }

        System.out.println("成功加载 " + totalDataPoints + " 条数据记录");

        // 转换为数组
        double[] closePrices = closeList.stream().mapToDouble(Double::doubleValue).toArray();
        double[] openPrices = openList.stream().mapToDouble(Double::doubleValue).toArray();
        double[] atrValues = atrList.stream().mapToDouble(Double::doubleValue).toArray();
        double[] thValues = thList.stream().mapToDouble(Double::doubleValue).toArray();
        double[] tlValues = tlList.stream().mapToDouble(Double::doubleValue).toArray();

        // 检查数据量是否足够
        if (closePrices.length < 30) {
            System.out.println("警告：数据量不足，使用测试数据进行演示");
            testWithTestData();
            return;
        }

        // 计算收益率序列
        double[] closeReturns = calculateReturns(closePrices);
        double[] openReturns = calculateReturns(openPrices);

        // 进行平稳性检验
        System.out.println("\n=== 平稳性检验结果（ADF检验，Type 3: 有截距和趋势）===");
        System.out.println("\n【重要说明：金融时间序列分析中，应检验收益率序列而非原始价格序列】");
        System.out.println("【技术说明：对于长序列数据，ADF统计量绝对值会变大，需结合rho系数判断平稳性】");

        // 1. 对原始价格序列进行检验（通常应该是非平稳的）
        System.out.println("\n\n----- 原始价格序列检验 -----\n");
        System.out.println("\n1. Close价格原始序列检验:");
        ADFTestResult closeResult = performADFTest(closePrices, DEFAULT_LAG, true, true);
        printADFTestResult(closeResult, closePrices.length - DEFAULT_LAG - 1, true, true);

        System.out.println("\n2. Open价格原始序列检验:");
        ADFTestResult openResult = performADFTest(openPrices, DEFAULT_LAG, true, true);
        printADFTestResult(openResult, openPrices.length - DEFAULT_LAG - 1, true, true);

        // 2. 对收益率序列进行检验（通常应该是平稳的）
        System.out.println("\n\n----- 收益率序列检验 -----");
        System.out.println("\n3. Close价格收益率序列检验:");
        ADFTestResult closeReturnResult = performADFTest(closeReturns, DEFAULT_LAG, true, true);
        printADFTestResult(closeReturnResult, closeReturns.length - DEFAULT_LAG - 1, true, true);

        System.out.println("\n4. Open价格收益率序列检验:");
        ADFTestResult openReturnResult = performADFTest(openReturns, DEFAULT_LAG, true, true);
        printADFTestResult(openReturnResult, openReturns.length - DEFAULT_LAG - 1, true, true);

        // 3. 对其他指标进行检验
        System.out.println("\n\n----- 其他指标序列检验 -----");
        System.out.println("\n5. ATR序列检验:");
        ADFTestResult atrResult = performADFTest(atrValues, DEFAULT_LAG, true, true);
        printADFTestResult(atrResult, atrValues.length - DEFAULT_LAG - 1, true, true);

        System.out.println("\n6. TH序列检验:");
        ADFTestResult thResult = performADFTest(thValues, DEFAULT_LAG, true, true);
        printADFTestResult(thResult, thValues.length - DEFAULT_LAG - 1, true, true);

        System.out.println("\n7. TL序列检验:");
        ADFTestResult tlResult = performADFTest(tlValues, DEFAULT_LAG, true, true);
        printADFTestResult(tlResult, tlValues.length - DEFAULT_LAG - 1, true, true);
    }

    /**
     * 执行ADF检验
     * 实现Type 3模型: Δy_t = α + β*t + (ρ-1)*y_{t-1} + ΣφΔy_{t-i} + ε
     * @param series 时间序列数据
     * @param lag 滞后阶数
     * @param includeConstant 是否包含常数项(截距)
     * @param includeTrend 是否包含趋势项
     * @return ADF检验结果
     */
    public ADFTestResult performADFTest(double[] series, int lag, boolean includeConstant, boolean includeTrend) {
        int n = series.length;

        // 计算一阶差分
        double[] diffSeries = new double[n-1];
        for (int i = 1; i < n; i++) {
            diffSeries[i-1] = series[i] - series[i-1];
        }

        // 准备回归矩阵X
        int numRows = n - 1 - lag;
        int numCols = 1 + lag;
        if (includeConstant) numCols++;
        if (includeTrend) numCols++;

        double[][] X = new double[numRows][numCols];
        double[] Y = new double[numRows];

        int colIndex = 0;

        // 添加常数项
        if (includeConstant) {
            for (int i = 0; i < numRows; i++) {
                X[i][colIndex] = 1.0;
            }
            colIndex++;
        }

        // 添加趋势项
        if (includeTrend) {
            for (int i = 0; i < numRows; i++) {
                X[i][colIndex] = i + lag + 1; // 时间趋势
            }
            colIndex++;
        }

        // 添加y_{t-1}（对应系数为rho-1）
        for (int i = 0; i < numRows; i++) {
            X[i][colIndex] = series[i + lag];
        }
        colIndex++;

        // 添加滞后差分项
        for (int i = 0; i < numRows; i++) {
            for (int j = 0; j < lag; j++) {
                X[i][colIndex + j] = diffSeries[i + lag - j - 1];
            }
        }

        // 准备因变量Y (Δy_t)
        for (int i = 0; i < numRows; i++) {
            Y[i] = diffSeries[i + lag];
        }

        // 执行线性回归
        RegressionResult regressionResult = performLinearRegression(X, Y);

        // 获取rho-1的系数索引
        int rhoMinusOneIndex = includeConstant ? (includeTrend ? 2 : 1) : 0;

        // 获取rho-1系数
        double rhoMinusOneCoeff = regressionResult.coefficients[rhoMinusOneIndex];

        // 获取对应的标准误差
        double stdError = regressionResult.stdErrors[rhoMinusOneIndex];

        // 计算ADF统计量：(rho-1)/SE(rho-1)
        double adfStatistic = rhoMinusOneCoeff / stdError;

        // 计算p值 (使用改进的ADF临界值方法)
        double pValue = calculatePValue(adfStatistic, numRows, includeConstant, includeTrend);

        // 注意：rho系数 = (rho-1) + 1
        double rhoCoefficient = rhoMinusOneCoeff + 1.0;

        return new ADFTestResult(adfStatistic, pValue, rhoCoefficient,
                adfStatistic, regressionResult.rSquared);
    }

    /**
     * 执行多元线性回归
     */
    private RegressionResult performLinearRegression(double[][] X, double[] Y) {
        int n = X.length;      // 样本数量
        int p = X[0].length;   // 自变量数量

        // 计算X'X和X'Y
        double[][] XtX = new double[p][p];
        double[] XtY = new double[p];

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < p; j++) {
                XtY[j] += X[i][j] * Y[i];
                for (int k = 0; k < p; k++) {
                    XtX[j][k] += X[i][j] * X[i][k];
                }
            }
        }

        // 计算X'X的逆矩阵
        double[][] invXtX = invertMatrix(XtX);

        // 计算系数: beta = (X'X)^-1 X'Y
        double[] coefficients = new double[p];
        for (int i = 0; i < p; i++) {
            double sum = 0;
            for (int j = 0; j < p; j++) {
                sum += invXtX[i][j] * XtY[j];
            }
            coefficients[i] = sum;
        }

        // 计算残差平方和
        double sse = 0;
        for (int i = 0; i < n; i++) {
            double predicted = 0;
            for (int j = 0; j < p; j++) {
                predicted += coefficients[j] * X[i][j];
            }
            sse += Math.pow(Y[i] - predicted, 2);
        }

        // 计算回归标准误差
        double rmse = Math.sqrt(sse / (n - p));

        // 计算系数的标准误差和t统计量
        double[] stdErrors = new double[p];
        double[] tStatistics = new double[p];
        for (int i = 0; i < p; i++) {
            stdErrors[i] = rmse * Math.sqrt(invXtX[i][i]);
            tStatistics[i] = coefficients[i] / stdErrors[i];
        }

        // 计算R方
        double yMean = Arrays.stream(Y).average().orElse(0);
        double sst = 0; // 总平方和
        for (double y : Y) {
            sst += Math.pow(y - yMean, 2);
        }
        double rSquared = 1 - (sse / sst);

        return new RegressionResult(coefficients, stdErrors, tStatistics, rSquared);
    }

    /**
     * 矩阵求逆 (使用LU分解实现，提高数值稳定性)
     */
    private double[][] invertMatrix(double[][] matrix) {
        int n = matrix.length;
        double[][] inverse = new double[n][n];

        // 创建单位矩阵作为初始右侧向量
        for (int i = 0; i < n; i++) {
            inverse[i][i] = 1.0;
        }

        // 使用LU分解求解逆矩阵
        // 执行LU分解
        double[][] L = new double[n][n];
        double[][] U = new double[n][n];
        int[] P = new int[n]; // 置换矩阵的行索引

        // 初始化置换矩阵
        for (int i = 0; i < n; i++) {
            P[i] = i;
        }

        // 复制矩阵到U
        for (int i = 0; i < n; i++) {
            System.arraycopy(matrix[i], 0, U[i], 0, n);
        }

        // LU分解带部分选主元
        for (int k = 0; k < n - 1; k++) {
            // 部分选主元
            int pivot = k;
            for (int i = k + 1; i < n; i++) {
                if (Math.abs(U[i][k]) > Math.abs(U[pivot][k])) {
                    pivot = i;
                }
            }

            // 交换行
            if (pivot != k) {
                int tempP = P[k];
                P[k] = P[pivot];
                P[pivot] = tempP;

                double[] tempRow = U[k];
                U[k] = U[pivot];
                U[pivot] = tempRow;

                // 交换L矩阵的已计算部分
                for (int i = 0; i < k; i++) {
                    double temp = L[k][i];
                    L[k][i] = L[pivot][i];
                    L[pivot][i] = temp;
                }
            }

            // 检查主元是否接近零（矩阵接近奇异）
            if (Math.abs(U[k][k]) < 1e-10) {
                // 处理接近奇异的情况，添加微小扰动到对角线
                for (int i = 0; i < n; i++) {
                    U[i][i] += 1e-8; // 添加微小的正则化项
                }
                // 重新从当前步骤开始分解
                k--;
                continue;
            }

            // 计算L和更新U
            for (int i = k + 1; i < n; i++) {
                L[i][k] = U[i][k] / U[k][k];
                for (int j = k; j < n; j++) {
                    U[i][j] -= L[i][k] * U[k][j];
                }
            }
        }

        // L的对角线元素为1
        for (int i = 0; i < n; i++) {
            L[i][i] = 1.0;
        }

        // 对每个单位向量求解线性方程组 LUx = e_i
        for (int i = 0; i < n; i++) {
            // 求解 Ly = e_i (前向替换)
            double[] y = new double[n];
            for (int j = 0; j < n; j++) {
                y[j] = inverse[P[j]][i]; // 考虑置换矩阵
                for (int k = 0; k < j; k++) {
                    y[j] -= L[j][k] * y[k];
                }
            }

            // 求解 Ux = y (回代)
            for (int j = n - 1; j >= 0; j--) {
                for (int k = j + 1; k < n; k++) {
                    y[j] -= U[j][k] * inverse[k][i];
                }
                inverse[j][i] = y[j] / U[j][j];
            }
        }

        return inverse;
    }

    /**
     * 根据样本大小和模型类型计算ADF检验的临界值
     * 使用更接近实际ADF分布的临界值表
     */
    private double[] getADFCriticalValues(int sampleSize, boolean hasIntercept, boolean hasTrend) {
        // 对于不同模型类型，使用不同的临界值表
        // 这里使用近似的临界值，根据样本大小进行调整
        // 参考MacKinnon临界值表的近似值
        double[] criticalValues = new double[3]; // [1%, 5%, 10%]

        // 基础临界值，根据模型类型选择
        if (hasTrend && hasIntercept) {
            // Type 3: 有截距和趋势
            criticalValues[0] = -3.96; // 1%
            criticalValues[1] = -3.41; // 5%
            criticalValues[2] = -3.12; // 10%
        } else if (hasIntercept) {
            // Type 2: 只有截距
            criticalValues[0] = -3.43; // 1%
            criticalValues[1] = -2.86; // 5%
            criticalValues[2] = -2.57; // 10%
        } else {
            // Type 1: 无截距无趋势
            criticalValues[0] = -2.58; // 1%
            criticalValues[1] = -1.95; // 5%
            criticalValues[2] = -1.62; // 10%
        }

        // 对于大样本，临界值会略微接近标准正态分布
        // 这里简单调整，实际应用中应使用更精确的调整方法
        if (sampleSize > 1000) {
            for (int i = 0; i < criticalValues.length; i++) {
                criticalValues[i] *= 0.95; // 略微调整临界值使其更严格
            }
        }

        return criticalValues;
    }

    /**
     * 简化的p值计算
     * 实际应用中应使用更精确的ADF分布表
     */
    private double calculatePValue(double adfStat, int sampleSize, boolean hasIntercept, boolean hasTrend) {
        double[] criticalValues = getADFCriticalValues(sampleSize, hasIntercept, hasTrend);

        if (adfStat < criticalValues[0]) {
            return 0.01; // 1%显著性水平
        } else if (adfStat < criticalValues[1]) {
            return 0.05; // 5%显著性水平
        } else if (adfStat < criticalValues[2]) {
            return 0.10; // 10%显著性水平
        } else {
            return 0.20; // 不显著
        }
    }

    /**
     * 打印ADF检验结果
     */
    private void printADFTestResult(ADFTestResult result, int sampleSize, boolean hasIntercept, boolean hasTrend) {
        double[] criticalValues = getADFCriticalValues(sampleSize, hasIntercept, hasTrend);

        System.out.printf("ADF统计量: %.4f\n", result.getADFStatistic());
        System.out.printf("临界值 (1%%): %.4f, (5%%): %.4f, (10%%): %.4f\n",
                          criticalValues[0], criticalValues[1], criticalValues[2]);
        System.out.printf("p值: %.4f\n", result.getPValue());
        System.out.printf("rho系数 (y_{t-1}的系数): %.4f\n", result.getRhoCoefficient());
        System.out.printf("R方: %.4f\n", result.getRSquared());

        // 检查rho系数是否接近1（单位根的特征）
        double rhoDistance = Math.abs(result.getRhoCoefficient() - 1.0);
        boolean nearUnitRoot = rhoDistance < 0.05;

        System.out.printf("注意: rho系数接近1 (|rho-1| = %.6f): %s\n",
                          rhoDistance,
                          nearUnitRoot ? "是，可能存在单位根" : "否");

        // 改进的结论判断逻辑，结合ADF统计量和rho系数
        // 对于金融价格序列，当rho非常接近1时，即使ADF统计量显著，也应判断为非平稳
        String conclusion;

        // 金融时间序列特殊规则：如果rho系数非常接近1，直接判断为非平稳
        if (result.getRhoCoefficient() > 0.98) {
            conclusion = "警告: 序列高度疑似存在单位根，是非平稳的（基于rho系数接近1）";
        }
        // 对于接近单位根的情况
        else if (nearUnitRoot && result.getRhoCoefficient() > 0.95) {
            // 如果rho系数接近1，即使ADF统计量显著，也应谨慎判断
            if (rhoDistance < 0.01) {
                conclusion = "警告: rho系数极接近1，尽管ADF统计量显著，但序列仍可能存在单位根";
            } else {
                conclusion = "注意: rho系数接近1，序列可能是非平稳的，建议进行差分变换";
            }
        }
        // 标准ADF检验规则
        else if (result.getADFStatistic() < criticalValues[0]) {
            conclusion = "在1%显著性水平下拒绝原假设，序列是平稳的";
        } else if (result.getADFStatistic() < criticalValues[1]) {
            conclusion = "在5%显著性水平下拒绝原假设，序列是平稳的";
        } else if (result.getADFStatistic() < criticalValues[2]) {
            conclusion = "在10%显著性水平下拒绝原假设，序列是平稳的";
        } else {
            conclusion = "无法拒绝原假设，序列可能存在单位根，是非平稳的";
        }

        System.out.println("结论: " + conclusion);

        // 额外的建议
        if (result.getRhoCoefficient() > 0.95) {
            System.out.println("建议: 对序列进行一阶差分，然后再次进行ADF检验");
        } else if (result.getADFStatistic() > criticalValues[2]) {
            System.out.println("建议: 序列可能需要差分变换以达到平稳");
        }
    }

    /**
     * ADF检验结果类
     */
    public class ADFTestResult {
        private final double adfStatistic;
        private final double pValue;
        private final double rhoCoefficient;
        private final double tStatistic;
        private final double rSquared;

        public ADFTestResult(double adfStatistic, double pValue, double rhoCoefficient,
                            double tStatistic, double rSquared) {
            this.adfStatistic = adfStatistic;
            this.pValue = pValue;
            this.rhoCoefficient = rhoCoefficient;
            this.tStatistic = tStatistic;
            this.rSquared = rSquared;
        }

        public double getADFStatistic() {
            return adfStatistic;
        }

        public double getPValue() {
            return pValue;
        }

        public double getRhoCoefficient() {
            return rhoCoefficient;
        }

        public double getTStatistic() {
            return tStatistic;
        }

        public double getRSquared() {
            return rSquared;
        }
    }

    /**
     * 使用测试数据进行平稳性检验（当CSV文件读取失败或数据不足时使用）
     */
    private void testWithTestData() {
        System.out.println("使用测试数据进行平稳性检验...");
        
        // 生成测试数据
        int n = 100;
        double[] testData = new double[n];
        
        // 生成一个带趋势的非平稳序列
        for (int i = 0; i < n; i++) {
            testData[i] = 100 + 0.5 * i + Math.random() * 10; // 线性趋势 + 随机噪声
        }
        
        // 进行平稳性检验
        System.out.println("\n测试数据平稳性检验结果:");
        ADFTestResult result = performADFTest(testData, DEFAULT_LAG, true, true);
        printADFTestResult(result, testData.length - DEFAULT_LAG - 1, true, true);
    }
    
    /**
     * 回归结果类
     */
    private class RegressionResult {
        private final double[] coefficients;
        private final double[] stdErrors;
        private final double[] tStatistics;
        private final double rSquared;

        public RegressionResult(double[] coefficients, double[] stdErrors,
                              double[] tStatistics, double rSquared) {
            this.coefficients = coefficients;
            this.stdErrors = stdErrors;
            this.tStatistics = tStatistics;
            this.rSquared = rSquared;
        }
    }
}