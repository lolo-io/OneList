package com.lolo.io.onelist.feature.lists.components.core.reorderable_swipeable_list

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lolo.io.onelist.core.data.utils.TestTags
import com.lolo.io.onelist.core.designsystem.space
import com.lolo.io.onelist.core.model.Item
import com.lolo.io.onelist.core.designsystem.preview.ThemedPreview
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T> ReorderableList(
    items: List<T>,
    itemKey: (T) -> Any,
    modifier: Modifier = Modifier,
    canReorder: (T, T) -> Boolean = { _, _ -> true },
    interactionSources: List<MutableInteractionSource>? = null,
    drawRow: @Composable (T) -> Unit = {},
    enableReorder: Boolean = true,
    userScrollEnabled: Boolean = true,
    onListReordered: (List<T>) -> Unit = {},
    onReordering: (Boolean) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    columns: Int = 1,
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val view = LocalView.current

    val list =
        remember(items) { mutableStateOf(items) }

    // Shared by the list and grid layouts. Items are matched by key: the trailing
    // spacer is not a ReorderableItem, so it can never be a move source or target.
    val onMove: (fromKey: Any, toKey: Any) -> Unit = onMove@{ fromKey, toKey ->
        val fromIndex = list.value.indexOfFirst { itemKey(it) == fromKey }
        val toIndex = list.value.indexOfFirst { itemKey(it) == toKey }
        if (fromIndex < 0 || toIndex < 0) return@onMove

        if (canReorder(list.value[fromIndex], list.value[toIndex])) {
            list.value = list.value.toMutableList().apply {
                add(toIndex, removeAt(fromIndex))
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK)
            } else {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            onListReordered(list.value)
        }
    }

    val drawReorderableItem: @Composable ReorderableCollectionItemScope.(T, Boolean) -> Unit =
        { item, isDragging ->
            ReorderableRow(
                item = item,
                isDragging = isDragging,
                enableReorder = enableReorder,
                interactionSource = interactionSources?.getOrNull(items.indexOf(item)),
                onReordering = onReordering,
                drawRow = drawRow,
            )
        }

    if (columns <= 1) {
        val reorderableLazyListState = rememberReorderableLazyListState(listState) { from, to ->
            onMove(from.key, to.key)
        }

        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .testTag(TestTags.ItemsLazyColumn),
            userScrollEnabled = userScrollEnabled,
            state = listState,
            contentPadding = PaddingValues(top = 1.dp),
        ) {
            items(list.value, key = { itemKey(it) }) { item ->
                ReorderableItem(reorderableLazyListState, key = itemKey(item)) { isDragging ->
                    drawReorderableItem(item, isDragging)
                }
            }
            item {
                BottomSystemBarsSpacer()
            }
        }
    } else {
        val reorderableLazyGridState = rememberReorderableLazyGridState(gridState) { from, to ->
            onMove(from.key, to.key)
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = modifier
                .fillMaxSize()
                .testTag(TestTags.ItemsLazyColumn),
            userScrollEnabled = userScrollEnabled,
            state = gridState,
            contentPadding = PaddingValues(top = 1.dp),
        ) {
            gridItems(list.value, key = { itemKey(it) }) { item ->
                ReorderableItem(reorderableLazyGridState, key = itemKey(item)) { isDragging ->
                    drawReorderableItem(item, isDragging)
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                BottomSystemBarsSpacer()
            }
        }
    }
}

@Composable
private fun <T> ReorderableCollectionItemScope.ReorderableRow(
    item: T,
    isDragging: Boolean,
    enableReorder: Boolean,
    interactionSource: MutableInteractionSource?,
    onReordering: (Boolean) -> Unit,
    drawRow: @Composable (T) -> Unit,
) {
    val view = LocalView.current

    val elevation by animateDpAsState(
        if (isDragging) 4.dp else 0.dp,
        label = "elevation"
    )

    Surface(shadowElevation = elevation) {
        Row(
            modifier = Modifier
                .longPressDraggableHandle(
                    enabled = enableReorder,
                    interactionSource = interactionSource,
                    onDragStarted = {
                        onReordering(true)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            view.performHapticFeedback(HapticFeedbackConstants.DRAG_START)
                        } else {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                    },
                    onDragStopped = {
                        onReordering(false)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            view.performHapticFeedback(HapticFeedbackConstants.GESTURE_END)
                        } else {
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        }
                    },
                ),
        ) {
            drawRow(item)
        }
    }
}

@Composable
private fun BottomSystemBarsSpacer() {
    Spacer(
        Modifier.windowInsetsBottomHeight(
            WindowInsets.systemBars
        )
    )
}



@Preview
@Composable
private fun Preview_ReorderableList() = ThemedPreview {
    val items =
        remember { mutableStateOf(List(100) {
            Item(
                title = "\"Item $it\"",
                id = it.toLong()
            )
        }) }
    ReorderableList(
        items = items.value,
        itemKey = { it.id },
        drawRow = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = MaterialTheme.space.Normal)
            ) {
                Text(text = it.title)
            }
        },
    )
}
