package com.demo.extract;






import com.demo.extract.DTO.OrderTimeSeries;
import com.demo.extract.DTO.updateOrderDTO;
import com.demo.extract.model.DecisionResult;
import com.demo.extract.services.DataLoader;
import com.demo.extract.services.DataLoaderNew;
import com.demo.extract.services.SimilarityService;
import com.demo.extract.timberSource.fourHoursXAUUSD;
import com.demo.extract.timberSource.updateGBPJPY;
import com.demo.extract.util.CsvWriter;
import com.demo.extract.zzq.ZZQDataLoader;
import com.demo.extract.zzq.dto.zzqdto;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.io.OutputStream;
import java.io.PrintStream;
// v6加了进度条，v7我想把速度加快一点点，后续v8改写成可以供python调用的形式
public class Main {

    private static  Map<String, OrderTimeSeries> dtMap ;
    public static void main(String[] args) throws IOException {
        // 1. 加载数据
        DataLoader loader = new DataLoader();
        DataLoaderNew loaderNew = new DataLoaderNew();

        // ✅ 动态选择参与相似度计算的指标（默认=原版6指标，保证输出一致）
        // 你可以在这里替换为你自己的指标列表，例如：Arrays.asList("AC","tl","Price_Range","Price_Momentum","macd")
        //List<String> selectedFeatures = SimilarityService.DEFAULT_SELECTED_FEATURES;//"values", "close", "open", "atr", "th", "tl"
        //List<String> selectedFeatures = Arrays.asList("AC","tl","Price_Range","Price_Momentum","macd");
        //List<String> selectedFeatures = Arrays.asList("close","open","th","tl","profit","atr");
        //List<String> selectedFeatures = Arrays.asList("close", "open", "atr","Stoch_fastD", "AC", "MACD_Divergence", "ATR_Ratio", "Stoch_fastK", "Gator_sma_low", "Bands_percent", "Bands_upper", "MA5", "WPR_fast");
        //List<String> selectedFeatures = Arrays.asList("BB_Position", "MACD_main", "Price_Momentum", "Support_Resistance");
        //List<String> selectedFeatures = Arrays.asList("BB_Position", "MACD_main", "Price_Momentum", "Support_Resistance","close");
        //List<String> selectedFeatures = Arrays.asList("Gator_ema_up");
        //List<String> selectedFeatures = Arrays.asList("close", "open", "atr", "th", "tl", "WPR", "RVI", "MA50");
        //List<String> selectedFeatures=Arrays.asList("macd", "DeMarker", "open", "BullsPower", "tl", "atr", "profit", "Envelopes_smma_up", "mfi");
        //List<String> selectedFeatures=Arrays.asList("macd", "adx", "profit", "close", "mfi");
        //List<String> selectedFeatures=Arrays.asList("macd", "adx", "atr", "close", "mfi");
        //List<String> selectedFeatures=Arrays.asList("Stoch_fastD", "Gator_sma_up", "tl","profit","MA200","Custom_MA1");
        //List<String> selectedFeatures=Arrays.asList("Stoch_fastD", "Gator_sma_up", "tl","profit","MA200","Custom_MA1");
        //List<String> selectedFeatures=Arrays.asList("Stoch_fastD", "Gator_sma_up", "tl","profit","MA200","Custom_MA1","Pivot_demark");
        //List<String> selectedFeatures=Arrays.asList("MA200", "Pivot_demark", "Gator_smma_low", "profit", "Forco_lwma", "Bands_lower", "AD", "Price_channel_low", "atr_pct", "tl", "Price_channel_high", "BB_Position", "th", "close");
        //List<String> selectedFeatures=Arrays.asList("MA200", "Gator_smma_low", "profit", "Forco_lwma", "Bands_lower", "AD", "Price_channel_low", "atr_pct", "tl", "Price_channel_high", "BB_Position", "th", "close");
        //List<String> selectedFeatures=Arrays.asList("MA200", "Gator_smma_low", "profit", "Forco_lwma", "Bands_lower", "AD", "Price_channel_low", "atr_pct", "tl", "Price_channel_high", "BB_Pos", "th", "close");
        List<String> selectedFeatures=Arrays.asList("MA200", "Pivot_demark", "Gator_smma_low", "profit", "Forco_lwma", "Bands_lower", "AD", "Price_channel_low", "atr_pct", "tl", "Price_channel_high", "BB_Pos", "th", "close");
        // ✅ 单一路径：仅基于 selectedFeatures 读取/校验所需列；
        // ✅ 单一路径：仅基于 selectedFeatures 读取/校验所需列；
        // 传原 6 指标时可用于回归验证（输出与旧版一致），传任意子集时则只用这些列计算相似度。
        //String csvPath = "/data/april/平仓优化/黄金收益分仓_完整指标_扩充_v2.csv";
        String csvPath = "/data/april/data/黄金收益_最新_filtered_v1.csv";
        //String csvPath = "/data/april/data/黄金收益_10年_filtered_v1.csv";
        List<OrderTimeSeries> allSeries = loaderNew.loadFromCsvSelected(csvPath, selectedFeatures);
        //List<OrderTimeSeries> allSeries = loaderNew.loadFromCsv("D:/data/高胜率/镑日分仓收益.csv");




        //数据比例
        double testRatio = new Double(0.8);

        Map<String, OrderTimeSeries> enhancedDict = new HashMap<>();//原始长度数据
        Map<String, OrderTimeSeries> enhancedDictLength = new HashMap<>();//截取后的长度
        for(OrderTimeSeries orderTimeSeries:allSeries){
            if(orderTimeSeries.getValues().length>=70){
                enhancedDict.put(orderTimeSeries.getOrderId(),orderTimeSeries);

                OrderTimeSeries lengthOrder = new OrderTimeSeries();
                double[] values = orderTimeSeries.getValues();
                double[] timestamps = orderTimeSeries.getTimestamps();
                String[] valueTime = orderTimeSeries.getValueTime();

                int endIndex = (int)(values.length * 0.8);     // 计算80%位置
                lengthOrder.setValues( Arrays.copyOfRange(values, 0, endIndex));
                lengthOrder.setTimestamps(Arrays.copyOfRange(timestamps, 0, endIndex));
                lengthOrder.setOrderId(orderTimeSeries.getOrderId());

                // ✅ 仅截取 selectedFeatures 中指定的指标（其余指标不参与后续相似度计算）
                for (String f : selectedFeatures) {
                    double[] series = orderTimeSeries.getSeriesByName(f);
                    if (series == null) {
                        continue;
                    }
                    double[] cut = Arrays.copyOfRange(series, 0, endIndex);
                    String kl = f == null ? "" : f.trim().toLowerCase();
                    // 原6字段：必须写入对应属性，否则 getSeriesByName("close") 会优先走 getClose()
                    if (kl.equals("close")) {
                        lengthOrder.setClose(cut);
                    } else if (kl.equals("open")) {
                        lengthOrder.setOpen(cut);
                    } else if (kl.equals("atr")) {
                        lengthOrder.setAtr(cut);
                    } else if (kl.equals("th") || kl.equals("donchianhigh")) {
                        lengthOrder.setTH(cut);
                    } else if (kl.equals("tl") || kl.equals("donchianlow")) {
                        lengthOrder.setTL(cut);
                    } else if (kl.equals("values") || kl.equals("profit") || kl.equals("收益")) {
                        // values/profit 已经用 setValues 截取过，这里无需重复
                    } else {
                        // 新指标：放入 extraFeatures
                        lengthOrder.putExtraSeries(f, cut);
                    }
                }

                lengthOrder.setValueTime(Arrays.copyOfRange(valueTime, 0, endIndex));
                enhancedDictLength.put(orderTimeSeries.getOrderId(),lengthOrder);
            }

        }

        // 2. 初始化服务
        SimilarityService service = new SimilarityService(4);
        service.setSelectedFeatures(selectedFeatures);

        dtMap = enhancedDict;

        // 3. 批量测试
        //List<DecisionResult> results = service.batchTestAllOrders(enhancedDict,enhancedDictLength, testRatio, 3000);//7260
        //List<DecisionResult> results = service.batchTestAllOrdersMHT(enhancedDict,enhancedDictLength, testRatio, 3000);//10030
        //List<DecisionResult> results = service.batchTestAllOrdersDTW(enhancedDict,enhancedDictLength, testRatio, 3000);7798

        // ...
        
        PrintStream oldOut = System.out;
        List<DecisionResult> results;
        try {
            // 静音：吞掉 SimilarityService 里所有 System.out.println
            System.setOut(new PrintStream(OutputStream.nullOutputStream()));
            results = service.batchTestAllOrdersPC(enhancedDict, enhancedDictLength, testRatio, 10000);
        } finally {
            // 恢复输出
            System.setOut(oldOut);
        }
        /* 
       List<DecisionResult> results =
        service.batchTestAllOrdersPC(
                enhancedDict, enhancedDictLength, testRatio, 10000
        );
        */
        // 这里开始再输出你要的“测试汇总”
        printSummary(results);

        //  皮尔逊 黄金（0.63）8164   切比雪夫距离 磅日 0.51 445   曼哈顿距离  欧美 0.55 1399
        //updateDecisions(results,results1);

        // 4. 打印汇总结果
        printSummary(results);

        //5.掐头去尾
        //Map<String, OrderTimeSeries> odMap = getODMap(allSeries);
        //updateAllOrders(results,odMap,enhancedDict);

        //6.专门处理镑日
        //updateGBPJPY up = new updateGBPJPY();
        //up.mergeList(results,enhancedDict);

        //7.专门处理黄金
        //fourHoursXAUUSD f = new fourHoursXAUUSD();
        //f.mergeList(results,enhancedDict);

        service.shutdown();
    }

    private static void printSummary(List<DecisionResult> results) throws IOException {
        long correctCount = results.stream().filter(r -> r.isCorrect()).count();
        long holdCount = results.stream().filter(r -> r.getDecision().equals("hold")).count();
        long closeCount = results.stream().filter(r -> r.getDecision().equals("close")).count();

        List<DecisionResult > ids = new ArrayList<>();
        List<String> currencyPairs = new ArrayList<>();
        List<String> operations = new ArrayList<>();
        List<String > ids1 = new ArrayList<>();
        String filePath = "D:/Decode Global MT4 Terminal/tester/files/trades.csv";

        Map<String,Double> updateData = new HashMap<>();

        double yb = 0.00;
        double yb1 = 0.00;
        double yb2 = 0.00;
        int closeCounts = 0;
        for (DecisionResult decisionResult:results){
            if(decisionResult.getDecision().equals("close")){

                updateData.put(decisionResult.getOrderId(),decisionResult.getTime1Value());//第57个价格



                ids.add(decisionResult);
                currencyPairs.add("EURUSD");
                operations.add("平仓");
                ids1.add(decisionResult.getOrderId());
                yb1 += decisionResult.getTime1Value();
                yb += decisionResult.getTime2Value();
                if(decisionResult.getTime2Value() >decisionResult.getTime1Value() ){
                    yb2 += decisionResult.getTime2Value();
                }else {
                    yb2 += decisionResult.getTime1Value();
                    closeCounts++;
                }
            }

        }
        // ===== 新增统计：true_need_aux_count / recall / baseline / oracle / uplift =====
        int trueNeedAuxCount = 0;
        double baselineTotal = 0.0;
        double oracleTotal = 0.0;

        for (DecisionResult r : results) {
            double t1 = r.getTime1Value();
            double t2 = r.getTime2Value();

            // 真正需要辅助：t2 <= t1
            if (t2 <= t1) trueNeedAuxCount++;

            // baseline：全持有到最后
            baselineTotal += t2;

            // oracle：按决策 close->t1 / hold->t2
            if ("close".equals(r.getDecision())) {
                oracleTotal += t1;
            } else {
                oracleTotal += t2;
            }
        }

        double uplift = oracleTotal - baselineTotal;
        double upliftPct = (baselineTotal != 0.0) ? (uplift / baselineTotal) : 0.0;

        // 召回率：TP / 真正需要辅助
        double auxRecall = (trueNeedAuxCount > 0) ? ((double) closeCounts / (double) trueNeedAuxCount) : 0.0;


        System.out.println("\n========== 测试汇总 ==========");
        System.out.printf("测试订单数: %d\n", results.size());

        System.out.println("辅助订单总量:" + closeCount);
        System.out.println("辅助正确量:" + closeCounts);
        System.out.println("辅助正确率(精确率):" + ((closeCount > 0) ? ((double) closeCounts / closeCount) : 0.0));

        System.out.println("真正需要辅助订单数:" + trueNeedAuxCount);
        System.out.println("辅助订单识别正确率(召回率):" + auxRecall);

        System.out.println("不辅助订单金额:" + yb);
        System.out.println("辅助订单金额:" + yb1);
        System.out.println("理想目标辅助订单金额:" + yb2);

        System.out.println("\n========== 额外汇总 ==========");
        System.out.println("baseline_total(全持有到最后): " + baselineTotal);
        System.out.println("oracle_total(按close用t1/hold用t2): " + oracleTotal);
        System.out.println("uplift(提升额): " + uplift);
        System.out.println("uplift_pct(提升比例): " + upliftPct);

        //WriteOrder w  = new WriteOrder();
       // w.updateData(updateData);

    }

    public static void updateDecisions(List<DecisionResult> results, List<DecisionResult> results1) {
        // 将results1转换为以orderId为键的Map
        Map<String, String> result1Map = results1.stream()
                .collect(Collectors.toMap(DecisionResult::getOrderId, DecisionResult::getDecision));

        // 遍历results并更新符合条件的元素
        for (DecisionResult result : results) {
            String orderId = result.getOrderId();

            if (result1Map.containsKey(orderId)
                    && "hold".equalsIgnoreCase(result.getDecision())
                    && "close".equalsIgnoreCase(result1Map.get(orderId))) {
                System.out.println("orderid =="+result);
                result.setDecision("close"); // 假设有setDecision方法
            }
        }
    }



    public static void updateAllOrders(List<DecisionResult> results ,Map<String, OrderTimeSeries> orderMap,Map<String, OrderTimeSeries> enhancedDict){

        Map<String,Double> updateData = new HashMap<>();
        List<updateOrderDTO> list = new ArrayList<>();
        List<updateOrderDTO> list1 = new ArrayList<>();
        for (DecisionResult decisionResult:results){
            if(decisionResult.getDecision().equals("close")){
                updateData.put(decisionResult.getOrderId(),decisionResult.getTime1Value());//第57个价格
                OrderTimeSeries orderTimeSeries = enhancedDict.get(decisionResult.getOrderId());
                double close = orderTimeSeries.getClose()[57];
                double open = orderTimeSeries.getOpen()[0];
                String action = detectOrderDirection(orderTimeSeries);

                updateOrderDTO dto = new updateOrderDTO();
                dto.setOrderId(Integer.valueOf(decisionResult.getOrderId()));
                dto.setEndPrice(close);
                dto.setStartPrice(open);
                dto.setAction(action);
                list.add(dto);
            }
        }



        for (String key : orderMap.keySet()) {
            OrderTimeSeries orderTimeSeries = orderMap.get(key);
            Integer step = orderTimeSeries.getStep();
            if (step!= null &&  orderTimeSeries.getClose().length > step) {
                double openPrice = orderTimeSeries.getOpen()[step];//获取最佳步数价格
                String orderId = orderTimeSeries.getOrderId();
                    if(!hasOrder(list,Integer.valueOf(orderId),openPrice)){
                        updateOrderDTO dto1 = new updateOrderDTO();
                        dto1.setOrderId(Integer.valueOf(orderId));
                        dto1.setStartPrice(openPrice);
                        OrderTimeSeries orderTimeSeries1 = enhancedDict.get(orderId);
                        double[] close = orderTimeSeries1.getClose();
                        String action = detectOrderDirection(orderTimeSeries1);
                        dto1.setEndPrice(close[close.length-1]);
                        dto1.setAction(action);
                        list1.add(dto1);
                    }
            }
        }

        // 使用 Stream 合并并去重
        List<updateOrderDTO> mergedList = Stream.concat(list.stream(), list1.stream())
                .collect(Collectors.toMap(
                        updateOrderDTO::getOrderId,
                        dto -> dto,
                        (existing, replacement) -> existing // 如果 orderId 冲突，保留 existing（list 的项）
                ))
                .values()
                .stream()
                .collect(Collectors.toList());

        WriteOrder w  = new WriteOrder();
        w.updateAllOrders(mergedList);
    }


    public static String detectOrderDirection(OrderTimeSeries orderTimeSeries) {
        if (orderTimeSeries == null) {
            throw new IllegalArgumentException("订单时间序列数据不能为空");
        }
        double[] values = orderTimeSeries.getValues();
        double[] close = orderTimeSeries.getClose();

        // 确保数组不为空且长度足够（至少有索引10的元素）
        if (values == null || close == null || values.length < 11 || close.length < 11) {
            return "未知";
        }

        // 比较索引2和10处的收盘价和收益值
        int index1 = 2;
        int index2 = 10;

        double closeAt1 = close[index1];
        double closeAt2 = close[index2];
        double valueAt1 = values[index1];
        double valueAt2 = values[index2];

        // 判断逻辑：
        // 1. 收益持续升高(valueAt2 > valueAt1)且收盘价持续上升(closeAt2 > closeAt1) → 多单
        // 2. 收益持续升高(valueAt2 > valueAt1)且收盘价持续下降(closeAt2 < closeAt1) → 空单

        if (valueAt2 > valueAt1) {//盈利了
            // 收益持续升高
            if (closeAt2 > closeAt1) {
                // 收盘价持续上升 → 多单
                return "多";
            } else if (closeAt2 < closeAt1) {
                // 收盘价持续下降 → 空单
                return "空";
            }
        }
        if (valueAt2 < valueAt1) {//亏损了
            // 收益持续升高
            if (closeAt2 > closeAt1) {
                // 收盘价持续上升 → 多单
                return "空";
            } else if (closeAt2 < closeAt1) {
                // 收盘价持续下降 → 空单
                return "多";
            }
        }
        return "未知";
    }




    public static Map<String, OrderTimeSeries>  getODMap(List<OrderTimeSeries> allSeries) throws IOException {

        // 记录开始时间
        long startTime = System.currentTimeMillis();


        List<zzqdto> zzqData = getZZQData();

        // 预处理zzq数据，转换为Map以提高查询效率
        Map<String, zzqdto> zzqMap = new HashMap<>();
        for (zzqdto dto : zzqData) {
            zzqMap.put(dto.getDate(), dto);
        }

        // 预处理：创建从LocalDateTime到索引的映射，提高findIntervalIndex的查找效率
        Map<LocalDateTime, Integer> timeToIndexMap = preprocessTimeIndexMap(zzqData);

        Map<String, OrderTimeSeries> orderMap = new HashMap<>();

        for (OrderTimeSeries orderTimeSeries : allSeries) {
            if (orderTimeSeries.getValues().length >= 70) {
                String action = detectOrderDirection(orderTimeSeries);
                orderTimeSeries.setAction(action);
                String[] valueTime = orderTimeSeries.getValueTime();

                // 遍历时间序列，找到匹配的开仓点
                for (int i = 0; i < valueTime.length; i = i+2) {
                    // 使用优化后的方法判断
                    int index = findIntervalIndex(valueTime[i], timeToIndexMap);

                    // 确保索引有效
                    if (index >= 0 && index < zzqData.size()) {
                        String nextAction = getZZQOptimized(zzqData.get(index).getDate(), action, zzqMap);
                        if (nextAction.equals("1")) {
                            if(i != 0){
                                orderTimeSeries.setStep(i);
                                break;
                            }
                            break;
                        }
                    }
                }

                orderMap.put(orderTimeSeries.getOrderId(), orderTimeSeries);
            }
        }

        return orderMap;
    }


    public static List<zzqdto> getZZQData() throws IOException {
        ZZQDataLoader loaderNew = new ZZQDataLoader();
        return loaderNew.loadFromCsv("D:/data/章铮奇/xauusd_15min.csv");
    }

    /**
     * 预处理zzqData列表，创建从LocalDateTime到索引的映射
     */
    private static Map<LocalDateTime, Integer> preprocessTimeIndexMap(List<zzqdto> zzqData) {
        Map<LocalDateTime, Integer> timeToIndexMap = new HashMap<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm:ss");

        for (int i = 0; i < zzqData.size(); i++) {
            zzqdto dto = zzqData.get(i);
            LocalDateTime dateTime = LocalDateTime.parse(dto.getDate(), formatter);
            timeToIndexMap.put(dateTime, i);
        }

        return timeToIndexMap;
    }


    /**
     * 优化版的findIntervalIndex方法，使用预处理的Map进行O(1)时间复杂度的查找
     */
    public static int findIntervalIndex(String inputTime, Map<LocalDateTime, Integer> timeToIndexMap) {
        // 1. 解析输入时间
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm:ss");
        LocalDateTime inputDateTime = LocalDateTime.parse(inputTime, formatter);

        // 2. 计算所属的15分钟区间
        LocalDateTime intervalStartTime = calculate15MinInterval(inputDateTime);

        // 3. 使用预处理的Map直接查找，时间复杂度O(1)
        return timeToIndexMap.getOrDefault(intervalStartTime, -1);
    }

    /**
     * 计算输入时间所属的15分钟区间的起始时间
     */
    private static LocalDateTime calculate15MinInterval(LocalDateTime dateTime) {
        int minute = dateTime.getMinute();
        int intervalMinute = (minute / 15) * 15; // 取最近的15分钟整点
        return dateTime.withMinute(intervalMinute).withSecond(0).withNano(0);
    }

    /**
     * 优化版的ZZQ判断方法，使用HashMap提高查找效率
     */
    public static String getZZQOptimized(String date, String action, Map<String, zzqdto> zzqMap) {
        // 使用HashMap快速查找date对应的zzqdto
        zzqdto currentDto = zzqMap.get(date);
        if (currentDto == null) {
            return "0";
        }

        if(action.equals("多")){
            if(currentDto.getFluctuation().equals("涨")){
                return "1";
            }else {
                return "2";
            }
        }

        if(action.equals("空")){
            if(currentDto.getFluctuation().equals("跌")){
                return "1";
            }else {
                return "2";
            }
        }

        return "0";
    }

    public static Boolean hasOrder(List<updateOrderDTO> list,Integer orderId,Double openPrice){
        for (updateOrderDTO dto:list){
            if(dto.getOrderId().toString().equals(orderId.toString())){
                dto.setStartPrice(openPrice);
                return Boolean.TRUE;
            }
        }
        return Boolean.FALSE;
    }


}

