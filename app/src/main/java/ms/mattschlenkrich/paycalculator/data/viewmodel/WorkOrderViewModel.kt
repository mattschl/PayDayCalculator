package ms.mattschlenkrich.paycalculator.data.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ms.mattschlenkrich.paycalculator.common.DateFunctions
import ms.mattschlenkrich.paycalculator.common.worker.PictureUploadWorker
import ms.mattschlenkrich.paycalculator.data.PayDatabase
import ms.mattschlenkrich.paycalculator.data.entity.ExpensePictures
import ms.mattschlenkrich.paycalculator.data.entity.MaterialPictureJunction
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrder
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistory
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryExpense
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryPictures
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryTimeWorked
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderPictures
import ms.mattschlenkrich.paycalculator.data.model.PictureDetail
import ms.mattschlenkrich.paycalculator.data.model.WorkOrderHistoryDetailInfo
import ms.mattschlenkrich.paycalculator.data.repository.WorkOrderRepository
import ms.mattschlenkrich.paycalculator.ui.sync.DriveServiceHelper
import java.io.File
import java.io.FileOutputStream

class WorkOrderViewModel(
    app: Application,
    private val workOrderRepository: WorkOrderRepository,
) : AndroidViewModel(app) {

    suspend fun insertWorkOrder(workOrder: WorkOrder) =
        workOrderRepository.insertWorkOrder(workOrder)

    suspend fun updateWorkOrder(workOrder: WorkOrder) =
        workOrderRepository.updateWorkOrder(
            workOrder.workOrderId,
            workOrder.woNumber,
            workOrder.woEmployerId,
            workOrder.woAddress,
            workOrder.woDescription,
            workOrder.woDeleted,
            workOrder.woUpdateTime,
        )

    fun getWorkOrder(workOrderId: Long) = workOrderRepository.getWorkOrder(workOrderId)

    suspend fun findWorkOrder(workOrderNum: String, employerId: Long) =
        workOrderRepository.findWorkOrder(workOrderNum, employerId)

    fun getWorkOrdersByEmployerId(employerId: Long) =
        workOrderRepository.getWorkOrdersByEmployerId(employerId)

    fun searchWorkOrders(employerId: Long, query: String) =
        workOrderRepository.searchWorkOrders(employerId, query)

    fun getUniqueAddresses(employerId: Long) =
        workOrderRepository.getUniqueAddresses(employerId)

    suspend fun insertWorkOrderHistory(history: WorkOrderHistory) =
        workOrderRepository.insertWorkOrderHistory(history)

    suspend fun updateWorkOrderHistory(history: WorkOrderHistory) =
        workOrderRepository.updateWorkOrderHistory(history)

    suspend fun getWorkOrderHistory(workOrderId: Long, workDateId: Long) =
        workOrderRepository.getWorkOrderHistory(workOrderId, workDateId)

    suspend fun deleteWorkOrderHistory(historyId: Long) =
        workOrderRepository.deleteWorkOrderHistory(
            historyId,
            DateFunctions().getCurrentUTCTimeAsString()
        )

    fun getWorkOrderHistoriesByDate(workDateId: Long) =
        workOrderRepository.getWorkOrderHistoriesByDate(workDateId)

    fun getWorkOrderHistory(historyId: Long) =
        workOrderRepository.getWorkOrderHistory(historyId)

    suspend fun getWorkOrderHistoryByIdAnySync(historyId: Long) =
        workOrderRepository.getWorkOrderHistoryByIdAnySync(historyId)

    fun getWorkOrderHistoryCombined(historyId: Long) =
        workOrderRepository.getWorkOrderHistoryCombined(historyId)

    fun getWorkOrderSummary(workOrderId: Long) =
        workOrderRepository.getWorkOrderSummary(workOrderId)

    fun getWorkOrderMaterialsSummary(workOrderId: Long) =
        workOrderRepository.getWorkOrderMaterialsSummary(workOrderId)

    fun getWorkOrderWorkPerformedSummary(workOrderId: Long) =
        workOrderRepository.getWorkOrderWorkPerformedSummary(workOrderId)

    fun getWorkOrderJobSpecsSummary(workOrderId: Long) =
        workOrderRepository.getWorkOrderJobSpecsSummary(workOrderId)

    fun getWorkOrderExpensesSummary(workOrderId: Long) =
        workOrderRepository.getWorkOrderExpensesSummary(workOrderId)

    fun getWorkOrderExpensesAll(workOrderId: Long) =
        workOrderRepository.getWorkOrderExpensesAll(workOrderId)

    fun getExpenseSuppliers() =
        workOrderRepository.getExpenseSuppliers()

    suspend fun insertWorkOrderHistoryTimeWorked(timeWorked: WorkOrderHistoryTimeWorked) =
        workOrderRepository.insertTimeWorked(timeWorked)

    suspend fun updateWorkOrderHistoryTimeWorked(timeWorked: WorkOrderHistoryTimeWorked) =
        workOrderRepository.updateTimeWorked(timeWorked)

    fun getWorkOrderHistoryTimesByHistory(historyId: Long) =
        workOrderRepository.getTimeWorkedForWorkOrderHistory(historyId)

    suspend fun deleteTimeWorked(timeWorkedId: Long, updateTime: String) =
        workOrderRepository.deleteTimeWorked(timeWorkedId, updateTime)

    fun getTimeWorkedPerDay(workDateId: Long) =
        workOrderRepository.getTimeWorkedPerDay(workDateId)

    fun getTimeWorkedForWorkOrderHistory(historyId: Long) =
        workOrderRepository.getTimeWorkedForWorkOrderHistory(historyId)

    fun getWorkOrderHistoriesByWorkOrder(workOrderId: Long) =
        workOrderRepository.getWorkOrderHistoriesByWorkOrder(workOrderId)

    suspend fun deleteWorkDate(workDateId: Long) =
        workOrderRepository.deleteWorkDate(
            workDateId,
            DateFunctions().getCurrentUTCTimeAsString()
        )

    suspend fun insertWorkOrderHistoryExpense(expense: WorkOrderHistoryExpense) =
        workOrderRepository.insertWorkOrderHistoryExpense(expense)

    suspend fun updateWorkOrderHistoryExpense(expense: WorkOrderHistoryExpense) =
        workOrderRepository.updateWorkOrderHistoryExpense(expense)

    suspend fun deleteWorkOrderHistoryExpense(expenseId: Long, updateTime: String) =
        workOrderRepository.deleteWorkOrderHistoryExpense(expenseId, updateTime)

    suspend fun getWorkOrderHistoryExpenseSync(id: Long) =
        workOrderRepository.getWorkOrderHistoryExpenseSync(id)

    fun getExpensesByHistory(historyId: Long) =
        workOrderRepository.getExpensesByHistory(historyId)

    fun getPicturesByWorkOrderId(workOrderId: Long) =
        workOrderRepository.getPicturesByWorkOrderId(workOrderId)

    fun getPicturesByHistoryId(historyId: Long) =
        workOrderRepository.getPicturesByHistoryId(historyId)

    fun getPicturesByExpenseId(expenseId: Long) =
        workOrderRepository.getPicturesByExpenseId(expenseId)

    suspend fun insertWorkOrderPicture(picture: WorkOrderPictures) =
        workOrderRepository.insertWorkOrderPicture(picture)

    suspend fun deleteWorkOrderPictureById(pictureId: Long, updateTime: String) =
        workOrderRepository.deleteWorkOrderPictureById(pictureId, updateTime)

    suspend fun insertHistoryPicture(picture: WorkOrderHistoryPictures) =
        workOrderRepository.insertHistoryPicture(picture)

    suspend fun deleteHistoryPictureById(pictureId: Long, updateTime: String) =
        workOrderRepository.deleteHistoryPictureById(pictureId, updateTime)

    suspend fun insertExpensePicture(picture: ExpensePictures) =
        workOrderRepository.insertExpensePicture(picture)

    suspend fun deleteExpensePictureById(pictureId: Long, updateTime: String) =
        workOrderRepository.deleteExpensePictureById(pictureId, updateTime)

    suspend fun insertMaterialPictureJunction(junction: MaterialPictureJunction) =
        workOrderRepository.insertMaterialPictureJunction(junction)

    suspend fun deleteMaterialPictureJunction(
        materialId: Long,
        pictureId: Long,
        updateTime: String
    ) =
        workOrderRepository.deleteMaterialPictureJunction(materialId, pictureId, updateTime)

    fun getMaterialsForPicture(pictureId: Long) =
        workOrderRepository.getMaterialsForPicture(pictureId)

    suspend fun getMaterialsForPictureSync(pictureId: Long) =
        workOrderRepository.getMaterialsForPictureSync(pictureId)

    suspend fun downloadPicture(
        driveServiceHelper: DriveServiceHelper,
        pictureId: Long,
        driveFileId: String?,
        cacheDir: File
    ): File? {
        val fileId = driveFileId ?: return null
        val storageDir = File(cacheDir, "pictures").apply { if (!exists()) mkdirs() }
        val targetFile = File(storageDir, "pic_$pictureId.webp")
        if (!targetFile.exists() || targetFile.length() == 0L) {
            try {
                driveServiceHelper.downloadFileById(fileId, targetFile)
            } catch (e: Exception) {
                Log.e("WorkOrderViewModel", "Failed to download picture", e)
                return null
            }
        }

        generateThumbnailBackground(cacheDir, pictureId)
        return targetFile
    }

    suspend fun generateThumbnailBackground(cacheDir: File, pictureId: Long) =
        withContext(Dispatchers.IO) {
            try {
                val storageDir = File(cacheDir, "pictures")
                val fullFile = File(storageDir, "pic_$pictureId.webp")
                if (!fullFile.exists() || fullFile.length() == 0L) return@withContext

                val thumbFile = File(storageDir, "thumb_$pictureId.webp")
                if (thumbFile.exists() && thumbFile.length() > 0L) return@withContext

                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(fullFile.absolutePath, options)

                var sampleSize = 1
                while (options.outWidth / sampleSize > 200 || options.outHeight / sampleSize > 200) {
                    sampleSize *= 2
                }

                val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bitmap = BitmapFactory.decodeFile(fullFile.absolutePath, decodeOptions)
                    ?: return@withContext
                FileOutputStream(thumbFile).use { out ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 75, out)
                    } else {
                        @Suppress("DEPRECATION")
                        bitmap.compress(Bitmap.CompressFormat.WEBP, 75, out)
                    }
                }
                bitmap.recycle()
            } catch (e: Exception) {
                Log.e("WorkOrderViewModel", "Failed to create thumbnail", e)
        }
    }

    fun clearPictureCache(cacheDir: File) {
        try {
            val storageDir = File(cacheDir, "pictures")
            if (storageDir.exists()) {
                storageDir.listFiles()?.forEach { file ->
                    if (file.isFile) file.delete()
                }
            }
        } catch (e: Exception) {
            Log.e("WorkOrderViewModel", "Failed to clear picture cache", e)
        }
    }

    fun schedulePictureUpload() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val uploadRequest = OneTimeWorkRequestBuilder<PictureUploadWorker>()
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(getApplication()).enqueue(uploadRequest)
    }

    suspend fun getAllPictureDetailsSync(): List<PictureDetail> = withContext(Dispatchers.IO) {
        val appDb = PayDatabase(getApplication())
        val pictureDao = appDb.getWorkOrderPictureDao()
        val workOrderDao = appDb.getWorkOrderDao()
        val payDayDao = appDb.getPayDayDao()
        val materialDao = appDb.getMaterialDao()
        val df = DateFunctions()

        val wopList = pictureDao.getAllWorkOrderPicturesSync()
        val wohpList = pictureDao.getAllHistoryPicturesSync()
        val epList = pictureDao.getAllExpensePicturesSync()
        val mpjList = pictureDao.getAllMaterialPictureJunctionSync()
        val allMaterials = materialDao.getMaterialsListSync()
        val materialMap = allMaterials.associateBy { it.materialId }

        val pictureMap = mutableMapOf<Long, PictureDetail>()

        wopList.forEach { wop ->
            val wo = workOrderDao.getWorkOrderByIdAnySync(wop.wopWorkOrderId)
            pictureMap[wop.wopPictureId] = PictureDetail(
                pictureId = wop.wopPictureId,
                driveFileId = wop.wopDriveFileId,
                updateTime = wop.wopUpdateTime,
                workOrder = wo
            )
        }

        wohpList.forEach { wohp ->
            val hist = workOrderDao.getWorkOrderHistoryByIdAnySync(wohp.wohpHistoryId)
            val wo = hist?.let { workOrderDao.getWorkOrderByIdAnySync(it.woHistoryWorkOrderId) }
            val wd = hist?.let { payDayDao.getWorkDateSync(it.woHistoryWorkDateId) }
            val wpCombinedList = hist?.let {
                appDb.getWorkPerformedDao().getWorkPerformedByWorkOrderHistorySync(it.woHistoryId)
            } ?: emptyList()

            val workSummaryStr = wpCombinedList.joinToString("; ") { wp ->
                val areaStr =
                    if (wp.area != null && wp.area.areaName.isNotBlank()) " (${wp.area.areaName})" else ""
                val noteStr =
                    if (!wp.workOrderHistoryWorkPerformed.wowpNote.isNullOrBlank()) ": ${wp.workOrderHistoryWorkPerformed.wowpNote}" else ""
                "${wp.workPerformed.wpDescription}$areaStr$noteStr"
            }

            val historyInfo = if (hist != null && wo != null) {
                WorkOrderHistoryDetailInfo(
                    woHistoryId = hist.woHistoryId,
                    workOrderId = wo.workOrderId,
                    woNumber = wo.woNumber,
                    woAddress = wo.woAddress.ifBlank { wo.woDescription },
                    workDateId = hist.woHistoryWorkDateId,
                    dateDisplay = wd?.let { df.getDisplayDateWithYear(it.wdDate) }
                        ?: "Date #${hist.woHistoryWorkDateId}",
                    note = hist.woHistoryNote ?: "",
                    workSummary = workSummaryStr
                )
            } else null

            val existing = pictureMap[wohp.wohpPictureId]
            if (existing != null) {
                pictureMap[wohp.wohpPictureId] = existing.copy(historyInfo = historyInfo)
            } else {
                pictureMap[wohp.wohpPictureId] = PictureDetail(
                    pictureId = wohp.wohpPictureId,
                    driveFileId = wohp.wohpDriveFileId,
                    updateTime = wohp.wohpUpdateTime,
                    historyInfo = historyInfo
                )
            }
        }

        epList.forEach { ep ->
            val expense = if (ep.epExpenseId != 0L) {
                workOrderDao.getWorkOrderHistoryExpenseSync(ep.epExpenseId)
            } else null

            val existing = pictureMap[ep.epPictureId]
            if (existing != null) {
                pictureMap[ep.epPictureId] = existing.copy(expense = expense)
            } else {
                pictureMap[ep.epPictureId] = PictureDetail(
                    pictureId = ep.epPictureId,
                    driveFileId = ep.epDriveFileId,
                    updateTime = ep.epUpdateTime,
                    expense = expense
                )
            }
        }

        mpjList.forEach { mpj ->
            val material = materialMap[mpj.mpjMaterialId]
            if (material != null) {
                val existing = pictureMap[mpj.mpjPictureId]
                if (existing != null) {
                    val updatedMats = (existing.materials + material).distinctBy { it.materialId }
                    pictureMap[mpj.mpjPictureId] = existing.copy(materials = updatedMats)
                } else {
                    pictureMap[mpj.mpjPictureId] = PictureDetail(
                        pictureId = mpj.mpjPictureId,
                        driveFileId = null,
                        updateTime = mpj.mpjUpdateTime,
                        materials = listOf(material)
                    )
                }
            }
        }

        pictureMap.values.sortedByDescending { it.updateTime }
    }
}