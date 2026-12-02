package ms.mattschlenkrich.paycalculator.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.ui.calculator.composable.calculateGridColumns

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T, C> GenericMergeScreen(
    itemList: List<T>,
    parentSuggestions: List<T> = itemList,
    childSuggestions: List<T> = itemList,
    parentName: String,
    onParentNameChange: (String) -> Unit,
    onParentSelected: (T) -> Unit,
    childList: List<C>,
    onRemoveChild: (C) -> Unit,
    childName: String,
    onChildNameChange: (String) -> Unit,
    onChildSelected: (T) -> Unit,
    onMergeAction: (Int) -> Unit,
    onDoneClick: () -> Unit,
    onListItemSelected: (T) -> Unit,
    itemToName: (T) -> String,
    childToName: (C) -> String,
    childIsDeleted: (C) -> Boolean,
    masterTitleRes: Int,
    parentLabelRes: Int,
    childLabelRes: Int,
    onAddNewItemClick: (() -> Unit)? = null,
    minColumnWidth: Int = LocalMinColumnWidth.current
) {
    val columns = calculateGridColumns(minColumnWidth)

    var showMergeOptionsDialog by remember { mutableStateOf(false) }

    if (showMergeOptionsDialog) {
        ModalBottomSheet(
            onDismissRequest = { showMergeOptionsDialog = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.choose_merge_option),
                    style = MaterialTheme.typography.titleLarge
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(ELEMENT_SPACING)
                ) {
                    Button(
                        onClick = {
                            onMergeAction(1) // Keep
                            showMergeOptionsDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.merge_keep_description))
                    }
                    Button(
                        onClick = {
                            onMergeAction(2) // Replace
                            showMergeOptionsDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.merge_replace_all))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = {
                        showMergeOptionsDialog = false
                    }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(
                    horizontal = SCREEN_PADDING_HORIZONTAL,
                    vertical = SCREEN_PADDING_VERTICAL
                ),
            horizontalArrangement = Arrangement.spacedBy(ELEMENT_SPACING),
            verticalItemSpacing = ELEMENT_SPACING
        ) {
            item(span = StaggeredGridItemSpan.FullLine) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(ELEMENT_SPACING)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(masterTitleRes),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontStyle = FontStyle.Italic
                            )
                        )
                        if (onAddNewItemClick != null) {
                            IconButton(onClick = onAddNewItemClick) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = stringResource(R.string.label_add)
                                )
                            }
                        }
                    }

                    AutoCompleteTextField(
                        value = parentName,
                        onValueChange = onParentNameChange,
                        label = stringResource(parentLabelRes),
                        suggestions = parentSuggestions,
                        itemToString = itemToName,
                        onItemSelected = onParentSelected,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (childList.isNotEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.existing_children),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontStyle = FontStyle.Italic
                                )
                            )
                            childList.forEach { child ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val isDeleted = childIsDeleted(child)
                                    val name = childToName(child)
                                    Text(
                                        text = if (isDeleted) {
                                            "$name ${stringResource(R.string.marker_deleted)}"
                                        } else {
                                            name
                                        },
                                        color = if (isDeleted) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    IconButton(onClick = { onRemoveChild(child) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = stringResource(R.string.delete),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(span = StaggeredGridItemSpan.FullLine) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(ELEMENT_SPACING)
                ) {
                    Text(
                        text = stringResource(R.string.choose_the_other_description_to_merge),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontStyle = FontStyle.Italic
                        ),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    AutoCompleteTextField(
                        value = childName,
                        onValueChange = onChildNameChange,
                        label = stringResource(childLabelRes),
                        suggestions = childSuggestions,
                        itemToString = itemToName,
                        onItemSelected = onChildSelected,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ELEMENT_SPACING)
                    ) {
                        Button(
                            onClick = { showMergeOptionsDialog = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(stringResource(R.string.merge))
                        }
                        Button(
                            onClick = onDoneClick,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            )
                        ) {
                            Text(stringResource(R.string.done))
                        }
                    }
                }
            }

            items(itemList) { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onListItemSelected(item) }
                        .padding(4.dp)
                ) {
                    Text(
                        text = itemToName(item),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}