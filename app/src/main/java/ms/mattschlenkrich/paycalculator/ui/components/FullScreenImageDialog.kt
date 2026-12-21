package ms.mattschlenkrich.paycalculator.ui.components

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.withTimeoutOrNull
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.data.entity.Material
import ms.mattschlenkrich.paycalculator.data.model.PictureItem
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullScreenImageDialog(
    pictures: List<PictureItem>,
    initialIndex: Int,
    onDelete: (PictureItem) -> Unit,
    onDismiss: () -> Unit,
    onDownloadPicture: (suspend (PictureItem) -> Unit)? = null,
    onManagePictureMaterials: ((PictureItem) -> Unit)? = null,
    attachedMaterialsForPicture: ((PictureItem) -> List<Material>)? = null,
) {
    if (pictures.isEmpty()) return

    val startIndex = initialIndex.coerceIn(0, pictures.size - 1)
    val pagerState = rememberPagerState(initialPage = startIndex) { pictures.size }
    var downloadRefreshTrigger by remember { mutableIntStateOf(0) }

    val currentPic = pictures.getOrNull(pagerState.currentPage) ?: pictures[startIndex]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val pic = pictures[page]
                FullScreenImagePage(
                    pic = pic,
                    downloadRefreshTrigger = downloadRefreshTrigger,
                    onDownloadPicture = onDownloadPicture,
                    onDismiss = onDismiss,
                    onDownloadSuccess = { downloadRefreshTrigger++ }
                )
            }

            // Top Bar with Page Counter & Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${pictures.size}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onManagePictureMaterials != null) {
                        IconButton(
                            onClick = { onManagePictureMaterials(currentPic) },
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .background(
                                    Color.Black.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                        ) {
                            Icon(
                                Icons.Default.Sell,
                                contentDescription = "Attach Material",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(
                        onClick = { onDelete(currentPic) },
                        modifier = Modifier
                            .background(
                                Color.Black.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp)
                            )
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringResource(R.string.delete_picture),
                            tint = Color.Red
                        )
                    }
                }
            }

            if (attachedMaterialsForPicture != null) {
                val currentMaterials = attachedMaterialsForPicture(currentPic)
                if (currentMaterials.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 24.dp, start = 16.dp, end = 16.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.7f)
                    ) {
                        FlowRow(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            currentMaterials.forEach { mat ->
                                AssistChip(
                                    onClick = { onManagePictureMaterials?.invoke(currentPic) },
                                    label = { Text(mat.mName) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullScreenImagePage(
    pic: PictureItem,
    downloadRefreshTrigger: Int,
    onDownloadPicture: (suspend (PictureItem) -> Unit)?,
    onDismiss: () -> Unit,
    onDownloadSuccess: () -> Unit
) {
    val context = LocalContext.current
    var retryTrigger by remember { mutableIntStateOf(0) }

    val imageFile = remember(pic.pictureId, downloadRefreshTrigger, retryTrigger) {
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

    if (imageFile != null) {
        ZoomableImage(
            model = imageFile,
            contentDescription = null,
            onDismiss = onDismiss
        )
    } else if (!pic.driveFileId.isNullOrBlank() && onDownloadPicture != null) {
        var isDownloading by remember(pic.pictureId, retryTrigger) { mutableStateOf(true) }
        var isError by remember(pic.pictureId, retryTrigger) { mutableStateOf(false) }

        LaunchedEffect(pic.pictureId, retryTrigger) {
            isDownloading = true
            isError = false
            val downloaded = withTimeoutOrNull(20_000L) {
                try {
                    onDownloadPicture(pic)
                    true
                } catch (e: Exception) {
                    Log.e("FullScreenImagePage", "Failed to download image", e)
                    false
                }
            }
            isDownloading = false
            if (downloaded == true) {
                onDownloadSuccess()
            } else {
                isError = true
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (isDownloading) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Downloading picture from Drive...",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else if (isError) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.BrokenImage,
                        contentDescription = "Broken image",
                        tint = Color.Red,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.msg_picture_link_broken),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { retryTrigger++ },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(stringResource(R.string.action_retry))
                    }
                }
            }
        }
    } else {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Default.BrokenImage,
                    contentDescription = "Broken link",
                    tint = Color.Red,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.msg_picture_link_broken),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}