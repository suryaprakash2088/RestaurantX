package com.example.qr

import com.example.domain.model.DiningTable
import com.example.domain.model.Restaurant
import com.example.domain.model.SeatingPreference
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder

enum class TableQrAction {
    AUTO,
    ORDER,
    RESERVE
}

data class ActiveTableContext(
    val restaurantId: String,
    val restaurantName: String,
    val tableCode: String,
    val seatingZone: String
)

data class ResolvedTableQr(
    val restaurant: Restaurant,
    val tableCode: String,
    val diningTable: DiningTable?,
    val seatingPreference: SeatingPreference,
    val requestedAction: TableQrAction,
    val rawPayload: String
)

object TableQrParser {

    fun buildTableQrUri(
        restaurantId: String,
        tableCode: String,
        action: TableQrAction = TableQrAction.AUTO
    ): String {
        val base = "restaurantx://table/${restaurantId.trim()}/${tableCode.trim().uppercase()}"
        return when (action) {
            TableQrAction.ORDER -> "$base?action=order"
            TableQrAction.RESERVE -> "$base?action=reserve"
            TableQrAction.AUTO -> base
        }
    }

    fun parseAndResolve(
        rawPayload: String,
        restaurants: List<Restaurant>,
        diningTables: List<DiningTable>
    ): ResolvedTableQr? {
        val trimmed = rawPayload.trim()
        if (trimmed.isEmpty() || restaurants.isEmpty()) return null

        var parsedRestaurantId: String? = null
        var parsedTableCode: String? = null
        var parsedAction = TableQrAction.AUTO

        // 1. JSON payload: {"restaurantId":"...", "tableCode":"...", "action":"order|reserve"}
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            runCatching {
                val json = JSONObject(trimmed)
                parsedRestaurantId = json.optString("restaurantId").takeIf { it.isNotBlank() }
                    ?: json.optString("restaurant_id").takeIf { it.isNotBlank() }
                parsedTableCode = json.optString("tableCode").takeIf { it.isNotBlank() }
                    ?: json.optString("table").takeIf { it.isNotBlank() }
                    ?: json.optString("tableId").takeIf { it.isNotBlank() }
                parsedAction = parseAction(json.optString("action").ifBlank { json.optString("flow") })
            }
        }

        // 2. URI payload: restaurantx://table/<restaurantId>/<tableCode>?action=order|reserve
        //    or https://restaurantx.app/table/<restaurantId>/<tableCode>?action=order|reserve
        if (parsedTableCode == null && (trimmed.contains("://") || trimmed.startsWith("table/", ignoreCase = true))) {
            runCatching {
                val normalized = if (trimmed.startsWith("table/", ignoreCase = true)) {
                    "restaurantx://$trimmed"
                } else {
                    trimmed
                }
                val uri = URI(normalized)
                val segments = (uri.path ?: "")
                    .split("/")
                    .map { URLDecoder.decode(it, "UTF-8").trim() }
                    .filter { it.isNotBlank() }
                val queryParams = (uri.rawQuery ?: "")
                    .split("&")
                    .mapNotNull { pair ->
                        val idx = pair.indexOf('=')
                        if (idx <= 0) null
                        else URLDecoder.decode(pair.substring(0, idx), "UTF-8") to
                            URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                    }
                    .toMap()
                val host = uri.host.orEmpty()
                if (host.equals("table", ignoreCase = true)) {
                    parsedRestaurantId = segments.getOrNull(0) ?: queryParams["restaurantId"]
                    parsedTableCode = segments.getOrNull(1) ?: queryParams["table"] ?: queryParams["tableCode"]
                } else {
                    val tableIdx = segments.indexOfFirst { it.equals("table", ignoreCase = true) }
                    if (tableIdx >= 0) {
                        parsedRestaurantId = segments.getOrNull(tableIdx + 1) ?: queryParams["restaurantId"]
                        parsedTableCode = segments.getOrNull(tableIdx + 2) ?: queryParams["table"] ?: queryParams["tableCode"]
                    } else if (segments.size >= 2) {
                        parsedRestaurantId = segments[0]
                        parsedTableCode = segments[1]
                    } else if (segments.size == 1) {
                        parsedTableCode = segments[0]
                    }
                }
                val queryAction = queryParams["action"] ?: queryParams["flow"]
                parsedAction = parseAction(queryAction)
            }
        }

        // 3. Delimited string: rest_saffron_ember|T-01 or TBL:rest_forno_vero:B-02:order
        if (parsedTableCode == null && (trimmed.contains("|") || trimmed.contains(":"))) {
            val sep = if (trimmed.contains("|")) "|" else ":"
            val parts = trimmed.split(sep).map { it.trim() }.filter { it.isNotBlank() }
            val cleanedParts = if (parts.firstOrNull()?.equals("TBL", ignoreCase = true) == true ||
                parts.firstOrNull()?.equals("TABLE", ignoreCase = true) == true
            ) {
                parts.drop(1)
            } else {
                parts
            }
            if (cleanedParts.size >= 2) {
                parsedRestaurantId = cleanedParts[0]
                parsedTableCode = cleanedParts[1]
                if (cleanedParts.size >= 3) {
                    parsedAction = parseAction(cleanedParts[2])
                }
            }
        }

        // 4. Direct table ID or table code fallback (e.g. "T-01", "R-02", "saffron_t01")
        if (parsedTableCode == null) {
            val matchedById = diningTables.firstOrNull {
                it.id.equals(trimmed, ignoreCase = true) ||
                    it.tableCode.equals(trimmed, ignoreCase = true)
            }
            if (matchedById != null) {
                parsedRestaurantId = matchedById.restaurantId
                parsedTableCode = matchedById.tableCode
            } else if (Regex("^[A-Za-z]-?\\d{1,2}$").matches(trimmed)) {
                parsedTableCode = formatTableCode(trimmed)
            }
        }

        val normalizedTableCode = parsedTableCode?.let(::formatTableCode) ?: return null

        val matchedTable = diningTables.firstOrNull { table ->
            val tableMatches = table.tableCode.equals(normalizedTableCode, ignoreCase = true) ||
                table.id.equals(normalizedTableCode, ignoreCase = true)
            val restMatches = parsedRestaurantId.isNullOrBlank() ||
                table.restaurantId.equals(parsedRestaurantId, ignoreCase = true) ||
                table.restaurantName.contains(parsedRestaurantId ?: "", ignoreCase = true)
            tableMatches && restMatches
        }

        val restaurant = restaurants.firstOrNull { rest ->
            val targetId = parsedRestaurantId ?: matchedTable?.restaurantId
            targetId != null && (
                rest.id.equals(targetId, ignoreCase = true) ||
                    rest.name.contains(targetId, ignoreCase = true)
                )
        } ?: matchedTable?.let { tbl ->
            restaurants.firstOrNull { it.id == tbl.restaurantId }
        } ?: restaurants.firstOrNull { it.supportsDineIn } ?: restaurants.first()

        val finalTableCode = matchedTable?.tableCode ?: normalizedTableCode
        val seating = when {
            matchedTable != null -> SeatingPreference.fromRaw(matchedTable.zone)
            finalTableCode.startsWith("R", ignoreCase = true) -> SeatingPreference.ROOFTOP
            finalTableCode.startsWith("B", ignoreCase = true) -> SeatingPreference.BOOTH
            finalTableCode.startsWith("P", ignoreCase = true) -> SeatingPreference.PRIVATE
            else -> SeatingPreference.INDOOR
        }

        return ResolvedTableQr(
            restaurant = restaurant,
            tableCode = finalTableCode,
            diningTable = matchedTable,
            seatingPreference = seating,
            requestedAction = parsedAction,
            rawPayload = trimmed
        )
    }

    private fun parseAction(raw: String?): TableQrAction {
        return when (raw?.trim()?.lowercase()) {
            "order", "dine_in", "dinein", "menu" -> TableQrAction.ORDER
            "reserve", "reservation", "book" -> TableQrAction.RESERVE
            else -> TableQrAction.AUTO
        }
    }

    private fun formatTableCode(raw: String): String {
        val clean = raw.trim().uppercase()
        return if (clean.length in 2..3 && clean[0].isLetter() && clean[1].isDigit()) {
            "${clean[0]}-${clean.substring(1).padStart(2, '0')}"
        } else {
            clean
        }
    }
}
