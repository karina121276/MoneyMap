package com.thecorporatedeveloper.moneymap.importer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.thecorporatedeveloper.moneymap.core.model.TransactionType
import com.thecorporatedeveloper.moneymap.data.entity.TransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong

enum class CandidateStatus {
    NEW,
    POSSIBLE_DUPLICATE,
    NEED_REVIEW,
    FAILED
}

data class StatementCandidate(
    val tempId: String,
    var isSelected: Boolean = true,
    var dateEpochMillis: Long,
    var dateFormatted: String,
    var merchantOrDescription: String,
    var categoryName: String,
    var transactionType: TransactionType,
    var amountPaise: Long,
    var referenceId: String? = null,
    var accountName: String = "",
    var status: CandidateStatus = CandidateStatus.NEW,
    var matchScorePercent: Int = 0,
    var matchedExistingTransactionId: Long? = null,
    var failureReason: String? = null
)

data class StatementParseResult(
    val fileName: String,
    val fileSizeFormatted: String,
    val pageCount: Int,
    val totalCount: Int,
    val validCount: Int,
    val needReviewCount: Int,
    val duplicateCount: Int,
    val failedCount: Int,
    val candidates: List<StatementCandidate>,
    val errorMessage: String? = null
)

object PdfStatementParser {

    private const val MAX_PDF_PAGES = 12

    private val datePatterns = listOf(
        Regex("""\b(\d{1,2}[/-]\d{1,2}[/-]\d{2,4})\b"""),
        Regex("""\b(\d{1,2}\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\s+\d{2,4})\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(\d{4}-\d{2}-\d{2})\b""")
    )

    private val amountPattern = Regex(
        """(?:(?:₹|INR|Rs\.?)\s*)?\b(\d{1,3}(?:,\d{2,3})+(?:\.\d{1,2})?|\d+\.\d{1,2}|\d{2,9})\b(?:\s*(Dr|Cr|DR|CR)\b)?"""
    )

    private val refPattern = Regex(
        """(?:UTR|Ref(?:erence)?(?:\s*No\.?)?|Txn(?:\s*ID)?|IMPS|NEFT|UPI)[/:\s#-]*([A-Za-z0-9]{8,24})""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Renders PDF pages on-device using Android's PdfRenderer and runs local ML Kit Text Recognition
     * to extract real statement lines with zero cloud uploads and zero fabricated sample data.
     */
    suspend fun extractAndParsePdfUri(
        context: Context,
        uri: Uri,
        existingTransactions: List<TransactionEntity>
    ): StatementParseResult = withContext(Dispatchers.IO) {
        val fileName = resolveDisplayName(context, uri) ?: "Bank_Statement.pdf"
        val cacheFile = File(context.cacheDir, "statement_${System.currentTimeMillis()}.pdf")

        try {
            var byteCount = 0L
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(cacheFile).use { output ->
                    byteCount = input.copyTo(output)
                }
            } ?: return@withContext emptyResult(
                fileName = fileName,
                fileSize = "0 KB",
                pageCount = 0,
                error = "Could not open the selected PDF file."
            )

            val fileSizeFormatted = formatBytes(byteCount)
            val pfd = android.os.ParcelFileDescriptor.open(cacheFile, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
            val extractedBuilder = StringBuilder()
            var totalPages = 0

            pfd.use { descriptor ->
                val renderer = try {
                    PdfRenderer(descriptor)
                } catch (e: SecurityException) {
                    return@withContext emptyResult(
                        fileName = fileName,
                        fileSize = fileSizeFormatted,
                        pageCount = 0,
                        error = "This PDF is password-protected. Please unlock it first before importing."
                    )
                } catch (e: Exception) {
                    return@withContext emptyResult(
                        fileName = fileName,
                        fileSize = fileSizeFormatted,
                        pageCount = 0,
                        error = "This file is not a valid readable PDF statement."
                    )
                }

                renderer.use { pdf ->
                    totalPages = pdf.pageCount
                    val pagesToScan = minOf(totalPages, MAX_PDF_PAGES)
                    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

                    for (i in 0 until pagesToScan) {
                        val page = pdf.openPage(i)
                        page.use { p ->
                            val scale = 2
                            val width = (p.width * scale).coerceIn(600, 2200)
                            val height = (p.height * scale).coerceIn(800, 3000)
                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            try {
                                bitmap.eraseColor(Color.WHITE)
                                p.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                val inputImage = InputImage.fromBitmap(bitmap, 0)
                                val visionText = Tasks.await(recognizer.process(inputImage), 15, TimeUnit.SECONDS)
                                if (visionText.text.isNotBlank()) {
                                    extractedBuilder.appendLine(visionText.text)
                                }
                            } catch (_: Throwable) {
                                // Skip page if OCR engine fails on this page
                            } finally {
                                bitmap.recycle()
                            }
                        }
                    }
                }
            }

            val rawText = extractedBuilder.toString()
            if (rawText.isBlank()) {
                return@withContext emptyResult(
                    fileName = fileName,
                    fileSize = fileSizeFormatted,
                    pageCount = totalPages,
                    error = "No readable transaction text was detected in this PDF statement."
                )
            }

            parseStatementText(
                fileName = fileName,
                content = rawText,
                existingTransactions = existingTransactions,
                fileSizeFormatted = fileSizeFormatted,
                pageCount = totalPages
            )
        } catch (e: Exception) {
            emptyResult(
                fileName = fileName,
                fileSize = "Unknown",
                pageCount = 0,
                error = e.localizedMessage ?: "Failed to read PDF statement."
            )
        } finally {
            cacheFile.delete()
        }
    }

    /**
     * Parses real statement lines from extracted text into structured candidate transactions.
     * Never fabricates sample transactions when input text is empty or unparseable.
     */
    fun parseStatementText(
        fileName: String,
        content: String,
        existingTransactions: List<TransactionEntity>,
        fileSizeFormatted: String = formatBytes(content.toByteArray().size.toLong()),
        pageCount: Int = 1
    ): StatementParseResult {
        val candidates = mutableListOf<StatementCandidate>()
        val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val displayDateFmt = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)

        var idx = 1
        for (line in lines) {
            // Skip common statement table headers and balance-only summary lines
            val lower = line.lowercase(Locale.ENGLISH)
            if (lower.startsWith("date ") && (lower.contains("narration") || lower.contains("particulars") || lower.contains("description"))) {
                continue
            }
            if (lower.contains("opening balance") || lower.contains("closing balance") || lower.contains("statement summary")) {
                continue
            }

            val dateMatch = datePatterns.firstNotNullOfOrNull { it.find(line) } ?: continue
            val parsedEpoch = parseDateMillis(dateMatch.groupValues[1]) ?: continue

            val remaining = line.removeRange(dateMatch.range).trim()
            val amountMatches = amountPattern.findAll(remaining).toList()
            if (amountMatches.isEmpty()) continue

            // Pick the primary transaction amount (first plausible monetary value before any trailing running balance)
            val chosenMatch = amountMatches.firstOrNull { m ->
                val rawNum = m.groupValues[1].replace(",", "")
                val d = rawNum.toDoubleOrNull()
                d != null && d > 0.0 && d < 100_000_000.0
            } ?: continue

            val amountDouble = chosenMatch.groupValues[1].replace(",", "").toDoubleOrNull() ?: continue
            val amountPaise = (amountDouble * 100.0).roundToLong()
            if (amountPaise <= 0L) continue

            val drCrToken = chosenMatch.groupValues.getOrNull(2)?.uppercase(Locale.ENGLISH).orEmpty()
            val isCredit = when {
                drCrToken == "CR" -> true
                drCrToken == "DR" -> false
                lower.contains(" cr ") || lower.endsWith(" cr") || lower.contains("credit") ||
                    lower.contains("salary") || lower.contains("deposit") || lower.contains("refund") ||
                    lower.contains("received") -> true
                else -> false
            }
            val txType = if (isCredit) TransactionType.INCOME else TransactionType.EXPENSE

            val refMatch = refPattern.find(remaining)
            val refId = refMatch?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }

            val cleanedDesc = remaining
                .replace(chosenMatch.value, " ")
                .replace(Regex("""\b(?:DR|CR)\b""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\s+"""), " ")
                .trim(' ', '-', '|', ',', '.')
                .ifBlank { if (isCredit) "Bank Credit" else "Bank Debit" }
                .take(72)

            val suggestedCategory = SmartEntryParser.suggestCategory(cleanedDesc, line)

            val duplicate = existingTransactions.find { existing ->
                val refMatchHit = !refId.isNullOrBlank() && existing.referenceId == refId
                val amtDateHit = existing.amountPaise == amountPaise &&
                    kotlin.math.abs(existing.dateEpochMillis - parsedEpoch) <= 2 * 86_400_000L
                refMatchHit || (amtDateHit && existing.merchantOrPayee.equals(cleanedDesc, ignoreCase = true))
            }

            val status = when {
                duplicate != null -> CandidateStatus.POSSIBLE_DUPLICATE
                cleanedDesc == "Bank Debit" || cleanedDesc == "Bank Credit" -> CandidateStatus.NEED_REVIEW
                else -> CandidateStatus.NEW
            }

            candidates.add(
                StatementCandidate(
                    tempId = "cand_$idx",
                    isSelected = status != CandidateStatus.POSSIBLE_DUPLICATE,
                    dateEpochMillis = parsedEpoch,
                    dateFormatted = displayDateFmt.format(Date(parsedEpoch)),
                    merchantOrDescription = cleanedDesc,
                    categoryName = suggestedCategory,
                    transactionType = txType,
                    amountPaise = amountPaise,
                    referenceId = refId,
                    accountName = "",
                    status = status,
                    matchScorePercent = if (duplicate != null) 95 else 0,
                    matchedExistingTransactionId = duplicate?.id
                )
            )
            idx++
        }

        val total = candidates.size
        val duplicates = candidates.count { it.status == CandidateStatus.POSSIBLE_DUPLICATE }
        val needReview = candidates.count { it.status == CandidateStatus.NEED_REVIEW }
        val valid = candidates.count { it.status == CandidateStatus.NEW }

        return StatementParseResult(
            fileName = fileName,
            fileSizeFormatted = fileSizeFormatted,
            pageCount = pageCount,
            totalCount = total,
            validCount = valid,
            needReviewCount = needReview,
            duplicateCount = duplicates,
            failedCount = 0,
            candidates = candidates,
            errorMessage = if (candidates.isEmpty()) {
                "No recognizable transaction lines were found in '$fileName'. You can add entries manually or scan a payment screenshot."
            } else {
                null
            }
        )
    }

    private fun parseDateMillis(raw: String): Long? {
        val cleaned = raw.trim().replace(Regex("""\s+"""), " ")
        val formatters = listOf(
            DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d/M/yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d-M-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd/MM/yy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd-MM-yy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH),
            DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d MMM yyyy").toFormatter(Locale.ENGLISH),
            DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d MMMM yyyy").toFormatter(Locale.ENGLISH),
            DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d MMM yy").toFormatter(Locale.ENGLISH)
        )
        for (fmt in formatters) {
            try {
                val ld = LocalDate.parse(cleaned, fmt)
                return ld.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            } catch (_: Exception) {
                // Try next pattern
            }
        }
        return null
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            uri.lastPathSegment
        }
    }

    private fun formatBytes(bytes: Long): String {
        return when {
            bytes >= 1024L * 1024L -> String.format(Locale.ENGLISH, "%.1f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> "${bytes / 1024L} KB"
            else -> "$bytes B"
        }
    }

    private fun emptyResult(
        fileName: String,
        fileSize: String,
        pageCount: Int,
        error: String
    ) = StatementParseResult(
        fileName = fileName,
        fileSizeFormatted = fileSize,
        pageCount = pageCount,
        totalCount = 0,
        validCount = 0,
        needReviewCount = 0,
        duplicateCount = 0,
        failedCount = 0,
        candidates = emptyList(),
        errorMessage = error
    )
}
