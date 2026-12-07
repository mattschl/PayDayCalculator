package ms.mattschlenkrich.paycalculator.data.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RewriteQueriesToDropUnusedColumns
import androidx.room.Transaction
import androidx.room.Update
import ms.mattschlenkrich.paycalculator.common.TABLE_PAY_PERIODS
import ms.mattschlenkrich.paycalculator.common.TABLE_WORK_DATES
import ms.mattschlenkrich.paycalculator.common.TABLE_WORK_DATE_EXTRAS
import ms.mattschlenkrich.paycalculator.common.TABLE_WORK_PAY_PERIOD_EXTRAS
import ms.mattschlenkrich.paycalculator.data.entity.PayPeriods
import ms.mattschlenkrich.paycalculator.data.entity.WorkDateExtras
import ms.mattschlenkrich.paycalculator.data.entity.WorkDates
import ms.mattschlenkrich.paycalculator.data.entity.WorkPayPeriodExtras
import ms.mattschlenkrich.paycalculator.data.model.WorkDateExtraAndTypeAndDef

@Dao
interface PayDayDao {
    @Query(
        "SELECT DISTINCT p.* FROM $TABLE_PAY_PERIODS p " +
                "WHERE p.ppEmployerId = :employerId " +
                "AND p.ppIsDeleted = 0 " +
                "AND (" +
                "   EXISTS (SELECT 1 FROM $TABLE_WORK_DATES w WHERE w.wdEmployerId = p.ppEmployerId AND w.wdCutoffDate = p.ppCutoffDate AND w.wdIsDeleted = 0) " +
                "   OR EXISTS (SELECT 1 FROM $TABLE_WORK_PAY_PERIOD_EXTRAS e WHERE e.ppePayPeriodId = p.payPeriodId AND e.ppeIsDeleted = 0) " +
                "   OR p.ppGrossPay > 0 " +
                "   OR p.ppNetPay > 0" +
                ") " +
                "ORDER BY p.ppCutoffDate DESC " +
                "LIMIT :limit"
    )
    fun getCutOffDates(employerId: Long, limit: Int): LiveData<List<PayPeriods>>

    @Query(
        "SELECT DISTINCT p.* FROM $TABLE_PAY_PERIODS p " +
                "WHERE p.ppEmployerId = :employerId " +
                "AND p.ppIsDeleted = 0 " +
                "AND (" +
                "   EXISTS (SELECT 1 FROM $TABLE_WORK_DATES w WHERE w.wdEmployerId = p.ppEmployerId AND w.wdCutoffDate = p.ppCutoffDate AND w.wdIsDeleted = 0) " +
                "   OR EXISTS (SELECT 1 FROM $TABLE_WORK_PAY_PERIOD_EXTRAS e WHERE e.ppePayPeriodId = p.payPeriodId AND e.ppeIsDeleted = 0) " +
                "   OR p.ppGrossPay > 0 " +
                "   OR p.ppNetPay > 0" +
                ") " +
                "ORDER BY p.ppCutoffDate DESC " +
                "LIMIT :limit"
    )
    suspend fun getCutOffDatesSync(employerId: Long, limit: Int): List<PayPeriods>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayPeriod(payPeriod: PayPeriods)

    @Update
    suspend fun updatePayPeriod(payPeriod: PayPeriods)

    @Query(
        "UPDATE payPeriods " +
                "SET ppGrossPay = :grossPay, " +
                "ppNetPay = :netPay, " +
                "ppUpdateTime = :updateTime " +
                "WHERE payPeriodId = :payPeriodId"
    )
    suspend fun updatePayPeriodTotals(
        payPeriodId: Long,
        grossPay: Double,
        netPay: Double,
        updateTime: String
    )

    @Query(
        "SELECT * FROM payPeriods " +
                "WHERE ppCutoffDate = :cutOff " +
                "AND ppEmployerId = :employerId"
    )
    suspend fun getPayPeriodAnySync(cutOff: String, employerId: Long): PayPeriods?

    @Query(
        "SELECT * FROM payPeriods " +
                "WHERE ppCutoffDate = :cutOff " +
                "AND ppEmployerId = :employerId " +
                "AND ppIsDeleted = 0"
    )
    fun getPayPeriod(cutOff: String, employerId: Long): LiveData<PayPeriods>

    @Query(
        "SELECT * FROM payPeriods " +
                "WHERE ppCutoffDate = :cutOff " +
                "AND ppEmployerId = :employerId " +
                "AND ppIsDeleted = 0"
    )
    suspend fun getPayPeriodSync(cutOff: String, employerId: Long): PayPeriods?

    @Query(
        "SELECT * FROM $TABLE_WORK_DATES " +
                "WHERE workDateId = :workDateId " +
                "AND wdIsDeleted = 0"
    )
    suspend fun getWorkDateSync(workDateId: Long): WorkDates?

    @Query(
        "SELECT * FROM $TABLE_WORK_DATES " +
                "WHERE wdEmployerId = :employerId " +
                "AND wdCutoffDate = :cutOff " +
                "AND wdIsDeleted = 0 " +
                "ORDER BY wdDate"
    )
    fun getWorkDateList(employerId: Long, cutOff: String): LiveData<List<WorkDates>>

    @Query(
        "SELECT * FROM workDates " +
                "WHERE wdEmployerId = :employerId " +
                "AND wdDate <= :lastDate " +
                "AND wdDate >= :firstDate " +
                "AND wdIsDeleted = 0 " +
                "ORDER BY wdDate"
    )
    fun getWorkDatesByDateRange(employerId: Long, firstDate: String, lastDate: String):
            List<WorkDates>

    @Query(
        "SELECT * FROM $TABLE_WORK_DATES " +
                "WHERE wdEmployerId = :employerId " +
                "AND wdDate = :date " +
                "AND wdCutoffDate = :cutOff"
    )
    suspend fun getWorkDateSync(employerId: Long, date: String, cutOff: String): WorkDates?

    @Query(
        "SELECT * FROM $TABLE_WORK_DATES " +
                "WHERE wdEmployerId = :employerId " +
                "AND wdCutoffDate = :cutOff " +
                "ORDER BY wdDate"
    )
    fun getWorkDateListUsed(employerId: Long, cutOff: String): LiveData<List<WorkDates>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWorkDate(workDate: WorkDates)

    @Update
    suspend fun updateWorkDate(workDate: WorkDates)

    @Query(
        "UPDATE workDates " +
                "SET wdPayPeriodId = :payPeriodId, " +
                "wdEmployerId = :employerId, " +
                "wdCutoffDate = :cutOffDate, " +
                "wdDate = :date, " +
                "wdRegHours = :regHours," +
                "wdOtHours = :otHours," +
                "wdDblOtHours = :dblOtHours, " +
                "wdStatHours = :statHours, " +
                "wdIsDeleted = :isDeleted, " +
                "wdUpdateTime = :updateTime " +
                "WHERE workDateId = :id"
    )
    suspend fun updateWorkDates(
        id: Long,
        payPeriodId: Long,
        employerId: Long,
        cutOffDate: String,
        date: String,
        regHours: Double,
        otHours: Double,
        dblOtHours: Double,
        statHours: Double,
        isDeleted: Boolean,
        updateTime: String
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkDateExtra(workDateExtra: WorkDateExtras)

    @Update
    suspend fun updateWorkDateExtra(workDateExtra: WorkDateExtras)

    @Query(
        "SELECT * FROM $TABLE_WORK_DATE_EXTRAS " +
                "WHERE workDateExtraId = :id"
    )
    suspend fun getWorkDateExtraSync(id: Long): WorkDateExtras?

    @Query(
        "SELECT * FROM $TABLE_WORK_DATE_EXTRAS " +
                "WHERE wdeWorkDateId = :workDateId " +
                "ORDER BY wdeName"
    )
    fun getWorkDateExtras(workDateId: Long): LiveData<List<WorkDateExtras>>

    @Query(
        "Update $TABLE_WORK_DATE_EXTRAS " +
                "SET wdeIsDeleted = 1, " +
                "wdeUpdateTime = :updateTime " +
                "WHERE wdeWorkDateId = :workDateId " +
                "AND wdeName = :extraName"
    )
    suspend fun deleteWorkDateExtra(
        extraName: String, workDateId: Long, updateTime: String
    )

    @Query(
        "UPDATE $TABLE_WORK_DATE_EXTRAS " +
                "SET wdeIsDeleted = 1, " +
                "wdeUpdateTime = :updateTime " +
                "WHERE wdeWorkDateId = :workDateId"
    )
    suspend fun removeAllWorkDateExtras(workDateId: Long, updateTime: String)

    @Query(
        "UPDATE $TABLE_WORK_DATES " +
                "SET wdIsDeleted = 1, " +
                "wdUpdateTime = :updateTime " +
                "WHERE workDateId = :workDateId"
    )
    suspend fun deleteWorkDate(workDateId: Long, updateTime: String)

    @RewriteQueriesToDropUnusedColumns
    @Transaction
    @Query(
        "SELECT DISTINCT workDateExtras.*, types.*, defs.* " +
                "FROM workDateExtras " +
                "INNER JOIN workDates ON wdeWorkDateId = workDateId " +
                "LEFT JOIN workExtraTypes as types ON workExtraTypeId = wdeExtraTypeId " +
                "LEFT JOIN workTaxRules as defs ON wdeExtraTypeId = wtType " +
                "WHERE wdCutoffDate = :cutOff " +
                "AND wdEmployerId = :employerId " +
                "AND wdIsDeleted = 0 " +
                "ORDER BY wdeName "
    )
    fun getWorkDateExtrasPerPay(employerId: Long, cutOff: String)
            : LiveData<List<WorkDateExtraAndTypeAndDef>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayPeriodExtra(payPeriodExtra: WorkPayPeriodExtras)

    @Update
    suspend fun updatePayPeriodExtra(payPeriodExtra: WorkPayPeriodExtras)

    @Query(
        "SELECT * FROM workPayPeriodExtras " +
                "WHERE workPayPeriodExtraId = :id"
    )
    suspend fun getWorkPayPeriodExtraSync(id: Long): WorkPayPeriodExtras?

    @Query(
        "SELECT * FROM workPayPeriodExtras " +
                "WHERE ppePayPeriodId = :payPeriodId " +
                "AND ppeAttachTo = 3 " +
                "ORDER BY ppeName"
    )
    fun getPayPeriodExtras(payPeriodId: Long): LiveData<List<WorkPayPeriodExtras>>

    @Query(
        "SELECT * FROM workDates " +
                "WHERE wdEmployerId = :employerId " +
                "AND wdDate = :date " +
                "AND wdCutoffDate = :cutOff"
    )
    suspend fun getWorkDateAnySync(employerId: Long, date: String, cutOff: String): WorkDates?

    @Query(
        "SELECT * FROM workDates " +
                "WHERE workDateId = :workDateId"
    )
    suspend fun getWorkDateByIdAnySync(workDateId: Long): WorkDates?
}