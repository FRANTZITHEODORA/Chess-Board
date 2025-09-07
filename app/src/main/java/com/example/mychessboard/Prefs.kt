package com.example.mychessboard

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("knight_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun save(n: Int, max: Int, start: Position?, end: Position?, paths: List<List<Position>>) {
        sp.edit()
            .putInt("n", n)
            .putInt("max", max)
            .putString("start", start?.let { "${it.r},${it.c}" })
            .putString("end", end?.let { "${it.r},${it.c}" })
            .putString("paths", gson.toJson(paths))
            .apply()
    }

    fun load(): Saved? {
        val n = sp.getInt("n", -1)
        if (n == -1) return null
        val max = sp.getInt("max", 3)

        val start = sp.getString("start", null)?.split(",")?.let { Position(it[0].toInt(), it[1].toInt()) }
        val end = sp.getString("end", null)?.split(",")?.let { Position(it[0].toInt(), it[1].toInt()) }

        val type = object : TypeToken<List<List<Position>>>() {}.type
        val pathsJson = sp.getString("paths", null)
        val paths: List<List<Position>> =
            if (pathsJson.isNullOrEmpty()) emptyList()
            else gson.fromJson(pathsJson, type)

        return Saved(n, max, start, end, paths)
    }

    data class Saved(
        val n: Int,
        val max: Int,
        val start: Position?,
        val end: Position?,
        val paths: List<List<Position>>
    )
}
