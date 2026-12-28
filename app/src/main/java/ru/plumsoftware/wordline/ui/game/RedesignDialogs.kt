package ru.plumsoftware.wordline.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.plumsoftware.wordline.R
import ru.plumsoftware.wordline.data.Setting
import ru.plumsoftware.wordline.game.Session

@Composable
internal fun RedesignDialog(title: String, dismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        PlaySurface(Modifier.fillMaxWidth(.9f).widthIn(max = 520.dp).heightIn(max = 680.dp), 28.dp) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TitleCard(title, Modifier.weight(1f).padding(end = 6.dp).height(56.dp), 26f)
                    ReferenceBack(Modifier.size(48.dp), dismiss, R.drawable.game_ic_close, "Закрыть")
                }
                content()
            }
        }
    }
}

@Composable
internal fun RedesignPausePanel(state: AppState, session: Session, dismiss: () -> Unit,
                                home: () -> Unit, restart: (() -> Unit) -> Unit, change: (Setting, Boolean) -> Unit) {
    var confirm by androidx.compose.runtime.saveable.rememberSaveable(session.id) { mutableStateOf(false) }
    if (confirm) RedesignDialog("Начать заново?", { confirm = false }) {
        ReferenceText("Заполнение кроссворда будет сброшено. Найденные дополнительные слова и расходы на подсказки сохранятся.",
            Modifier.fillMaxWidth(), 18f)
        RedesignButton("Начать заново", Modifier.fillMaxWidth(), enabled = !state.busy, onClick = {
            restart { confirm = false; dismiss() }
        })
        RedesignButton("Отмена", Modifier.fillMaxWidth(), cream = true, onClick = { confirm = false })
    } else PauseBoard(state, session, dismiss, home, { confirm = true }, change)
}
