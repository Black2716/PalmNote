package com.palmnote.data

import android.content.Context
import androidx.room.withTransaction
import com.palmnote.data.db.AppDatabase
import com.palmnote.data.db.entity.LifeItem
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

/** Imports the user's date-split daily and strength plans once into Life > Plan > Todo. */
object UserPlanImporter {
    private const val PREFS = "user_plan_imports"
    private const val KEY_IMPORTED = "daily_and_fitness_v1"
    private const val ASSET = "personal_life_plans.json"

    suspend fun importIfNeeded(context: Context, database: AppDatabase) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_IMPORTED, false)) return
        val todo = database.lifeTemplateDao().getAllTemplates().first()
            .firstOrNull { it.name == "待办" && !it.isHidden } ?: return
        val plans = runCatching {
            JSONArray(context.assets.open(ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() })
        }.getOrElse { return }
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        database.withTransaction {
            val dao = database.lifeItemDao()
            val titles = dao.getAllItems().first().map { it.title }.toMutableSet()
            for (i in 0 until plans.length()) {
                val plan = plans.getJSONObject(i)
                val title = plan.getString("title")
                if (!titles.add(title)) continue
                val due = LocalDate.parse(plan.getString("date"))
                    .atStartOfDay(zone).toInstant().toEpochMilli()
                val taskArray = plan.getJSONArray("tasks")
                val checklist = JSONObject().put("v", 1).put("items", JSONArray().apply {
                    for (j in 0 until taskArray.length()) {
                        put(JSONObject().put("text", taskArray.getString(j)).put("done", false))
                    }
                }).toString()
                val fieldsData = JSONObject()
                    .put("deadline", due)
                    .put("subtasks", checklist)
                    .toString()
                dao.insertItem(
                    LifeItem(
                        templateId = todo.id,
                        title = title,
                        fieldsData = fieldsData,
                        dueDate = due,
                        createdAt = now + i,
                        updatedAt = now + i,
                        sortOrder = i
                    )
                )
            }
        }
        prefs.edit().putBoolean(KEY_IMPORTED, true).apply()
    }
}
