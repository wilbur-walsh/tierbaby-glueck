package de.tierbaby.app.ui.deck

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.tierbaby.app.R
import de.tierbaby.app.data.model.Nickname
import de.tierbaby.app.ui.components.AnimalCanvas

/** Alle Aktionen des Namensdialogs, gebündelt, damit [DeckScreen] übersichtlich bleibt. */
data class NameDialogActions(
    val onSubmit: (String) -> Unit = {},
    val onDecline: () -> Unit = {},
    val onAskLater: () -> Unit = {},
    val onNeverAsk: () -> Unit = {},
    val onDismiss: () -> Unit = {},
)

/**
 * Fragt nach einem Namen für ein Tierbaby. Die Eingabe wird während des Tippens geprüft;
 * „Speichern“ ist nur mit gültigem Namen möglich (Validierung vor dem Absenden).
 */
@Composable
internal fun NameDialog(
    prompt: NamePromptUiState,
    palette: DeckPalette,
    animate: Boolean,
    actions: NameDialogActions,
) {
    when (prompt.step) {
        NamePromptStep.AskForName -> AskForName(prompt, palette, animate, actions)
        NamePromptStep.Declined -> AskAgainLater(prompt, palette, actions)
    }
}

@Composable
private fun AskForName(
    prompt: NamePromptUiState,
    palette: DeckPalette,
    animate: Boolean,
    actions: NameDialogActions,
) {
    var input by rememberSaveable(prompt.animal.id) { mutableStateOf("") }
    var touched by rememberSaveable(prompt.animal.id) { mutableStateOf(false) }
    val check = Nickname.validate(input)
    val valid = check as? Nickname.Result.Valid
    // Fehler erst zeigen, wenn schon getippt wurde: ein leeres Feld am Anfang ist kein Fehler.
    val error = (check as? Nickname.Result.Invalid)?.error?.takeIf { touched }
    val submit = { if (valid != null) actions.onSubmit(valid.name) }

    AlertDialog(
        onDismissRequest = actions.onDismiss,
        title = {
            Text(
                text = stringResource(R.string.name_dialog_title, prompt.animal.name),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimalCanvas(
                    animal = prompt.animal,
                    animate = animate,
                    hasHeart = prompt.hasHeart,
                    modifier = Modifier
                        .width(120.dp)
                        .aspectRatio(300f / 310f),
                )
                Text(
                    text = stringResource(R.string.name_dialog_text),
                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                    textAlign = TextAlign.Center,
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        touched = true
                    },
                    label = { Text(stringResource(R.string.name_field_label)) },
                    singleLine = true,
                    isError = error != null,
                    supportingText = {
                        Text(
                            text = if (error != null) {
                                errorText(error)
                            } else {
                                stringResource(
                                    R.string.name_field_counter,
                                    input.trim().codePointCount(0, input.trim().length),
                                    Nickname.MAX_LENGTH,
                                )
                            },
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = submit, enabled = valid != null) {
                Text(stringResource(R.string.name_save))
            }
        },
        dismissButton = {
            TextButton(onClick = actions.onDecline) {
                Text(stringResource(R.string.name_decline), color = palette.soft)
            }
        },
        containerColor = palette.card,
        titleContentColor = palette.ink,
        textContentColor = palette.ink,
    )
}

/** Nach „Nein danke“: später erneut fragen (in 5 Nachrichten) oder nie wieder. */
@Composable
private fun AskAgainLater(
    prompt: NamePromptUiState,
    palette: DeckPalette,
    actions: NameDialogActions,
) {
    AlertDialog(
        onDismissRequest = actions.onAskLater,
        title = { Text(stringResource(R.string.name_declined_title, prompt.animal.name)) },
        text = { Text(stringResource(R.string.name_declined_text, Nickname.PROMPT_INTERVAL)) },
        confirmButton = {
            TextButton(onClick = actions.onAskLater) {
                Text(stringResource(R.string.name_ask_later))
            }
        },
        dismissButton = {
            TextButton(onClick = actions.onNeverAsk) {
                Text(stringResource(R.string.name_never_ask), color = palette.soft)
            }
        },
        containerColor = palette.card,
        titleContentColor = palette.ink,
        textContentColor = palette.soft,
    )
}

@Composable
private fun errorText(error: Nickname.Error): String = when (error) {
    Nickname.Error.Empty -> stringResource(R.string.name_error_empty)
    Nickname.Error.TooLong -> stringResource(R.string.name_error_too_long, Nickname.MAX_LENGTH)
    Nickname.Error.InvalidCharacters -> stringResource(R.string.name_error_characters)
}
