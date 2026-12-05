package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.model.LedgerMember
import com.example.data.model.LedgerTransaction
import com.example.data.model.UserSettings
import com.example.data.model.computeTotals
import com.example.data.model.excludeTransfers
import com.example.data.model.formatCurrency
import com.example.data.model.todayIso
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class BackupPayload(
    val members: List<LedgerMember>,
    val transactions: List<LedgerTransaction>,
    val currency: String,
    val darkMode: Boolean
)

object ExportHelper {

    fun buildBackupJson(
        transactions: List<LedgerTransaction>,
        members: List<LedgerMember>,
        settings: UserSettings
    ): String {
        val root = JSONObject()
        val txnArr = JSONArray()
        transactions.forEach { t ->
            txnArr.put(JSONObject().apply {
                put("id", t.id)
                put("date", t.date)
                put("time", t.time)
                put("member", t.member)
                put("type", t.type)
                put("category", t.category)
                put("mode", t.mode)
                put("amount", t.amount)
                put("notes", t.notes)
                if (!t.transferId.isNullOrBlank()) put("transferId", t.transferId)
                if (!t.transferPeer.isNullOrBlank()) put("transferPeer", t.transferPeer)
            })
        }
        val memArr = JSONArray()
        members.forEach { m ->
            memArr.put(JSONObject().apply {
                put("id", m.id)
                put("name", m.name)
                put("active", m.active)
                if (!m.avatarData.isNullOrBlank()) put("avatar", m.avatarData)
            })
        }
        val setObj = JSONObject().apply {
            put("currency", settings.currency)
            put("darkMode", settings.darkMode)
        }
        root.put("transactions", txnArr)
        root.put("members", memArr)
        root.put("settings", setObj)
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))
        return root.toString(2)
    }

    fun parseBackupJson(jsonText: String): BackupPayload {
        val root = JSONObject(jsonText)
        val members = mutableListOf<LedgerMember>()
        val memArr = root.optJSONArray("members")
        if (memArr != null) {
            for (i in 0 until memArr.length()) {
                val obj = memArr.getJSONObject(i)
                val avatar = obj.optString("avatar", "").ifBlank { obj.optString("avatarData", "") }
                members.add(
                    LedgerMember(
                        id = obj.optString("id", "m${i + 1}"),
                        name = obj.optString("name", "Member"),
                        active = obj.optBoolean("active", true),
                        avatarData = avatar.ifBlank { null }
                    )
                )
            }
        }
        val transactions = mutableListOf<LedgerTransaction>()
        val txnArr = root.optJSONArray("transactions")
        if (txnArr != null) {
            for (i in 0 until txnArr.length()) {
                val obj = txnArr.getJSONObject(i)
                transactions.add(
                    LedgerTransaction(
                        id = obj.optString("id", "TXN-$i"),
                        date = obj.optString("date", todayIso()),
                        time = obj.optString("time", "12:00"),
                        member = obj.optString("member", "Other"),
                        type = obj.optString("type", "Expense"),
                        category = obj.optString("category", "Other"),
                        mode = obj.optString("mode", "Cash"),
                        amount = obj.optDouble("amount", 0.0),
                        notes = obj.optString("notes", ""),
                        transferId = obj.optString("transferId", "").ifBlank { null },
                        transferPeer = obj.optString("transferPeer", "").ifBlank { null }
                    )
                )
            }
        }
        val setObj = root.optJSONObject("settings")
        val currency = setObj?.optString("currency", "₹") ?: "₹"
        val darkMode = setObj?.optBoolean("darkMode", false) ?: false
        return BackupPayload(members, transactions, currency, darkMode)
    }

    fun writeExcelBytes(transactions: List<LedgerTransaction>): ByteArray {
        val sorted = transactions.sortedBy { it.date + it.time }
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun addEntry(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            addEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""
            )

            addEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )

            addEntry(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Sheet1" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""
            )

            addEntry(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
            )

            addEntry(
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="1">
    <numFmt numFmtId="164" formatCode="#,##0.00"/>
  </numFmts>
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="13"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF002060"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFD9D9D9"/></left>
      <right style="thin"><color rgb="FFD9D9D9"/></right>
      <top style="thin"><color rgb="FFD9D9D9"/></top>
      <bottom style="thin"><color rgb="FFD9D9D9"/></bottom>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="4">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
      <alignment horizontal="center" vertical="center" wrapText="1"/>
    </xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1" applyAlignment="1">
      <alignment horizontal="center" vertical="center"/>
    </xf>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="1" applyNumberFormat="1" applyBorder="1" applyAlignment="1">
      <alignment horizontal="right" vertical="center"/>
    </xf>
  </cellXfs>
</styleSheet>"""
            )

            val sb = StringBuilder()
            sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
            sb.append("""<cols>""")
            val widths = listOf(27.27, 19.73, 17.73, 18.36, 16.18, 20.0, 16.0, 16.0, 16.0, 16.45)
            widths.forEachIndexed { idx, w ->
                sb.append("""<col min="${idx + 1}" max="${idx + 1}" width="$w" customWidth="1"/>""")
            }
            sb.append("""</cols><sheetData>""")

            val headers = listOf(
                "TRANSACTION ID", "Date", "Time", "TRANSACTION TYPE", "Transaction Mode",
                "Notes {Optional}", "Family Member", "Expense", "Income", "Balance"
            )
            sb.append("""<row r="1" ht="36" customHeight="1">""")
            headers.forEachIndexed { colIdx, h ->
                val ref = "${'A' + colIdx}1"
                sb.append("""<c r="$ref" t="inlineStr" s="1"><is><t>${escapeXml(h)}</t></is></c>""")
            }
            sb.append("""</row>""")

            var running = 0.0
            sorted.forEachIndexed { index, t ->
                val rowNum = index + 2
                running += if (t.type == "Income") t.amount else -t.amount
                sb.append("""<row r="$rowNum">""")
                val strCells = listOf(
                    t.id to 2,
                    t.date to 2,
                    t.time to 2,
                    t.type to 2,
                    t.mode to 2,
                    t.notes to 0,
                    t.member to 2
                )
                strCells.forEachIndexed { colIdx, pair ->
                    val ref = "${'A' + colIdx}$rowNum"
                    sb.append("""<c r="$ref" t="inlineStr" s="${pair.second}"><is><t>${escapeXml(pair.first)}</t></is></c>""")
                }
                if (t.type == "Expense") {
                    sb.append("""<c r="H$rowNum" s="3"><v>${t.amount}</v></c>""")
                    sb.append("""<c r="I$rowNum" s="3"/>""")
                } else {
                    sb.append("""<c r="H$rowNum" s="3"/>""")
                    sb.append("""<c r="I$rowNum" s="3"><v>${t.amount}</v></c>""")
                }
                sb.append("""<c r="J$rowNum" s="3"><v>$running</v></c>""")
                sb.append("""</row>""")
            }
            sb.append("""</sheetData></worksheet>""")
            addEntry("xl/worksheets/sheet1.xml", sb.toString())
        }
        return baos.toByteArray()
    }

    fun writePdfBytes(
        transactions: List<LedgerTransaction>,
        currencySymbol: String
    ): ByteArray {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val totals = computeTotals(excludeTransfers(transactions))
        val sorted = transactions.sortedByDescending { it.date + it.time }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B6B3A")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#55665C")
            textSize = 10f
        }
        val summaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#152118")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerBgPaint = Paint().apply { color = Color.parseColor("#E4F4EA") }
        val cellTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#152118")
            textSize = 9f
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD8CF")
            strokeWidth = 0.8f
            style = Paint.Style.STROKE
        }

        val colStarts = floatArrayOf(36f, 118f, 178f, 240f, 290f, 360f, 435f)
        val colTitles = listOf("ID", "Date", "Member", "Type", "Category", "Amount", "Notes")

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas: Canvas = page.canvas
        var y = 46f

        canvas.drawText("Ghar Khata — Report", margin, y, titlePaint)
        y += 18f
        val nowStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())
        canvas.drawText("Generated: $nowStr", margin, y, subPaint)
        y += 20f
        canvas.drawText(
            "Income: ${formatCurrency(totals.income, currencySymbol)}   " +
                "Expense: ${formatCurrency(totals.expense, currencySymbol)}   " +
                "Balance: ${formatCurrency(totals.balance, currencySymbol)}",
            margin, y, summaryPaint
        )
        y += 22f

        fun drawHeader(c: Canvas, topY: Float): Float {
            c.drawRect(margin, topY, pageWidth - margin, topY + 20f, headerBgPaint)
            c.drawRect(margin, topY, pageWidth - margin, topY + 20f, borderPaint)
            colTitles.forEachIndexed { idx, title ->
                c.drawText(title, colStarts[idx] + 4f, topY + 13f, summaryPaint.apply { textSize = 9.5f })
            }
            return topY + 20f
        }

        y = drawHeader(canvas, y)

        sorted.forEach { t ->
            if (y > pageHeight - 48f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = drawHeader(canvas, 40f)
            }
            val rowH = 19f
            canvas.drawRect(margin, y, pageWidth - margin, y + rowH, borderPaint)
            val rowVals = listOf(
                t.id.take(14),
                t.date,
                t.member.take(11),
                t.type,
                t.category.take(13),
                formatCurrency(t.amount, currencySymbol),
                t.notes.take(24)
            )
            rowVals.forEachIndexed { idx, v ->
                canvas.drawText(v, colStarts[idx] + 4f, y + 13f, cellTextPaint)
            }
            y += rowH
        }
        doc.finishPage(page)

        val baos = ByteArrayOutputStream()
        doc.writeTo(baos)
        doc.close()
        return baos.toByteArray()
    }

    fun shareExportFile(
        context: Context,
        filename: String,
        mimeType: String,
        bytes: ByteArray
    ) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, filename)
        FileOutputStream(file).use { it.write(bytes) }
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export $filename"))
    }

    fun decodeAndCropAvatarDataUri(context: Context, uri: Uri): String? {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val original = input.use { BitmapFactory.decodeStream(it) } ?: return null
            val side = minOf(original.width, original.height)
            val x = (original.width - side) / 2
            val y = (original.height - side) / 2
            val square = Bitmap.createBitmap(original, x, y, side, side)
            val scaled = Bitmap.createScaledBitmap(square, 180, 180, true)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, baos)
            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            if (square !== original) square.recycle()
            if (scaled !== square) scaled.recycle()
            original.recycle()
            "data:image/jpeg;base64,$b64"
        } catch (_: Exception) {
            null
        }
    }

    fun decodeAvatarBitmap(dataUri: String?): Bitmap? {
        if (dataUri.isNullOrBlank()) return null
        return try {
            val raw = dataUri.substringAfter("base64,", dataUri)
            val bytes = Base64.decode(raw, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
