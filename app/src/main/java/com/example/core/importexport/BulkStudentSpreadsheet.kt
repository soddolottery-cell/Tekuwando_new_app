package com.example.core.importexport

import com.example.core.network.JsonParsers
import com.example.core.network.RegisterStudentRequest
import com.example.core.network.Student
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory

enum class BulkImportRowStatus(val label: String) {
    VALID("Valid"),
    INVALID("Invalid"),
    DUPLICATE_IN_FILE("Duplicate in File"),
    ALREADY_REGISTERED("Already Exists")
}

enum class BulkRegistrationState(val label: String) {
    PENDING("Ready"),
    IMPORTING("Importing"),
    SUCCEEDED("Registered"),
    FAILED("Failed")
}

data class BulkStudentImportRow(
    val rowNumber: Int,
    val fullName: String,
    val phone: String,
    val dateOfBirth: String,
    val gender: String,
    val emergencyContact: String,
    val emergencyPhone: String,
    val notes: String,
    val status: BulkImportRowStatus = BulkImportRowStatus.VALID,
    val validationErrors: List<String> = emptyList(),
    val registrationState: BulkRegistrationState = BulkRegistrationState.PENDING,
    val createdStudentId: String = "",
    val registrationError: String? = null
) {
    val isImportable: Boolean
        get() = status == BulkImportRowStatus.VALID &&
            registrationState != BulkRegistrationState.SUCCEEDED
}

data class SpreadsheetParseResult(
    val fileName: String,
    val formatLabel: String,
    val rows: List<BulkStudentImportRow>,
    val parseError: String? = null
)

object BulkStudentSpreadsheet {

    val TEMPLATE_HEADERS: List<String> = listOf(
        "Full Name",
        "Phone Number",
        "Date of Birth (YYYY-MM-DD)",
        "Gender (MALE/FEMALE)",
        "Emergency Contact Name",
        "Emergency Contact Phone",
        "Notes"
    )

    private val ISO_DATE_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")
    private val EXCEL_SERIAL_REGEX = Regex("""^\d+(\.\d+)?$""")

    fun generateCsvTemplate(): ByteArray {
        val line = TEMPLATE_HEADERS.joinToString(",") { escapeCsv(it) } + "\r\n"
        return line.toByteArray(StandardCharsets.UTF_8)
    }

    fun generateXlsxTemplate(): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            writeZipEntry(
                zip,
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""
            )
            writeZipEntry(
                zip,
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )
            writeZipEntry(
                zip,
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Students" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""
            )
            writeZipEntry(
                zip,
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""
            )
            val cellsXml = TEMPLATE_HEADERS.mapIndexed { idx, header ->
                val ref = "${columnLetters(idx)}1"
                """<c r="$ref" t="inlineStr"><is><t>${escapeXml(header)}</t></is></c>"""
            }.joinToString("")
            writeZipEntry(
                zip,
                "xl/worksheets/sheet1.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <cols>
    <col min="1" max="1" width="24" customWidth="1"/>
    <col min="2" max="2" width="18" customWidth="1"/>
    <col min="3" max="3" width="26" customWidth="1"/>
    <col min="4" max="4" width="22" customWidth="1"/>
    <col min="5" max="5" width="24" customWidth="1"/>
    <col min="6" max="6" width="24" customWidth="1"/>
    <col min="7" max="7" width="28" customWidth="1"/>
  </cols>
  <sheetData>
    <row r="1">$cellsXml</row>
  </sheetData>
</worksheet>"""
            )
        }
        return baos.toByteArray()
    }

    fun parseSpreadsheet(
        fileName: String,
        bytes: ByteArray,
        existingStudents: List<Student> = emptyList()
    ): SpreadsheetParseResult {
        if (bytes.isEmpty()) {
            return SpreadsheetParseResult(
                fileName = fileName,
                formatLabel = detectFormat(fileName, bytes),
                rows = emptyList(),
                parseError = "The selected file is empty."
            )
        }

        val isZip = bytes.size >= 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
        val formatLabel = when {
            isZip || fileName.lowercase(Locale.US).endsWith(".xlsx") -> "XLSX"
            fileName.lowercase(Locale.US).endsWith(".xls") -> "XLS (Unsupported binary)"
            else -> "CSV"
        }

        if (formatLabel == "XLS (Unsupported binary)") {
            return SpreadsheetParseResult(
                fileName = fileName,
                formatLabel = formatLabel,
                rows = emptyList(),
                parseError = "Legacy .xls files are not supported. Save the spreadsheet as .xlsx or .csv and retry."
            )
        }

        return try {
            val rawTable = if (formatLabel == "XLSX") {
                parseXlsxRows(bytes)
            } else {
                parseCsvRows(String(bytes, StandardCharsets.UTF_8))
            }

            if (rawTable.isEmpty()) {
                return SpreadsheetParseResult(
                    fileName = fileName,
                    formatLabel = formatLabel,
                    rows = emptyList(),
                    parseError = "No rows were found in $fileName."
                )
            }

            val parsedRows = mapTableToStudentRows(rawTable)
            val validated = revalidateRows(parsedRows, existingStudents)
            val error = if (validated.isEmpty()) {
                "No student rows found below the header row. Fill in student rows and import again."
            } else {
                null
            }
            SpreadsheetParseResult(
                fileName = fileName,
                formatLabel = formatLabel,
                rows = validated,
                parseError = error
            )
        } catch (t: Throwable) {
            SpreadsheetParseResult(
                fileName = fileName,
                formatLabel = formatLabel,
                rows = emptyList(),
                parseError = "Could not read $fileName (${t.message ?: "invalid spreadsheet format"})."
            )
        }
    }

    fun revalidateRows(
        rows: List<BulkStudentImportRow>,
        existingStudents: List<Student>
    ): List<BulkStudentImportRow> {
        val existingByPhone = mutableMapOf<String, Student>()
        existingStudents.forEach { student ->
            val key = normalizePhoneKey(student.phone)
            if (key.isNotBlank()) {
                existingByPhone.putIfAbsent(key, student)
            }
        }

        val seenInFile = mutableMapOf<String, Int>()
        return rows.map { row ->
            // Already-registered students in current batch should remain SUCCEEDED cleanly
            if (row.registrationState == BulkRegistrationState.SUCCEEDED) {
                return@map row.copy(
                    status = BulkImportRowStatus.VALID,
                    validationErrors = emptyList()
                )
            }

            val errors = validateSingleRowFields(row).toMutableList()
            val phoneKey = normalizePhoneKey(row.phone)
            var resolvedStatus = if (errors.isEmpty()) {
                BulkImportRowStatus.VALID
            } else {
                BulkImportRowStatus.INVALID
            }

            if (phoneKey.isNotBlank()) {
                val existingMatch = existingByPhone[phoneKey]
                val firstSeenRow = seenInFile.putIfAbsent(phoneKey, row.rowNumber)
                when {
                    existingMatch != null -> {
                        resolvedStatus = BulkImportRowStatus.ALREADY_REGISTERED
                        errors += "Phone matches existing student ${existingMatch.fullName} (ID ${existingMatch.studentId}). Existing records will not be overwritten."
                    }
                    firstSeenRow != null && firstSeenRow != row.rowNumber -> {
                        resolvedStatus = BulkImportRowStatus.DUPLICATE_IN_FILE
                        errors += "Duplicate phone number of Row $firstSeenRow in this file."
                    }
                }
            }

            row.copy(
                gender = normalizeGenderOrKeep(row.gender),
                status = resolvedStatus,
                validationErrors = errors
            )
        }
    }

    fun validateSingleRowFields(row: BulkStudentImportRow): List<String> {
        val errors = mutableListOf<String>()
        val name = row.fullName.trim()
        val phone = row.phone.trim()
        val dob = normalizeDobValue(row.dateOfBirth)
        val gender = row.gender.trim()
        val emergencyName = row.emergencyContact.trim()
        val emergencyPhone = row.emergencyPhone.trim()

        if (name.length !in 2..100) {
            errors += "Full Name must be 2–100 characters."
        }
        val phoneDigits = phone.filter { it.isDigit() }
        if (phone.isBlank() || phoneDigits.length < 7) {
            errors += "Phone Number is required (at least 7 digits)."
        }
        if (dob.isBlank()) {
            errors += "Date of Birth is required (YYYY-MM-DD)."
        } else if (!isValidIsoDate(dob)) {
            errors += "Date of Birth '$dob' must be valid YYYY-MM-DD."
        }
        if (!isValidGender(gender)) {
            errors += "Gender must be MALE or FEMALE."
        }
        if (emergencyName.length < 2) {
            errors += "Emergency Contact Name is required."
        }
        val emergencyDigits = emergencyPhone.filter { it.isDigit() }
        if (emergencyPhone.isBlank() || emergencyDigits.length < 7) {
            errors += "Emergency Contact Phone is required (at least 7 digits)."
        }
        return errors
    }

    fun toRegisterRequest(row: BulkStudentImportRow): RegisterStudentRequest {
        return RegisterStudentRequest(
            fullName = row.fullName.trim(),
            phone = row.phone.trim(),
            dateOfBirth = normalizeDobValue(row.dateOfBirth),
            gender = JsonParsers.normalizeGenderForApi(row.gender),
            emergencyContact = row.emergencyContact.trim(),
            emergencyPhone = row.emergencyPhone.trim(),
            notes = row.notes.trim()
        )
    }

    fun normalizePhoneKey(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.isBlank()) return ""
        return when {
            digits.startsWith("251") && digits.length >= 12 -> digits.substring(3)
            digits.startsWith("0") && digits.length >= 10 -> digits.substring(1)
            else -> digits
        }
    }

    fun normalizeDobValue(rawDob: String): String {
        val trimmed = rawDob.trim()
        if (trimmed.isEmpty()) return ""
        if (ISO_DATE_REGEX.matches(trimmed)) return trimmed
        if (EXCEL_SERIAL_REGEX.matches(trimmed)) {
            val serial = trimmed.toDoubleOrNull()?.toInt()
            if (serial != null && serial in 1000..100000) {
                return excelSerialToIsoDate(serial)
            }
        }
        return trimmed
    }

    internal fun excelSerialToIsoDate(serial: Int): String {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            clear()
            set(1899, Calendar.DECEMBER, 30, 0, 0, 0)
            add(Calendar.DAY_OF_YEAR, serial)
        }
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(calendar.time)
    }

    private fun isValidIsoDate(raw: String): Boolean {
        if (!ISO_DATE_REGEX.matches(raw)) return false
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            fmt.parse(raw) != null
        } catch (_: ParseException) {
            false
        }
    }

    private fun isValidGender(raw: String): Boolean {
        return when (raw.trim().uppercase(Locale.US)) {
            "MALE", "M", "FEMALE", "F" -> true
            else -> false
        }
    }

    private fun normalizeGenderOrKeep(raw: String): String {
        val trimmed = raw.trim()
        return when (trimmed.uppercase(Locale.US)) {
            "MALE", "M" -> "MALE"
            "FEMALE", "F" -> "FEMALE"
            else -> trimmed
        }
    }

    private fun mapTableToStudentRows(rawTable: List<List<String>>): List<BulkStudentImportRow> {
        val nonBlankRows = rawTable.mapIndexedNotNull { idx, cols ->
            if (cols.all { it.isBlank() }) null else idx + 1 to cols
        }
        if (nonBlankRows.isEmpty()) return emptyList()

        val firstRow = nonBlankRows.first().second
        val headerMapping = detectHeaderMapping(firstRow)
        val hasHeader = headerMapping != null
        val dataRows = if (hasHeader) nonBlankRows.drop(1) else nonBlankRows

        val colFullName = headerMapping?.get("fullName") ?: 0
        val colPhone = headerMapping?.get("phone") ?: 1
        val colDob = headerMapping?.get("dob") ?: 2
        val colGender = headerMapping?.get("gender") ?: 3
        val colEmName = headerMapping?.get("emergencyContact") ?: 4
        val colEmPhone = headerMapping?.get("emergencyPhone") ?: 5
        val colNotes = headerMapping?.get("notes") ?: 6

        return dataRows.map { (sourceRowNum, cols) ->
            val rawDob = cols.getOrNull(colDob).orEmpty()
            val normalizedDob = normalizeDobValue(rawDob)
            BulkStudentImportRow(
                rowNumber = sourceRowNum,
                fullName = cols.getOrNull(colFullName).orEmpty().trim(),
                phone = cols.getOrNull(colPhone).orEmpty().trim(),
                dateOfBirth = normalizedDob,
                gender = normalizeGenderOrKeep(cols.getOrNull(colGender).orEmpty()),
                emergencyContact = cols.getOrNull(colEmName).orEmpty().trim(),
                emergencyPhone = cols.getOrNull(colEmPhone).orEmpty().trim(),
                notes = cols.getOrNull(colNotes).orEmpty().trim()
            )
        }
    }

    private fun detectHeaderMapping(row: List<String>): Map<String, Int>? {
        val normalized = row.map { cell ->
            cell.trim().lowercase(Locale.US).replace(Regex("""[^a-z0-9]"""), "")
        }
        val mapping = mutableMapOf<String, Int>()
        normalized.forEachIndexed { idx, token ->
            when {
                token in setOf("fullname", "name", "studentname") && !mapping.containsKey("fullName") ->
                    mapping["fullName"] = idx
                (token in setOf("phone", "phonenumber", "mobile", "studentphone")) && !mapping.containsKey("phone") ->
                    mapping["phone"] = idx
                (token.startsWith("dateofbirth") || token == "dob" || token == "birthdate") && !mapping.containsKey("dob") ->
                    mapping["dob"] = idx
                (token.startsWith("gender") || token == "sex") && !mapping.containsKey("gender") ->
                    mapping["gender"] = idx
                (token.contains("emergency") && (token.contains("name") || token == "emergencycontact")) && !mapping.containsKey("emergencyContact") ->
                    mapping["emergencyContact"] = idx
                (token.contains("emergency") && token.contains("phone")) && !mapping.containsKey("emergencyPhone") ->
                    mapping["emergencyPhone"] = idx
                token in setOf("notes", "note", "remarks") && !mapping.containsKey("notes") ->
                    mapping["notes"] = idx
            }
        }
        return if (mapping.size >= 3) mapping else null
    }

    internal fun parseCsvRows(rawText: String): List<List<String>> {
        val text = rawText.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow += field.toString()
                        field.clear()
                    }
                    '\r' -> {
                        if (i + 1 < text.length && text[i + 1] == '\n') i++
                        currentRow += field.toString()
                        field.clear()
                        rows += currentRow.toList()
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow += field.toString()
                        field.clear()
                        rows += currentRow.toList()
                        currentRow.clear()
                    }
                    else -> field.append(ch)
                }
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow += field.toString()
            rows += currentRow.toList()
        }
        return rows
    }

    private fun parseXlsxRows(bytes: ByteArray): List<List<String>> {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = zip.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > 12 * 1024 * 1024) {
                            throw IllegalArgumentException("Spreadsheet entry exceeds maximum allowed size")
                        }
                        out.write(buf, 0, read)
                    }
                    entries[entry.name] = out.toByteArray()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val sharedStrings = entries["xl/sharedStrings.xml"]?.let(::parseSharedStrings) ?: emptyList()
        val sheetBytes = entries["xl/worksheets/sheet1.xml"]
            ?: entries.entries
                .filter { it.key.startsWith("xl/worksheets/") && it.key.endsWith(".xml") }
                .minByOrNull { it.key }
                ?.value
            ?: throw IllegalArgumentException("Worksheet XML not found inside .xlsx archive")

        val doc = newXmlBuilder().parse(ByteArrayInputStream(sheetBytes))
        val rowElements = doc.getElementsByTagName("row")
        val table = mutableListOf<List<String>>()
        for (rIdx in 0 until rowElements.length) {
            val rowEl = rowElements.item(rIdx) as? Element ?: continue
            val cellMap = sortedMapOf<Int, String>()
            var nextFallbackCol = 0
            val children = rowEl.childNodes
            for (cIdx in 0 until children.length) {
                val node = children.item(cIdx)
                if (node.nodeType != Node.ELEMENT_NODE || localTagName(node) != "c") continue
                val cellEl = node as Element
                val ref = cellEl.getAttribute("r")
                val colIndex = if (ref.isNotBlank()) columnIndexFromRef(ref) else nextFallbackCol
                nextFallbackCol = colIndex + 1
                val cellValue = extractCellValue(cellEl, sharedStrings)
                cellMap[colIndex] = cellValue
            }
            if (cellMap.isEmpty()) {
                table.add(emptyList())
            } else {
                val maxCol = cellMap.lastKey()
                val rowList = MutableList(maxCol + 1) { "" }
                cellMap.forEach { (col, v) -> rowList[col] = v }
                table.add(rowList)
            }
        }
        return table
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val doc = newXmlBuilder().parse(ByteArrayInputStream(bytes))
        val items = doc.getElementsByTagName("si")
        val result = ArrayList<String>(items.length)
        for (i in 0 until items.length) {
            val si = items.item(i) as? Element ?: continue
            result += collectAllTextNodes(si)
        }
        return result
    }

    private fun extractCellValue(cellEl: Element, sharedStrings: List<String>): String {
        val type = cellEl.getAttribute("t")
        if (type == "inlineStr") {
            val isNodes = cellEl.getElementsByTagName("is")
            if (isNodes.length > 0) {
                return collectAllTextNodes(isNodes.item(0) as Element)
            }
            return collectAllTextNodes(cellEl)
        }
        val vNodes = cellEl.getElementsByTagName("v")
        if (vNodes.length == 0) return ""
        val raw = vNodes.item(0).textContent.orEmpty()
        return when (type) {
            "s" -> {
                val idx = raw.trim().toIntOrNull()
                if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else raw
            }
            "b" -> if (raw.trim() == "1") "TRUE" else "FALSE"
            else -> raw
        }
    }

    private fun collectAllTextNodes(element: Element): String {
        val sb = StringBuilder()
        val tNodes = element.getElementsByTagName("t")
        if (tNodes.length > 0) {
            for (i in 0 until tNodes.length) {
                sb.append(tNodes.item(i).textContent.orEmpty())
            }
            return sb.toString()
        }
        return element.textContent.orEmpty()
    }

    private fun newXmlBuilder() = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = false
        runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
    }.newDocumentBuilder()

    private fun localTagName(node: Node): String {
        val name = node.nodeName.orEmpty()
        val colon = name.indexOf(':')
        return if (colon >= 0) name.substring(colon + 1) else name
    }

    internal fun columnIndexFromRef(ref: String): Int {
        var col = 0
        for (ch in ref.uppercase(Locale.US)) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
            } else {
                break
            }
        }
        return (col - 1).coerceAtLeast(0)
    }

    private fun columnLetters(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A'.code + (n % 26)).toChar())
            n = n / 26 - 1
        }
        return sb.reverse().toString()
    }

    private fun detectFormat(fileName: String, bytes: ByteArray): String {
        val isZip = bytes.size >= 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
        return if (isZip || fileName.lowercase(Locale.US).endsWith(".xlsx")) "XLSX" else "CSV"
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, xmlContent: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(xmlContent.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun escapeCsv(value: String): String {
        return if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun escapeXml(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
