package com.example.domain.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object CategoryIcons {
    val allOptions: List<CategoryIconOption> = listOf(
        CategoryIconOption("restaurant", "Food", Icons.Rounded.Restaurant),
        CategoryIconOption("shopping_cart", "Groceries", Icons.Rounded.ShoppingCart),
        CategoryIconOption("directions_car", "Transport", Icons.Rounded.DirectionsCar),
        CategoryIconOption("shopping_bag", "Shopping", Icons.Rounded.ShoppingBag),
        CategoryIconOption("movie", "Entertainment", Icons.Rounded.Movie),
        CategoryIconOption("medical_services", "Health", Icons.Rounded.MedicalServices),
        CategoryIconOption("school", "Education", Icons.Rounded.School),
        CategoryIconOption("receipt_long", "Bills", Icons.Rounded.ReceiptLong),
        CategoryIconOption("home", "Home & Rent", Icons.Rounded.Home),
        CategoryIconOption("flight", "Travel", Icons.Rounded.Flight),
        CategoryIconOption("spa", "Personal Care", Icons.Rounded.Spa),
        CategoryIconOption("subscriptions", "Subscriptions", Icons.Rounded.Autorenew),
        CategoryIconOption("account_balance_wallet", "Salary", Icons.Rounded.AccountBalanceWallet),
        CategoryIconOption("store", "Business", Icons.Rounded.Store),
        CategoryIconOption("laptop", "Freelance", Icons.Rounded.Laptop),
        CategoryIconOption("trending_up", "Investments", Icons.Rounded.TrendingUp),
        CategoryIconOption("savings", "Interest", Icons.Rounded.Savings),
        CategoryIconOption("card_giftcard", "Gift", Icons.Rounded.CardGiftcard),
        CategoryIconOption("payments", "Payments", Icons.Rounded.Payments),
        CategoryIconOption("account_balance", "Bank", Icons.Rounded.AccountBalance),
        CategoryIconOption("local_cafe", "Coffee", Icons.Rounded.LocalCafe),
        CategoryIconOption("bolt", "Utilities", Icons.Rounded.Bolt),
        CategoryIconOption("phone_android", "Mobile", Icons.Rounded.PhoneAndroid),
        CategoryIconOption("fitness_center", "Fitness", Icons.Rounded.FitnessCenter),
        CategoryIconOption("pets", "Pets", Icons.Rounded.Pets),
        CategoryIconOption("child_care", "Family", Icons.Rounded.ChildCare),
        CategoryIconOption("build", "Repairs", Icons.Rounded.Build),
        CategoryIconOption("music_note", "Music", Icons.Rounded.MusicNote),
        CategoryIconOption("category", "Other", Icons.Rounded.Category)
    )

    private val byKey: Map<String, ImageVector> = allOptions.associate { it.key to it.icon }

    fun iconFor(key: String): ImageVector = byKey[key] ?: Icons.Rounded.Category

    /** Harmonious, high-contrast color palette (ARGB Long) for categories and charts. */
    val colorPalette: List<Long> = listOf(
        0xFFE06D3B, // Warm Terracotta (Food)
        0xFF2D8A61, // Fresh Emerald (Groceries)
        0xFF2B6CB0, // Cobalt Blue (Transportation)
        0xFF8B4F9E, // Royal Plum (Shopping)
        0xFFD64571, // Berry Rose (Entertainment)
        0xFFC93B3B, // Clinical Crimson (Healthcare)
        0xFF4F5BD5, // Indigo (Education)
        0xFFCB861E, // Amber Ochre (Bills)
        0xFF5D6D7E, // Slate Steel (Rent)
        0xFF0E8A9C, // Deep Teal (Travel)
        0xFFB85C8E, // Mauve (Personal care)
        0xFF6B5CE7, // Electric Violet (Subscriptions)
        0xFF64748B, // Cool Gray (Other)
        0xFF0F7B53, // Wealth Emerald (Salary)
        0xFF1D6F63, // Pine Teal (Business)
        0xFF9C6F1E  // Champagne Gold (Investments/Gift)
    )
}
