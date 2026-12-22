package ms.mattschlenkrich.paycalculator.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.data.entity.Material
import ms.mattschlenkrich.paycalculator.data.model.PictureItem

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaterialPictureAttachmentDialog(
    showDialog: Boolean,
    onDismissRequest: () -> Unit,
    picture: PictureItem?,
    attachedMaterials: List<Material>,
    allMaterials: List<Material>,
    onAddMaterialLink: (Material) -> Unit,
    onAddNewMaterialAndLink: (String) -> Unit,
    onRemoveMaterialLink: (Material) -> Unit,
) {
    if (showDialog && picture != null) {
        var queryText by remember { mutableStateOf("") }

        val isExistingMatch = remember(queryText, allMaterials) {
            allMaterials.any { it.mName.equals(queryText.trim(), ignoreCase = true) }
        }

        AlertDialog(
            onDismissRequest = onDismissRequest,
            modifier = Modifier
                .padding(16.dp)
                .draggableFab(),
            properties = DialogProperties(
                usePlatformDefaultWidth = false
            ),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DragHandle,
                        contentDescription = "Drag Dialog",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Attach Materials to Picture",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Attached Materials:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (attachedMaterials.isEmpty()) {
                        Text(
                            text = "No materials attached to this picture yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            attachedMaterials.forEach { material ->
                                AssistChip(
                                    onClick = { },
                                    label = { Text(material.mName) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { onRemoveMaterialLink(material) },
                                            modifier = Modifier.size(18.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove Material Link"
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    AutoCompleteTextField(
                        value = queryText,
                        onValueChange = { queryText = it },
                        label = stringResource(R.string.material),
                        suggestions = allMaterials,
                        onItemSelected = { selected ->
                            onAddMaterialLink(selected)
                            queryText = ""
                        },
                        itemToString = { it.mName },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (queryText.trim().isNotBlank() && !isExistingMatch) {
                        Button(
                            onClick = {
                                onAddNewMaterialAndLink(queryText.trim())
                                queryText = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add New Material"
                                )
                                Text("Add New Material '${queryText.trim()}'")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissRequest) {
                    Text(stringResource(R.string.action_done))
                }
            }
        )
    }
}