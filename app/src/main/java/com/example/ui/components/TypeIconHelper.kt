package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalMall
import androidx.compose.material.icons.filled.LocalPostOffice
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.FlowType
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ExpenseRedBg
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeGreenBg
import com.example.ui.theme.SavingsBlue
import com.example.ui.theme.SavingsBlueBg
import com.example.ui.theme.TransferPurple
import com.example.ui.theme.TransferPurpleBg

object TypeIconHelper {

    fun flowColor(flow: FlowType): Color = when (flow) {
        FlowType.INCOME -> IncomeGreen
        FlowType.EXPENSE -> ExpenseRed
        FlowType.SAVINGS -> SavingsBlue
        FlowType.TRANSFER -> TransferPurple
    }

    fun flowBgColor(flow: FlowType): Color = when (flow) {
        FlowType.INCOME -> IncomeGreenBg
        FlowType.EXPENSE -> ExpenseRedBg
        FlowType.SAVINGS -> SavingsBlueBg
        FlowType.TRANSFER -> TransferPurpleBg
    }

    fun iconForType(name: String, flow: FlowType): ImageVector {
        return when (name.trim().lowercase()) {
            "rent", "rental" -> Icons.Filled.Home
            "electricity" -> Icons.Filled.Bolt
            "groceries" -> Icons.Filled.ShoppingCart
            "hotel food" -> Icons.Filled.Restaurant
            "bakery" -> Icons.Filled.BakeryDining
            "hospital" -> Icons.Filled.LocalHospital
            "transportation" -> Icons.Filled.DirectionsTransit
            "amazon" -> Icons.Filled.LocalMall
            "shopping" -> Icons.Filled.ShoppingBag
            "bills" -> Icons.Filled.ReceiptLong
            "baby" -> Icons.Filled.ChildCare
            "beauty" -> Icons.Filled.Face
            "car" -> Icons.Filled.DirectionsCar
            "cinema" -> Icons.Filled.Movie
            "clothing" -> Icons.Filled.Checkroom
            "education" -> Icons.Filled.School
            "electronics" -> Icons.Filled.Devices
            "entertainment" -> Icons.Filled.SportsEsports
            "lic" -> Icons.Filled.Shield
            "post office" -> Icons.Filled.LocalPostOffice
            "general savings" -> Icons.Filled.Savings
            "salary" -> Icons.Filled.AccountBalance
            "awards" -> Icons.Filled.EmojiEvents
            "coupons" -> Icons.Filled.ConfirmationNumber
            "grants" -> Icons.Filled.VolunteerActivism
            "lottery" -> Icons.Filled.Star
            "refunds" -> Icons.Filled.Undo
            "reward" -> Icons.Filled.Redeem
            "sale" -> Icons.Filled.Sell
            "account transfer" -> Icons.Filled.SwapHoriz
            else -> when (flow) {
                FlowType.EXPENSE -> Icons.Filled.ReceiptLong
                FlowType.INCOME -> Icons.Filled.Payments
                FlowType.SAVINGS -> Icons.Filled.Savings
                FlowType.TRANSFER -> Icons.Filled.SwapHoriz
            }
        }
    }

    fun iconForAccount(name: String, isSavings: Boolean): ImageVector {
        if (isSavings) return Icons.Filled.Savings
        return when {
            name.contains("card", ignoreCase = true) -> Icons.Filled.CreditCard
            name.contains("cash", ignoreCase = true) -> Icons.Filled.Payments
            name.contains("gpay", ignoreCase = true) || name.contains("reward", ignoreCase = true) ->
                Icons.Filled.CardGiftcard
            name.contains("bank", ignoreCase = true) -> Icons.Filled.AccountBalance
            name.contains("shop", ignoreCase = true) -> Icons.Filled.Storefront
            else -> Icons.Filled.AccountBalanceWallet
        }
    }
}
