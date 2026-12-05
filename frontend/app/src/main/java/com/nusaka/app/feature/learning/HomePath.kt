package com.nusaka.app.feature.learning

import com.nusaka.app.feature.learning.LearningPath
import com.nusaka.app.feature.learning.LessonSummary
import com.nusaka.app.feature.learning.PathUnit

data class UnitInfo(val index: Int, val order: Int, val title: String, val done: Int, val total: Int, val isOpen: Boolean) {
    val isComplete get() = total > 0 && done == total
}

enum class NodeState { Done, Current, Open, Locked }

sealed interface PathItem {
    val key: String
    val unit: UnitInfo

    data class Divider(override val unit: UnitInfo) : PathItem { override val key = "divider-${unit.order}" }

    data class Lesson(
        override val unit: UnitInfo,
        val lesson: LessonSummary,
        val state: NodeState,
        val number: Int,
        val offset: Int,
    ) : PathItem { override val key = "lesson-${lesson.id}" }
}

private val Swing = listOf(0, 60, 80, 60, 0, -60, -80, -60)

internal fun cleanUnitTitle(title: String) = title.replace(Regex("^\\s*unit\\s*\\d+\\s*[·:.-]?\\s*", RegexOption.IGNORE_CASE), "").ifBlank { title }

fun buildPath(path: LearningPath): List<PathItem> {
    val units = path.units.sortedBy { it.order }
    val allLessons = units.flatMap(PathUnit::allLessons)
    val currentId = allLessons.firstOrNull { it.isUnlocked && !it.isCompleted }?.id

    val out = mutableListOf<PathItem>()
    var step = 0
    fun nextOffset() = Swing[step++ % Swing.size]

    units.forEachIndexed { ui, unit ->
        val lessons = unit.allLessons()
        val info = UnitInfo(
            index = ui, order = unit.order, title = cleanUnitTitle(unit.title),
            done = lessons.count { it.isCompleted }, total = lessons.size,
            isOpen = lessons.any { it.isUnlocked },
        )
        if (ui > 0) out += PathItem.Divider(info)
        lessons.forEachIndexed { li, l ->
            val state = when {
                l.isCompleted -> NodeState.Done
                l.id == currentId -> NodeState.Current
                l.isUnlocked -> NodeState.Open
                else -> NodeState.Locked
            }
            out += PathItem.Lesson(info, l, state, li + 1, nextOffset())
        }
    }
    return out
}

private fun PathUnit.allLessons(): List<LessonSummary> =
    chapters.sortedBy { it.order }.flatMap { c -> c.lessons.sortedBy { it.order } }
