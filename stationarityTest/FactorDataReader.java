package com.demo.extract.stationarityTest;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * 因子数据读取工具类
 * 用于读取CSV格式的因子数据文件，支持按因子名称获取对应时间的数据
 */
public class FactorDataReader {
    
    // 用于存储因子数据，键为因子名称，值为包含时间和数值的映射
    private Map<String, TreeMap<LocalDateTime, Double>> factorData;
    // 存储所有的时间点
    private List<LocalDateTime> allTimestamps;
    // 因子名称列表
    private List<String> factorNames;
    // 日期时间格式化器，支持多种格式
    private static final List<DateTimeFormatter> DATE_FORMATTERS = Arrays.asList(
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy/M/d HH:mm"),  // 支持单个数字的月日
            DateTimeFormatter.ofPattern("yyyy/M/d HH:mm:ss"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm:ss"),
            DateTimeFormatter.ofPattern("MM-dd-yyyy HH:mm:ss")
    );
    
    /**
     * 构造函数
     */
    public FactorDataReader() {
        this.factorData = new HashMap<>();
        this.allTimestamps = new ArrayList<>();
        this.factorNames = new ArrayList<>();
    }
    
    /**
     * 从CSV文件读取因子数据
     * @param filePath CSV文件路径
     * @throws IOException 如果文件读取失败
     */
    public void loadFactorDataFromCsv(String filePath) throws IOException {
        // 清空之前的数据
        factorData.clear();
        allTimestamps.clear();
        factorNames.clear();
        
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(filePath), StandardCharsets.UTF_8))) {
            
            // 读取表头
            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new IOException("CSV文件为空");
            }
            
            // 解析表头
            String[] headers = parseCsvLine(headerLine);
            if (headers.length < 2) {
                throw new IOException("CSV文件格式不正确，至少需要包含时间列和一个因子列");
            }
            
            // 提取因子名称（排除datetime列）
            for (int i = 1; i < headers.length; i++) {
                String factorName = headers[i].trim();
                factorNames.add(factorName);
                factorData.put(factorName, new TreeMap<>());
            }
            
            // 读取数据行
            String line;
            int lineNum = 1;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                String[] values = parseCsvLine(line);
                if (values.length < headers.length) {
                    System.err.println("警告：第" + lineNum + "行数据列数不足，已跳过");
                    continue;
                }
                
                try {
                    // 解析时间
                    LocalDateTime timestamp = parseDateTime(values[0].trim());
                    allTimestamps.add(timestamp);
                    
                    // 解析各因子值
                    for (int i = 1; i < headers.length && i < values.length; i++) {
                        String factorName = headers[i].trim();
                        String valueStr = values[i].trim();
                        
                        try {
                            if (!valueStr.isEmpty() && !valueStr.equalsIgnoreCase("NA") && !valueStr.equalsIgnoreCase("N/A")) {
                                // 尝试直接解析，支持科学计数法
                                double value = Double.parseDouble(valueStr);
                                factorData.get(factorName).put(timestamp, value);
                            }
                        } catch (NumberFormatException e) {
                            System.err.println("警告：因子 " + factorName + " 在时间 " + timestamp + " 的值格式不正确（值：" + valueStr + "），已跳过");
                        }
                    }
                } catch (DateTimeParseException e) {
                    System.err.println("警告：第" + lineNum + "行的时间格式不正确，已跳过：" + values[0]);
                }
            }
            
            System.out.println("成功读取文件：" + filePath);
            System.out.println("读取到 " + allTimestamps.size() + " 条时间记录");
            System.out.println("读取到 " + factorNames.size() + " 个因子：" + String.join(", ", factorNames));
            
        } catch (FileNotFoundException e) {
            throw new IOException("文件未找到：" + filePath, e);
        } catch (Exception e) {
            throw new IOException("读取文件时发生错误：" + e.getMessage(), e);
        }
    }
    
    /**
     * 解析CSV行，处理引号内的逗号
     */
    private String[] parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        
        for (char c : line.toCharArray()) {
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                values.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        values.add(current.toString().trim());
        
        return values.toArray(new String[0]);
    }
    
    /**
     * 解析日期时间字符串，尝试多种格式
     */
    private LocalDateTime parseDateTime(String dateTimeStr) {
        // 预处理日期字符串，确保时间部分格式正确
        String processedStr = dateTimeStr.trim();
        
        // 如果时间部分只有小时没有分钟，补全
        if (processedStr.matches("\\d{4}[\\/-]\\d{1,2}[\\/-]\\d{1,2} \\d{1,2}")) {
            processedStr += ":00";
        }
        
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                return LocalDateTime.parse(processedStr, formatter);
            } catch (DateTimeParseException e) {
                // 尝试下一种格式
            }
        }
        
        // 尝试更宽松的解析方式
        try {
            // 处理类似 "2020/9/1 0:00" 这种格式
            String[] parts = processedStr.split(" ");
            if (parts.length >= 2) {
                String datePart = parts[0];
                String timePart = parts[1];
                
                // 标准化日期部分，确保月日都有两位数字
                String[] dateComponents = datePart.split("[/\\-]");
                if (dateComponents.length == 3) {
                    String year = dateComponents[0];
                    String month = dateComponents[1].length() == 1 ? "0" + dateComponents[1] : dateComponents[1];
                    String day = dateComponents[2].length() == 1 ? "0" + dateComponents[2] : dateComponents[2];
                    
                    // 标准化时间部分
                    String[] timeComponents = timePart.split(":");
                    if (timeComponents.length >= 2) {
                        String hour = timeComponents[0].length() == 1 ? "0" + timeComponents[0] : timeComponents[0];
                        String minute = timeComponents[1].length() == 1 ? "0" + timeComponents[1] : timeComponents[1];
                        
                        String formattedDateTime = year + "-" + month + "-" + day + " " + hour + ":" + minute;
                        return LocalDateTime.parse(formattedDateTime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
                    }
                }
            }
        } catch (Exception e) {
            // 如果宽松解析也失败，继续抛出原始异常
        }
        
        throw new DateTimeParseException("无法解析日期时间：" + dateTimeStr, dateTimeStr, 0);
    }
    
    /**
     * 获取所有因子名称
     */
    public List<String> getFactorNames() {
        return new ArrayList<>(factorNames);
    }
    
    /**
     * 获取所有时间点
     */
    public List<LocalDateTime> getAllTimestamps() {
        return new ArrayList<>(allTimestamps);
    }
    
    /**
     * 获取指定因子在所有时间点的数据
     * @param factorName 因子名称
     * @return 时间到数值的映射
     */
    public Map<LocalDateTime, Double> getFactorData(String factorName) {
        if (!factorData.containsKey(factorName)) {
            throw new IllegalArgumentException("因子名称不存在：" + factorName);
        }
        return new TreeMap<>(factorData.get(factorName));
    }
    
    /**
     * 获取指定因子在指定时间点的值
     * @param factorName 因子名称
     * @param timestamp 时间点
     * @return 因子值，如果不存在返回null
     */
    public Double getFactorValueAt(String factorName, LocalDateTime timestamp) {
        Map<LocalDateTime, Double> data = factorData.get(factorName);
        return data != null ? data.get(timestamp) : null;
    }
    
    /**
     * 获取指定时间范围内的因子数据
     * @param factorName 因子名称
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 时间范围内的数据
     */
    public Map<LocalDateTime, Double> getFactorDataInRange(String factorName, 
                                                         LocalDateTime startTime, 
                                                         LocalDateTime endTime) {
        if (!factorData.containsKey(factorName)) {
            throw new IllegalArgumentException("因子名称不存在：" + factorName);
        }
        
        TreeMap<LocalDateTime, Double> allData = factorData.get(factorName);
        return allData.subMap(startTime, true, endTime, true);
    }
    
    /**
     * 将因子数据转换为数组形式，用于后续分析
     * @param factorName 因子名称
     * @return 因子数值数组
     */
    public double[] getFactorDataAsArray(String factorName) {
        Map<LocalDateTime, Double> data = getFactorData(factorName);
        double[] values = new double[data.size()];
        int index = 0;
        for (Double value : data.values()) {
            values[index++] = value;
        }
        return values;
    }
    
    /**
     * 主方法，用于测试
     */
    public static void main(String[] args) {
        // 使用用户指定的文件路径
        String filePath = "C:\\Users\\Administrator\\Desktop\\特征因子数据\\测试33.CSV";
        
        FactorDataReader reader = new FactorDataReader();
        try {
            System.out.println("Testing FactorDataReader with file: " + filePath);
            long startTime = System.currentTimeMillis();
            
            // 读取数据
            reader.loadFactorDataFromCsv(filePath);
            
            long endTime = System.currentTimeMillis();
            System.out.println("Reading completed successfully in " + (endTime - startTime) + "ms");
            
            // 输出因子名称和数据量
            List<String> factorNames = reader.getFactorNames();
            System.out.println("\nFound " + factorNames.size() + " factors:");
            
            // 打印所有因子名称
            for (String factorName : factorNames) {
                Map<LocalDateTime, Double> data = reader.getFactorData(factorName);
                System.out.println("- " + factorName + ": " + data.size() + " valid data points");
            }
            
            // 验证数据质量
            System.out.println("\nData quality check:");
            System.out.println("Total timestamps: " + reader.getAllTimestamps().size());
            
            // 如果有因子，测试几个关键因子的数据
            if (!factorNames.isEmpty()) {
                System.out.println("\nSampling data for key factors:");
                
                // 优先测试包含 'MACD'、'RSI'、'SMA' 等常见因子名称的列
                List<String> priorityFactors = new ArrayList<>();
                for (String factor : factorNames) {
                    if (factor.contains("MACD") || factor.contains("RSI") || factor.contains("SMA") || factor.contains("ATR")) {
                        priorityFactors.add(factor);
                    }
                }
                
                // 如果没有找到优先因子，使用前3个因子
                List<String> factorsToTest = priorityFactors.isEmpty() ? 
                    factorNames.subList(0, Math.min(3, factorNames.size())) : 
                    priorityFactors.subList(0, Math.min(3, priorityFactors.size()));
                
                for (String factorName : factorsToTest) {
                    Map<LocalDateTime, Double> data = reader.getFactorData(factorName);
                    if (!data.isEmpty()) {
                        System.out.println("\nFactor: " + factorName);
                        System.out.println("Data points: " + data.size());
                        
                        // 显示所有原始时间戳（包括重复的）对应的因子值
                        System.out.println("All original timestamps with values (including duplicates):");
                        List<LocalDateTime> allTimestamps = reader.getAllTimestamps();
                        Map<LocalDateTime, Integer> timestampCount = new HashMap<>();
                        
                        for (int i = 0; i < allTimestamps.size(); i++) {
                            LocalDateTime timestamp = allTimestamps.get(i);
                            Double value = data.get(timestamp);
                            
                            // 计算时间戳出现的次数
                            int count = timestampCount.getOrDefault(timestamp, 0) + 1;
                            timestampCount.put(timestamp, count);
                            
                            System.out.println("  " + (i + 1) + ". " + timestamp + ": " + 
                                              (value != null ? value : "[无效值]") + 
                                              " (" + (value != null ? "有效" : "无效") + ")" +
                                              " (重复次数: " + count + ")");
                        }
                        
                        System.out.println("\nTotal timestamps (including duplicates): " + allTimestamps.size());
                        System.out.println("Unique timestamps: " + new HashSet<>(allTimestamps).size());
                    }
                }
            }
            
            System.out.println("\nTest completed successfully!");
            
        } catch (IOException e) {
            System.err.println("ERROR: Failed to read file: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("ERROR: Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}