package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Contactless
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Contactless
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.sharp.AccountBalance
import androidx.compose.material.icons.sharp.AccountBalanceWallet
import androidx.compose.material.icons.sharp.Contactless
import androidx.compose.material.icons.sharp.CreditCard
import androidx.compose.material.icons.sharp.Payments
import androidx.compose.material.icons.sharp.QrCode2
import androidx.compose.material.icons.sharp.ReceiptLong
import androidx.compose.material.icons.sharp.Savings
import androidx.compose.material.icons.sharp.Shield
import androidx.compose.material.icons.sharp.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.UserBankEntity
import com.example.domain.model.IconPackOption
import com.example.domain.model.IndianBanksCatalog
import com.example.ui.theme.LocalIconPack

fun paymentMethodIconVector(
    iconKey: String,
    pack: IconPackOption = IconPackOption.ROUNDED
): ImageVector = when (pack) {
    IconPackOption.ROUNDED -> when (iconKey.lowercase()) {
        "upi", "qr" -> Icons.Rounded.QrCode2
        "cash", "payments" -> Icons.Rounded.Payments
        "bank", "account_balance" -> Icons.Rounded.AccountBalance
        "card", "credit_card" -> Icons.Rounded.CreditCard
        "wallet" -> Icons.Rounded.AccountBalanceWallet
        "cheque", "receipt" -> Icons.Rounded.ReceiptLong
        "contactless", "nfc" -> Icons.Rounded.Contactless
        else -> Icons.Rounded.Payments
    }
    IconPackOption.OUTLINED -> when (iconKey.lowercase()) {
        "upi", "qr" -> Icons.Outlined.QrCode2
        "cash", "payments" -> Icons.Outlined.Payments
        "bank", "account_balance" -> Icons.Outlined.AccountBalance
        "card", "credit_card" -> Icons.Outlined.CreditCard
        "wallet" -> Icons.Outlined.AccountBalanceWallet
        "cheque", "receipt" -> Icons.Outlined.ReceiptLong
        "contactless", "nfc" -> Icons.Outlined.Contactless
        else -> Icons.Outlined.Payments
    }
    IconPackOption.SHARP -> when (iconKey.lowercase()) {
        "upi", "qr" -> Icons.Sharp.QrCode2
        "cash", "payments" -> Icons.Sharp.Payments
        "bank", "account_balance" -> Icons.Sharp.AccountBalance
        "card", "credit_card" -> Icons.Sharp.CreditCard
        "wallet" -> Icons.Sharp.AccountBalanceWallet
        "cheque", "receipt" -> Icons.Sharp.ReceiptLong
        "contactless", "nfc" -> Icons.Sharp.Contactless
        else -> Icons.Sharp.Payments
    }
    IconPackOption.FILLED -> when (iconKey.lowercase()) {
        "upi", "qr" -> Icons.Filled.QrCode2
        "cash", "payments" -> Icons.Filled.Payments
        "bank", "account_balance" -> Icons.Filled.AccountBalance
        "card", "credit_card" -> Icons.Filled.CreditCard
        "wallet" -> Icons.Filled.AccountBalanceWallet
        "cheque", "receipt" -> Icons.Filled.ReceiptLong
        "contactless", "nfc" -> Icons.Filled.Contactless
        else -> Icons.Filled.Payments
    }
    IconPackOption.MINIMAL -> when (iconKey.lowercase()) {
        "upi", "qr" -> Icons.Outlined.QrCode2
        "cash", "payments" -> Icons.Outlined.Payments
        "bank", "account_balance" -> Icons.Outlined.AccountBalance
        "card", "credit_card" -> Icons.Outlined.CreditCard
        "wallet" -> Icons.Outlined.AccountBalanceWallet
        "cheque", "receipt" -> Icons.Outlined.ReceiptLong
        "contactless", "nfc" -> Icons.Outlined.Contactless
        else -> Icons.Outlined.Payments
    }
    IconPackOption.DUOTONE -> when (iconKey.lowercase()) {
        "upi", "qr" -> Icons.Rounded.QrCode2
        "cash", "payments" -> Icons.Rounded.Payments
        "bank", "account_balance" -> Icons.Rounded.AccountBalance
        "card", "credit_card" -> Icons.Rounded.CreditCard
        "wallet" -> Icons.Rounded.AccountBalanceWallet
        "cheque", "receipt" -> Icons.Rounded.ReceiptLong
        "contactless", "nfc" -> Icons.Rounded.Contactless
        else -> Icons.Rounded.Payments
    }
}

fun bankIconVector(
    iconKey: String,
    pack: IconPackOption = IconPackOption.ROUNDED
): ImageVector = when (pack) {
    IconPackOption.ROUNDED -> when (iconKey.lowercase()) {
        "account_balance" -> Icons.Rounded.AccountBalance
        "savings" -> Icons.Rounded.Savings
        "shield" -> Icons.Rounded.Shield
        "payments" -> Icons.Rounded.Payments
        "star" -> Icons.Rounded.Star
        else -> Icons.Rounded.AccountBalance
    }
    IconPackOption.OUTLINED -> when (iconKey.lowercase()) {
        "account_balance" -> Icons.Outlined.AccountBalance
        "savings" -> Icons.Outlined.Savings
        "shield" -> Icons.Outlined.Shield
        "payments" -> Icons.Outlined.Payments
        "star" -> Icons.Outlined.Star
        else -> Icons.Outlined.AccountBalance
    }
    IconPackOption.SHARP -> when (iconKey.lowercase()) {
        "account_balance" -> Icons.Sharp.AccountBalance
        "savings" -> Icons.Sharp.Savings
        "shield" -> Icons.Sharp.Shield
        "payments" -> Icons.Sharp.Payments
        "star" -> Icons.Sharp.Star
        else -> Icons.Sharp.AccountBalance
    }
    IconPackOption.FILLED -> when (iconKey.lowercase()) {
        "account_balance" -> Icons.Filled.AccountBalance
        "savings" -> Icons.Filled.Savings
        "shield" -> Icons.Filled.Shield
        "payments" -> Icons.Filled.Payments
        "star" -> Icons.Filled.Star
        else -> Icons.Filled.AccountBalance
    }
    IconPackOption.MINIMAL -> when (iconKey.lowercase()) {
        "account_balance" -> Icons.Outlined.AccountBalance
        "savings" -> Icons.Outlined.Savings
        "shield" -> Icons.Outlined.Shield
        "payments" -> Icons.Outlined.Payments
        "star" -> Icons.Outlined.Star
        else -> Icons.Outlined.AccountBalance
    }
    IconPackOption.DUOTONE -> when (iconKey.lowercase()) {
        "account_balance" -> Icons.Rounded.AccountBalance
        "savings" -> Icons.Rounded.Savings
        "shield" -> Icons.Rounded.Shield
        "payments" -> Icons.Rounded.Payments
        "star" -> Icons.Rounded.Star
        else -> Icons.Rounded.AccountBalance
    }
}

@Composable
fun PaymentMethodIcon(
    iconKey: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    contentDescription: String? = null,
    modifier: Modifier = Modifier.size(20.dp)
) {
    val pack = LocalIconPack.current
    Icon(
        imageVector = paymentMethodIconVector(iconKey, pack),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
    )
}

/**
 * Branded layered monogram emblem for Indian banks (ICICI, BoB, SBI, HDFC, Axis, etc.)
 * and custom user-added banks with optional Material icon mode.
 */
@Composable
fun BankEmblemBadge(
    bankKey: String,
    shortCode: String,
    primaryColorArgb: Long,
    secondaryColorArgb: Long,
    iconKey: String = "monogram",
    size: Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    val primary = Color(primaryColorArgb.toInt())
    val secondary = Color(secondaryColorArgb.toInt())
    val corner = (size.value * 0.28f).dp
    val displayCode = shortCode.trim().take(4).ifBlank { bankKey.take(3).uppercase() }

    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(corner),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        color = primary,
        shadowElevation = 1.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(primary, secondary)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            // Subtle recognizable geometric motif for the default 3 banks & general sheen
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height

                // Diagonal specular sheen
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = w * 0.55f,
                    center = Offset(w * 0.18f, h * 0.12f)
                )

                when (bankKey.lowercase()) {
                    "sbi" -> {
                        // Iconic SBI keyhole silhouette ring subtly behind monogram
                        drawCircle(
                            color = Color.White.copy(alpha = 0.26f),
                            radius = w * 0.36f,
                            center = Offset(w * 0.5f, h * 0.5f),
                            style = Stroke(width = (w * 0.06f).coerceAtLeast(1.2f))
                        )
                    }
                    "bob" -> {
                        // Layered sun-ray arc motif for Bank of Baroda
                        drawArc(
                            color = Color.White.copy(alpha = 0.28f),
                            startAngle = 190f,
                            sweepAngle = 160f,
                            useCenter = false,
                            topLeft = Offset(w * 0.14f, h * 0.14f),
                            size = androidx.compose.ui.geometry.Size(w * 0.72f, h * 0.72f),
                            style = Stroke(width = (w * 0.055f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
                        )
                    }
                    "icici" -> {
                        // Stylized wave-ribbon swoosh for ICICI
                        val ribbon = Path().apply {
                            moveTo(w * 0.16f, h * 0.76f)
                            quadraticTo(w * 0.5f, h * 0.58f, w * 0.84f, h * 0.74f)
                        }
                        drawPath(
                            path = ribbon,
                            color = Color.White.copy(alpha = 0.32f),
                            style = Stroke(width = (w * 0.06f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
                        )
                    }
                    else -> {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.18f),
                            radius = w * 0.38f,
                            center = Offset(w * 0.5f, h * 0.5f),
                            style = Stroke(width = (w * 0.04f).coerceAtLeast(1f))
                        )
                    }
                }
            }

            if (iconKey != "monogram" && iconKey.isNotBlank()) {
                Icon(
                    imageVector = bankIconVector(iconKey),
                    contentDescription = displayCode,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.52f)
                )
            } else {
                val fontSizeSp = when {
                    size <= 22.dp -> when {
                        displayCode.length >= 4 -> 5.5f
                        displayCode.length == 3 -> 6.5f
                        else -> 7.5f
                    }
                    size <= 28.dp -> when {
                        displayCode.length >= 4 -> 7.0f
                        displayCode.length == 3 -> 8.0f
                        else -> 9.0f
                    }
                    size <= 38.dp -> when {
                        displayCode.length >= 4 -> 9.0f
                        displayCode.length == 3 -> 10.5f
                        else -> 12.0f
                    }
                    else -> when {
                        displayCode.length >= 4 -> 11.0f
                        displayCode.length == 3 -> 12.5f
                        else -> 14.0f
                    }
                }
                Text(
                    text = displayCode,
                    color = Color.White,
                    fontSize = fontSizeSp.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun BankEmblemForKey(
    bankKey: String,
    bankNameFallback: String = "",
    knownBanks: List<UserBankEntity> = emptyList(),
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val userBank = knownBanks.firstOrNull { it.bankKey == bankKey }
    val catalogBank = if (userBank == null) IndianBanksCatalog.findByKey(bankKey) else null
    val shortCode = userBank?.shortCode
        ?: catalogBank?.shortCode
        ?: bankNameFallback.split(" ").filter { it.isNotBlank() }.take(3).joinToString("") { it.first().uppercase() }.ifBlank { "BK" }
    val primary = userBank?.primaryColorArgb ?: catalogBank?.primaryColorArgb ?: 0xFF37474FL
    val secondary = userBank?.secondaryColorArgb ?: catalogBank?.secondaryColorArgb ?: 0xFF607D8BL
    val iconKey = userBank?.iconKey ?: "monogram"

    BankEmblemBadge(
        bankKey = bankKey,
        shortCode = shortCode,
        primaryColorArgb = primary,
        secondaryColorArgb = secondary,
        iconKey = iconKey,
        size = size,
        modifier = modifier
    )
}
