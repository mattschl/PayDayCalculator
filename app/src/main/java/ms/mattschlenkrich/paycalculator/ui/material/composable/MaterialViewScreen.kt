package ms.mattschlenkrich.paycalculator.ui.material.composable

import androidx.compose.runtime.Composable
import ms.mattschlenkrich.paycalculator.R
import ms.mattschlenkrich.paycalculator.common.DEFAULT_MIN_COLUMN_WIDTH
import ms.mattschlenkrich.paycalculator.common.NumberFunctions
import ms.mattschlenkrich.paycalculator.data.entity.Material
import ms.mattschlenkrich.paycalculator.ui.components.GenericViewScreen

@Composable
fun MaterialViewScreen(
    materialList: List<Material>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onMaterialClick: (Material) -> Unit,
    onAddMaterialClick: (() -> Unit)? = null,
    minColumnWidth: Int = DEFAULT_MIN_COLUMN_WIDTH
) {
    val nf = NumberFunctions()
    GenericViewScreen(
        itemList = materialList,
        searchQuery = searchQuery,
        onSearchQueryChange = onSearchQueryChange,
        onItemClick = onMaterialClick,
        onAddClick = onAddMaterialClick,
        noItemsMessageRes = R.string.no_materials_to_view,
        itemContent = { item, onClick, index ->
            MaterialItem(item, nf, onClick, index)
        },
        minColumnWidth = minColumnWidth
    )
}