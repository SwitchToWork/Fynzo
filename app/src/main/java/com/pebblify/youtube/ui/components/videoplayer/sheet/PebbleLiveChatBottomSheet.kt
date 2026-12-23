package com.pebblify.youtube.ui.components.videoplayer.sheet

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.data.model.LiveChatMessage
import com.pebblify.youtube.ui.components.shared.PebbleBottomSheet
import com.pebblify.youtube.ui.components.shared.PebbleTubeSheetHeader
import com.pebblify.youtube.ui.components.shared.defaultSheetExpandedHeight
import com.pebblify.youtube.ui.components.shared.rememberFlowBottomSheetState

// Draggable live-chat bottom sheet (portrait)
@Composable
fun PebbleLiveChatBottomSheet(
    messages: List<LiveChatMessage>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    expandedHeight: Dp? = null,
    collapsedHeight: Dp = 0.dp,
    onSheetProgressChange: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
    isReplay: Boolean = false,
    /** Called with the typed text when the reader sends a message. Null hides the field. */
    onSend: ((String) -> Unit)? = null,
) {
    val sheetState = rememberFlowBottomSheetState()
    PebbleBottomSheet(
        onDismiss = onDismiss,
        modifier = modifier,
        state = sheetState,
        expandedHeight = expandedHeight ?: defaultSheetExpandedHeight(),
        collapsedHeight = collapsedHeight,
        dismissOnOutsideTap = false,
        shape = RectangleShape,
        containerColor = MaterialTheme.colorScheme.surface,
        onProgressChange = onSheetProgressChange,
        header = { dragModifier ->
            PebbleTubeSheetHeader(
                title = stringResource(if (isReplay) R.string.chat_replay else R.string.live_chat),
                onClose = { sheetState.dismiss() },
                modifier = dragModifier,
            )
        },
    ) {
        androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize()) {
        LiveChatList(
            messages = messages,
            isLoading = isLoading,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            contentPadding = PaddingValues(vertical = 8.dp),
        )
            onSend?.let { send -> LiveChatComposer(onSend = send) }
        }
    }
}

/**
 * The field a chat message is typed in.
 *
 * Under the list, so the keyboard lifts the messages rather than covering what is being written.
 */
@Composable
private fun LiveChatComposer(
    onSend: (String) -> Unit,
) {
    var text by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    androidx.compose.foundation.layout.Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        androidx.compose.material3.OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.weight(1f),
            placeholder = { androidx.compose.material3.Text("Say something") },
            maxLines = 3,
        )
        androidx.compose.material3.TextButton(
            onClick = {
                val trimmed = text.trim()
                if (trimmed.isNotEmpty()) {
                    onSend(trimmed)
                    text = ""
                }
            },
            enabled = text.isNotBlank(),
        ) {
            androidx.compose.material3.Text("Send")
        }
    }
}
