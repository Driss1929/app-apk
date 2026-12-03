package com.aistudio.i2universe.data

import android.content.Context
import com.aistudio.i2universe.domain.ChapterMeta
import com.aistudio.i2universe.domain.ExtrasBundle
import com.aistudio.i2universe.domain.QuestionSeed
import kotlinx.serialization.json.Json

class AssetContentLoader(context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    val chapters: List<ChapterMeta> by lazy {
        val raw = context.assets.open("chapters_meta.json").bufferedReader().use { it.readText() }
        json.decodeFromString<List<ChapterMeta>>(raw).sortedBy { it.chapterNumber }
    }

    val questions: List<QuestionSeed> by lazy {
        val raw = context.assets.open("questions.json").bufferedReader().use { it.readText() }
        json.decodeFromString<List<QuestionSeed>>(raw)
    }

    val questionsByChapter: Map<Int, List<QuestionSeed>> by lazy {
        questions.groupBy { it.chapterNumber }.mapValues { (_, list) -> list.sortedBy { it.orderIndex } }
    }

    val extras: ExtrasBundle by lazy {
        val raw = context.assets.open("extras.json").bufferedReader().use { it.readText() }
        json.decodeFromString<ExtrasBundle>(raw)
    }
}
