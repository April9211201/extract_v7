package com.demo.extract.stationarityTest;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * FactorDataReader test class
 * Used to verify that FactorDataReader can correctly read and parse factor data from CSV files
 */
public class FactorDataReaderTest {
    
    public static void main(String[] args) {
        // CSV file path provided by user
        String filePath = "C:\\Users\\Administrator\\Desktop\\特征因子数据\\指标数据.CSV";
        
        FactorDataReader reader = new FactorDataReader();
        
        try {
            System.out.println("Start reading file: " + filePath);
            long startTime = System.currentTimeMillis();
            
            // Read data
            reader.loadFactorDataFromCsv(filePath);
            
            long endTime = System.currentTimeMillis();
            System.out.println("Reading completed, time taken: " + (endTime - startTime) + "ms");
            
            // Output factor names and data statistics
            List<String> factorNames = reader.getFactorNames();
            System.out.println("\nFactor list and data count:");
            for (String factorName : factorNames) {
                Map<LocalDateTime, Double> data = reader.getFactorData(factorName);
                System.out.println("- " + factorName + ": " + data.size() + " records");
            }
            
            // Check if any data was successfully read
            if (!factorNames.isEmpty()) {
                System.out.println("\nValidate data parsing:");
                
                // Test sample data for first few factors
                int factorsToTest = Math.min(5, factorNames.size());
                for (int i = 0; i < factorsToTest; i++) {
                    String factorName = factorNames.get(i);
                    Map<LocalDateTime, Double> data = reader.getFactorData(factorName);
                    
                    if (!data.isEmpty()) {
                        System.out.println("\nSample data for factor '" + factorName + "':");
                        
                        // Display first 5 data points
                        int count = 0;
                        for (Map.Entry<LocalDateTime, Double> entry : data.entrySet()) {
                            System.out.println(entry.getKey() + ": " + entry.getValue());
                            if (++count >= 5) break;
                        }
                    }
                }
                
                // Display time range
                List<LocalDateTime> timestamps = reader.getAllTimestamps();
                if (!timestamps.isEmpty()) {
                    System.out.println("\nTime range:");
                    System.out.println("Start time: " + timestamps.get(0));
                    System.out.println("End time: " + timestamps.get(timestamps.size() - 1));
                }
            }
            
        } catch (IOException e) {
            System.err.println("Failed to read file: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("Error during test: " + e.getMessage());
            e.printStackTrace();
        }
    }
}