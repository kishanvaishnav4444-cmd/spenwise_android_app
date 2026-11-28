package com.example.data.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.DateFormatOption
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

data class PdfBillRow(
    val index: Int,
    val dateLabel: String,
    val timeLabel: String,
    val categoryName: String,
    val description: String,
    val paymentMethod: String,
    val type: TransactionType,
    val amountPaise: Long,
    val notes: String
)

data class PdfCategorySubtotal(
    val categoryName: String,
    val totalPaise: Long,
    val count: Int
)

data class PdfBillData(
    val billNumber: String,
    val title: String,
    val periodLabel: String,
    val generatedOnLabel: String,
    val rows: List<PdfBillRow>,
    val totalIncomePaise: Long,
    val totalExpensePaise: Long,
    val netSavingsPaise: Long,
    val topExpenseCategories: List<PdfCategorySubtotal>,
    val includeCategorySummary: Boolean,
    val overallBudgetPaise: Long? = null,
    val budgetPeriodLabel: String? = null,
    val budgetSpentPaise: Long? = null,
    val budgetRemainingPaise: Long? = null,
    val initialBalancePaise: Long = 0L,
    val walletTotalIncomePaise: Long? = null,
    val walletAvailableBalancePaise: Long? = null,
    val isSingleReceipt: Boolean = false,
    val primaryFundsLabel: String = "TOTAL INCOME",
    val primaryFundsSubLabel: String = "Recorded in period",
    val primaryFundsPaise: Long = totalIncomePaise,
    val expenseCardLabel: String = "TOTAL EXPENSES",
    val expenseCardSubLabel: String = "Recorded in period",
    val remainingLabel: String = "REMAINING BALANCE",
    val remainingSubLabel: String = "Income minus expenses",
    val remainingAmountPaise: Long = netSavingsPaise
)

/**
 * Pure Kotlin bill model builder (unit-testable on JVM) + native Android PdfDocument bill renderer.
 */
object PdfBillExporter {

    private const val PAGE_WIDTH = 595 // A4 width in PostScript points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in PostScript points
    private const val MARGIN = 36f

    fun buildBillData(
        transactions: List<TransactionEntity>,
        categoriesById: Map<Long, CategoryEntity>,
        periodLabel: String,
        title: String = "Expense Statement & Bill",
        dateFormat: DateFormatOption = DateFormatOption.DD_MM_YYYY,
        includeCategorySummary: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault(),
        generatedAtMillis: Long = System.currentTimeMillis(),
        overallBudgetPaise: Long? = null,
        budgetPeriodLabel: String? = null,
        budgetSpentPaise: Long? = null,
        periodUnfilteredIncomePaise: Long? = null,
        initialBalancePaise: Long = 0L,
        walletTotalIncomePaise: Long? = null,
        walletAvailableBalancePaise: Long? = null,
        isSingleReceipt: Boolean = false
    ): PdfBillData {
        val sorted = transactions.sortedWith(
            compareByDescending<TransactionEntity> { it.timestampMillis }.thenByDescending { it.id }
        )
        var totalIncome = 0L
        var totalExpense = 0L
        var expenseCount = 0
        var incomeCount = 0
        val expByCat = mutableMapOf<String, Pair<Long, Int>>()

        val rows = sorted.mapIndexed { idx, tx ->
            val catName = categoriesById[tx.categoryId]?.name ?: "Uncategorized"
            if (tx.type == TransactionType.INCOME) {
                totalIncome += tx.amountPaise
                incomeCount++
            } else {
                totalExpense += tx.amountPaise
                expenseCount++
                val prev = expByCat[catName] ?: (0L to 0)
                expByCat[catName] = (prev.first + tx.amountPaise) to (prev.second + 1)
            }
            PdfBillRow(
                index = idx + 1,
                dateLabel = DateUtils.formatDate(tx.timestampMillis, dateFormat, zoneId),
                timeLabel = DateUtils.formatTime(tx.timestampMillis, zoneId),
                categoryName = catName,
                description = tx.description.ifBlank { catName },
                paymentMethod = tx.paymentMethod.label,
                type = tx.type,
                amountPaise = tx.amountPaise,
                notes = tx.notes
            )
        }

        val topCats = expByCat.entries
            .map { PdfCategorySubtotal(it.key, it.value.first, it.value.second) }
            .sortedByDescending { it.totalPaise }
            .take(6)

        val effectiveBudgetSpent = if (overallBudgetPaise != null) {
            budgetSpentPaise ?: totalExpense
        } else {
            null
        }
        val effectiveBudgetRemaining = if (overallBudgetPaise != null && effectiveBudgetSpent != null) {
            overallBudgetPaise - effectiveBudgetSpent
        } else {
            null
        }

        val effectivePeriodIncome = periodUnfilteredIncomePaise ?: totalIncome
        val hasPeriodIncome = effectivePeriodIncome > 0L
        val hasWalletFunds = initialBalancePaise > 0L || (walletTotalIncomePaise ?: 0L) > 0L

        val expenseCardLabel = if (isSingleReceipt) "THIS EXPENSE" else "TOTAL EXPENSES"
        val expenseCardSubLabel = when {
            isSingleReceipt && expenseCount == 0 && incomeCount > 0 -> "Income receipt"
            isSingleReceipt -> "Receipt amount"
            expenseCount == 0 -> "No expenses"
            expenseCount == 1 -> "1 expense entry"
            else -> "$expenseCount expense entries"
        }

        val primaryFundsLabel: String
        val primaryFundsSubLabel: String
        val primaryFundsPaise: Long
        val remainingLabel: String
        val remainingSubLabel: String
        val remainingAmountPaise: Long

        when {
            isSingleReceipt && incomeCount > 0 && expenseCount == 0 -> {
                primaryFundsLabel = "INCOME RECEIVED"
                primaryFundsSubLabel = "Receipt amount"
                primaryFundsPaise = totalIncome
                remainingLabel = "AVAILABLE BALANCE"
                remainingAmountPaise = walletAvailableBalancePaise ?: (initialBalancePaise + totalIncome)
                remainingSubLabel = "Current wallet balance"
            }

            hasWalletFunds && walletAvailableBalancePaise != null && (initialBalancePaise > 0L || isSingleReceipt || !hasPeriodIncome) -> {
                val walletBal = walletAvailableBalancePaise
                val totalSeededFunds = initialBalancePaise + (walletTotalIncomePaise ?: totalIncome)
                primaryFundsLabel = when {
                    isSingleReceipt -> "BALANCE BEFORE"
                    initialBalancePaise > 0L && (walletTotalIncomePaise ?: 0L) > 0L -> "TOTAL FUNDS"
                    initialBalancePaise > 0L -> "INITIAL BALANCE"
                    else -> "TOTAL INCOME"
                }
                primaryFundsSubLabel = when {
                    isSingleReceipt -> "Before this transaction"
                    initialBalancePaise > 0L && (walletTotalIncomePaise ?: 0L) > 0L -> "Initial + all income"
                    initialBalancePaise > 0L -> "Wallet opening balance"
                    else -> "All-time recorded income"
                }
                primaryFundsPaise = if (isSingleReceipt && expenseCount == 1) {
                    walletBal + totalExpense
                } else {
                    totalSeededFunds
                }
                remainingLabel = "AVAILABLE BALANCE"
                remainingAmountPaise = walletBal
                remainingSubLabel = if (walletBal >= 0L) "Current wallet balance" else "Expenses exceed funds"
            }

            hasPeriodIncome && !isSingleReceipt -> {
                primaryFundsLabel = if (totalIncome == 0L && effectivePeriodIncome > 0L) "PERIOD INCOME" else "TOTAL INCOME"
                primaryFundsSubLabel = when {
                    incomeCount == 1 -> "1 income entry"
                    incomeCount > 1 -> "$incomeCount income entries"
                    else -> "In selected period"
                }
                primaryFundsPaise = effectivePeriodIncome
                remainingLabel = "REMAINING BALANCE"
                remainingAmountPaise = effectivePeriodIncome - totalExpense
                remainingSubLabel = if (remainingAmountPaise >= 0L) "Income minus expenses" else "Exceeded income"
            }

            overallBudgetPaise != null && !hasWalletFunds -> {
                val spentForBudget = effectiveBudgetSpent ?: totalExpense
                val remBudget = overallBudgetPaise - spentForBudget
                val usedPct = if (overallBudgetPaise > 0L) {
                    ((spentForBudget * 100L) / overallBudgetPaise).coerceAtLeast(0L)
                } else {
                    0L
                }
                primaryFundsLabel = "MONTHLY BUDGET"
                primaryFundsSubLabel = budgetPeriodLabel?.let { "$it limit" } ?: "Overall budget limit"
                primaryFundsPaise = overallBudgetPaise
                remainingLabel = if (remBudget >= 0L) "REMAINING BALANCE" else "OVER BUDGET"
                remainingAmountPaise = remBudget
                remainingSubLabel = if (remBudget >= 0L) {
                    "$usedPct% of budget spent"
                } else {
                    "Over limit by ${MoneyFormatter.formatInr(abs(remBudget))}"
                }
            }

            else -> {
                primaryFundsLabel = "TOTAL INCOME"
                primaryFundsSubLabel = if (incomeCount == 0) "No income logged" else "$incomeCount income entries"
                primaryFundsPaise = totalIncome
                remainingLabel = "AVAILABLE BALANCE"
                remainingAmountPaise = initialBalancePaise + totalIncome - totalExpense
                remainingSubLabel = if (remainingAmountPaise >= 0L) "Income minus expenses" else "Expenses exceed balance"
            }
        }

        val stamp = Instant.ofEpochMilli(generatedAtMillis)
            .atZone(zoneId)
            .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm", Locale.ENGLISH))
        val generatedOn = "${DateUtils.formatDate(generatedAtMillis, dateFormat, zoneId)} at ${DateUtils.formatTime(generatedAtMillis, zoneId)}"

        return PdfBillData(
            billNumber = "SW-$stamp",
            title = title,
            periodLabel = periodLabel,
            generatedOnLabel = generatedOn,
            rows = rows,
            totalIncomePaise = totalIncome,
            totalExpensePaise = totalExpense,
            netSavingsPaise = totalIncome - totalExpense,
            topExpenseCategories = topCats,
            includeCategorySummary = includeCategorySummary,
            overallBudgetPaise = overallBudgetPaise,
            budgetPeriodLabel = budgetPeriodLabel,
            budgetSpentPaise = effectiveBudgetSpent,
            budgetRemainingPaise = effectiveBudgetRemaining,
            initialBalancePaise = initialBalancePaise,
            walletTotalIncomePaise = walletTotalIncomePaise,
            walletAvailableBalancePaise = walletAvailableBalancePaise,
            isSingleReceipt = isSingleReceipt,
            primaryFundsLabel = primaryFundsLabel,
            primaryFundsSubLabel = primaryFundsSubLabel,
            primaryFundsPaise = primaryFundsPaise,
            expenseCardLabel = expenseCardLabel,
            expenseCardSubLabel = expenseCardSubLabel,
            remainingLabel = remainingLabel,
            remainingSubLabel = remainingSubLabel,
            remainingAmountPaise = remainingAmountPaise
        )
    }

    /**
     * Renders a styled multi-page A4 bill/statement PDF directly to [outputStream].
     */
    fun writeBillPdf(
        outputStream: OutputStream,
        billData: PdfBillData,
        accentColorArgb: Int = Color.parseColor("#0B5D46")
    ) {
        val document = PdfDocument()
        try {
            val contentWidth = PAGE_WIDTH - (MARGIN * 2f)
            val footerY = PAGE_HEIGHT - 28f
            val contentBottomLimit = PAGE_HEIGHT - 56f

            val darkInk = Color.parseColor("#141C18")
            val mutedInk = Color.parseColor("#57635D")
            val lightBorder = Color.parseColor("#DCE3DF")
            val zebraBg = Color.parseColor("#F6F9F7")
            val incomeGreen = Color.parseColor("#0F7B53")
            val expenseRed = Color.parseColor("#C83737")

            // Reusable Paints
            val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColorArgb }
            val whiteTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val whiteSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(220, 255, 255, 255)
                textSize = 9.5f
            }
            val whiteRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9.5f
                textAlign = Paint.Align.RIGHT
            }
            val whiteRightBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAF9") }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = lightBorder
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 8.2f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val cardSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 7.4f
            }
            val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val tableHeaderBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#EEF3F0")
            }
            val tableHeaderTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 8.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val cellTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 8.5f
            }
            val cellSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 7.5f
            }
            val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 8.8f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zebraBg }
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = lightBorder
                strokeWidth = 0.75f
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 8f
            }
            val footerRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 8f
                textAlign = Paint.Align.RIGHT
            }

            // Column x-coordinates within [MARGIN, PAGE_WIDTH - MARGIN]
            val colNo = MARGIN + 6f
            val colDate = MARGIN + 28f
            val colDesc = MARGIN + 104f
            val colMethod = MARGIN + 308f
            val colType = MARGIN + 382f
            val colAmountRight = PAGE_WIDTH - MARGIN - 8f

            var pageNumber = 0
            lateinit var currentPage: PdfDocument.Page
            lateinit var canvas: Canvas
            var cursorY = 0f

            fun drawFooter(c: Canvas, pageIdx: Int) {
                c.drawLine(MARGIN, footerY - 12f, PAGE_WIDTH - MARGIN, footerY - 12f, dividerPaint)
                c.drawText(
                    "SpendWise • Offline Personal Finance Ledger (India) • Ref ${billData.billNumber}",
                    MARGIN,
                    footerY,
                    footerPaint
                )
                c.drawText("Page $pageIdx", PAGE_WIDTH - MARGIN, footerY, footerRightPaint)
            }

            fun drawTableHeader(c: Canvas, y: Float): Float {
                val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f)
                c.drawRoundRect(rect, 5f, 5f, tableHeaderBgPaint)
                val textY = y + 14.5f
                c.drawText("#", colNo, textY, tableHeaderTextPaint)
                c.drawText("DATE", colDate, textY, tableHeaderTextPaint)
                c.drawText("CATEGORY & DESCRIPTION", colDesc, textY, tableHeaderTextPaint)
                c.drawText("METHOD", colMethod, textY, tableHeaderTextPaint)
                c.drawText("TYPE", colType, textY, tableHeaderTextPaint)
                val rightHdr = Paint(tableHeaderTextPaint).apply { textAlign = Paint.Align.RIGHT }
                c.drawText("AMOUNT (INR)", colAmountRight, textY, rightHdr)
                return y + 26f
            }

            fun startNewPage(isFirstPage: Boolean) {
                if (pageNumber > 0) {
                    drawFooter(canvas, pageNumber)
                    document.finishPage(currentPage)
                }
                pageNumber++
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                currentPage = document.startPage(pageInfo)
                canvas = currentPage.canvas

                if (isFirstPage) {
                    // Branded bill header banner with rounded corners
                    val headerRect = RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 88f)
                    canvas.drawRoundRect(headerRect, 14f, 14f, headerBgPaint)

                    // Rounded app logo emblem inside header
                    val logoRect = RectF(MARGIN + 16f, MARGIN + 18f, MARGIN + 62f, MARGIN + 64f)
                    val logoBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(46, 255, 255, 255) }
                    val logoBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(140, 255, 255, 255)
                        style = Paint.Style.STROKE
                        strokeWidth = 1.4f
                    }
                    canvas.drawRoundRect(logoRect, 12f, 12f, logoBg)
                    canvas.drawRoundRect(logoRect, 12f, 12f, logoBorder)
                    val rupeePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = 24f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText("₹", logoRect.centerX(), logoRect.centerY() + 8.5f, rupeePaint)

                    // App Name & Bill Title
                    canvas.drawText("SpendWise", MARGIN + 74f, MARGIN + 39f, whiteTitlePaint)
                    canvas.drawText(billData.title, MARGIN + 74f, MARGIN + 56f, whiteSubPaint)
                    canvas.drawText("Period: ${billData.periodLabel}", MARGIN + 74f, MARGIN + 71f, whiteSubPaint)

                    // Right-aligned Bill Metadata
                    val rightEdge = PAGE_WIDTH - MARGIN - 16f
                    canvas.drawText(
                        if (billData.isSingleReceipt) "PAYMENT RECEIPT" else "STATEMENT BILL",
                        rightEdge,
                        MARGIN + 30f,
                        whiteRightBoldPaint
                    )
                    canvas.drawText("Ref: ${billData.billNumber}", rightEdge, MARGIN + 47f, whiteRightPaint)
                    canvas.drawText("Generated: ${billData.generatedOnLabel}", rightEdge, MARGIN + 62f, whiteRightPaint)
                    canvas.drawText("${billData.rows.size} item${if (billData.rows.size == 1) "" else "s"}", rightEdge, MARGIN + 76f, whiteRightPaint)

                    // 3 Summary Cards Strip (Total / Budget, Expenses, Remaining Balance)
                    val summaryTop = MARGIN + 100f
                    val gap = 10f
                    val boxW = (contentWidth - (gap * 2f)) / 3f
                    val boxH = 62f

                    fun drawSummaryBox(
                        idx: Int,
                        titleText: String,
                        amountText: String,
                        subText: String,
                        amountColor: Int
                    ) {
                        val left = MARGIN + idx * (boxW + gap)
                        val rect = RectF(left, summaryTop, left + boxW, summaryTop + boxH)
                        canvas.drawRoundRect(rect, 10f, 10f, cardBgPaint)
                        canvas.drawRoundRect(rect, 10f, 10f, borderPaint)
                        canvas.drawText(fitText(titleText, labelPaint, boxW - 22f), left + 11f, summaryTop + 17f, labelPaint)
                        val amtP = Paint(valuePaint).apply { color = amountColor }
                        canvas.drawText(fitText(amountText, amtP, boxW - 22f), left + 11f, summaryTop + 37f, amtP)
                        canvas.drawText(fitText(subText, cardSubPaint, boxW - 22f), left + 11f, summaryTop + 52f, cardSubPaint)
                    }

                    drawSummaryBox(
                        idx = 0,
                        titleText = billData.primaryFundsLabel,
                        amountText = MoneyFormatter.formatInr(billData.primaryFundsPaise),
                        subText = billData.primaryFundsSubLabel,
                        amountColor = incomeGreen
                    )
                    drawSummaryBox(
                        idx = 1,
                        titleText = billData.expenseCardLabel,
                        amountText = MoneyFormatter.formatInr(billData.totalExpensePaise),
                        subText = billData.expenseCardSubLabel,
                        amountColor = expenseRed
                    )
                    drawSummaryBox(
                        idx = 2,
                        titleText = billData.remainingLabel,
                        amountText = MoneyFormatter.formatInr(billData.remainingAmountPaise),
                        subText = billData.remainingSubLabel,
                        amountColor = if (billData.remainingAmountPaise >= 0L) accentColorArgb else expenseRed
                    )

                    cursorY = drawTableHeader(canvas, summaryTop + boxH + 14f)
                } else {
                    // Compact continuation header
                    canvas.drawText("SpendWise — ${billData.title} (Continued)", MARGIN, MARGIN + 14f, tableHeaderTextPaint)
                    canvas.drawText("Ref: ${billData.billNumber}", PAGE_WIDTH - MARGIN, MARGIN + 14f, footerRightPaint)
                    cursorY = drawTableHeader(canvas, MARGIN + 24f)
                }
            }

            startNewPage(isFirstPage = true)

            if (billData.rows.isEmpty()) {
                val emptyPaint = Paint(cellSubPaint).apply {
                    textSize = 10f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(
                    "No transactions recorded for ${billData.periodLabel}.",
                    PAGE_WIDTH / 2f,
                    cursorY + 34f,
                    emptyPaint
                )
                cursorY += 56f
            } else {
                val rowHeight = 28f
                billData.rows.forEachIndexed { idx, row ->
                    if (cursorY + rowHeight > contentBottomLimit) {
                        startNewPage(isFirstPage = false)
                    }
                    if (idx % 2 == 1) {
                        canvas.drawRect(MARGIN, cursorY, PAGE_WIDTH - MARGIN, cursorY + rowHeight, zebraPaint)
                    }
                    val line1Y = cursorY + 12f
                    val line2Y = cursorY + 22f

                    canvas.drawText(row.index.toString(), colNo, line1Y, cellSubPaint)
                    canvas.drawText(fitText(row.dateLabel, cellTextPaint, 72f), colDate, line1Y, cellTextPaint)
                    canvas.drawText(fitText(row.timeLabel, cellSubPaint, 72f), colDate, line2Y, cellSubPaint)

                    val descText = fitText(row.description, cellTextPaint, 196f)
                    val catMeta = if (row.notes.isNotBlank()) "${row.categoryName} · ${row.notes.replace("\n", " ")}" else row.categoryName
                    canvas.drawText(descText, colDesc, line1Y, cellTextPaint)
                    canvas.drawText(fitText(catMeta, cellSubPaint, 196f), colDesc, line2Y, cellSubPaint)

                    canvas.drawText(fitText(row.paymentMethod, cellTextPaint, 68f), colMethod, line1Y, cellTextPaint)

                    val typeColor = if (row.type == TransactionType.INCOME) incomeGreen else expenseRed
                    val typeP = Paint(cellTextPaint).apply {
                        color = typeColor
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                    canvas.drawText(row.type.label, colType, line1Y, typeP)

                    val signedAmount = if (row.type == TransactionType.INCOME) {
                        "+${MoneyFormatter.formatInr(row.amountPaise)}"
                    } else {
                        "-${MoneyFormatter.formatInr(row.amountPaise)}"
                    }
                    amountPaint.color = typeColor
                    canvas.drawText(signedAmount, colAmountRight, line1Y + 2f, amountPaint)

                    canvas.drawLine(MARGIN, cursorY + rowHeight, PAGE_WIDTH - MARGIN, cursorY + rowHeight, dividerPaint)
                    cursorY += rowHeight
                }
            }

            // Build exact breakdown lines for the right-aligned Bill Summary box
            data class SummaryLine(val label: String, val valueText: String, val color: Int)
            val upperLines = mutableListOf<SummaryLine>()

            val budgetModePrimary = billData.primaryFundsLabel == "MONTHLY BUDGET" && billData.overallBudgetPaise != null
            if (budgetModePrimary) {
                val budgetTitle = billData.budgetPeriodLabel?.let { "Monthly Budget ($it)" } ?: "Monthly Budget"
                upperLines.add(SummaryLine(budgetTitle, MoneyFormatter.formatInr(billData.overallBudgetPaise!!), incomeGreen))
                if (billData.isSingleReceipt) {
                    upperLines.add(SummaryLine("This Expense", MoneyFormatter.formatInr(billData.totalExpensePaise), expenseRed))
                    val monthSpent = billData.budgetSpentPaise ?: billData.totalExpensePaise
                    if (monthSpent != billData.totalExpensePaise) {
                        upperLines.add(SummaryLine("Total Month Expenses", MoneyFormatter.formatInr(monthSpent), expenseRed))
                    }
                } else {
                    upperLines.add(SummaryLine("Total Expenses", MoneyFormatter.formatInr(billData.totalExpensePaise), expenseRed))
                    val monthSpent = billData.budgetSpentPaise
                    if (monthSpent != null && monthSpent != billData.totalExpensePaise) {
                        upperLines.add(SummaryLine("Total Month Spent", MoneyFormatter.formatInr(monthSpent), expenseRed))
                    }
                }
            } else {
                if (billData.initialBalancePaise > 0L && !billData.isSingleReceipt) {
                    upperLines.add(
                        SummaryLine(
                            "Initial Wallet Balance",
                            MoneyFormatter.formatInr(billData.initialBalancePaise),
                            incomeGreen
                        )
                    )
                    upperLines.add(
                        SummaryLine(
                            "Total Income",
                            MoneyFormatter.formatInr(billData.walletTotalIncomePaise ?: billData.totalIncomePaise),
                            incomeGreen
                        )
                    )
                } else {
                    upperLines.add(
                        SummaryLine(
                            if (billData.primaryFundsLabel == "BALANCE BEFORE") "Balance Before" else "Total Income",
                            MoneyFormatter.formatInr(billData.primaryFundsPaise),
                            incomeGreen
                        )
                    )
                }
                upperLines.add(
                    SummaryLine(
                        if (billData.isSingleReceipt) "This Expense" else "Total Expenses",
                        MoneyFormatter.formatInr(billData.totalExpensePaise),
                        expenseRed
                    )
                )
                if (billData.overallBudgetPaise != null && billData.budgetRemainingPaise != null) {
                    val budgetLabel = billData.budgetPeriodLabel?.let { "Budget ($it)" } ?: "Monthly Budget"
                    upperLines.add(SummaryLine(budgetLabel, MoneyFormatter.formatInr(billData.overallBudgetPaise), darkInk))
                    val bRem = billData.budgetRemainingPaise
                    upperLines.add(
                        SummaryLine(
                            "Budget Remaining",
                            MoneyFormatter.formatInr(bRem),
                            if (bRem >= 0L) accentColorArgb else expenseRed
                        )
                    )
                }
            }

            val totalBoxHeight = 14f + (upperLines.size * 17f) + 12f + 24f

            // Grand Total Bill Summary + Top Categories Block
            val categoriesHeight = if (billData.includeCategorySummary && billData.topExpenseCategories.isNotEmpty()) {
                28f + (billData.topExpenseCategories.size * 15f)
            } else {
                0f
            }
            val summaryBlockHeight = 18f + categoriesHeight + totalBoxHeight
            if (cursorY + summaryBlockHeight > contentBottomLimit) {
                startNewPage(isFirstPage = false)
            }

            cursorY += 14f

            // Category Breakdown (optional)
            if (billData.includeCategorySummary && billData.topExpenseCategories.isNotEmpty()) {
                canvas.drawText("TOP EXPENSE CATEGORIES", MARGIN + 4f, cursorY + 10f, labelPaint)
                cursorY += 18f
                billData.topExpenseCategories.forEach { cat ->
                    val sharePct = if (billData.totalExpensePaise > 0L) {
                        ((cat.totalPaise * 100L) / billData.totalExpensePaise).toInt()
                    } else {
                        0
                    }
                    canvas.drawText(
                        "${cat.categoryName} (${cat.count} tx · $sharePct%)",
                        MARGIN + 8f,
                        cursorY + 10f,
                        cellTextPaint
                    )
                    val amtP = Paint(amountPaint).apply { color = darkInk }
                    canvas.drawText(
                        MoneyFormatter.formatInr(cat.totalPaise),
                        PAGE_WIDTH - MARGIN - 8f,
                        cursorY + 10f,
                        amtP
                    )
                    cursorY += 15f
                }
                cursorY += 10f
            }

            // Bill Grand Total Box (right-aligned invoice footer style)
            val totalBoxW = 264f
            val totalBoxLeft = PAGE_WIDTH - MARGIN - totalBoxW
            val totalBoxRect = RectF(totalBoxLeft, cursorY, PAGE_WIDTH - MARGIN, cursorY + totalBoxHeight)
            canvas.drawRoundRect(totalBoxRect, 10f, 10f, cardBgPaint)
            canvas.drawRoundRect(totalBoxRect, 10f, 10f, borderPaint)

            val rightValX = PAGE_WIDTH - MARGIN - 12f
            var lineY = cursorY + 19f
            upperLines.forEach { item ->
                canvas.drawText(fitText(item.label, cellSubPaint, 146f), totalBoxLeft + 12f, lineY, cellSubPaint)
                amountPaint.color = item.color
                canvas.drawText(item.valueText, rightValX, lineY, amountPaint)
                lineY += 17f
            }

            val dividerY = lineY - 7f
            canvas.drawLine(totalBoxLeft + 10f, dividerY, PAGE_WIDTH - MARGIN - 10f, dividerY, dividerPaint)

            val finalY = dividerY + 19f
            val netLabelP = Paint(tableHeaderTextPaint).apply { textSize = 9.8f }
            val netAmtP = Paint(valuePaint).apply {
                textSize = 11.5f
                textAlign = Paint.Align.RIGHT
                color = if (billData.remainingAmountPaise >= 0L) accentColorArgb else expenseRed
            }
            val finalLabel = if (billData.remainingAmountPaise < 0L && budgetModePrimary) {
                "Over Budget"
            } else {
                "Remaining Balance"
            }
            canvas.drawText(finalLabel, totalBoxLeft + 12f, finalY, netLabelP)
            canvas.drawText(
                MoneyFormatter.formatInr(billData.remainingAmountPaise),
                rightValX,
                finalY,
                netAmtP
            )

            // Stamp/Verification Note on the left of the totals box
            canvas.drawText("ELECTRONICALLY GENERATED STATEMENT", MARGIN + 4f, cursorY + 20f, labelPaint)
            canvas.drawText("Created locally on device by SpendWise.", MARGIN + 4f, cursorY + 34f, cellSubPaint)
            canvas.drawText("All amounts stored in exact whole INR paise.", MARGIN + 4f, cursorY + 46f, cellSubPaint)
            canvas.drawText("No cloud upload or third-party sharing.", MARGIN + 4f, cursorY + 58f, cellSubPaint)

            drawFooter(canvas, pageNumber)
            document.finishPage(currentPage)
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    private fun fitText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        val ellipsisWidth = paint.measureText(ellipsis)
        var end = text.length
        while (end > 1 && paint.measureText(text, 0, end) + ellipsisWidth > maxWidth) {
            end--
        }
        return text.substring(0, end).trimEnd() + ellipsis
    }
}
