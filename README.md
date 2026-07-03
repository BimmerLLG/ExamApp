# 考题通 (ExamApp)

一款基于 Android Jetpack Compose 构建的本地备考刷题应用，支持科目题库管理、多格式题目导入、多种刷题模式、错题本与收藏功能，并集成了 AI 智能解析能力。

## 功能特点

- **科目题库管理** - 自由创建和管理多个科目，每个科目独立维护题库
- **题目导入** - 支持从 Excel (.xlsx) 和 Word (.docx) 文件批量导入题目，兼容考试宝模板格式；也支持 JSON 格式导入
- **四种刷题模式**
  - 顺序练习 - 按题目顺序逐一作答
  - 随机练习 - 随机抽题挑战
  - 模拟考试 - 仿真计时考试模式
  - 题型练习 - 按单选题、多选题、判断题等题型分类练习
- **错题本** - 自动记录答错题目，便于针对性复习
- **收藏与掌握** - 收藏重点题目，标记已掌握题目，分类管理学习进度
- **AI 解析** - 支持对接兼容 OpenAI API 的大模型服务，为每道题提供智能解析说明；可自定义接口地址、API Key、模型、参数等
- **本地数据存储** - 基于 Room 数据库，所有数据离线可用，无需注册登录
- **Material 3 设计** - 采用 Material Design 3 设计语言，支持 Splash Screen 和边到边沉浸显示

## 技术栈

| 组件 | 技术 |
|------|------|
| 编程语言 | Kotlin 2.1.0 |
| UI 框架 | Jetpack Compose (BOM 2024.12.01) |
| 设计语言 | Material 3 + Material Icons Extended |
| 数据库 | Room 2.6.1 (KSP) |
| 导航 | Navigation Compose 2.8.5 |
| Excel 导入 | Apache POI ooxml 5.3.0 |
| AI 请求 | OkHttp 4.12.0 |
| JSON 解析 | Gson 2.11.0 |
| 构建工具 | Gradle KTS + AGP 8.7.3 |
| 最低 SDK | Android 8.0 (API 26) |
| 目标 SDK | Android 15 (API 35) |

## 截图

（待添加）

## 构建运行

### 环境要求

- Android Studio Hedgehog (2023.1.1) 或更高版本
- JDK 17
- Android SDK 35

### 构建步骤

1. 克隆项目

```bash
git clone https://github.com/yourusername/ExamApp.git
cd ExamApp
```

2. 使用 Android Studio 打开项目根目录，等待 Gradle 同步完成

3. 连接设备或启动模拟器，点击 Run 或执行：

```bash
./gradlew assembleDebug
```

4. 生成的 APK 位于 `app/build/outputs/apk/debug/`

### 发布构建

```bash
./gradlew assembleRelease
```

发布构建启用了代码混淆和资源缩减，需配置签名文件。

## 题目导入说明

### Excel 格式（考试宝模板）

Excel 文件需遵循以下列顺序：

| 列 | 内容 |
|----|------|
| A（第1列） | 大题标题（可选，用于分组） |
| B（第2列） | 小题号 |
| C（第3列） | 题型（单选题、多选题、判断题、填空题、简答题、不定项选择题、排序题） |
| D（第4列） | 题干 |
| E - J（第5-10列） | 选项 A ~ F |
| K（第11列） | 正确答案 |
| L（第12列） | 解析（可选） |

第一行为表头，会被自动跳过。

### Word 格式（考试宝模板）

Word 文档应按照以下结构组织：

- 使用章节标题标注题型（如"单选题"、"多选题"、"判断题"、"填空题"、"简答题"）
- 题目编号使用数字加点号或顿号开头（如"1."、"1、"）
- 选项使用大写字母加点号或顿号（如"A."、"A、"）
- 使用"答案："或"答案:"标记正确答案
- 使用"解析："或"解析:"标记题目解析

## License

```
MIT License

Copyright (c) 2024 ExamApp

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```
