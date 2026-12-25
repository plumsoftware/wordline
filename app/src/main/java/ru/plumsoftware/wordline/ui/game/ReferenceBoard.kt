package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.plumsoftware.wordline.game.Cell
import ru.plumsoftware.wordline.game.Level
import ru.plumsoftware.wordline.game.Session
import ru.plumsoftware.wordline.game.visibleCells

@Composable
internal fun ReferenceBoard(
    level: Level,
    session: Session,
    selection: String,
    large: Boolean,
    modifier: Modifier,
    minimumTile: Dp = 0.dp,
) {
    val visible = remember(level, session.solved, session.revealed) { visibleCells(level, session) }
    val history=remember(session.id) {BoardRevealHistory(visible)}
    val revealRanks=remember(session.id,visible) {
        val fresh=visible-history.cells
        history.cells=visible
        level.slots.flatMap {it.cells}.map {it.key}.distinct().filter {it in fresh}.withIndex().associate {it.value to it.index}
    }
    val cells = remember(level) { level.cells }
    val fontScale = LocalDensity.current.fontScale
    val highlighted = remember(level, selection) { level.slots.filter { it.word == selection }.flatMap { it.cells }.toSet() }
    val description = level.slots.joinToString(". ") { slot ->
        slot.cells.mapIndexed { i, cell -> if (cell.key in visible) slot.word[i].toString() else "пропуск" }.joinToString(" ")
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val tile = minOf(
            (maxWidth - 24.dp) / level.columns,
            maxHeight / level.rows,
            maxWidth * (44f / 327f),
        ).coerceAtLeast(minimumTile)
        key(session.id) {
            val viewport = if (minimumTile > 0.dp) {
                Modifier.horizontalScroll(rememberScrollState()).verticalScroll(rememberScrollState())
            } else {
                Modifier
            }
            Box(viewport) {
                Column(Modifier.clearAndSetSemantics { contentDescription = description }) {
                    repeat(level.rows) { row ->
                        Row {
                            repeat(level.columns) { column ->
                                val cell = Cell(row, column)
                                Box(Modifier.size(tile), contentAlignment = Alignment.Center) {
                                    cells[cell]?.let { letter ->
                                        PlaySurface(Modifier.fillMaxSize().padding(1.dp), tile * .23f,
                                            colors = if (cell.key in visible) Redesign.green else if (cell in highlighted) Redesign.yellow else PlayPaper) {
                                            if (cell.key in visible) AnimatedCrosswordLetter(letter,revealRanks[cell.key],Modifier.fillMaxSize(),
                                                if (fontScale > 1.15f) (if (large) 30f else 26f) else tile.value * if (large) .86f else .75f, color = Redesign.onGreen)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private class BoardRevealHistory(var cells: Set<String>)
