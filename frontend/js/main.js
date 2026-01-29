// 标签页切换功能
function openTab(tabName) {
    // 隐藏所有标签内容
    const tabContents = document.getElementsByClassName('tab-content');
    for (let i = 0; i < tabContents.length; i++) {
        tabContents[i].classList.remove('active');
    }
    
    // 移除所有标签的活动状态
    const tabs = document.getElementsByClassName('tab');
    for (let i = 0; i < tabs.length; i++) {
        tabs[i].classList.remove('active');
    }
    
    // 显示选中的标签内容和设置标签为活动状态
    document.getElementById(tabName).classList.add('active');
    if (event && event.currentTarget) {
        event.currentTarget.classList.add('active');
    }
}

// CSV文件上传功能
function initCsvUpload() {
    const csvFileInput = document.getElementById('csvFile');
    const fileNameDisplay = document.getElementById('fileName');
    const uploadButton = document.getElementById('uploadButton');
    
    // 文件选择变化处理
    csvFileInput.addEventListener('change', function() {
        if (this.files && this.files[0]) {
            const fileName = this.files[0].name;
            fileNameDisplay.textContent = fileName;
            uploadButton.disabled = false;
        } else {
            fileNameDisplay.textContent = '未选择文件';
            uploadButton.disabled = true;
        }
    });
}

// 上传CSV文件
function uploadCsvFile() {
    const csvFileInput = document.getElementById('csvFile');
    const uploadButton = document.getElementById('uploadButton');
    const progressBar = document.getElementById('progressBar');
    const progressBarFill = document.getElementById('progressBarFill');
    const uploadResults = document.getElementById('uploadResults');
    
    const file = csvFileInput.files[0];
    if (!file) {
        alert('请先选择文件');
        return;
    }
    
    // 显示进度条
    progressBar.style.display = 'block';
    progressBarFill.style.width = '0%';
    uploadResults.innerHTML = '';
    
    // 禁用按钮
    uploadButton.disabled = true;
    uploadButton.textContent = '上传中...';
    
    // 创建表单数据
    const formData = new FormData();
    formData.append('file', file);
    
    // 创建XMLHttpRequest对象
    const xhr = new XMLHttpRequest();
    
    // 监听上传进度
    xhr.upload.addEventListener('progress', function(e) {
        if (e.lengthComputable) {
            const percentComplete = (e.loaded / e.total) * 100;
            progressBarFill.style.width = percentComplete + '%';
        }
    });
    
    // 监听完成事件
    xhr.addEventListener('load', function() {
        uploadButton.textContent = '上传文件';
        uploadButton.disabled = false;
        progressBar.style.display = 'none';
        
        if (xhr.status === 200) {
            try {
                const response = JSON.parse(xhr.responseText);
                displayUploadResults(response);
            } catch (e) {
                displayError('解析响应失败，请稍后重试');
            }
        } else {
            displayError('上传失败，服务器返回状态码: ' + xhr.status);
        }
    });
    
    // 监听错误事件
    xhr.addEventListener('error', function() {
        uploadButton.textContent = '上传文件';
        uploadButton.disabled = false;
        progressBar.style.display = 'none';
        displayError('网络错误，请检查连接后重试');
    });
    
    // 设置请求并发送
    xhr.open('POST', '/api/upload-csv');
    xhr.send(formData);
}

// 显示上传结果
function displayUploadResults(response) {
    const uploadResults = document.getElementById('uploadResults');
    
    if (response.success) {
        let html = `
            <div style="background-color: #d4edda; color: #155724; padding: 15px; border-radius: 4px; margin-bottom: 15px;">
                <strong>上传成功!</strong> ${response.message}
            </div>
            <div>
                <h3>解析结果</h3>
                <p>共找到 ${response.orderCount} 个订单记录</p>
            </div>
        `;
        
        if (response.orders && response.orders.length > 0) {
            html += `
                <table>
                    <thead>
                        <tr>
                            <th>订单ID</th>
                            <th>数据点数量</th>
                            <th>目前订单分析结果</th>
                        </tr>
                    </thead>
                    <tbody>
            `;
            
            response.orders.forEach(order => {
                html += `
                    <tr>
                        <td>${order.orderId}</td>
                        <td>${order.dataPoints}</td>
                        <td>${response.finResult || '暂无分析结果'}</td>
                    </tr>
                `;
            });
            
            html += `
                    </tbody>
                </table>
            `;
        }
        
        uploadResults.innerHTML = html;
    } else {
        displayError(response.message || '上传失败，请检查文件格式');
    }
}

// 显示错误信息
function displayError(message) {
    const uploadResults = document.getElementById('uploadResults');
    uploadResults.innerHTML = `
        <div style="background-color: #f8d7da; color: #721c24; padding: 15px; border-radius: 4px;">
            <strong>错误:</strong> ${message}
        </div>
    `;
}

// 页面加载完成后初始化
window.addEventListener('load', function() {
    initCsvUpload();
});

// 生成随机颜色
function getRandomColor() {
    const letters = '0123456789ABCDEF';
    let color = '#';
    for (let i = 0; i < 6; i++) {
        color += letters[Math.floor(Math.random() * 16)];
    }
    return color;
}

// 获取距离计算方法的中文名称
function getDistanceMethodName(key) {
    const names = {
        'pearson': '皮尔逊相关系数',
        'manhattan': '曼哈顿距离',
        'euclidean': '欧几里得距离',
        'cosine': '余弦相似度',
        'dtw': '动态时间规整'
    };
    return names[key] || key;
}

// 绘制决策分布图
function drawDecisionDistributionChart(decisionDistribution) {
    const ctx = document.getElementById('decisionDistributionChart').getContext('2d');
    
    // 清除之前的图表
    if (window.decisionChart) {
        window.decisionChart.destroy();
    }
    
    // 准备图表数据
    const labels = Object.keys(decisionDistribution);
    const data = Object.values(decisionDistribution);
    
    // 创建图表
    window.decisionChart = new Chart(ctx, {
        type: 'pie',
        data: {
            labels: labels,
            datasets: [{
                data: data,
                backgroundColor: [
                    'rgba(255, 99, 132, 0.7)',
                    'rgba(54, 162, 235, 0.7)',
                    'rgba(255, 206, 86, 0.7)',
                    'rgba(75, 192, 192, 0.7)',
                    'rgba(153, 102, 255, 0.7)',
                    'rgba(255, 159, 64, 0.7)'
                ],
                borderColor: [
                    'rgba(255, 99, 132, 1)',
                    'rgba(54, 162, 235, 1)',
                    'rgba(255, 206, 86, 1)',
                    'rgba(75, 192, 192, 1)',
                    'rgba(153, 102, 255, 1)',
                    'rgba(255, 159, 64, 1)'
                ],
                borderWidth: 1
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: 'top',
                },
                title: {
                    display: true,
                    text: '决策类型分布'
                }
            }
        }
    });
}

// 绘制数据图表
function drawDataChart(data) {
    const ctx = document.getElementById('dataChart').getContext('2d');
    
    // 清除之前的图表
    if (window.dataChart) {
        window.dataChart.destroy();
    }
    
    if (!data || data.length === 0) {
        alert('没有数据可显示');
        return;
    }
    
    // 准备图表数据
    const labels = [];
    const datasets = [];
    
    // 最多显示前5个订单的利润曲线
    const displayCount = Math.min(5, data.length);
    
    for (let i = 0; i < displayCount; i++) {
        const order = data[i];
        const orderId = order.orderId || `订单 ${i + 1}`;
        const profitData = order.profit || [];
        
        // 生成标签
        if (i === 0) {
            for (let j = 0; j < profitData.length; j++) {
                labels.push(`时间点 ${j + 1}`);
            }
        }
        
        // 添加数据集
        datasets.push({
            label: orderId,
            data: profitData,
            borderColor: getRandomColor(),
            backgroundColor: 'rgba(0, 0, 0, 0)',
            borderWidth: 1,
            tension: 0.1
        });
    }
    
    // 创建图表
    window.dataChart = new Chart(ctx, {
        type: 'line',
        data: {
            labels: labels,
            datasets: datasets
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: {
                y: {
                    beginAtZero: true,
                    title: {
                        display: true,
                        text: '利润值'
                    }
                },
                x: {
                    title: {
                        display: true,
                        text: '时间点'
                    }
                }
            },
            plugins: {
                legend: {
                    position: 'top',
                },
                title: {
                    display: true,
                    text: '订单利润曲线（显示前5个订单）'
                }
            }
        }
    });
}



// 生成模拟的相似度计算结果
function generateMockSimilarityResult() {
    return {
        pearson: 0.876543,
        manhattan: 1.234567,
        euclidean: 0.987654,
        cosine: 0.765432,
        dtw: 1.543210
    };
}

// 生成模拟的订单数据
function generateMockOrderData() {
    const orders = [];
    for (let i = 0; i < 5; i++) {
        const profitData = [];
        let currentProfit = 0;
        
        for (let j = 0; j < 20; j++) {
            // 生成随机利润波动
            const change = (Math.random() - 0.48) * 0.01; // 稍微偏向正收益
            currentProfit += change;
            profitData.push(currentProfit);
        }
        
        orders.push({
            orderId: `ORD-${i + 100}`,
            profit: profitData
        });
    }
    return orders;
}

// 批量测试功能（优先使用真实API调用，失败时回退到模拟数据）
function runBatchTest() {
    const filePath = document.getElementById('filePath').value;
    
    // 验证输入
    if (!filePath) {
        document.getElementById('batchTestStatus').innerHTML = '<span class="error">请输入文件路径</span>';
        return;
    }
    
    document.getElementById('batchTestStatus').innerHTML = '正在运行测试，请稍候...';
    document.getElementById('batchTestData').style.display = 'none';
    
    // 准备API请求数据
    const requestData = {
        filePath: filePath,
        dataLengthPercentage: 80, // 默认值
        distanceType: 'pearson', // 默认值
        kValue: 3, // 默认值
        windowSize: 5 // 默认值
    };
    
    // 实际调用后端API
    fetch('/api/quant/batch-test', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
        },
        body: JSON.stringify(requestData)
    })
    .then(response => {
        if (!response.ok) {
            throw new Error('API请求失败: ' + response.status);
        }
        return response.json();
    })
    .then(data => {
        // API调用成功，使用真实数据
        document.getElementById('batchTestStatus').innerHTML = '<span class="success">测试完成</span>';
        document.getElementById('batchTestData').style.display = 'block';
        
        // 填充测试结果
        document.getElementById('accuracy').textContent = data.accuracy ? (data.accuracy * 100).toFixed(2) + '%' : 'N/A';
        document.getElementById('totalOrders').textContent = data.totalOrders || 'N/A';
        document.getElementById('correctOrders').textContent = data.correctOrders || 'N/A';
        
        // 填充利润统计
        const profitStats = data.profitStats || {};
        document.getElementById('avgProfit').textContent = profitStats.average ? profitStats.average.toFixed(4) : 'N/A';
        document.getElementById('maxProfit').textContent = profitStats.max ? profitStats.max.toFixed(4) : 'N/A';
        document.getElementById('minProfit').textContent = profitStats.min ? profitStats.min.toFixed(4) : 'N/A';
        document.getElementById('totalProfit').textContent = profitStats.total ? profitStats.total.toFixed(4) : 'N/A';
        
        // 绘制决策分布图
        if (data.decisionDistribution) {
            drawDecisionDistributionChart(data.decisionDistribution);
        }
        console.log('批量测试API调用成功，返回数据:', data);
    })
    .catch(error => {
        // API调用失败，直接显示错误信息
        console.error('批量测试API调用失败:', error.message);
        document.getElementById('batchTestStatus').innerHTML = '<span class="error">测试失败: ' + error.message + '</span>';
        document.getElementById('batchTestData').style.display = 'none';
    });
}

// 单订单分析功能（优先使用真实API调用，失败时回退到模拟数据）
function analyzeSingleOrder() {
    const orderId = document.getElementById('orderId').value;
    
    if (!orderId) {
        document.getElementById('singleAnalysisStatus').innerHTML = '<span class="error">请输入订单ID</span>';
        return;
    }
    
    document.getElementById('singleAnalysisStatus').innerHTML = '正在分析订单，请稍候...';
    
    // 准备订单数据 - 模拟创建一个OrderTimeSeries对象
    const orderData = {
        orderId: orderId,
        values: [0.1, 0.2, 0.3, 0.4, 0.5], // 模拟数据
        timeLabels: ['t1', 't2', 't3', 't4', 't5'] // 模拟时间标签
    };
    
    // 实际调用后端API
    fetch('/api/quant/analyze-order', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
        },
        body: JSON.stringify(orderData)
    })
    .then(response => {
        if (!response.ok) {
            throw new Error('API请求失败，将使用模拟数据');
        }
        return response.json();
    })
    .then(data => {
        // API调用成功，使用真实数据
        if (data.status === 'success') {
            document.getElementById('singleAnalysisStatus').innerHTML = `<span class="success">订单 ${orderId} 分析完成。${data.message}</span>`;
        } else {
            document.getElementById('singleAnalysisStatus').innerHTML = `<span class="error">订单 ${orderId} 分析失败。${data.message}</span>`;
        }
        console.log('单订单分析API调用成功，返回数据:', data);
    })
    .catch(error => {
        // API调用失败，使用模拟数据
        console.warn('单订单分析API调用失败:', error.message);
        
        // 模拟API延迟后使用模拟数据
        setTimeout(() => {
            document.getElementById('singleAnalysisStatus').innerHTML = `<span class="warning">订单 ${orderId} 分析完成（模拟数据）。该订单为盈利订单，收益率为+2.35%</span>`;
        }, 800);
    });
}

// 相似度计算功能（优先使用真实API调用，失败时回退到模拟数据）
function calculateSimilarity() {
    const orderId1 = document.getElementById('orderId1').value;
    const orderId2 = document.getElementById('orderId2').value;
    const distanceType = document.getElementById('similarityDistanceType').value;
    
    if (!orderId1 || !orderId2) {
        document.getElementById('similarityValue').innerHTML = '<span class="error">请输入两个订单ID</span>';
        return;
    }
    
    document.getElementById('similarityValue').innerHTML = '正在计算相似度，请稍候...';
    
    // 准备API请求数据
    const requestData = {
        distanceType: distanceType,
        // 在实际应用中，这里应该包含更多的订单信息
        order1: {
            orderId: orderId1,
            values: [0.1, 0.2, 0.3, 0.4, 0.5], // 模拟数据
            timeLabels: ['t1', 't2', 't3', 't4', 't5'] // 模拟时间标签
        },
        order2: {
            orderId: orderId2,
            values: [0.2, 0.3, 0.4, 0.5, 0.6], // 模拟数据
            timeLabels: ['t1', 't2', 't3', 't4', 't5'] // 模拟时间标签
        }
    };
    
    // 实际调用后端API
    fetch('/api/quant/calculate-similarity', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
        },
        body: JSON.stringify(requestData)
    })
    .then(response => {
        if (!response.ok) {
            throw new Error('API请求失败，将使用模拟数据');
        }
        return response.json();
    })
    .then(data => {
        // API调用成功，使用真实数据
        document.getElementById('similarityValue').innerHTML = '';
        
        // 显示相似度结果
        let resultHtml = '<table>';
        for (const [key, value] of Object.entries(data)) {
            if (key === 'error') {
                resultHtml = `<span class="error">计算失败: 相似度值为${value}</span>`;
                break;
            }
            resultHtml += `<tr><th>${getDistanceMethodName(key)}</th><td>${value.toFixed(6)}</td></tr>`;
        }
        if (resultHtml.startsWith('<table>')) {
            resultHtml += '</table>';
        }
        document.getElementById('similarityValue').innerHTML = resultHtml;
        console.log('相似度计算API调用成功，返回数据:', data);
    })
    .catch(error => {
        // API调用失败，使用模拟数据
        console.warn('相似度计算API调用失败:', error.message);
        
        // 模拟API延迟后使用模拟数据
        setTimeout(() => {
            const data = generateMockSimilarityResult();
            
            // 显示相似度结果
            let resultHtml = '<table>';
            for (const [key, value] of Object.entries(data)) {
                resultHtml += `<tr><th>${getDistanceMethodName(key)}</th><td>${value.toFixed(6)}</td></tr>`;
            }
            resultHtml += '</table>';
            resultHtml = `<span class="warning">（使用模拟数据）</span><br>${resultHtml}`;
            document.getElementById('similarityValue').innerHTML = resultHtml;
        }, 1200);
    });
}

// 数据可视化功能（优先使用真实API调用，失败时回退到模拟数据）
function loadDataForVisualization() {
    const filePath = document.getElementById('visualizationFilePath').value;
    
    if (!filePath) {
        alert('请输入文件路径');
        return;
    }
    
    // 显示加载状态
    document.getElementById('dataVisualizationResults').innerHTML = '<h3>数据可视化</h3><div>正在加载数据，请稍候...</div><div class="chart-container"><canvas id="dataChart"></canvas></div>';
    
    // 实际调用后端API
    fetch(`/api/quant/load-data?filePath=${encodeURIComponent(filePath)}`)
    .then(response => {
        if (!response.ok) {
            throw new Error('API请求失败，将使用模拟数据');
        }
        return response.json();
    })
    .then(data => {
        // API调用成功，使用真实数据
        console.log('数据加载API调用成功，返回数据:', data);
        
        // 转换数据格式以便绘制图表
        if (data && data.length > 0) {
            // 由于后端返回的是OrderTimeSeries对象，我们需要转换为前端图表需要的格式
            const chartData = data.slice(0, 5).map((order, index) => ({
                orderId: order.orderId || `订单 ${index + 1}`,
                profit: order.values ? order.values.slice(0, 20) : [] // 只取前20个数据点
            }));
            
            // 重新创建画布元素（因为我们可能已经替换了父元素的内容）
            const container = document.createElement('div');
            container.className = 'chart-container';
            const canvas = document.createElement('canvas');
            canvas.id = 'dataChart';
            container.appendChild(canvas);
            
            // 添加到结果容器
            const resultsDiv = document.getElementById('dataVisualizationResults');
            resultsDiv.innerHTML = '<h3>数据可视化</h3><div><span class="success">数据加载成功 (真实数据)</span></div>';
            resultsDiv.appendChild(container);
            
            // 绘制图表
            drawDataChart(chartData);
        } else {
            // 如果没有数据，显示提示信息
            document.getElementById('dataVisualizationResults').innerHTML = '<h3>数据可视化</h3><div><span class="warning">未加载到数据，将使用模拟数据</span></div><div class="chart-container"><canvas id="dataChart"></canvas></div>';
            const mockData = generateMockOrderData();
            drawDataChart(mockData);
        }
    })
    .catch(error => {
        // API调用失败，使用模拟数据
        console.warn('数据加载API调用失败:', error.message);
        
        // 重新创建画布元素
        const container = document.createElement('div');
        container.className = 'chart-container';
        const canvas = document.createElement('canvas');
        canvas.id = 'dataChart';
        container.appendChild(canvas);
        
        // 添加到结果容器
        const resultsDiv = document.getElementById('dataVisualizationResults');
        resultsDiv.innerHTML = '<h3>数据可视化</h3><div><span class="warning">数据加载失败，将使用模拟数据</span></div>';
        resultsDiv.appendChild(container);
        
        // 模拟API延迟后使用模拟数据
        setTimeout(() => {
            const mockData = generateMockOrderData();
            drawDataChart(mockData);
        }, 1000);
    });
}

// 页面加载完成后执行的初始化函数
window.onload = function() {
    // 预加载一些默认数据，让用户一进入页面就能看到效果
    console.log('页面加载完成，已切换到模拟数据模式');
    
    // 自动填充一些默认值，方便用户直接点击按钮查看效果
    document.getElementById('filePath').value = 'sample_data.csv';
    document.getElementById('visualizationFilePath').value = 'trading_data.csv';
    document.getElementById('orderId').value = 'ORD-101';
    document.getElementById('orderId1').value = 'ORD-101';
    document.getElementById('orderId2').value = 'ORD-102';
};