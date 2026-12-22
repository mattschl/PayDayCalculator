package ms.mattschlenkrich.paycalculator.ui.pictures.composable

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.NumberFunctions
import ms.mattschlenkrich.paycalculator.data.entity.Material
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrder
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryExpense
import ms.mattschlenkrich.paycalculator.data.model.PictureDetail
import ms.mattschlenkrich.paycalculator.data.model.PictureItem
import ms.mattschlenkrich.paycalculator.data.model.WorkOrderHistoryDetailInfo
import ms.mattschlenkrich.paycalculator.ui.components.ELEMENT_SPACING
import ms.mattschlenkrich.paycalculator.ui.components.FullScreenImageDialog
import ms.mattschlenkrich.paycalculator.ui.components.PictureThumbnail
import ms.mattschlenkrich.paycalculator.ui.components.SCREEN_PADDING_HORIZONTAL
import ms.mattschlenkrich.paycalculator.ui.components.SCREEN_PADDING_VERTICAL
import ms.mattschlenkrich.paycalculator.ui.components.SelectAllOutlinedTextField
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PictureListScreen(
    pictureDetails: List<PictureDetail>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onWorkOrderClick: (WorkOrder) -> Unit,
    onHistoryClick: (WorkOrderHistoryDetailInfo) -> Unit,
    onExpenseClick: (WorkOrderHistoryExpense) -> Unit,
    onMaterialClick: (Material) -> Unit,
    onDeletePicture: (PictureItem) -> Unit,
    onDownloadPicture: (suspend (PictureItem) -> Unit)? = null,
    onManagePictureMaterials: ((PictureItem) -> Unit)? = null,
    attachedMaterialsForPicture: ((PictureItem) -> List<Material>)? = null,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val nf = remember { NumberFunctions() }
    var selectedPictureIndex by remember { mutableStateOf<Int?>(null) }
    var downloadRefreshTrigger by remember { mutableIntStateOf(0) }
    var downloadingPictureIds by remember { mutableStateOf(setOf<Long>()) }

    val filteredList = remember(pictureDetails, searchQuery) {
        val list = if (searchQuery.isBlank()) pictureDetails
        else {
            val query = searchQuery.trim().lowercase()
            pictureDetails.filter { detail ->
                detail.workOrder?.woNumber?.lowercase()?.contains(query) == true ||
                        detail.workOrder?.woAddress?.lowercase()?.contains(query) == true ||
                        detail.workOrder?.woDescription?.lowercase()?.contains(query) == true ||
                        detail.historyInfo?.woNumber?.lowercase()?.contains(query) == true ||
                        detail.historyInfo?.woAddress?.lowercase()?.contains(query) == true ||
                        detail.historyInfo?.workSummary?.lowercase()?.contains(query) == true ||
                        detail.historyInfo?.note?.lowercase()?.contains(query) == true ||
                        detail.expense?.woheSupplier?.lowercase()?.contains(query) == true ||
                        detail.expense?.woheType?.lowercase()?.contains(query) == true ||
                        detail.materials.any { it.mName.lowercase().contains(query) }
            }
        }
        list.distinctBy { it.pictureId }
    }

    LaunchedEffect(filteredList) {
        if (onDownloadPicture == null || filteredList.isEmpty()) return@LaunchedEffect
        filteredList.forEach { detail ->
            if (!detail.driveFileId.isNullOrBlank()) {
                val dirs = listOf(
                    File(context.cacheDir, "pictures"),
                    File(context.filesDir, "pictures")
                )
                val extensions = listOf("webp", "jpg", "jpeg", "png")
                val existsLocally = dirs.flatMap { dir ->
                    extensions.map { ext -> File(dir, "pic_${detail.pictureId}.$ext") } +
                            extensions.map { ext -> File(dir, "thumb_${detail.pictureId}.$ext") }
                }.any { it.exists() && it.length() > 0L }

                if (!existsLocally && !downloadingPictureIds.contains(detail.pictureId)) {
                    val picItem = PictureItem(detail.pictureId, detail.driveFileId)
                    downloadingPictureIds = downloadingPictureIds + detail.pictureId
                    coroutineScope.launch {
                        try {
                            onDownloadPicture(picItem)
                        } catch (e: Exception) {
                            Log.e(
                                "PictureListScreen",
                                "Auto-download error for ${detail.pictureId}",
                                e
                            )
                        } finally {
                            downloadingPictureIds = downloadingPictureIds - detail.pictureId
                            downloadRefreshTrigger++
                        }
                    }
                }
            }
        }
    }

    val pictureItems = remember(filteredList) {
        filteredList.map { PictureItem(it.pictureId, it.driveFileId) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(
                    horizontal = SCREEN_PADDING_HORIZONTAL,
                    vertical = SCREEN_PADDING_VERTICAL
                ),
            verticalArrangement = Arrangement.spacedBy(ELEMENT_SPACING)
        ) {
            SelectAllOutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                label = { Text(stringResource(R.string.search)) },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null)
                }
            )

            if (filteredList.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text(
                        text = stringResource(R.string.no_pictures_to_view),
                        modifier = Modifier
                            .padding(16.dp)
                            .align(Alignment.CenterHorizontally),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontStyle = FontStyle.Italic
                        )
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(ELEMENT_SPACING)
                ) {
                    items(
                        items = filteredList,
                        key = { it.pictureId }
                    ) { detail ->
                        val itemIndex = filteredList.indexOf(detail)

                        val displayFile = remember(detail.pictureId, downloadRefreshTrigger) {
                            val dirs = listOf(
                                File(context.cacheDir, "pictures"),
                                File(context.filesDir, "pictures")
                            )
                            val extensions = listOf("webp", "jpg", "jpeg", "png")

                            val foundFull = dirs.flatMap { dir ->
                                extensions.map { ext -> File(dir, "pic_${detail.pictureId}.$ext") }
                            }.firstOrNull { (it.exists()) && (it.length() > 0L) }

                            val foundThumb = dirs.flatMap { dir ->
                                extensions.map { ext ->
                                    File(
                                        dir,
                                        "thumb_${detail.pictureId}.$ext"
                                    )
                                }
                            }.firstOrNull { (it.exists()) && (it.length() > 0L) }

                            foundFull ?: foundThumb
                        }

                        val picItem = remember(detail.pictureId, detail.driveFileId) {
                            PictureItem(detail.pictureId, detail.driveFileId)
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                PictureThumbnail(
                                    picture = picItem,
                                    imageFile = displayFile,
                                    isDownloading = downloadingPictureIds.contains(detail.pictureId),
                                    onManageMaterials = if (onManagePictureMaterials != null && detail.expense != null) {
                                        { onManagePictureMaterials(picItem) }
                                    } else null,
                                    onClick = { selectedPictureIndex = itemIndex },
                                    onDelete = { onDeletePicture(picItem) }
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Attached To:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    if (detail.workOrder != null) {
                                        Column {
                                            TextButton(
                                                onClick = { onWorkOrderClick(detail.workOrder) },
                                                contentPadding = PaddingValues(0.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Build,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "WO #${detail.workOrder.woNumber} (${detail.workOrder.woAddress.ifBlank { detail.workOrder.woDescription }})",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                            if (detail.workOrder.woDescription.isNotBlank() && detail.workOrder.woAddress.isNotBlank()) {
                                                Text(
                                                    text = "Job Summary: ${detail.workOrder.woDescription}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    if (detail.historyInfo != null) {
                                        Column {
                                            TextButton(
                                                onClick = { onHistoryClick(detail.historyInfo) },
                                                contentPadding = PaddingValues(0.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.DateRange,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "WO #${detail.historyInfo.woNumber} (${detail.historyInfo.woAddress}) - History (${detail.historyInfo.dateDisplay})",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                            if (detail.historyInfo.workSummary.isNotBlank()) {
                                                Text(
                                                    text = "Work: ${detail.historyInfo.workSummary}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                            if (detail.historyInfo.note.isNotBlank()) {
                                                Text(
                                                    text = "Note: ${detail.historyInfo.note}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    if (detail.expense != null) {
                                        TextButton(
                                            onClick = { onExpenseClick(detail.expense) },
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Receipt,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Expense: ${detail.expense.woheSupplier.ifBlank { detail.expense.woheType }} (${
                                                        nf.displayDollars(
                                                            detail.expense.woheAmount
                                                        )
                                                    })",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }

                                    if (detail.materials.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            detail.materials.forEach { material ->
                                                AssistChip(
                                                    onClick = { onMaterialClick(material) },
                                                    label = {
                                                        Text(
                                                            "Material: ${material.mName} (${
                                                                nf.displayDollars(
                                                                    material.mPrice
                                                                )
                                                            })"
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Default.Sell,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    if (detail.workOrder == null && detail.historyInfo == null && detail.expense == null && detail.materials.isEmpty()) {
                                        Text(
                                            text = "Standalone Picture",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedPictureIndex?.let { index ->
        FullScreenImageDialog(
            pictures = pictureItems,
            initialIndex = index,
            onDelete = { pic ->
                onDeletePicture(pic)
                selectedPictureIndex = null
            },
            onDismiss = { selectedPictureIndex = null },
            onDownloadPicture = onDownloadPicture,
            onManagePictureMaterials = onManagePictureMaterials,
            attachedMaterialsForPicture = attachedMaterialsForPicture
        )
    }
}