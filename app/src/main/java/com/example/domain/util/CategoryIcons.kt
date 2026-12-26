package com.example.domain.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material.icons.outlined.TrendingUp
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
import androidx.compose.material.icons.sharp.AccountBalance
import androidx.compose.material.icons.sharp.AccountBalanceWallet
import androidx.compose.material.icons.sharp.Autorenew
import androidx.compose.material.icons.sharp.Bolt
import androidx.compose.material.icons.sharp.Build
import androidx.compose.material.icons.sharp.CardGiftcard
import androidx.compose.material.icons.sharp.Category
import androidx.compose.material.icons.sharp.ChildCare
import androidx.compose.material.icons.sharp.DirectionsCar
import androidx.compose.material.icons.sharp.FitnessCenter
import androidx.compose.material.icons.sharp.Flight
import androidx.compose.material.icons.sharp.Home
import androidx.compose.material.icons.sharp.Laptop
import androidx.compose.material.icons.sharp.LocalCafe
import androidx.compose.material.icons.sharp.MedicalServices
import androidx.compose.material.icons.sharp.Movie
import androidx.compose.material.icons.sharp.MusicNote
import androidx.compose.material.icons.sharp.Payments
import androidx.compose.material.icons.sharp.Pets
import androidx.compose.material.icons.sharp.PhoneAndroid
import androidx.compose.material.icons.sharp.ReceiptLong
import androidx.compose.material.icons.sharp.Restaurant
import androidx.compose.material.icons.sharp.Savings
import androidx.compose.material.icons.sharp.School
import androidx.compose.material.icons.sharp.ShoppingBag
import androidx.compose.material.icons.sharp.ShoppingCart
import androidx.compose.material.icons.sharp.Spa
import androidx.compose.material.icons.sharp.Store
import androidx.compose.material.icons.sharp.TrendingUp
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.domain.model.IconPackOption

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

    private val roundedByKey: Map<String, ImageVector> = allOptions.associate { it.key to it.icon }

    private val outlinedByKey: Map<String, ImageVector> = mapOf(
        "restaurant" to Icons.Outlined.Restaurant,
        "shopping_cart" to Icons.Outlined.ShoppingCart,
        "directions_car" to Icons.Outlined.DirectionsCar,
        "shopping_bag" to Icons.Outlined.ShoppingBag,
        "movie" to Icons.Outlined.Movie,
        "medical_services" to Icons.Outlined.MedicalServices,
        "school" to Icons.Outlined.School,
        "receipt_long" to Icons.Outlined.ReceiptLong,
        "home" to Icons.Outlined.Home,
        "flight" to Icons.Outlined.Flight,
        "spa" to Icons.Outlined.Spa,
        "subscriptions" to Icons.Outlined.Autorenew,
        "account_balance_wallet" to Icons.Outlined.AccountBalanceWallet,
        "store" to Icons.Outlined.Store,
        "laptop" to Icons.Outlined.Laptop,
        "trending_up" to Icons.Outlined.TrendingUp,
        "savings" to Icons.Outlined.Savings,
        "card_giftcard" to Icons.Outlined.CardGiftcard,
        "payments" to Icons.Outlined.Payments,
        "account_balance" to Icons.Outlined.AccountBalance,
        "local_cafe" to Icons.Outlined.LocalCafe,
        "bolt" to Icons.Outlined.Bolt,
        "phone_android" to Icons.Outlined.PhoneAndroid,
        "fitness_center" to Icons.Outlined.FitnessCenter,
        "pets" to Icons.Outlined.Pets,
        "child_care" to Icons.Outlined.ChildCare,
        "build" to Icons.Outlined.Build,
        "music_note" to Icons.Outlined.MusicNote,
        "category" to Icons.Outlined.Category
    )

    private val sharpByKey: Map<String, ImageVector> = mapOf(
        "restaurant" to Icons.Sharp.Restaurant,
        "shopping_cart" to Icons.Sharp.ShoppingCart,
        "directions_car" to Icons.Sharp.DirectionsCar,
        "shopping_bag" to Icons.Sharp.ShoppingBag,
        "movie" to Icons.Sharp.Movie,
        "medical_services" to Icons.Sharp.MedicalServices,
        "school" to Icons.Sharp.School,
        "receipt_long" to Icons.Sharp.ReceiptLong,
        "home" to Icons.Sharp.Home,
        "flight" to Icons.Sharp.Flight,
        "spa" to Icons.Sharp.Spa,
        "subscriptions" to Icons.Sharp.Autorenew,
        "account_balance_wallet" to Icons.Sharp.AccountBalanceWallet,
        "store" to Icons.Sharp.Store,
        "laptop" to Icons.Sharp.Laptop,
        "trending_up" to Icons.Sharp.TrendingUp,
        "savings" to Icons.Sharp.Savings,
        "card_giftcard" to Icons.Sharp.CardGiftcard,
        "payments" to Icons.Sharp.Payments,
        "account_balance" to Icons.Sharp.AccountBalance,
        "local_cafe" to Icons.Sharp.LocalCafe,
        "bolt" to Icons.Sharp.Bolt,
        "phone_android" to Icons.Sharp.PhoneAndroid,
        "fitness_center" to Icons.Sharp.FitnessCenter,
        "pets" to Icons.Sharp.Pets,
        "child_care" to Icons.Sharp.ChildCare,
        "build" to Icons.Sharp.Build,
        "music_note" to Icons.Sharp.MusicNote,
        "category" to Icons.Sharp.Category
    )

    private val filledByKey: Map<String, ImageVector> = mapOf(
        "restaurant" to Icons.Filled.Restaurant,
        "shopping_cart" to Icons.Filled.ShoppingCart,
        "directions_car" to Icons.Filled.DirectionsCar,
        "shopping_bag" to Icons.Filled.ShoppingBag,
        "movie" to Icons.Filled.Movie,
        "medical_services" to Icons.Filled.MedicalServices,
        "school" to Icons.Filled.School,
        "receipt_long" to Icons.Filled.ReceiptLong,
        "home" to Icons.Filled.Home,
        "flight" to Icons.Filled.Flight,
        "spa" to Icons.Filled.Spa,
        "subscriptions" to Icons.Filled.Autorenew,
        "account_balance_wallet" to Icons.Filled.AccountBalanceWallet,
        "store" to Icons.Filled.Store,
        "laptop" to Icons.Filled.Laptop,
        "trending_up" to Icons.Filled.TrendingUp,
        "savings" to Icons.Filled.Savings,
        "card_giftcard" to Icons.Filled.CardGiftcard,
        "payments" to Icons.Filled.Payments,
        "account_balance" to Icons.Filled.AccountBalance,
        "local_cafe" to Icons.Filled.LocalCafe,
        "bolt" to Icons.Filled.Bolt,
        "phone_android" to Icons.Filled.PhoneAndroid,
        "fitness_center" to Icons.Filled.FitnessCenter,
        "pets" to Icons.Filled.Pets,
        "child_care" to Icons.Filled.ChildCare,
        "build" to Icons.Filled.Build,
        "music_note" to Icons.Filled.MusicNote,
        "category" to Icons.Filled.Category
    )

    fun iconFor(key: String, pack: IconPackOption = IconPackOption.ROUNDED): ImageVector = when (pack) {
        IconPackOption.ROUNDED -> roundedByKey[key] ?: Icons.Rounded.Category
        IconPackOption.OUTLINED -> outlinedByKey[key] ?: Icons.Outlined.Category
        IconPackOption.SHARP -> sharpByKey[key] ?: Icons.Sharp.Category
        IconPackOption.FILLED -> filledByKey[key] ?: Icons.Filled.Category
        IconPackOption.MINIMAL -> outlinedByKey[key] ?: Icons.Outlined.Category
        IconPackOption.DUOTONE -> roundedByKey[key] ?: Icons.Rounded.Category
    }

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
