package ms.mattschlenkrich.paycalculator.ui.workorder

import ms.mattschlenkrich.paycalculator.R

fun validateWorkOrder(
    woNumber: String,
    address: String,
    description: String
): Int? {
    if (woNumber.trim().isBlank()) {
        return R.string.the_work_order_must_have_a_number
    }
    if (address.trim().isBlank()) {
        return R.string.the_work_order_must_have_an_address
    }
    if (description.trim().isBlank()) {
        return R.string.the_work_order_must_have_a_description
    }
    return null
}