package com.apvpw.contour

import android.os.ParcelFileDescriptor
import androidx.annotation.Keep
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

internal data class Area(val name: String, val short: String)

internal data class Entry(
    val id: Int, val time: Long, val average: Double, val scores: List<Int>,
    val low: List<Int>, val high: List<Int>, val note: String, val previous: Comparison?,
    val focus: Int, val guidance: Guidance
)

internal data class Goal(val id: Int, val area: Int, val title: String, val done: Boolean)
internal data class Snapshot(val areas: List<Area>, val entries: List<Entry>, val activeGoals: List<Goal>, val doneGoals: List<Goal>)
internal data class Comparison(val average: Double, val changes: List<Int>)
internal data class TrendPoint(val time: Long, val value: Double)
internal data class Guidance(val tips: List<String>, val suggested: List<Int>, val general: String)
internal data class RatingSummary(val average: Double, val previous: Comparison?, val guidance: Guidance)

internal class StoreError(val code: String) : Exception(code)

@Keep
internal class NativeStore(private val directory: File) {
    // Порядок команд совпадает с Action в bridge.cpp.
    private enum class Action { Read, AddEntry, Compare, Trend, SaveGoal, ToggleGoal, RemoveGoal, Summarize, SetFocus }

    private external fun request(
        directory: Int, action: Int, a: Int, b: Int, scores: IntArray?, text: ByteArray?
    ): ByteArray?

    private fun call(
        action: Action, a: Int = 0, b: Int = 0, scores: IntArray? = null, text: String? = null
    ): JSONObject {
        val bytes = text?.encodeToByteArray()
        // Ограничения транспорта. Правила оценок и текста проверяет C++.
        if (bytes != null && bytes.size > 65_536) {
            throw StoreError(if (action == Action.AddEntry) "note" else "title")
        }
        if (scores != null && scores.size != 8) throw StoreError("scores")

        return ParcelFileDescriptor.open(directory, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            val response = request(fd.fd, action.ordinal, a, b, scores, bytes) ?: throw StoreError("native")
            JSONObject(response.decodeToString()).also {
                if (it.has("error")) throw StoreError(it.getString("error"))
            }
        }
    }

    fun read() = call(Action.Read).snapshot()
    fun addEntry(scores: IntArray, note: String, focus: Int) =
        call(Action.AddEntry, a = focus, scores = scores, text = note).snapshot()
    fun setFocus(id: Int, focus: Int) = call(Action.SetFocus, id, focus).snapshot()
    fun summarize(scores: IntArray): RatingSummary {
        val json = call(Action.Summarize, scores = scores)
        return RatingSummary(json.getDouble("average"), json.optJSONObject("previous")?.comparison(),
            json.getJSONObject("guidance").guidance())
    }
    fun saveGoal(id: Int, area: Int, title: String) = call(Action.SaveGoal, id, area, text = title).snapshot()
    fun toggleGoal(id: Int) = call(Action.ToggleGoal, id).snapshot()
    fun removeGoal(id: Int) = call(Action.RemoveGoal, id).snapshot()

    fun compare(current: Int, previous: Int): Comparison {
        return call(Action.Compare, current, previous).comparison()
    }

    fun trend(area: Int) = call(Action.Trend, area).getJSONArray("points").objects {
        TrendPoint(getLong("time"), getDouble("value"))
    }

    private fun JSONObject.snapshot() = Snapshot(
        areas = getJSONArray("areas").objects { Area(getString("name"), getString("short")) },
        entries = getJSONArray("entries").objects {
            Entry(getInt("id"), getLong("time"), getDouble("average"), getJSONArray("scores").ints(),
                getJSONArray("low").ints(), getJSONArray("high").ints(), getString("note"),
                optJSONObject("previous")?.comparison(), getInt("focus"), getJSONObject("guidance").guidance())
        },
        activeGoals = getJSONArray("activeGoals").goals(),
        doneGoals = getJSONArray("doneGoals").goals()
    )

    private fun JSONArray.goals() = objects {
        Goal(getInt("id"), getInt("area"), getString("title"), getBoolean("done"))
    }

    private fun JSONObject.comparison() = Comparison(getDouble("average"), getJSONArray("changes").ints())
    private fun JSONObject.guidance() = Guidance(
        getJSONArray("tips").let { array -> List(array.length()) { array.getString(it) } },
        getJSONArray("suggested").ints(), getString("general")
    )

    companion object {
        init { System.loadLibrary("contour") }
    }
}

private fun JSONArray.ints() = List(length()) { getInt(it) }
private fun <T> JSONArray.objects(read: JSONObject.() -> T) = List(length()) { getJSONObject(it).read() }
