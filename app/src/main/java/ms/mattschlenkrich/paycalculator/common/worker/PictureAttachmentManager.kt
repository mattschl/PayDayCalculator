package ms.mattschlenkrich.paycalculator.common.worker

import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.launch
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.NumberFunctions
import ms.mattschlenkrich.paycalculator.data.entity.Material
import ms.mattschlenkrich.paycalculator.data.model.PictureItem
import ms.mattschlenkrich.paycalculator.ui.components.FullScreenImageDialog
import ms.mattschlenkrich.paycalculator.ui.components.PictureThumbnail
import java.io.File

@Composable
fun PictureAttachmentManager(
    pictures: List<PictureItem>,
    onPictureTaken: (File) -> Unit,
    onDeletePicture: (PictureItem) -> Unit,
    onDownloadPicture: suspend (PictureItem) -> Unit,
    onManagePictureMaterials: ((PictureItem) -> Unit)? = null,
    attachedMaterialsForPicture: ((PictureItem) -> List<Material>)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var downloadingPictureIds by remember { mutableStateOf(setOf<Long>()) }
    var downloadRefreshTrigger by remember { mutableIntStateOf(0) }
    var fullImageIndex by remember { mutableStateOf<Int?>(null) }
    var pictureToDelete by remember { mutableStateOf<PictureItem?>(null) }
    var showSelectionDialog by remember { mutableStateOf(value = false) }
    var pendingFile by remember { mutableStateOf<File?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        if (success) {
            pendingFile?.let { onPictureTaken(it) }
        } else {
            pendingFile?.delete()
        }
        pendingFile = null
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val pictureId = NumberFunctions().generateRandomIdAsLong()
            val storageDir = File(context.cacheDir, "pictures").apply { if (!exists()) mkdirs() }
            val file = File(storageDir, "pic_$pictureId.webp")

            try {
                context.contentResolver.openInputStream(it)?.use { input ->
                    file.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                onPictureTaken(file)
            } catch (e: Exception) {
                Log.e("PictureAttachmentManager", "Failed to copy gallery image", e)
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.pictures),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { showSelectionDialog = true }) {
                Icon(
                    Icons.Default.AddAPhoto,
                    contentDescription = stringResource(R.string.take_picture)
                )
            }
        }

        val distinctPictures = remember(pictures) {
            pictures.distinctBy { it.pictureId }
        }

        LaunchedEffect(distinctPictures) {
            if (distinctPictures.isEmpty()) return@LaunchedEffect
            distinctPictures.forEach { pic ->
                if (!pic.driveFileId.isNullOrBlank()) {
                    val dirs = listOf(
                        File(context.cacheDir, "pictures"),
                        File(context.filesDir, "pictures")
                    )
                    val extensions = listOf("webp", "jpg", "jpeg", "png")
                    val existsLocally = dirs.flatMap { dir ->
                        extensions.map { ext -> File(dir, "pic_${pic.pictureId}.$ext") } +
                                extensions.map { ext -> File(dir, "thumb_${pic.pictureId}.$ext") }
                    }.any { it.exists() && it.length() > 0L }

                    if (!existsLocally && !downloadingPictureIds.contains(pic.pictureId)) {
                        downloadingPictureIds = downloadingPictureIds + pic.pictureId
                        coroutineScope.launch {
                            try {
                                onDownloadPicture(pic)
                            } catch (e: Exception) {
                                Log.e(
                                    "PictureAttachmentManager",
                                    "Auto-download failed for ${pic.pictureId}",
                                    e
                                )
                            } finally {
                                downloadingPictureIds = downloadingPictureIds - pic.pictureId
                                downloadRefreshTrigger++
                            }
                        }
                    }
                }
            }
        }

        if (distinctPictures.isEmpty()) {
            Text(
                text = stringResource(R.string.no_pictures),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(
                    items = distinctPictures,
                    key = { _, pic: PictureItem -> pic.pictureId }
                ) { index, pic ->
                    val displayFile = remember(pic.pictureId, downloadRefreshTrigger) {
                        val dirs = listOf(
                            File(context.cacheDir, "pictures"),
                            File(context.filesDir, "pictures")
                        )
                        val extensions = listOf("webp", "jpg", "jpeg", "png")

                        val foundFull = dirs.flatMap { dir ->
                            extensions.map { ext -> File(dir, "pic_${pic.pictureId}.$ext") }
                        }.firstOrNull { (it.exists()) && (it.length() > 0L) }

                        val foundThumb = dirs.flatMap { dir ->
                            extensions.map { ext -> File(dir, "thumb_${pic.pictureId}.$ext") }
                        }.firstOrNull { (it.exists()) && (it.length() > 0L) }

                        foundFull ?: foundThumb
                    }
                    val fullFile = remember(displayFile) {
                        if (displayFile != null && displayFile.name.startsWith("pic_")) displayFile else null
                    }
                    val thumbFile = remember(displayFile) {
                        if (displayFile != null && displayFile.name.startsWith("thumb_")) displayFile else null
                    }
                    val isDownloading = downloadingPictureIds.contains(pic.pictureId)

                    PictureThumbnail(
                        picture = pic,
                        imageFile = displayFile,
                        isDownloading = isDownloading,
                        onManageMaterials = if (onManagePictureMaterials != null) {
                            { onManagePictureMaterials(pic) }
                        } else null,
                        onClick = {
                            if (fullFile != null || thumbFile != null) {
                                fullImageIndex = index
                            } else if (!pic.driveFileId.isNullOrBlank()) {
                                if (!isDownloading) {
                                    downloadingPictureIds = downloadingPictureIds + pic.pictureId
                                    coroutineScope.launch {
                                        try {
                                            onDownloadPicture(pic)
                                        } catch (e: Exception) {
                                            Log.e(
                                                "PictureAttachmentManager",
                                                "Error downloading picture",
                                                e
                                            )
                                        } finally {
                                            downloadingPictureIds =
                                                downloadingPictureIds - pic.pictureId
                                            downloadRefreshTrigger++
                                        }
                                        fullImageIndex = index
                                    }
                                }
                            } else {
                                Toast.makeText(
                                    context,
                                    R.string.msg_picture_link_broken,
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    ) { pictureToDelete = pic }
                }
            }
        }
    }

    if (showSelectionDialog) {
        AlertDialog(
            onDismissRequest = { showSelectionDialog = false },
            title = { Text(stringResource(R.string.camera_or_gallery)) },
            text = { Text(stringResource(R.string.camera_or_gallery)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSelectionDialog = false
                        val pictureId = NumberFunctions().generateRandomIdAsLong()
                        val storageDir =
                            File(context.cacheDir, "pictures").apply { if (!exists()) mkdirs() }
                        val file = File(storageDir, "pic_$pictureId.webp")
                        pendingFile = file
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )
                        cameraLauncher.launch(uri)
                    }
                ) {
                    Text(stringResource(R.string.take_picture))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSelectionDialog = false
                        galleryLauncher.launch("image/*")
                    }
                ) {
                    Text(stringResource(R.string.pictures))
                }
            }
        )
    }

    fullImageIndex?.let { index ->
        FullScreenImageDialog(
            pictures = pictures,
            initialIndex = index,
            onDelete = { pic ->
                fullImageIndex = null
                pictureToDelete = pic
            },
            onDismiss = { fullImageIndex = null },
            onDownloadPicture = onDownloadPicture,
            onManagePictureMaterials = onManagePictureMaterials,
            attachedMaterialsForPicture = attachedMaterialsForPicture
        )
    }

    pictureToDelete?.let { pic ->
        AlertDialog(
            onDismissRequest = { pictureToDelete = null },
            title = { Text(stringResource(R.string.delete_picture)) },
            text = { Text(stringResource(R.string.are_you_sure_you_want_to_delete_)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePicture(pic)
                        pictureToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pictureToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}