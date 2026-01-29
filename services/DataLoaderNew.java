package com.demo.extract.services;



import com.demo.extract.DTO.OrderTimeSeries;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.util.StringUtils;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

public class DataLoaderNew {
    private static final String[] EXPECTED_HEADERS = {
            "profit", "订单号", "holdtime", "日期",
            "close","进场价格", "atr", "open", "DonchianHigh", "DonchianLow"
    };

    public List<OrderTimeSeries> loadFromCsv(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            throw new IOException("文件不存在: " + filePath);
        }

        // 自动处理BOM和编码（UTF-8优先，失败时尝试GBK）
        try {
            return tryParseWithEncoding(path, StandardCharsets.UTF_8);
        } catch (IOException e1) {
            try {
                return tryParseWithEncoding(path, Charset.forName("GBK"));
            } catch (IOException e2) {
                throw new IOException("无法用UTF-8或GBK编码解析文件", e2);
            }
        }
    }


    /**
     * ✅ 单一路径：只基于 selectedFeatures 读取/校验所需列。
     *
     * 目标：
     * - selectedFeatures 传原始 6 指标时，读取的数据与原 loadFromCsv() 等价（用于回归验证输出一致）。
     * - selectedFeatures 传任意指标子集/扩展指标时，仅要求 CSV 存在这些列，并把它们加载到 OrderTimeSeries.extraFeatures。
     */
    public List<OrderTimeSeries> loadFromCsvSelected(String filePath, List<String> selectedFeatures) throws IOException {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            throw new IOException("文件不存在: " + filePath);
        }

        try {
            return tryParseWithEncodingSelected(path, StandardCharsets.UTF_8, selectedFeatures);
        } catch (IOException e1) {
            try {
                return tryParseWithEncodingSelected(path, Charset.forName("GBK"), selectedFeatures);
            } catch (IOException e2) {
                throw new IOException("无法用UTF-8或GBK编码解析文件", e2);
            }
        }
    }


    public List<OrderTimeSeries> loadFromCsvAllData(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            throw new IOException("文件不存在: " + filePath);
        }

        // 自动处理BOM和编码（UTF-8优先，失败时尝试GBK）
        try {
            return tryParseWithEncodingAllData(path, StandardCharsets.UTF_8);
        } catch (IOException e1) {
            try {
                return tryParseWithEncodingAllData(path, Charset.forName("GBK"));
            } catch (IOException e2) {
                throw new IOException("无法用UTF-8或GBK编码解析文件", e2);
            }
        }
    }

    private List<OrderTimeSeries> tryParseWithEncoding(Path path, Charset charset) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, charset);
             CSVParser parser = new CSVParser(reader, buildCsvFormat())) {

            validateHeaders(parser);
            Map<String, List<CSVRecord>> recordsByOrder = groupAndSortRecords(parser);
            return convertToTimeSeries(recordsByOrder);
        }
    }

    private List<OrderTimeSeries> tryParseWithEncodingSelected(Path path, Charset charset, List<String> selectedFeatures) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, charset);
             CSVParser parser = new CSVParser(reader, buildCsvFormat())) {

            Set<String> headers = parser.getHeaderMap().keySet().stream()
                    .map(String::trim)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            // 基础必需列（支持别名：例如 order_id/value_time）
            String colProfit = resolveBaseColumn(headers, "profit");
            String colOrderId = resolveBaseColumn(headers, "order_id");
            String colHold = resolveBaseColumn(headers, "holdtime");
            String colDate = resolveBaseColumn(headers, "date");

            List<String> missingBase = new ArrayList<>();
            if (colProfit == null) missingBase.add("profit");
            if (colOrderId == null) missingBase.add("订单号/order_id");
            if (colHold == null) missingBase.add("holdtime");
            if (colDate == null) missingBase.add("日期/value_time");
            if (!missingBase.isEmpty()) {
                throw new IllegalArgumentException("CSV缺少必要列: " + missingBase + " (实际表头: " + headers + ")");
            }

            // selectedFeatures 对应列（动态校验）
            List<String> feats = (selectedFeatures == null) ? Collections.emptyList() : selectedFeatures;
            List<String> missingFeat = new ArrayList<>();
            for (String f : feats) {
                String col = resolveFeatureColumn(headers, f);
                if (col == null) {
                    missingFeat.add(f);
                }
            }
            if (!missingFeat.isEmpty()) {
                throw new IllegalArgumentException("CSV缺少 selectedFeatures 指定的列: " + missingFeat + " (实际表头: " + headers + ")");
            }

            Map<String, List<CSVRecord>> recordsByOrder = groupAndSortRecordsSelected(parser, colOrderId, colHold);
            return convertToTimeSeriesSelected(recordsByOrder, headers, feats, colHold, colProfit, colDate);
        }
    }

    private static boolean containsHeaderIgnoreCase(Set<String> headers, String name) {
        for (String h : headers) {
            if (h != null && h.trim().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 将 featureName 映射到 CSV 中真正的列名（支持大小写无关 & th/tl 兼容 DonchianHigh/Low）。
     */
    private static String resolveFeatureColumn(Set<String> headers, String featureName) {
        if (featureName == null) {
            return null;
        }
        String f = featureName.trim();
        if (f.isEmpty()) {
            return null;
        }
        String fl = f.toLowerCase();

        // values/profit/收益 -> profit
        if (fl.equals("values") || fl.equals("profit") || fl.equals("收益")) {
            return findHeaderIgnoreCase(headers, "profit");
        }

        // th/tl: 优先匹配同名列，否则兼容 DonchianHigh/Low
        if (fl.equals("th")) {
            String c1 = findHeaderIgnoreCase(headers, "th");
            if (c1 != null) return c1;
            return findHeaderIgnoreCase(headers, "DonchianHigh");
        }
        if (fl.equals("tl")) {
            String c1 = findHeaderIgnoreCase(headers, "tl");
            if (c1 != null) return c1;
            return findHeaderIgnoreCase(headers, "DonchianLow");
        }

        // 其它：优先同名列（忽略大小写）
        return findHeaderIgnoreCase(headers, f);
    }

    private static String findHeaderIgnoreCase(Set<String> headers, String name) {
        for (String h : headers) {
            if (h != null && h.trim().equalsIgnoreCase(name)) {
                return h;
            }
        }
        return null;
    }

    private List<OrderTimeSeries> tryParseWithEncodingAllData(Path path, Charset charset) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, charset);
             CSVParser parser = new CSVParser(reader, buildCsvFormat())) {

            // ✅ 全量表头（用于动态指标）
            Set<String> headers = parser.getHeaderMap().keySet().stream()
                    .map(String::trim)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            // 基础必需列（支持别名：例如 order_id/value_time）
            String colProfit = resolveBaseColumn(headers, "profit");
            String colOrderId = resolveBaseColumn(headers, "order_id");
            String colHold = resolveBaseColumn(headers, "holdtime");
            String colDate = resolveBaseColumn(headers, "date");

            List<String> missing = new ArrayList<>();
            if (colProfit == null) missing.add("profit");
            if (colOrderId == null) missing.add("订单号/order_id");
            if (colHold == null) missing.add("holdtime");
            if (colDate == null) missing.add("日期/value_time");
            if (!missing.isEmpty()) {
                throw new IllegalArgumentException("CSV缺少必要列: " + missing + " (实际表头: " + headers + ")");
            }

            Map<String, List<CSVRecord>> recordsByOrder = groupAndSortRecordsSelected(parser, colOrderId, colHold);
            return convertToTimeSeriesAllData(recordsByOrder, headers, colHold, colProfit, colDate);
        }
    }

    /**
     * 基础列别名映射：
     * - order_id: 订单号 / order_id / orderId / orderid
     * - date: 日期 / value_time / valueTime / time / date
     */
    private static String resolveBaseColumn(Set<String> headers, String logical) {
        if (logical == null) return null;
        String k = logical.trim().toLowerCase();
        if (k.isEmpty()) return null;

        if (k.equals("profit")) {
            String c = findHeaderIgnoreCase(headers, "profit");
            if (c != null) return c;
            return findHeaderIgnoreCase(headers, "收益");
        }
        if (k.equals("holdtime")) {
            return findHeaderIgnoreCase(headers, "holdtime");
        }
        if (k.equals("order_id")) {
            String c = findHeaderIgnoreCase(headers, "订单号");
            if (c != null) return c;
            c = findHeaderIgnoreCase(headers, "order_id");
            if (c != null) return c;
            c = findHeaderIgnoreCase(headers, "orderid");
            if (c != null) return c;
            return findHeaderIgnoreCase(headers, "orderId");
        }
        if (k.equals("date")) {
            String c = findHeaderIgnoreCase(headers, "日期");
            if (c != null) return c;
            c = findHeaderIgnoreCase(headers, "value_time");
            if (c != null) return c;
            c = findHeaderIgnoreCase(headers, "valueTime");
            if (c != null) return c;
            c = findHeaderIgnoreCase(headers, "time");
            if (c != null) return c;
            return findHeaderIgnoreCase(headers, "date");
        }
        return findHeaderIgnoreCase(headers, logical);
    }

    /**
     * selected/allData 使用：按解析到的 orderId 列分组并按 holdtime 排序。
     * 不影响原 groupAndSortRecords(parser)（它仍用于旧版严格表头的 loadFromCsv）。
     */
    private Map<String, List<CSVRecord>> groupAndSortRecordsSelected(CSVParser parser, String orderIdCol, String holdCol) {
        Map<String, List<CSVRecord>> recordsByOrder = new LinkedHashMap<>();
        for (CSVRecord record : parser) {
            String orderId;
            try {
                orderId = record.get(orderIdCol);
            } catch (Exception e) {
                continue;
            }
            if (StringUtils.isEmpty(orderId)) {
                continue;
            }
            recordsByOrder.computeIfAbsent(orderId, k -> new ArrayList<>()).add(record);
        }

        recordsByOrder.values().forEach(list ->
                list.sort(Comparator.comparingDouble(r -> {
                    try {
                        return Double.parseDouble(r.get(holdCol));
                    } catch (Exception e) {
                        return Double.NaN;
                    }
                }))
        );
        return recordsByOrder;
    }






    private CSVFormat buildCsvFormat() {
        return CSVFormat.DEFAULT
                .withFirstRecordAsHeader()
                .withIgnoreHeaderCase()
                .withTrim()
                .withIgnoreEmptyLines();
    }

    private void validateHeaders(CSVParser parser) {
        Set<String> actualHeaders = parser.getHeaderMap().keySet().stream()
                .map(String::trim)
                .collect(Collectors.toSet());

        Set<String> missingHeaders = Arrays.stream(EXPECTED_HEADERS)
                .filter(h -> !actualHeaders.contains(h.trim()))
                .collect(Collectors.toSet());

        if (!missingHeaders.isEmpty()) {
            throw new IllegalArgumentException(
                    "CSV缺少必要列！缺失: " + missingHeaders + " (实际表头: " + actualHeaders + ")");
        }
    }

    private Map<String, List<CSVRecord>> groupAndSortRecords(CSVParser parser) {
        Map<String, List<CSVRecord>> recordsByOrder = new LinkedHashMap<>();

        for (CSVRecord record : parser) {
            String orderId = record.get("订单号");
            if (StringUtils.isEmpty(orderId)) {
                continue;
            }

            recordsByOrder.computeIfAbsent(orderId, k -> new ArrayList<>())
                    .add(record);
        }

        // 按持仓时间排序
        recordsByOrder.values().forEach(list ->
                list.sort(Comparator.comparingDouble(
                        r -> Double.parseDouble(r.get("holdtime")))));

        return recordsByOrder;
    }

    private List<OrderTimeSeries> convertToTimeSeries(
            Map<String, List<CSVRecord>> recordsByOrder) {

        List<OrderTimeSeries> result = new ArrayList<>();
        for (Map.Entry<String, List<CSVRecord>> entry : recordsByOrder.entrySet()) {
            String orderId = entry.getKey();
            List<CSVRecord> records = entry.getValue();

            double[] timestamps = new double[records.size()];
            double[] values = new double[records.size()];
            double[] close = new double[records.size()];
            double[] open = new double[records.size()];
            double[] atr = new double[records.size()];
            double[] TH = new double[records.size()];
            double[] TL = new double[records.size()];
            double[] inPrice = new double[records.size()];
            String[] orderTime = new String[records.size()];
            for (int i = 0; i < records.size(); i++) {
                CSVRecord record = records.get(i);

                if (!StringUtils.isEmpty(record.get("holdtime")) && !StringUtils.isEmpty(record.get("atr"))   && !StringUtils.isEmpty(record.get("DonchianHigh"))) {
                    timestamps[i] = Double.parseDouble(record.get("holdtime"));
                    values[i] = Double.parseDouble(record.get("profit"));
                    close[i] = Double.parseDouble(record.get("close"));
                    open[i] = Double.parseDouble(record.get("open"));
                    atr[i] = Double.parseDouble(record.get("atr"));
                    TH[i] = Double.parseDouble(record.get("DonchianHigh"));
                    TL[i] = Double.parseDouble(record.get("DonchianLow"));
                    inPrice[i] = Double.parseDouble(record.get("进场价格"));
                    orderTime[i] = record.get("日期");
                }

            }

            result.add(new OrderTimeSeries(orderId, timestamps, values,close,open,atr,TH,TL,orderTime,inPrice));
        }
        return result;
    }

    /**
     * 单一路径的转换：
     * - 固定字段仍按原字段写入（values/close/open/atr/TH/TL/inPrice），保持原逻辑可用
     * - selectedFeatures 中的“非原字段”写入 extraFeatures
     */
    private List<OrderTimeSeries> convertToTimeSeriesSelected(
            Map<String, List<CSVRecord>> recordsByOrder,
            Set<String> headers,
            List<String> selectedFeatures,
            String colHold,
            String colProfit,
            String colDate) {

        List<OrderTimeSeries> result = new ArrayList<>();
        for (Map.Entry<String, List<CSVRecord>> entry : recordsByOrder.entrySet()) {
            String orderId = entry.getKey();
            List<CSVRecord> records = entry.getValue();
            int n = records.size();

            double[] timestamps = new double[n];
            double[] values = new double[n];
            double[] close = new double[n];
            double[] open = new double[n];
            double[] atr = new double[n];
            double[] TH = new double[n];
            double[] TL = new double[n];
            double[] inPrice = new double[n];
            String[] orderTime = new String[n];

            Map<String, double[]> extra = new LinkedHashMap<>();
            for (String f : selectedFeatures) {
                String fl = (f == null) ? "" : f.trim().toLowerCase();
                if (fl.isEmpty()) continue;
                boolean isBase = fl.equals("values") || fl.equals("profit") || fl.equals("收益")
                        || fl.equals("close") || fl.equals("open") || fl.equals("atr")
                        || fl.equals("th") || fl.equals("donchianhigh")
                        || fl.equals("tl") || fl.equals("donchianlow");
                if (!isBase) {
                    extra.put(f, new double[n]);
                }
            }

            // 每行解析：若 selectedFeatures 对应列缺失/为空则整行留默认0（与原版“缺关键列则不填充”的风格一致）
            for (int i = 0; i < n; i++) {
                CSVRecord r = records.get(i);

                // 基础必需列
                String sHold = safeGet(r, colHold);
                String sProfit = safeGet(r, colProfit);
                String sDate = safeGet(r, colDate);
                if (StringUtils.isEmpty(sHold) || StringUtils.isEmpty(sProfit)) {
                    continue;
                }

                // 与原版 DataLoaderNew.convertToTimeSeries 的“关键列判定”保持一致：
                // - 必须有 holdtime/profit
                // - 若你选择了 atr，则本行 atr 不能为空
                // - 若你选择了 th(或 DonchianHigh)，则本行 th/DonchianHigh 不能为空
                // 其它指标若为空：保持默认0（不影响“传原6指标 => 输出一致”的回归验证）。
                boolean ok = true;
                for (String f : selectedFeatures) {
                    String fl = (f == null) ? "" : f.trim().toLowerCase();
                    if (fl.equals("atr") || fl.equals("th") || fl.equals("donchianhigh")) {
                        String col = resolveFeatureColumn(headers, f);
                        if (col == null) {
                            ok = false;
                            break;
                        }
                        String sv = r.get(col);
                        if (StringUtils.isEmpty(sv)) {
                            ok = false;
                            break;
                        }
                    }
                }
                if (!ok) continue;

                // 基础赋值
                timestamps[i] = Double.parseDouble(sHold);
                values[i] = Double.parseDouble(sProfit);
                orderTime[i] = sDate;

                // 解析 selectedFeatures（原字段写入固定属性，其它写入 extra）
                for (String f : selectedFeatures) {
                    String col = resolveFeatureColumn(headers, f);
                    if (col == null) continue;
                    String sv = r.get(col);
                    if (StringUtils.isEmpty(sv)) continue;

                    String fl = (f == null) ? "" : f.trim().toLowerCase();
                    if (fl.equals("close")) {
                        close[i] = Double.parseDouble(sv);
                    } else if (fl.equals("open")) {
                        open[i] = Double.parseDouble(sv);
                    } else if (fl.equals("atr")) {
                        atr[i] = Double.parseDouble(sv);
                    } else if (fl.equals("th") || fl.equals("donchianhigh")) {
                        TH[i] = Double.parseDouble(sv);
                    } else if (fl.equals("tl") || fl.equals("donchianlow")) {
                        TL[i] = Double.parseDouble(sv);
                    } else if (fl.equals("values") || fl.equals("profit") || fl.equals("收益")) {
                        // values 已由 profit 填充
                    } else {
                        double[] arr = extra.get(f);
                        if (arr != null) {
                            arr[i] = Double.parseDouble(sv);
                        }
                    }
                }

                // 进场价格：若存在列则尽量解析（不作为 selectedFeatures 必需项）
                String inCol = findHeaderIgnoreCase(headers, "进场价格");
                if (inCol != null) {
                    String sv = r.get(inCol);
                    if (!StringUtils.isEmpty(sv)) {
                        try {
                            inPrice[i] = Double.parseDouble(sv);
                        } catch (NumberFormatException ignore) {
                        }
                    }
                }
            }

            OrderTimeSeries ots = new OrderTimeSeries(orderId, timestamps, values, close, open, atr, TH, TL, orderTime, inPrice);
            if (!extra.isEmpty()) {
                ots.setExtraFeatures(extra);
            }
            result.add(ots);
        }
        return result;
    }

    private static String safeGet(CSVRecord r, String col) {
        if (col == null) return null;
        try {
            return r.get(col);
        } catch (Exception e) {
            return null;
        }
    }

    private static String getByHeaderIgnoreCase(CSVRecord r, Set<String> headers, String name) {
        String col = findHeaderIgnoreCase(headers, name);
        return col == null ? null : r.get(col);
    }

    /**
     * ✅ 全量解析：在保留原 6 字段序列的同时，把其他所有数值列也加载到 OrderTimeSeries.extraFeatures。
     * 这样 SimilarityService 里传入 selectedFeatures=["AC","macd",...] 时可以直接取到对应序列。
     */
    private List<OrderTimeSeries> convertToTimeSeriesAllData(
            Map<String, List<CSVRecord>> recordsByOrder,
            Set<String> headers,
            String colHold,
            String colProfit,
            String colDate) {

        // 需要跳过的非指标列
        Set<String> reserved = new HashSet<>(Arrays.asList(
                "订单号", "order_id", "orderId", "orderid",
                "holdtime",
                "日期", "value_time", "valueTime", "time", "date"
        ));

        List<OrderTimeSeries> result = new ArrayList<>();
        for (Map.Entry<String, List<CSVRecord>> entry : recordsByOrder.entrySet()) {
            String orderId = entry.getKey();
            List<CSVRecord> records = entry.getValue();

            int n = records.size();
            double[] timestamps = new double[n];
            double[] values = new double[n];
            double[] close = new double[n];
            double[] open = new double[n];
            double[] atr = new double[n];
            double[] TH = new double[n];
            double[] TL = new double[n];
            double[] inPrice = new double[n];
            String[] orderTime = new String[n];

            // 动态指标容器
            Map<String, double[]> extra = new LinkedHashMap<>();
            for (String h : headers) {
                if (reserved.contains(h)) {
                    continue;
                }
                // 原字段不放入 extra（避免重复）
                String kl = h == null ? "" : h.trim().toLowerCase();
                if (kl.equals("profit") || kl.equals("close") || kl.equals("open") || kl.equals("atr")
                        || kl.equals("donchianhigh") || kl.equals("donchianlow") || kl.equals("进场价格")) {
                    continue;
                }
                extra.put(h, new double[n]);
            }

            for (int i = 0; i < n; i++) {
                CSVRecord r = records.get(i);
                // 基础列
                String sHold = safeGet(r, colHold);
                if (!StringUtils.isEmpty(sHold)) {
                    timestamps[i] = Double.parseDouble(sHold);
                }
                String sProfit = safeGet(r, colProfit);
                if (!StringUtils.isEmpty(sProfit)) {
                    values[i] = Double.parseDouble(sProfit);
                }
                orderTime[i] = safeGet(r, colDate);

                // 兼容原字段（若存在则解析，否则保持 0）
                if (headers.contains("close") && !StringUtils.isEmpty(r.get("close"))) {
                    close[i] = Double.parseDouble(r.get("close"));
                }
                if (headers.contains("open") && !StringUtils.isEmpty(r.get("open"))) {
                    open[i] = Double.parseDouble(r.get("open"));
                }
                if (headers.contains("atr") && !StringUtils.isEmpty(r.get("atr"))) {
                    atr[i] = Double.parseDouble(r.get("atr"));
                }
                if (headers.contains("DonchianHigh") && !StringUtils.isEmpty(r.get("DonchianHigh"))) {
                    TH[i] = Double.parseDouble(r.get("DonchianHigh"));
                }
                if (headers.contains("DonchianLow") && !StringUtils.isEmpty(r.get("DonchianLow"))) {
                    TL[i] = Double.parseDouble(r.get("DonchianLow"));
                }
                if (headers.contains("进场价格") && !StringUtils.isEmpty(r.get("进场价格"))) {
                    inPrice[i] = Double.parseDouble(r.get("进场价格"));
                }

                // 其他动态指标
                for (Map.Entry<String, double[]> e : extra.entrySet()) {
                    String col = e.getKey();
                    String v = r.get(col);
                    if (!StringUtils.isEmpty(v)) {
                        try {
                            e.getValue()[i] = Double.parseDouble(v);
                        } catch (NumberFormatException ignore) {
                            // 非数值列直接忽略，保持默认0
                        }
                    }
                }
            }

            OrderTimeSeries ots = new OrderTimeSeries(orderId, timestamps, values, close, open, atr, TH, TL, orderTime, inPrice);
            ots.setExtraFeatures(extra);
            result.add(ots);
        }
        return result;
    }
}
