package ms.mattschlenkrich.paycalculator.data

import android.content.Context
import android.util.Log
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import ms.mattschlenkrich.paycalculator.common.PAY_DB_NAME
import ms.mattschlenkrich.paycalculator.common.PAY_DB_VERSION
import ms.mattschlenkrich.paycalculator.data.dao.AreaDao
import ms.mattschlenkrich.paycalculator.data.dao.EmployerDao
import ms.mattschlenkrich.paycalculator.data.dao.JobSpecDao
import ms.mattschlenkrich.paycalculator.data.dao.MaterialCostHistoryDao
import ms.mattschlenkrich.paycalculator.data.dao.MaterialDao
import ms.mattschlenkrich.paycalculator.data.dao.PayCalculationsDao
import ms.mattschlenkrich.paycalculator.data.dao.PayDayDao
import ms.mattschlenkrich.paycalculator.data.dao.PayDetailDao
import ms.mattschlenkrich.paycalculator.data.dao.SyncHistoryDao
import ms.mattschlenkrich.paycalculator.data.dao.WorkExtraDao
import ms.mattschlenkrich.paycalculator.data.dao.WorkOrderDao
import ms.mattschlenkrich.paycalculator.data.dao.WorkOrderPictureDao
import ms.mattschlenkrich.paycalculator.data.dao.WorkOrderTimeDao
import ms.mattschlenkrich.paycalculator.data.dao.WorkPerformedDao
import ms.mattschlenkrich.paycalculator.data.dao.WorkTaxDao
import ms.mattschlenkrich.paycalculator.data.dao.WorkTimeDao
import ms.mattschlenkrich.paycalculator.data.entity.Areas
import ms.mattschlenkrich.paycalculator.data.entity.EmployerPayRates
import ms.mattschlenkrich.paycalculator.data.entity.EmployerTaxTypes
import ms.mattschlenkrich.paycalculator.data.entity.Employers
import ms.mattschlenkrich.paycalculator.data.entity.ExpensePictures
import ms.mattschlenkrich.paycalculator.data.entity.JobSpec
import ms.mattschlenkrich.paycalculator.data.entity.JobSpecMerged
import ms.mattschlenkrich.paycalculator.data.entity.Material
import ms.mattschlenkrich.paycalculator.data.entity.MaterialCostHistory
import ms.mattschlenkrich.paycalculator.data.entity.MaterialMerged
import ms.mattschlenkrich.paycalculator.data.entity.MaterialPictureJunction
import ms.mattschlenkrich.paycalculator.data.entity.PayPeriods
import ms.mattschlenkrich.paycalculator.data.entity.SyncHistory
import ms.mattschlenkrich.paycalculator.data.entity.TaxEffectiveDates
import ms.mattschlenkrich.paycalculator.data.entity.TaxTypes
import ms.mattschlenkrich.paycalculator.data.entity.WorkDateExtras
import ms.mattschlenkrich.paycalculator.data.entity.WorkDates
import ms.mattschlenkrich.paycalculator.data.entity.WorkExtraTypes
import ms.mattschlenkrich.paycalculator.data.entity.WorkExtrasDefinitions
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrder
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistory
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryExpense
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryMaterial
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryPictures
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryTimeWorked
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryWorkPerformed
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderJobSpec
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderPictures
import ms.mattschlenkrich.paycalculator.data.entity.WorkPayPeriodExtras
import ms.mattschlenkrich.paycalculator.data.entity.WorkPerformed
import ms.mattschlenkrich.paycalculator.data.entity.WorkPerformedMerged
import ms.mattschlenkrich.paycalculator.data.entity.WorkTaxRules
import ms.mattschlenkrich.paycalculator.data.model.ExtraDefinitionAndType
import java.io.File

@Database(
    entities = [
        Employers::class,
        EmployerTaxTypes::class,
        EmployerPayRates::class,
        WorkDateExtras::class,
        WorkPayPeriodExtras::class,
        WorkExtraTypes::class,
        WorkDates::class,
        WorkExtrasDefinitions::class,
        WorkTaxRules::class,
        TaxTypes::class,
        TaxEffectiveDates::class,
        WorkOrder::class,
        PayPeriods::class,
        WorkOrderHistory::class,
        WorkPerformed::class,
        JobSpec::class,
        WorkOrderHistoryWorkPerformed::class,
        WorkOrderJobSpec::class,
        Material::class,
        WorkOrderHistoryMaterial::class,
        Areas::class,
        JobSpecMerged::class,
        MaterialMerged::class,
        WorkPerformedMerged::class,
        WorkOrderHistoryTimeWorked::class,
        SyncHistory::class,
        WorkOrderHistoryExpense::class,
        WorkOrderPictures::class,
        WorkOrderHistoryPictures::class,
        ExpensePictures::class,
        MaterialCostHistory::class,
        MaterialPictureJunction::class,
    ],
    views = [ExtraDefinitionAndType::class],
    autoMigrations = [
        AutoMigration(from = 26, to = 27),
        AutoMigration(from = 27, to = 28)
    ],
    version = PAY_DB_VERSION,
)
abstract class PayDatabase : RoomDatabase() {

    abstract fun getEmployerDao(): EmployerDao
    abstract fun getWorkTaxDao(): WorkTaxDao
    abstract fun getWorkExtraDao(): WorkExtraDao
    abstract fun getPayDayDao(): PayDayDao
    abstract fun getWorkOrderDao(): WorkOrderDao
    abstract fun getPayDetailDao(): PayDetailDao
    abstract fun getPayCalculationsDao(): PayCalculationsDao
    abstract fun getWorkTimeDao(): WorkTimeDao
    abstract fun getSyncHistoryDao(): SyncHistoryDao
    abstract fun getJobSpecDao(): JobSpecDao
    abstract fun getMaterialDao(): MaterialDao
    abstract fun getWorkPerformedDao(): WorkPerformedDao
    abstract fun getAreaDao(): AreaDao
    abstract fun getWorkOrderTimeDao(): WorkOrderTimeDao
    abstract fun getWorkOrderPictureDao(): WorkOrderPictureDao
    abstract fun getMaterialCostHistoryDao(): MaterialCostHistoryDao

    companion object {
        @Volatile
        private var instance: PayDatabase? = null
        private val LOCK = Any()

        operator fun invoke(context: Context) =
            instance ?: synchronized(LOCK) {
                instance ?: createDatabase(context).also {
                    instance = it
                }
            }

        fun resetInstance() {
            synchronized(LOCK) {
                instance?.close()
                instance = null
            }
        }

        fun closeDatabase() {
            resetInstance()
        }

        fun checkpoint(context: Context) {
            synchronized(LOCK) {
                try {
                    val db = instance ?: invoke(context)
                    val sdb = db.openHelper.writableDatabase
                    sdb.query("PRAGMA wal_checkpoint(TRUNCATE)").use { cursor ->
                        if (cursor.moveToFirst()) {
                            Log.d(
                                "PayDatabase",
                                "wal_checkpoint result: busy=${cursor.getInt(0)}, log=${
                                    cursor.getInt(1)
                                }, checkpointed=${cursor.getInt(2)}"
                            )
                        }
                    }
                } catch (e: Exception) {
                    Log.e("PayDatabase", "Checkpoint error", e)
                }
            }
        }

        fun exportDatabase(context: Context, targetFile: File): Boolean {
            synchronized(LOCK) {
                try {
                    if (targetFile.exists()) targetFile.delete()
                    val db = instance ?: invoke(context)
                    val sdb = db.openHelper.writableDatabase

                    // Try VACUUM INTO first (SQLite 3.27+ / Android API 30+)
                    try {
                        sdb.execSQL("VACUUM INTO '${targetFile.absolutePath}'")
                        if ((targetFile.exists()) && (targetFile.length() > 0)) {
                            Log.d(
                                "PayDatabase",
                                "VACUUM INTO export succeeded: ${targetFile.length()} bytes"
                            )
                            return true
                        }
                    } catch (e: Exception) {
                        Log.w(
                            "PayDatabase",
                            "VACUUM INTO failed, falling back to wal_checkpoint + copy",
                            e
                        )
                    }

                    // Fallback: Force checkpoint then copy base file
                    sdb.query("PRAGMA wal_checkpoint(TRUNCATE)").use { cursor ->
                        if (cursor.moveToFirst()) {
                            Log.d(
                                "PayDatabase",
                                "wal_checkpoint fallback result: busy=${cursor.getInt(0)}"
                            )
                        }
                    }

                    val sourceFile = context.getDatabasePath(PAY_DB_NAME)
                    sourceFile.inputStream().use { input ->
                        targetFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    return ((targetFile.exists()) && (targetFile.length() > 0))
                } catch (e: Exception) {
                    Log.e("PayDatabase", "Export database failed", e)
                    return false
                }
            }
        }

        val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `materialCostHistory` (" +
                            "`materialExpenseHistoryId` INTEGER NOT NULL, " +
                            "`mehMaterialId` INTEGER NOT NULL, " +
                            "`mehRawCost` REAL NOT NULL, " +
                            "`mehPurchaseDate` TEXT NOT NULL, " +
                            "`mehIsDeleted` INTEGER NOT NULL, " +
                            "`mehUpdateTime` TEXT NOT NULL, " +
                            "PRIMARY KEY(`materialExpenseHistoryId`), " +
                            "FOREIGN KEY(`mehMaterialId`) REFERENCES `materials`(`materialId`) ON UPDATE NO ACTION ON DELETE NO ACTION" +
                            ")"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_materialCostHistory_mehMaterialId` " +
                            "ON `materialCostHistory` (`mehMaterialId`)"
                )
            }
        }

        val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `payPeriods` ADD COLUMN `ppGrossPay` REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE `payPeriods` ADD COLUMN `ppNetPay` REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `materialPictures` (" +
                            "`mpPictureId` INTEGER NOT NULL, " +
                            "`mpDriveFileId` TEXT, " +
                            "`mpIsDeleted` INTEGER NOT NULL DEFAULT 0, " +
                            "`mpUploadTime` TEXT, " +
                            "`mpUpdateTime` TEXT NOT NULL, " +
                            "PRIMARY KEY(`mpPictureId`)" +
                            ")"
                )
            }
        }

        val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL(
                        "INSERT OR IGNORE INTO `expensePictures` (`epPictureId`, `epExpenseId`, `epDriveFileId`, `epIsDeleted`, `epUploadTime`, `epUpdateTime`) " +
                                "SELECT `mpPictureId`, 0, `mpDriveFileId`, `mpIsDeleted`, `mpUploadTime`, `mpUpdateTime` FROM `materialPictures`"
                    )
                } catch (e: Exception) {
                    Log.w("PayDatabase", "Migration 27_28: materialPictures copy skipped", e)
                }
                db.execSQL("DROP TABLE IF EXISTS `materialPictures`")

                try {
                    db.execSQL("ALTER TABLE `materialPictureJunction` RENAME TO `materialPictureJunction_old`")
                } catch (e: Exception) {
                    Log.w(
                        "PayDatabase",
                        "Migration 27_28: materialPictureJunction rename skipped",
                        e
                    )
                }

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `materialPictureJunction` (" +
                            "`mpjMaterialId` INTEGER NOT NULL, " +
                            "`mpjPictureId` INTEGER NOT NULL, " +
                            "`mpjIsDeleted` INTEGER NOT NULL DEFAULT 0, " +
                            "`mpjUpdateTime` TEXT NOT NULL, " +
                            "PRIMARY KEY(`mpjMaterialId`, `mpjPictureId`), " +
                            "FOREIGN KEY(`mpjMaterialId`) REFERENCES `materials`(`materialId`) ON UPDATE NO ACTION ON DELETE NO ACTION, " +
                            "FOREIGN KEY(`mpjPictureId`) REFERENCES `expensePictures`(`epPictureId`) ON UPDATE NO ACTION ON DELETE NO ACTION" +
                            ")"
                )

                try {
                    db.execSQL(
                        "INSERT OR IGNORE INTO `materialPictureJunction` SELECT * FROM `materialPictureJunction_old`"
                    )
                    db.execSQL("DROP TABLE IF EXISTS `materialPictureJunction_old`")
                } catch (e: Exception) {
                    Log.w("PayDatabase", "Migration 27_28: materialPictureJunction copy skipped", e)
                }

                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_materialPictureJunction_mpjMaterialId` " +
                            "ON `materialPictureJunction` (`mpjMaterialId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_materialPictureJunction_mpjPictureId` " +
                            "ON `materialPictureJunction` (`mpjPictureId`)"
                )
            }
        }

        private fun createDatabase(context: Context): PayDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                PayDatabase::class.java,
                PAY_DB_NAME
            )
                .addMigrations(MIGRATION_24_25, MIGRATION_25_26, MIGRATION_26_27, MIGRATION_27_28)
                .createFromAsset(PAY_DB_NAME)
                .fallbackToDestructiveMigrationOnDowngrade(true)
                .build()
        }
    }
}