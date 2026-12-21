package ms.mattschlenkrich.paycalculator.data.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import ms.mattschlenkrich.paycalculator.data.entity.ExpensePictures
import ms.mattschlenkrich.paycalculator.data.entity.Material
import ms.mattschlenkrich.paycalculator.data.entity.MaterialPictureJunction
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryPictures
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderPictures
import ms.mattschlenkrich.paycalculator.data.model.PictureItem

@Dao
interface WorkOrderPictureDao {
    // --- WORK ORDER PICTURES ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkOrderPicture(picture: WorkOrderPictures)

    @Update
    suspend fun updateWorkOrderPicture(picture: WorkOrderPictures)

    @Query(
        "SELECT * FROM workOrderPictures " +
                "WHERE wopWorkOrderId = :workOrderId " +
                "AND wopIsDeleted = 0 " +
                "ORDER BY wopUpdateTime DESC",
    )
    fun getPicturesForWorkOrder(workOrderId: Long): LiveData<List<WorkOrderPictures>>

    @Query(
        "SELECT * FROM workOrderPictures " +
                "WHERE wopWorkOrderId = :workOrderId " +
                "AND wopIsDeleted = 0 " +
                "ORDER BY wopUpdateTime DESC",
    )
    suspend fun getPicturesForWorkOrderSync(workOrderId: Long): List<WorkOrderPictures>

    @Query(
        "SELECT * FROM workOrderPictures " +
                "WHERE (wopDriveFileId IS NULL OR wopDriveFileId = '') " +
                "AND wopIsDeleted = 0",
    )
    suspend fun getPendingWorkOrderUploadsSync(): List<WorkOrderPictures>

    @Query(
        "SELECT * FROM workOrderPictures " +
                "WHERE wopPictureId = :pictureId",
    )
    suspend fun getWorkOrderPictureSync(pictureId: Long): WorkOrderPictures?

    @Query(
        "UPDATE workOrderPictures " +
                "SET wopIsDeleted = 1, " +
                "wopUpdateTime = :updateTime " +
                "WHERE wopPictureId = :pictureId",
    )
    suspend fun deleteWorkOrderPictureById(pictureId: Long, updateTime: String)

    @Query("SELECT * FROM workOrderPictures WHERE wopIsDeleted = 0")
    suspend fun getAllWorkOrderPicturesSync(): List<WorkOrderPictures>


    // --- WORK ORDER HISTORY PICTURES ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistoryPicture(picture: WorkOrderHistoryPictures)

    @Update
    suspend fun updateHistoryPicture(picture: WorkOrderHistoryPictures)

    @Query(
        "SELECT * FROM workOrderHistoryPictures " +
                "WHERE wohpHistoryId = :historyId " +
                "AND wohpIsDeleted = 0 " +
                "ORDER BY wohpUpdateTime DESC",
    )
    fun getPicturesForHistory(historyId: Long): LiveData<List<WorkOrderHistoryPictures>>

    @Query(
        "SELECT * FROM workOrderHistoryPictures " +
                "WHERE wohpHistoryId = :historyId " +
                "AND wohpIsDeleted = 0 " +
                "ORDER BY wohpUpdateTime DESC",
    )
    suspend fun getPicturesForHistorySync(historyId: Long): List<WorkOrderHistoryPictures>

    @Query(
        "SELECT * FROM workOrderHistoryPictures " +
                "WHERE (wohpDriveFileId IS NULL OR wohpDriveFileId = '') " +
                "AND wohpIsDeleted = 0",
    )
    suspend fun getPendingHistoryUploadsSync(): List<WorkOrderHistoryPictures>

    @Query(
        "SELECT * FROM workOrderHistoryPictures " +
                "WHERE wohpPictureId = :pictureId",
    )
    suspend fun getHistoryPictureSync(pictureId: Long): WorkOrderHistoryPictures?

    @Query(
        "UPDATE workOrderHistoryPictures " +
                "SET wohpIsDeleted = 1, " +
                "wohpUpdateTime = :updateTime " +
                "WHERE wohpPictureId = :pictureId",
    )
    suspend fun deleteHistoryPictureById(pictureId: Long, updateTime: String)

    @Query("SELECT * FROM workOrderHistoryPictures WHERE wohpIsDeleted = 0")
    suspend fun getAllHistoryPicturesSync(): List<WorkOrderHistoryPictures>


    // --- EXPENSE PICTURES ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpensePicture(picture: ExpensePictures)

    @Update
    suspend fun updateExpensePicture(picture: ExpensePictures)

    @Query(
        "SELECT * FROM expensePictures " +
                "WHERE epExpenseId = :expenseId " +
                "AND epIsDeleted = 0 " +
                "ORDER BY epUpdateTime DESC",
    )
    fun getPicturesForExpense(expenseId: Long): LiveData<List<ExpensePictures>>

    @Query(
        "SELECT * FROM expensePictures " +
                "WHERE epExpenseId = :expenseId " +
                "AND epIsDeleted = 0 " +
                "ORDER BY epUpdateTime DESC",
    )
    suspend fun getPicturesForExpenseSync(expenseId: Long): List<ExpensePictures>

    @Query(
        "SELECT * FROM expensePictures " +
                "WHERE (epDriveFileId IS NULL OR epDriveFileId = '') " +
                "AND epIsDeleted = 0",
    )
    suspend fun getPendingExpenseUploadsSync(): List<ExpensePictures>

    @Query(
        "SELECT * FROM expensePictures " +
                "WHERE epPictureId = :pictureId",
    )
    suspend fun getExpensePictureSync(pictureId: Long): ExpensePictures?

    @Query(
        "UPDATE expensePictures " +
                "SET epIsDeleted = 1, " +
                "epUpdateTime = :updateTime " +
                "WHERE epPictureId = :pictureId",
    )
    suspend fun deleteExpensePictureById(pictureId: Long, updateTime: String)

    @Query("SELECT * FROM expensePictures WHERE epIsDeleted = 0")
    suspend fun getAllExpensePicturesSync(): List<ExpensePictures>


    // --- MATERIAL PICTURE JUNCTION ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaterialPictureJunction(junction: MaterialPictureJunction)

    @Update
    suspend fun updateMaterialPictureJunction(junction: MaterialPictureJunction)

    @Query(
        "SELECT ep.* FROM expensePictures ep " +
                "INNER JOIN materialPictureJunction mpj ON ep.epPictureId = mpj.mpjPictureId " +
                "WHERE mpj.mpjMaterialId = :materialId AND mpj.mpjIsDeleted = 0 AND ep.epIsDeleted = 0 " +
                "ORDER BY ep.epUpdateTime DESC",
    )
    fun getPicturesForMaterial(materialId: Long): LiveData<List<ExpensePictures>>

    @Query(
        "SELECT ep.* FROM expensePictures ep " +
                "INNER JOIN materialPictureJunction mpj ON ep.epPictureId = mpj.mpjPictureId " +
                "WHERE mpj.mpjMaterialId = :materialId AND mpj.mpjIsDeleted = 0 AND ep.epIsDeleted = 0 " +
                "ORDER BY ep.epUpdateTime DESC",
    )
    suspend fun getPicturesForMaterialSync(materialId: Long): List<ExpensePictures>

    @Query(
        "UPDATE materialPictureJunction " +
                "SET mpjIsDeleted = 1, " +
                "mpjUpdateTime = :updateTime " +
                "WHERE mpjMaterialId = :materialId AND mpjPictureId = :pictureId",
    )
    suspend fun deleteMaterialPictureJunction(materialId: Long, pictureId: Long, updateTime: String)

    @Query("SELECT * FROM materialPictureJunction WHERE mpjIsDeleted = 0")
    suspend fun getAllMaterialPictureJunctionSync(): List<MaterialPictureJunction>

    @Query(
        "SELECT * FROM materialPictureJunction " +
                "WHERE mpjMaterialId = :materialId AND mpjPictureId = :pictureId",
    )
    suspend fun getMaterialPictureJunctionSync(
        materialId: Long,
        pictureId: Long,
    ): MaterialPictureJunction?

    @Query(
        "SELECT m.* FROM materials m " +
                "INNER JOIN materialPictureJunction mpj ON m.materialId = mpj.mpjMaterialId " +
                "WHERE mpj.mpjPictureId = :pictureId AND mpj.mpjIsDeleted = 0 AND m.mIsDeleted = 0 " +
                "ORDER BY m.mName ASC",
    )
    fun getMaterialsForPicture(pictureId: Long): LiveData<List<Material>>

    @Query(
        "SELECT m.* FROM materials m " +
                "INNER JOIN materialPictureJunction mpj ON m.materialId = mpj.mpjMaterialId " +
                "WHERE mpj.mpjPictureId = :pictureId AND mpj.mpjIsDeleted = 0 AND m.mIsDeleted = 0 " +
                "ORDER BY m.mName ASC",
    )
    suspend fun getMaterialsForPictureSync(pictureId: Long): List<Material>


    // --- COMBINED PICTURE QUERIES ---
    @Query(
        "SELECT wopPictureId AS pictureId, wopDriveFileId AS driveFileId FROM workOrderPictures " +
                "WHERE wopWorkOrderId = :workOrderId AND wopIsDeleted = 0 " +
                "UNION " +
                "SELECT wohpPictureId AS pictureId, wohpDriveFileId AS driveFileId FROM workOrderHistoryPictures " +
                "WHERE wohpHistoryId IN (SELECT woHistoryId FROM workOrderHistory WHERE woHistoryWorkOrderId = :workOrderId AND woHistoryDeleted = 0) AND wohpIsDeleted = 0 " +
                "UNION " +
                "SELECT epPictureId AS pictureId, epDriveFileId AS driveFileId FROM expensePictures " +
                "WHERE epExpenseId IN (SELECT woHistoryExpenseId FROM workOrderHistoryExpenses WHERE woheHistoryId IN (SELECT woHistoryId FROM workOrderHistory WHERE woHistoryWorkOrderId = :workOrderId AND woHistoryDeleted = 0) AND woheIsDeleted = 0) AND epIsDeleted = 0"
    )
    fun getPicturesByWorkOrderId(workOrderId: Long): LiveData<List<PictureItem>>

    @Query(
        "SELECT wohpPictureId AS pictureId, wohpDriveFileId AS driveFileId FROM workOrderHistoryPictures " +
                "WHERE wohpHistoryId = :historyId AND wohpIsDeleted = 0 " +
                "UNION " +
                "SELECT epPictureId AS pictureId, epDriveFileId AS driveFileId FROM expensePictures " +
                "WHERE epExpenseId IN (SELECT woHistoryExpenseId FROM workOrderHistoryExpenses WHERE woheHistoryId = :historyId AND woheIsDeleted = 0) AND epIsDeleted = 0"
    )
    fun getPicturesByHistoryId(historyId: Long): LiveData<List<PictureItem>>

    @Query(
        "SELECT epPictureId AS pictureId, epDriveFileId AS driveFileId FROM expensePictures " +
                "WHERE epExpenseId = :expenseId AND epIsDeleted = 0"
    )
    fun getPicturesByExpenseId(expenseId: Long): LiveData<List<PictureItem>>

    @Query(
        "SELECT ep.epPictureId AS pictureId, ep.epDriveFileId AS driveFileId FROM expensePictures ep " +
                "INNER JOIN materialPictureJunction mpj ON ep.epPictureId = mpj.mpjPictureId " +
                "WHERE (mpj.mpjMaterialId = :materialId OR mpj.mpjMaterialId IN (" +
                "SELECT mmChildId FROM materialMerged WHERE mmMasterId = :materialId AND mmIsDeleted = 0" +
                ")) AND mpj.mpjIsDeleted = 0 AND ep.epIsDeleted = 0 " +
                "UNION " +
                "SELECT ep.epPictureId AS pictureId, ep.epDriveFileId AS driveFileId FROM expensePictures ep " +
                "WHERE ep.epExpenseId IN (" +
                "SELECT woHistoryExpenseId FROM workOrderHistoryExpenses " +
                "WHERE woheHistoryId IN (" +
                "SELECT wohmHistoryId FROM workOrderHistoryMaterials " +
                "WHERE (wohmMaterialId = :materialId OR wohmMaterialId IN (" +
                "SELECT mmChildId FROM materialMerged WHERE mmMasterId = :materialId AND mmIsDeleted = 0" +
                ")) AND wohmIsDeleted = 0" +
                ") AND woheIsDeleted = 0" +
                ") AND ep.epIsDeleted = 0"
    )
    fun getPicturesByMaterialId(materialId: Long): LiveData<List<PictureItem>>
}