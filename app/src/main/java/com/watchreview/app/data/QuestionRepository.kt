package com.watchreview.app.data

import android.content.Context
import org.json.JSONObject
import java.io.File

data class CategoryInfo(
    val id: String,
    val name: String,
    val count: Int
)

data class OptionItem(
    val key: String,
    val html: String
)

data class Question(
    val id: String,
    val number: Int,
    val displayNumber: String,
    val category: String,      // choice | fill | judge | short
    val originalType: String,  // choice | fill | judge | draw | calc
    val section: String,
    val blanksCount: Int,
    val stemHtml: String,
    val plainPreview: String,
    val plainSearchText: String,
    val options: List<OptionItem>,
    val referenceAnswer: String,
    val referenceSteps: String,
    val knowledgePoints: List<String>,
    val diagramAsset: String?
) {
    fun categoryLabel(): String = when (category) {
        "choice" -> if (originalType == "single_choice") "单选" else "选择"
        "multi_choice" -> "多选"
        "fill" -> "填空"
        "judge" -> "判断"
        "calc" -> "计算"
        "analysis" -> "综合"
        else -> "简答"
    }

    fun isChoiceCategory(): Boolean = category == "choice" || category == "multi_choice"

    fun isSubjectiveCategory(): Boolean = category == "short" || category == "calc" || category == "analysis"

    fun correctOptionKeys(): Set<String> {
        if (!isChoiceCategory()) return emptySet()
        return referenceAnswer.trim().uppercase()
            .filter { it in 'A'..'Z' }
            .map { it.toString() }
            .toSet()
    }

    fun matchingOptions(): List<OptionItem> {
        val keys = correctOptionKeys()
        if (keys.isEmpty()) return emptyList()
        return options.filter { it.key.trim().uppercase() in keys }
    }

    fun matchingOptionHtml(): String? {
        if (category != "choice") return null
        val ansKey = referenceAnswer.trim().uppercase()
        return options.firstOrNull { it.key.trim().uppercase() == ansKey }?.html
    }

    fun isJudgeTrue(): Boolean {
        val a = referenceAnswer.trim()
        return a.contains("✓") || a.contains("√") || a.contains("对") || a.contains("正确") || a.equals("true", true)
    }
}

data class SubjectBank(
    val subjectId: String,
    val subjectName: String,
    val description: String,
    val categories: List<CategoryInfo>,
    val questions: List<Question>
)

object QuestionRepository {
    @Volatile
    private var cachedSubjects: List<SubjectBank>? = null

    fun ensureLoaded(context: Context): List<SubjectBank> {
        cachedSubjects?.let { return it }
        synchronized(this) {
            cachedSubjects?.let { return it }
            val result = mutableListOf<SubjectBank>()

            // 1. Load built-in JSON banks from assets/banks/
            val assetFiles = context.assets.list("banks") ?: emptyArray()
            for (name in assetFiles.sorted()) {
                if (name.endsWith(".json", ignoreCase = true)) {
                    runCatching {
                        val jsonStr = context.assets.open("banks/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }
                        parseBank(jsonStr)
                    }.onSuccess { result.add(it) }
                }
            }

            // 2. Also load optional external banks pushed via adb push
            val extDir = File(context.getExternalFilesDir(null), "banks")
            if (extDir.exists() && extDir.isDirectory) {
                extDir.listFiles { f -> f.isFile && f.name.endsWith(".json", true) }
                    ?.sortedBy { it.name }
                    ?.forEach { file ->
                        runCatching {
                            val jsonStr = file.readText(Charsets.UTF_8)
                            parseBank(jsonStr)
                        }.onSuccess { bank ->
                            val idx = result.indexOfFirst { it.subjectId == bank.subjectId }
                            if (idx >= 0) result[idx] = bank else result.add(bank)
                        }
                    }
            }

            // Ensure "电子电工" is always first
            result.sortBy { if (it.subjectId == "ee") 0 else 1 }
            cachedSubjects = result
            return result
        }
    }

    private fun parseBank(jsonStr: String): SubjectBank {
        val obj = JSONObject(jsonStr)
        val catsArr = obj.optJSONArray("categories")
        val categories = mutableListOf<CategoryInfo>()
        if (catsArr != null) {
            for (i in 0 until catsArr.length()) {
                val c = catsArr.getJSONObject(i)
                categories.add(
                    CategoryInfo(
                        id = c.getString("id"),
                        name = c.getString("name"),
                        count = c.getInt("count")
                    )
                )
            }
        }

        val qsArr = obj.getJSONArray("questions")
        val questions = mutableListOf<Question>()
        for (i in 0 until qsArr.length()) {
            val q = qsArr.getJSONObject(i)
            val optsArr = q.optJSONArray("options")
            val options = mutableListOf<OptionItem>()
            if (optsArr != null) {
                for (j in 0 until optsArr.length()) {
                    val o = optsArr.getJSONObject(j)
                    options.add(OptionItem(o.getString("key"), o.getString("html")))
                }
            }
            val kpArr = q.optJSONArray("knowledgePoints")
            val kps = mutableListOf<String>()
            if (kpArr != null) {
                for (j in 0 until kpArr.length()) {
                    kps.add(kpArr.getString(j))
                }
            }
            val diag = if (q.isNull("diagramAsset")) null else q.optString("diagramAsset").takeIf { it.isNotBlank() }
            questions.add(
                Question(
                    id = q.getString("id"),
                    number = q.optInt("number", i + 1),
                    displayNumber = q.optString("displayNumber", "Q${i + 1}"),
                    category = q.getString("category"),
                    originalType = q.optString("originalType", q.getString("category")),
                    section = q.optString("section", ""),
                    blanksCount = q.optInt("blanksCount", 0),
                    stemHtml = q.optString("stemHtml", ""),
                    plainPreview = q.optString("plainPreview", ""),
                    plainSearchText = q.optString("plainSearchText", ""),
                    options = options,
                    referenceAnswer = q.optString("referenceAnswer", ""),
                    referenceSteps = q.optString("referenceSteps", ""),
                    knowledgePoints = kps,
                    diagramAsset = diag
                )
            )
        }

        return SubjectBank(
            subjectId = obj.getString("subjectId"),
            subjectName = obj.getString("subjectName"),
            description = obj.optString("description", ""),
            categories = categories,
            questions = questions
        )
    }

    fun getSubject(context: Context, subjectId: String): SubjectBank? {
        return ensureLoaded(context).firstOrNull { it.subjectId == subjectId }
    }

    fun getQuestions(context: Context, subjectId: String, category: String?): List<Question> {
        val bank = getSubject(context, subjectId) ?: return emptyList()
        return if (category.isNullOrBlank()) bank.questions else bank.questions.filter { it.category == category }
    }

    fun getQuestionsByIds(context: Context, subjectId: String, ids: List<String>): List<Question> {
        val bank = getSubject(context, subjectId) ?: return emptyList()
        val map = bank.questions.associateBy { it.id }
        return ids.mapNotNull { map[it] }
    }

    fun searchQuestions(
        context: Context,
        subjectId: String,
        category: String?,
        query: String
    ): List<Question> {
        val base = getQuestions(context, subjectId, category)
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return base
        val terms = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return base.filter { q ->
            terms.all { term ->
                q.plainSearchText.contains(term) ||
                    q.id.lowercase().contains(term) ||
                    q.displayNumber.lowercase().contains(term)
            }
        }
    }
}
