package ms.mattschlenkrich.paycalculator.data.entity

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import kotlinx.parcelize.Parcelize

@Entity(
    tableName = "materialPictureJunction",
    primaryKeys = ["mpjMaterialId", "mpjPictureId"],
    foreignKeys = [
        ForeignKey(
            entity = Material::class,
            parentColumns = ["materialId"],
            childColumns = ["mpjMaterialId"],
            onDelete = ForeignKey.NO_ACTION,
        ),
        ForeignKey(
            entity = ExpensePictures::class,
            parentColumns = ["epPictureId"],
            childColumns = ["mpjPictureId"],
            onDelete = ForeignKey.NO_ACTION,
        )
    ],
    indices = [
        Index(value = ["mpjMaterialId"]),
        Index(value = ["mpjPictureId"])
    ]
)
@Parcelize
data class MaterialPictureJunction(
    val mpjMaterialId: Long,
    val mpjPictureId: Long,
    val mpjIsDeleted: Boolean = false,
    val mpjUpdateTime: String,
) : Parcelable