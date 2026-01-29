package com.demo.extract.stationarityTest;


import com.demo.extract.DTO.OrderTimeSeries;
import com.demo.extract.services.DataLoaderNew;

import java.io.IOException;
import java.util.List;

public class allDataTest {
    public static void main(String[] args) throws IOException {
        loadAllCSV();
    }

    public static void loadAllCSV() throws IOException {
        String filePath = "C:/Users/Administrator/Desktop/特征因子数据/测试33.csv";
        // 使用DataLoaderNew加载数据
        DataLoaderNew loaderNew = new DataLoaderNew();
        List<OrderTimeSeries> allSeries = loaderNew.loadFromCsvAllData(filePath);
    }
}
