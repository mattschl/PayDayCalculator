package ms.mattschlenkrich.paycalculator.data.model

import ms.mattschlenkrich.paycalculator.data.entity.Material
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrder
import ms.mattschlenkrich.paycalculator.data.entity.WorkOrderHistoryExpense

data class WorkOrderHistoryDetailInfo(
    val woHistoryId: Long,
    val workOrderId: Long,
    val woNumber: String,
    val woAddress: String,
    val workDateId: Long,
    val dateDisplay: String,
    val note: String = "",
    val workSummary: String = ""
)

data class PictureDetail(
    val pictureId: Long,
    val driveFileId: String?,
    val updateTime: String,
    val workOrder: WorkOrder? = null,
    val historyInfo: WorkOrderHistoryDetailInfo? = null,
    val expense: WorkOrderHistoryExpense? = null,
    val materials: List<Material> = emptyList()
)