package ru.plumsoftware.wordline.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

private val solvedTile = Brush.verticalGradient(listOf(Color(0xFF148351), Color(0xFF00613B), Color(0xFF003B26)))
private val selectedTile = Brush.verticalGradient(Redesign.yellow)
private val blankTile = Brush.verticalGradient(listOf(Color(0xFFF4D8B6), Color(0xFFFFE9CF), Color(0xFFF9DEB9)))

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
            maxWidth / level.columns,
            maxHeight / level.rows,
            maxWidth * .151f,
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
                                        val filled = cell.key in visible
                                        val shape = RoundedCornerShape(tile * .17f)
                                        val face = when {
                                            filled -> solvedTile
                                            cell in highlighted -> selectedTile
                                            else -> blankTile
                                        }
                                        Box(Modifier.fillMaxSize().padding(tile * .023f)
                                            .shadow(tile * .055f, shape)
                                            .background(if (filled) Color(0xFF01261B) else Color(0xFFA97545), shape)
                                            .padding(bottom = tile * .045f)
                                            .background(face, shape)
                                            .border(tile * .024f, if (filled) Color(0xFFBAE1BB) else Color(0xFFBD8955), shape)) {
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
