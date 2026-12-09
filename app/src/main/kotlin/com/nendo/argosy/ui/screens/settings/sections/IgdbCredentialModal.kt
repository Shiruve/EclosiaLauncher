package com.nendo.argosy.ui.screens.settings.sections

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.nendo.argosy.R
import com.nendo.argosy.ui.components.TextEntryAction
import com.nendo.argosy.ui.components.TextEntryFocus
import com.nendo.argosy.ui.components.TextEntryModal
import com.nendo.argosy.ui.screens.settings.IgdbCredentialEditor
import com.nendo.argosy.ui.screens.settings.IgdbCredentialField
import com.nendo.argosy.ui.screens.settings.IgdbEditorAction

/**
 * Entry modal for one IGDB credential. Pure visuals: gamepad input reaches it through the settings
 * modal router, touch through its own buttons.
 */
@Composable
fun IgdbCredentialModal(
    editor: IgdbCredentialEditor,
    onDraftChange: (String) -> Unit,
    onAction: (IgdbEditorAction) -> Unit,
    onDismiss: () -> Unit
) {
    val secret = editor.field in setOf(IgdbCredentialField.SECRET, IgdbCredentialField.SS_DEV_PASSWORD, IgdbCredentialField.SS_PASSWORD)
    val screenScraperLabel = when (editor.field) {
        IgdbCredentialField.SS_DEV_ID -> R.string.settings_ss_dev_id
        IgdbCredentialField.SS_DEV_PASSWORD -> R.string.settings_ss_dev_password
        IgdbCredentialField.SS_USER -> R.string.settings_ss_user
        IgdbCredentialField.SS_PASSWORD -> R.string.settings_ss_password
        else -> null
    }
    val leadingActions = editor.actions
        .filter { it != IgdbEditorAction.CANCEL && it != IgdbEditorAction.SAVE }
        .map { action -> TextEntryAction(stringResource(labelRes(action))) { onAction(action) } }

    TextEntryModal(
        title = stringResource(
            screenScraperLabel ?: if (secret) R.string.settings_metadata_igdb_editor_title_secret
            else R.string.settings_metadata_igdb_editor_title_client_id
        ),
        label = stringResource(
            screenScraperLabel ?: if (secret) R.string.settings_metadata_igdb_editor_field_secret
            else R.string.settings_metadata_igdb_editor_field_client_id
        ),
        confirmLabel = stringResource(labelRes(IgdbEditorAction.SAVE)),
        cancelLabel = stringResource(labelRes(IgdbEditorAction.CANCEL)),
        text = editor.draft,
        onTextChange = onDraftChange,
        onDismiss = onDismiss,
        onSubmit = { onAction(IgdbEditorAction.SAVE) },
        focus = TextEntryFocus(
            row = editor.row,
            buttonIndex = editor.buttonIndex,
            keyboardRequest = editor.keyboardRequest
        ),
        message = stringResource(if (screenScraperLabel != null) R.string.settings_ss_help else R.string.settings_metadata_igdb_editor_message),
        errorMessage = if (editor.clipboardEmpty) stringResource(R.string.settings_metadata_igdb_editor_clipboard_empty) else null,
        canSubmit = editor.draft.isNotBlank(),
        keyboardType = if (secret) KeyboardType.Password else KeyboardType.Text,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        leadingActions = leadingActions
    )
}

@StringRes
private fun labelRes(action: IgdbEditorAction): Int = when (action) {
    IgdbEditorAction.PASTE -> R.string.settings_metadata_igdb_editor_paste
    IgdbEditorAction.CLEAR -> R.string.settings_metadata_igdb_editor_clear
    IgdbEditorAction.CANCEL -> R.string.settings_metadata_igdb_editor_cancel
    IgdbEditorAction.SAVE -> R.string.settings_metadata_igdb_editor_save
}
