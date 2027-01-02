package org.fossified.filemanager.feature.browser.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Multi-select header replacing [BrowserTopBar]:
 * Select-All checkbox on the left, centered `N selected` count, and close `✕` on the right.
 */
@Composable
fun BrowserSelectionTopBar(
    selectedCount: Int,
    allSelectableSelected: Boolean,
    onToggleSelectAll: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectAllDesc = if (allSelectableSelected) "Deselect all" else "Select all"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onToggleSelectAll,
            modifier = Modifier.semantics { contentDescription = selectAllDesc },
        ) {
            SelectionCheckboxGlyph(
                checked = allSelectableSelected,
                uncheckedBorderColor = MaterialTheme.colorScheme.onSurface,
                size = 21.dp,
            )
        }

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "$selectedCount selected",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }

        IconButton(
            onClick = onCloseClick,
            modifier = Modifier.semantics { contentDescription = "Close selection" },
        ) {
            CloseGlyph(
                tint = MaterialTheme.colorScheme.onSurface,
                size = 20.dp,
            )
        }
    }
}
