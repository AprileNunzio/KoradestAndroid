package com.nunziotech.koradest.feature.bilancio.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CreditScore
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Elderly
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.RealEstateAgent
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WorkOff
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.feature.bilancio.R

internal data class CategoryStyle(
    val icon: ImageVector,
    val gradient: List<Color>,
    @StringRes val label: Int,
)

internal fun BudgetCategory.style(): CategoryStyle = when (this) {
    BudgetCategory.SALARY -> CategoryStyle(Icons.Filled.Payments, Gradients.Emerald, R.string.budget_cat_salary)
    BudgetCategory.EXTRA_INCOME -> CategoryStyle(Icons.Filled.CardGiftcard, Gradients.Forest, R.string.budget_cat_extra)
    BudgetCategory.PENSION -> CategoryStyle(Icons.Filled.Elderly, Gradients.Emerald, R.string.budget_cat_pension)
    BudgetCategory.UNEMPLOYMENT -> CategoryStyle(Icons.Filled.WorkOff, Gradients.Slate, R.string.budget_cat_unemployment)
    BudgetCategory.CHILD_ALLOWANCE -> CategoryStyle(Icons.Filled.FamilyRestroom, Gradients.Forest, R.string.budget_cat_child_allowance)
    BudgetCategory.RENT_INCOME -> CategoryStyle(Icons.Filled.RealEstateAgent, Gradients.Ocean, R.string.budget_cat_rent_income)
    BudgetCategory.REFUND -> CategoryStyle(Icons.AutoMirrored.Filled.Undo, Gradients.Ocean, R.string.budget_cat_refund)
    BudgetCategory.GIFT_INCOME -> CategoryStyle(Icons.Filled.Savings, Gradients.Violet, R.string.budget_cat_gift_income)
    BudgetCategory.GROCERIES -> CategoryStyle(Icons.Filled.ShoppingCart, Gradients.Forest, R.string.budget_cat_groceries)
    BudgetCategory.RENT_MORTGAGE -> CategoryStyle(Icons.Filled.Home, Gradients.Ocean, R.string.budget_cat_rent_mortgage)
    BudgetCategory.HOUSING_UTILITIES -> CategoryStyle(Icons.Filled.Bolt, Gradients.Sunset, R.string.budget_cat_utilities)
    BudgetCategory.PHONE_INTERNET -> CategoryStyle(Icons.Filled.Wifi, Gradients.Ocean, R.string.budget_cat_phone)
    BudgetCategory.FUEL -> CategoryStyle(Icons.Filled.LocalGasStation, Gradients.Sunset, R.string.budget_cat_fuel)
    BudgetCategory.TRANSPORT -> CategoryStyle(Icons.Filled.DirectionsBus, Gradients.Emerald, R.string.budget_cat_transport)
    BudgetCategory.CAR -> CategoryStyle(Icons.Filled.DirectionsCar, Gradients.Slate, R.string.budget_cat_car)
    BudgetCategory.LOAN_INSTALLMENT -> CategoryStyle(Icons.Filled.CreditScore, Gradients.Violet, R.string.budget_cat_loan)
    BudgetCategory.HEALTH -> CategoryStyle(Icons.Filled.MedicalServices, Gradients.Berry, R.string.budget_cat_health)
    BudgetCategory.CHILDREN -> CategoryStyle(Icons.Filled.ChildCare, Gradients.Berry, R.string.budget_cat_children)
    BudgetCategory.EDUCATION -> CategoryStyle(Icons.Filled.School, Gradients.Violet, R.string.budget_cat_education)
    BudgetCategory.INSURANCE -> CategoryStyle(Icons.Filled.Security, Gradients.Slate, R.string.budget_cat_insurance)
    BudgetCategory.TAXES -> CategoryStyle(Icons.Filled.AccountBalance, Gradients.Slate, R.string.budget_cat_taxes)
    BudgetCategory.HOME -> CategoryStyle(Icons.Filled.Chair, Gradients.Sunset, R.string.budget_cat_home)
    BudgetCategory.PETS -> CategoryStyle(Icons.Filled.Pets, Gradients.Forest, R.string.budget_cat_pets)
    BudgetCategory.EATING_OUT -> CategoryStyle(Icons.Filled.Restaurant, Gradients.Sunset, R.string.budget_cat_eating_out)
    BudgetCategory.CLOTHING -> CategoryStyle(Icons.Filled.Checkroom, Gradients.Berry, R.string.budget_cat_clothing)
    BudgetCategory.PERSONAL_CARE -> CategoryStyle(Icons.Filled.Spa, Gradients.Berry, R.string.budget_cat_personal_care)
    BudgetCategory.LEISURE -> CategoryStyle(Icons.Filled.SportsEsports, Gradients.Violet, R.string.budget_cat_leisure)
    BudgetCategory.TRAVEL -> CategoryStyle(Icons.Filled.Flight, Gradients.Ocean, R.string.budget_cat_travel)
    BudgetCategory.SUBSCRIPTIONS -> CategoryStyle(Icons.Filled.Subscriptions, Gradients.Violet, R.string.budget_cat_subscriptions)
    BudgetCategory.GIFTS -> CategoryStyle(Icons.Filled.CardGiftcard, Gradients.Berry, R.string.budget_cat_gifts)
    BudgetCategory.SAVINGS -> CategoryStyle(Icons.Filled.Savings, Gradients.Emerald, R.string.budget_cat_savings)
    BudgetCategory.OTHER_EXPENSE -> CategoryStyle(Icons.Filled.Category, Gradients.Slate, R.string.budget_cat_other)
}
