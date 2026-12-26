package ms.mattschlenkrich.paycalculator.ui.material.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.DateFunctions
import ms.mattschlenkrich.paycalculator.ui.components.DecimalOutlinedTextField
import ms.mattschlenkrich.paycalculator.ui.components.draggableFab

@Composable
fun AddCostHistoryDialog(
    showDialog: Boolean,
    onDismissRequest: () -> Unit,
    title: String = stringResource(R.string.add_cost_history),
    purchaseDate: String,
    onPurchaseDateClick: () -> Unit,
    costInput: String,
    onCostInputChange: (String) -> Unit,
    onCalculatorClick: () -> Unit,
    onSaveClick: () -> Unit,
    df: DateFunctions
) {
    if (showDialog) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            modifier = Modifier
                .padding(16.dp)
                .draggableFab(),
            properties = DialogProperties(usePlatformDefaultWidth = false),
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
                    Text(title)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onPurchaseDateClick) {
                        Text(
                            "${stringResource(R.string.purchase_date)}: ${
                                df.getDisplayDateWithYear(
                                    purchaseDate
                                )
                            }"
                        )
                    }
                    DecimalOutlinedTextField(
                        value = costInput,
                        onValueChange = onCostInputChange,
                        label = { Text(stringResource(R.string.cost)) },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = onCalculatorClick) {
                                Icon(
                                    imageVector = Icons.Default.Calculate,
                                    contentDescription = "Calculate Cost"
                                )
                            }
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onSaveClick) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}