package dev.kevin.kevawale.ui.online

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevawale.presentation.online.LobbyStatus
import dev.kevin.kevawale.presentation.online.LobbyStep
import dev.kevin.kevawale.presentation.online.TwoPlayersEvent
import dev.kevin.kevawale.presentation.online.TwoPlayersUiState
import dev.kevin.kevawale.presentation.online.TwoPlayersViewModel
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.two_cancel
import dev.kevin.kevawale.resources.two_code_give
import dev.kevin.kevawale.resources.two_code_hint
import dev.kevin.kevawale.resources.two_code_label
import dev.kevin.kevawale.resources.two_connecting
import dev.kevin.kevawale.resources.two_create
import dev.kevin.kevawale.resources.two_create_blurb
import dev.kevin.kevawale.resources.two_failed
import dev.kevin.kevawale.resources.two_join
import dev.kevin.kevawale.resources.two_join_blurb
import dev.kevin.kevawale.resources.two_join_go
import dev.kevin.kevawale.resources.two_local
import dev.kevin.kevawale.resources.two_local_blurb
import dev.kevin.kevawale.resources.two_looking
import dev.kevin.kevawale.resources.two_name
import dev.kevin.kevawale.resources.two_name_hint
import dev.kevin.kevawale.resources.two_not_found
import dev.kevin.kevawale.resources.two_offline
import dev.kevin.kevawale.resources.two_soon
import dev.kevin.kevawale.resources.two_subtitle
import dev.kevin.kevawale.resources.two_title
import dev.kevin.kevawale.resources.two_version
import dev.kevin.kevawale.resources.two_waiting
import dev.kevin.kevawale.ui.components.AppButton
import dev.kevin.kevawale.ui.components.AppTextField
import dev.kevin.kevawale.ui.components.ButtonStyle
import dev.kevin.kevawale.ui.components.GameCard
import dev.kevin.kevawale.ui.components.MenuScaffold
import dev.kevin.kevawale.ui.components.ReplaceGameDialog
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevAwaleTheme
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TwoPlayersScreen(viewModel: TwoPlayersViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TwoPlayersScreenContent(state, viewModel::onEvent)
}

@Composable
fun TwoPlayersScreenContent(
    state: TwoPlayersUiState,
    onEvent: (TwoPlayersEvent) -> Unit,
) {
    MenuScaffold(
        title = stringResource(Res.string.two_title),
        subtitle = stringResource(Res.string.two_subtitle),
        onBack = { onEvent(TwoPlayersEvent.BackClicked) },
        tag = "ecran-a-deux",
    ) {
        when (state.step) {
            LobbyStep.CHOOSE -> Choose(state, onEvent)
            LobbyStep.HOSTING -> Hosting(state, onEvent)
            LobbyStep.JOINING -> Joining(state, onEvent)
        }
        if (state.isReplaceConfirmVisible) {
            ReplaceGameDialog(
                onConfirm = { onEvent(TwoPlayersEvent.ReplaceConfirmed) },
                onDismiss = { onEvent(TwoPlayersEvent.ReplaceDismissed) },
            )
        }
    }
}

@Composable
private fun Choose(
    state: TwoPlayersUiState,
    onEvent: (TwoPlayersEvent) -> Unit,
) {
    Choice(stringResource(Res.string.two_local), stringResource(Res.string.two_local_blurb), "sur-ce-telephone") {
        onEvent(TwoPlayersEvent.LocalClicked)
    }
    if (state.onlineAvailable) {
        AppTextField(
            value = state.name,
            onValueChange = { onEvent(TwoPlayersEvent.NameChanged(it)) },
            label = stringResource(Res.string.two_name),
            placeholder = stringResource(Res.string.two_name_hint),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
            fieldModifier = Modifier.testTag("nom"),
        )
    }
    val soon = if (state.onlineAvailable) null else stringResource(Res.string.two_soon)
    Choice(
        stringResource(Res.string.two_create),
        soon ?: stringResource(Res.string.two_create_blurb),
        "creer-salon",
        state.onlineAvailable,
    ) {
        onEvent(TwoPlayersEvent.CreateClicked)
    }
    Choice(
        stringResource(Res.string.two_join),
        soon ?: stringResource(Res.string.two_join_blurb),
        "rejoindre-salon",
        state.onlineAvailable,
    ) {
        onEvent(TwoPlayersEvent.JoinClicked)
    }
}

@Composable
private fun Choice(
    title: String,
    blurb: String,
    tag: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    GameCard(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().testTag(tag)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(title, style = KevTheme.type.heading)
            Text(blurb, style = KevTheme.type.bodySmall)
        }
    }
}

/** Le code en grand, à lire à voix haute ou à recopier, puis ce qui se passe. */
@Composable
private fun Hosting(
    state: TwoPlayersUiState,
    onEvent: (TwoPlayersEvent) -> Unit,
) {
    Text(stringResource(Res.string.two_code_label), style = KevTheme.type.label)
    val code = state.roomCode.orEmpty()
    Text(
        code,
        style = KevTheme.type.display.copy(color = KevColors.GoldLight, letterSpacing = KevTheme.type.display.fontSize * CODE_SPACING),
        modifier =
            Modifier.testTag("code-salon").semantics {
                // Lu caractère par caractère : « K, Q, 7… » plutôt qu'un mot imprononçable.
                contentDescription = code.filter { it != ' ' }.toList().joinToString(", ")
            },
    )
    Text(stringResource(Res.string.two_code_give), style = KevTheme.type.body, textAlign = TextAlign.Center)
    Status(state.status)
    AppButton(
        stringResource(Res.string.two_cancel),
        { onEvent(TwoPlayersEvent.CancelClicked) },
        Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth().testTag("annuler-salon"),
        ButtonStyle.GHOST,
    )
}

@Composable
private fun Joining(
    state: TwoPlayersUiState,
    onEvent: (TwoPlayersEvent) -> Unit,
) {
    val join = { onEvent(TwoPlayersEvent.JoinConfirmed) }
    AppTextField(
        value = state.codeInput,
        onValueChange = { onEvent(TwoPlayersEvent.CodeChanged(it)) },
        label = stringResource(Res.string.two_code_label),
        placeholder = stringResource(Res.string.two_code_hint),
        style = KevTheme.type.title.copy(textAlign = TextAlign.Center),
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                keyboardType = KeyboardType.Ascii,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Go,
            ),
        onDone = join,
        modifier = Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth(),
        fieldModifier = Modifier.testTag("code"),
    )
    Status(state.status)
    AppButton(
        stringResource(Res.string.two_join_go),
        join,
        Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth().testTag("rejoindre"),
        ButtonStyle.PRIMARY,
        enabled = state.canJoin && !state.isBusy,
    )
    AppButton(
        stringResource(Res.string.two_cancel),
        { onEvent(TwoPlayersEvent.CancelClicked) },
        Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth().testTag("annuler-salon"),
        ButtonStyle.GHOST,
    )
}

@Composable
private fun Status(status: LobbyStatus) {
    val text =
        when (status) {
            LobbyStatus.NONE -> return
            LobbyStatus.CONNECTING -> stringResource(Res.string.two_connecting)
            LobbyStatus.WAITING_FRIEND -> stringResource(Res.string.two_waiting)
            LobbyStatus.LOOKING -> stringResource(Res.string.two_looking)
            LobbyStatus.NOT_FOUND -> stringResource(Res.string.two_not_found)
            LobbyStatus.FAILED -> stringResource(Res.string.two_failed)
            LobbyStatus.VERSION_MISMATCH -> stringResource(Res.string.two_version)
            LobbyStatus.OFFLINE -> stringResource(Res.string.two_offline)
        }
    val problem = status in setOf(LobbyStatus.NOT_FOUND, LobbyStatus.FAILED, LobbyStatus.VERSION_MISMATCH, LobbyStatus.OFFLINE)
    Text(
        text,
        style = KevTheme.type.bodySmall.copy(color = if (problem) KevColors.TerracottaLight else KevColors.IvoryDim),
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("statut-salon").semantics { liveRegion = LiveRegionMode.Polite },
    )
}

private const val CODE_SPACING = 0.12f

@Preview
@Composable
private fun TwoPlayersChoosePreview() {
    KevAwaleTheme { TwoPlayersScreenContent(TwoPlayersUiState(onlineAvailable = true, name = "Kévin"), onEvent = {}) }
}

@Preview
@Composable
private fun TwoPlayersHostingPreview() {
    KevAwaleTheme {
        TwoPlayersScreenContent(
            TwoPlayersUiState(step = LobbyStep.HOSTING, onlineAvailable = true, roomCode = "KQ7 4M", status = LobbyStatus.WAITING_FRIEND),
            onEvent = {},
        )
    }
}
