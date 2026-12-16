package ms.mattschlenkrich.paycalculator.ui.workorderhistory.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.NumberFunctions
import ms.mattschlenkrich.paycalculator.common.worker.PictureAttachmentManager
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryExpense
import ms.mattschlenkrich.paycalculator.data.model.PictureItem
import ms.mattschlenkrich.paycalculator.ui.components.AutoCompleteTextField
import ms.mattschlenkrich.paycalculator.ui.components.CapitalizedOutlinedTextField
import ms.mattschlenkrich.paycalculator.ui.components.DecimalOutlinedTextField
import ms.mattschlenkrich.paycalculator.ui.components.ELEMENT_SPACING
import ms.mattschlenkrich.paycalculator.ui.components.SCREEN_PADDING_HORIZONTAL
import ms.mattschlenkrich.paycalculator.ui.components.SelectAllOutlinedTextField
import ms.mattschlenkrich.paycalculator.ui.main.Screen
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkOrderHistoryExpenseDialog(
    mainViewModel: ms.mattschlenkrich.paycalculator.data.viewmodel.MainViewModel,
    navController: androidx.navigation.NavController,
    showDialog: Boolean,
    onDismissRequest: () -> Unit,
    expense: WorkOrderHistoryExpense? = null,
    activeExpenseId: Long = 0L,
    onAddExpense: (Long, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onUpdateExpense: (WorkOrderHistoryExpense) -> Unit = {},
    onDeleteExpense: (Long) -> Unit = {},
    pictures: List<PictureItem> = emptyList(),
    supplierSuggestions: List<String> = emptyList(),
    onPictureTaken: (File) -> Unit = {},
    onDeletePicture: (PictureItem) -> Unit = {},
    onDownloadPicture: suspend (PictureItem) -> Unit = {},
) {
    if (showDialog) {
        val nf = remember { NumberFunctions() }
        var expenseType by rememberSaveable { mutableStateOf(expense?.woheType ?: "") }
        var supplier by rememberSaveable { mutableStateOf(expense?.woheSupplier ?: "") }
        var invoiceNo by rememberSaveable { mutableStateOf(expense?.woheInvoiceNo ?: "") }
        var amount by rememberSaveable {
            mutableStateOf(
                expense?.let { nf.displayDollars(it.woheAmount) } ?: ""
            )
        }

        LaunchedEffect(expense) {
            if (expense != null) {
                expenseType = expense.woheType
                supplier = expense.woheSupplier
                invoiceNo = expense.woheInvoiceNo
                amount = nf.displayDollars(expense.woheAmount)
            }
        }

        val pendingTransfer = mainViewModel.transferNumState.value
        LaunchedEffect(pendingTransfer) {
            if (pendingTransfer != null) {
                amount = nf.displayDollars(pendingTransfer)
                mainViewModel.clearTransferNum()
            }
        }

        ModalBottomSheet(
            onDismissRequest = onDismissRequest
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SCREEN_PADDING_HORIZONTAL),
                verticalArrangement = Arrangement.spacedBy(ELEMENT_SPACING)
            ) {
                Text(
                    text = if (expense == null) stringResource(R.string.add_expense)
                    else stringResource(R.string.update_expense),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                Column(verticalArrangement = Arrangement.spacedBy(ELEMENT_SPACING / 2)) {
                    CapitalizedOutlinedTextField(
                        value = expenseType,
                        onValueChange = { expenseType = it },
                        label = { Text(stringResource(R.string.expense_type)) },
                        modifier = Modifier.fillMaxWidth(),
                        isError = expenseType.isBlank()
                    )
                    if (expenseType.isBlank()) {
                        Text(
                            text = stringResource(R.string.expense_type_is_required),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    }
                }

                AutoCompleteTextField(
                    value = supplier,
                    onValueChange = { supplier = it },
                    label = stringResource(R.string.supplier),
                    suggestions = supplierSuggestions,
                    onItemSelected = { supplier = it },
                    modifier = Modifier.fillMaxWidth()
                )

                SelectAllOutlinedTextField(
                    value = invoiceNo,
                    onValueChange = { invoiceNo = it },
                    label = { Text(stringResource(R.string.invoice_no)) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters
                    )
                )

                val amountValue = try {
                    nf.getDoubleFromDollars(amount)
                } catch (_: Exception) {
                    null
                }
                val isAmountError =
                    amount.isNotBlank() && ((amountValue == null) || (amountValue == 0.0))

                Column(verticalArrangement = Arrangement.spacedBy(ELEMENT_SPACING / 2)) {
                    DecimalOutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text(stringResource(R.string.amount)) },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    mainViewModel.setCalculatorInput(nf.getDoubleFromDollars(amount))
                                    navController.navigate(Screen.Calculator.route)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Calculate,
                                    contentDescription = "Calculate Amount"
                                )
                            }
                        }
                    )
                    if (isAmountError) {
                        Text(
                            text = if (amountValue == 0.0) stringResource(R.string.amount_cannot_be_zero)
                            else stringResource(R.string.invalid_amount),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    }
                }

                PictureAttachmentManager(
                    pictures = pictures,
                    onPictureTaken = onPictureTaken,
                    onDeletePicture = onDeletePicture,
                    onDownloadPicture = onDownloadPicture,
                    modifier = Modifier.padding(top = 8.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (expense != null) {
                        TextButton(
                            onClick = {
                                onDeleteExpense(expense.woHistoryExpenseId)
                                onDismissRequest()
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.delete),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    TextButton(onClick = onDismissRequest) {
                        Text(stringResource(R.string.cancel))
                    }

                    TextButton(
                        onClick = {
                            val trimmedType = expenseType.trim()
                            val trimmedSupplier = supplier.trim()
                            val trimmedInvoiceNo = invoiceNo.trim()
                            val trimmedAmount = amount.trim()
                            if (expense == null) {
                                onAddExpense(
                                    activeExpenseId,
                                    trimmedType,
                                    trimmedSupplier,
                                    trimmedInvoiceNo,
                                    trimmedAmount
                                )
                            } else {
                                onUpdateExpense(
                                    expense.copy(
                                        woheType = trimmedType,
                                        woheSupplier = trimmedSupplier,
                                        woheInvoiceNo = trimmedInvoiceNo,
                                        woheAmount = amountValue ?: 0.0
                                    )
                                )
                            }
                            onDismissRequest()
                        },
                        enabled = expenseType.trim().isNotBlank() && amount.trim().isNotBlank() &&
                                amountValue != null && amountValue != 0.0
                    ) {
                        Text(
                            text = if (expense == null) stringResource(R.string.label_add)
                            else stringResource(R.string.update)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}