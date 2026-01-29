# Maven编译问题解决方案

## 问题分析

经过测试，我们发现项目在使用`mvn spring-boot:run`命令启动时出现编译错误：

```
No compiler is provided in this environment. Perhaps you are running on a JRE rather than a JDK?
```

这是因为Maven默认使用的Java环境是JRE（Java运行时环境）而不是JDK（Java开发工具包）。JRE只包含运行Java程序所需的组件，不包含编译Java代码的`javac`编译器。

## 解决方案

### 方案一：使用批处理文件设置临时环境（推荐）

1. 双击运行 `simple_java_env_config.bat` 文件
2. 这个文件会：
   - 设置正确的 `JAVA_HOME` 路径指向JDK
   - 更新 `PATH` 环境变量，包含JDK的bin目录
   - 打开一个命令窗口，保持环境变量设置
3. 在打开的命令窗口中执行：
   ```
   cd /d d:\work\demo
   mvn spring-boot:run
   ```

### 方案二：手动设置环境变量

1. 打开命令提示符（cmd.exe）
2. 执行以下命令：
   ```
   set JAVA_HOME=D:\jdk
   set PATH=%JAVA_HOME%\bin;%PATH%
   cd /d d:\work\demo
   mvn spring-boot:run
   ```

### 方案三：修改系统环境变量（长期解决方案）

1. 右键点击"此电脑" -> "属性" -> "高级系统设置" -> "环境变量"
2. 在"系统变量"部分：
   - 找到并编辑 `JAVA_HOME` 变量，设置为 `D:\jdk`
   - 编辑 `Path` 变量，确保 `%JAVA_HOME%\bin` 在列表的前面
3. 保存更改并重启命令提示符
4. 导航到项目目录并运行 `mvn spring-boot:run`

## 验证环境

要验证环境是否设置正确，可以在命令窗口中执行以下命令：

```
javac -version  # 应该显示JDK的版本信息
java -version   # 应该显示与上面相同的主要版本
mvn --version   # 应该显示Maven版本和它使用的Java版本
```

## 常见问题排查

- 如果出现 `'javac' 不是内部或外部命令` 错误，说明 `JAVA_HOME` 路径不正确或 `PATH` 未正确更新
- 确保 `D:\jdk` 目录确实包含 `bin\javac.exe` 文件
- 如果问题持续存在，请尝试重启电脑以确保环境变量更改生效

## 额外提示

如果您使用IDE（如IntelliJ IDEA），可以在IDE内直接运行 `QuantTradingApplication` 类的 `main` 方法，这样可以绕过Maven命令行的环境变量问题。