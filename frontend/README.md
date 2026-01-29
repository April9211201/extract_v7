# 量化交易分析系统 - 前后端集成说明

## 项目结构

本项目已改造为前后端分离的完整工程，所有新添加的代码都位于`controller`目录下，前端代码位于`frontend`目录。

### 后端结构
- `QuantTradingApplication.java` - Spring Boot 启动类
- `QuantTradingController.java` - REST API 控制器，提供量化交易相关接口
- `QuantTradingService.java` - 业务服务类，实现核心业务逻辑
- `WebConfig.java` - Web配置类，配置跨域和静态资源访问

### 前端结构
- `index.html` - 主页面，包含多个功能标签页
- `js/main.js` - JavaScript逻辑，处理前端交互和API请求

## 运行说明

### 1. 运行后端服务

使用Maven命令启动Spring Boot应用：

```bash
# 在项目根目录下执行
mvn spring-boot:run
```

或者在IDE中直接运行`QuantTradingApplication`类的`main`方法。

### 2. 访问前端页面

后端服务启动后，可以通过以下方式访问前端页面：

1. 直接打开`frontend/index.html`文件

2. 或者通过后端服务访问：
   - 访问 `http://localhost:8080/frontend/index.html`

## 主要功能

### 1. 批量测试
- 可以选择不同的数据长度百分比（50%、60%、70%、80%、90%、100%）
- 支持多种距离计算方法（皮尔逊相关系数、曼哈顿距离、欧几里得距离、余弦相似度、动态时间规整）
- 可配置K值（近邻数量）和窗口大小
- 显示测试结果，包括正确率、决策分布图表和利润统计

### 2. 单订单分析
- 输入订单ID进行单订单详细分析
- 显示分析结果和建议

### 3. 相似度计算
- 输入两个订单ID，计算它们之间的相似度
- 支持选择不同的距离计算方法

### 4. 数据可视化
- 加载数据文件并可视化订单数据
- 显示订单利润曲线对比图

## API接口说明

### 批量测试接口
- URL: `/api/quant/batch-test`
- 方法: POST
- 请求参数: JSON格式，包含filePath、dataLengthPercentage、distanceType、kValue、windowSize
- 返回: 测试结果，包含正确率、决策分布、利润统计等

### 单订单分析接口
- URL: `/api/quant/analyze-order`
- 方法: POST
- 请求参数: JSON格式，包含订单信息
- 返回: 分析结果

### 相似度计算接口
- URL: `/api/quant/calculate-similarity`
- 方法: POST
- 请求参数: JSON格式，包含两个订单信息和距离计算方法
- 返回: 相似度计算结果

### 数据加载接口
- URL: `/api/quant/load-data`
- 方法: GET
- 请求参数: filePath（文件路径）
- 返回: 加载的数据列表

### 获取可用距离计算方法接口
- URL: `/api/quant/available-distance-methods`
- 方法: GET
- 返回: 可用的距离计算方法列表

## 注意事项

1. 确保输入正确的文件路径，文件需要包含量化交易数据
2. 系统默认端口为8080，如果被占用，可以在配置文件中修改
3. 如需修改前端页面样式或功能，可以直接编辑`index.html`和`js/main.js`文件
4. 所有新代码都添加在controller目录下，不影响原有代码逻辑

## 后续优化建议

1. 添加用户认证和授权功能
2. 实现数据文件上传功能
3. 添加更多的图表和数据可视化方式
4. 优化后端性能，支持更大规模的数据处理
5. 添加日志记录和错误处理机制