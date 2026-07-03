package com.exam.app.data.import

import android.content.Context
import android.net.Uri
import com.exam.app.data.db.entity.Question
import com.exam.app.data.repository.ExamRepository
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.apache.poi.xwpf.usermodel.XWPFDocument
import java.io.InputStreamReader

data class ImportResult(val success: Int, val failed: Int, val error: String = "")

object QuestionImporter {

    // ==================== JSON (通用) ====================
    fun importJson(context: Context, uri: Uri, subjectId: Long): ImportResult {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return ImportResult(0, 1, "无法读取文件")
            val reader = InputStreamReader(input)
            val rawList = Gson().fromJson<List<Map<String, Any>>>(reader,
                TypeToken.getParameterized(List::class.java, Map::class.java, String::class.java, Any::class.java).type)
            reader.close()
            val questions = rawList.mapIndexed { index, map ->
                Question(
                    subjectId = subjectId,
                    type = (map["type"] as? Double)?.toInt() ?: 1,
                    content = map["content"]?.toString() ?: "",
                    options = map["options"]?.toString() ?: "[]",
                    answer = map["answer"]?.toString() ?: "",
                    explanation = map["explanation"]?.toString() ?: "",
                    orderIndex = index
                )
            }
            ImportResult(questions.size, 0)
        } catch (e: Exception) {
            ImportResult(0, 1, e.message ?: "导入失败")
        }
    }

    // ==================== Excel (考试宝模板) ====================
    suspend fun importExcel(context: Context, uri: Uri, subjectId: Long, repo: ExamRepository): ImportResult {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return ImportResult(0, 1, "无法读取文件")
            val workbook = WorkbookFactory.create(input)
            val sheet = workbook.getSheetAt(0)
            val questions = mutableListOf<Question>()

            var currentBigTitle = ""
            var order = 0

            for (i in 1..sheet.lastRowNum) {
                val row = sheet.getRow(i) ?: continue
                try {
                    val bigTitle = getCellStr(row.getCell(0))
                    if (bigTitle.isNotBlank() && bigTitle.length > 5) {
                        currentBigTitle = bigTitle
                    }

                    val typeStr = getCellStr(row.getCell(3))
                    val stem = getCellStr(row.getCell(4))
                    if (stem.isBlank()) continue
                    if (typeStr.contains("题型") || stem.contains("题干")) continue

                    val optA = getCellStr(row.getCell(5))
                    val optB = getCellStr(row.getCell(6))
                    val optC = getCellStr(row.getCell(7))
                    val optD = getCellStr(row.getCell(8))
                    val optE = getCellStr(row.getCell(9))
                    val optF = getCellStr(row.getCell(10))
                    val answer = getCellStr(row.getCell(11))
                    val explanation = getCellStr(row.getCell(12))

                    val type = parseExcelType(typeStr)
                    val fullStem = if (currentBigTitle.isNotBlank() && !stem.contains(currentBigTitle))
                        "【$currentBigTitle】$stem" else stem

                    val options = buildExcelOptions(type, optA, optB, optC, optD, optE, optF)

                    questions.add(Question(
                        subjectId = subjectId, type = type,
                        content = fullStem, options = options,
                        answer = normalizeAnswer(type, answer),
                        explanation = explanation, orderIndex = order++
                    ))
                } catch (_: Exception) { }
            }
            workbook.close()

            if (questions.isNotEmpty()) {
                repo.addQuestions(questions)
            }
            ImportResult(questions.size, 0)
        } catch (e: Exception) {
            ImportResult(0, 1, e.message ?: "导入失败")
        }
    }

    // ==================== Word (考试宝模板) ====================
    suspend fun importWord(context: Context, uri: Uri, subjectId: Long, repo: ExamRepository): ImportResult {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return ImportResult(0, 1, "无法读取文件")
            val doc = XWPFDocument(input)
            val paragraphs = doc.paragraphs.map { it.text.trim() }.filter { it.isNotBlank() }
            doc.close()

            val questions = mutableListOf<Question>()
            var currentType = 0
            var order = 0
            var i = 0

            while (i < paragraphs.size) {
                val line = paragraphs[i]

                // detect section header
                when {
                    line.contains("单选题") && line.length < 20 -> currentType = 1
                    line.contains("多选题") && line.length < 20 -> currentType = 2
                    line.contains("判断题") && line.length < 20 -> currentType = 3
                    line.contains("填空题") && line.length < 20 -> currentType = 4
                    (line.contains("问答题") || line.contains("简答题")) && line.length < 20 -> currentType = 5
                }

                // detect question start: "1."  "1、"  "1."
                val qMatch = Regex("""^\d+[\.、]""").find(line)
                if (qMatch != null && currentType > 0) {
                    val stem = line.replace(qMatch.value, "").trim()
                    val options = mutableListOf<String>()
                    var answer = ""
                    var explanation = ""
                    var j = i + 1

                    while (j < paragraphs.size) {
                        val next = paragraphs[j]
                        val optMatch = Regex("""^([A-F])[\.、]""").find(next)
                        if (optMatch != null) {
                            options.add(next.trim())
                            j++
                        } else if (next.startsWith("答案") || next.startsWith("答案:")) {
                            answer = next.replace(Regex("""^答案[：:]?"""), "").trim()
                            j++
                        } else if (next.startsWith("解析") || next.startsWith("解析:")) {
                            explanation = next.replace(Regex("""^解析[：:]?"""), "").trim()
                            j++
                        } else if (next.startsWith("章节")) {
                            j++ // skip chapter line
                        } else if (Regex("""^\d+[\.、]""").containsMatchIn(next) ||
                                   next.contains("单选题") || next.contains("多选题") ||
                                   next.contains("判断题") || next.contains("填空题") ||
                                   next.contains("问答题") || next.contains("简答题")) {
                            break // next question or section
                        } else {
                            j++
                        }
                    }

                    val type = if (currentType == 5) 5 else currentType
                    val optJson = buildWordOptions(type, options, answer)
                    val normalizedAnswer = normalizeWordAnswer(type, answer, options)

                    questions.add(Question(
                        subjectId = subjectId, type = type,
                        content = stem, options = optJson,
                        answer = normalizedAnswer, explanation = explanation,
                        orderIndex = order++
                    ))
                    i = j
                    continue
                }
                i++
            }

            if (questions.isNotEmpty()) {
                repo.addQuestions(questions)
            }
            ImportResult(questions.size, 0)
        } catch (e: Exception) {
            ImportResult(0, 1, e.message ?: "导入失败")
        }
    }

    // ==================== Helpers ====================

    private fun getCellStr(cell: org.apache.poi.ss.usermodel.Cell?): String {
        return when {
            cell == null -> ""
            cell.cellType == org.apache.poi.ss.usermodel.CellType.STRING -> cell.stringCellValue?.trim() ?: ""
            cell.cellType == org.apache.poi.ss.usermodel.CellType.NUMERIC -> {
                val v = cell.numericCellValue
                if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()
            }
            else -> ""
        }
    }

    private fun parseExcelType(typeStr: String): Int {
        return when {
            typeStr.contains("单选") -> 1
            typeStr.contains("多选") -> 2
            typeStr.contains("判断") -> 3
            typeStr.contains("填空") -> 4
            typeStr.contains("简答") || typeStr.contains("问答") -> 5
            typeStr.contains("不定项") -> 6
            typeStr.contains("排序") -> 7
            else -> 1
        }
    }

    private fun buildExcelOptions(type: Int, vararg opts: String): String {
        if (type == 3) return """["正确","错误"]"""
        if (type == 4 || type == 5) return "[]"
        val labels = listOf("A", "B", "C", "D", "E", "F")
        val items = opts.zip(labels).filter { it.first.isNotBlank() }
            .map { (opt, label) -> "$label.${opt}" }
        return Gson().toJson(items)
    }

    private fun buildWordOptions(type: Int, options: List<String>, answer: String): String {
        if (type == 3) return """["正确","错误"]"""
        if (type == 4) return "[]"
        if (type == 5) return "[]"
        if (options.isEmpty()) return "[]"
        return Gson().toJson(options)
    }

    private fun normalizeAnswer(type: Int, raw: String): String {
        return when (type) {
            3 -> { // 判断
                when {
                    raw.contains("对") || raw.contains("正确") || raw.contains("√") || raw.contains("true", true) -> "正确"
                    raw.contains("错") || raw.contains("错误") || raw.contains("×") || raw.contains("false", true) -> "错误"
                    else -> raw
                }
            }
            1, 2, 6 -> raw.replace("。", "").replace(".", "").trim().uppercase()
            else -> raw
        }
    }

    private fun normalizeWordAnswer(type: Int, raw: String, options: List<String>): String {
        return when (type) {
            3 -> normalizeAnswer(3, raw)
            1, 2, 6 -> {
                // extract letter answers like "A", "AB", "AD"
                val cleaned = raw.replace("。", "").replace(".", "").trim().uppercase()
                cleaned.filter { it in 'A'..'F' }.let {
                    if (it.isEmpty()) raw else it
                }
            }
            4 -> {
                // 填空题: answers separated by |
                if (raw.contains("|")) raw.trim()
                else if (options.isNotEmpty() && raw.isBlank()) {
                    // 填空题答案在 options 里
                    options.joinToString("|") { it.replace(Regex("""^[A-F][.、]"""), "").trim() }
                } else raw.trim()
            }
            else -> raw.trim()
        }
    }
}
