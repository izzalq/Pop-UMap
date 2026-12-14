package com.example.myapplication.domain

import com.example.myapplication.data.model.GraphColorGroup
import com.example.myapplication.data.model.GraphColoringSummary
import com.example.myapplication.data.model.GraphEdge
import com.example.myapplication.data.model.Region

/**
 * Implementasi Graf Ketetanggaan 15 Kecamatan Kabupaten Bandung & Algoritma Pewarnaan Welch-Powell
 * berdasarkan dokumen `(gambar Graf,Peta)Progres 3.pdf` dan `MATDIS peawrnaangraff.xlsx`.
 *
 * Himpunan sisi E (26 sisi):
 * {1-2, 2-3, 2-4, 2-5, 3-5, 3-6, 4-5, 4-11, 4-12, 5-6, 5-11, 6-7, 6-10, 6-11,
 *  7-8, 7-9, 7-10, 8-9, 9-10, 10-11, 10-12, 10-13, 11-12, 12-13, 13-14, 14-15}
 */
object WelchPowellGraphColoring {

    val NODE_ID_BY_NUMBER: Map<Int, String> = mapOf(
        1 to "kertasari",
        2 to "pacet",
        3 to "ibun",
        4 to "ciparay",
        5 to "majalaya",
        6 to "paseh",
        7 to "cikancung",
        8 to "nagreg",
        9 to "cicalengka",
        10 to "rancaekek",
        11 to "solokanjeruk",
        12 to "bojongsoang",
        13 to "cileunyi",
        14 to "cilengkrang",
        15 to "cimenyan"
    )

    val NODE_NUMBER_BY_ID: Map<String, Int> =
        NODE_ID_BY_NUMBER.entries.associate { (num, id) -> id to num }

    /**
     * Urutan simpul berdasarkan derajat menurun sesuai langkah Welch-Powell pada Excel & PDF.
     */
    private val WELCH_POWELL_NODE_ORDER = listOf(
        10, 5, 6, 11, 2, 4, 7, 12, 3, 9, 13, 8, 14, 1, 15
    )

    /**
     * 26 sisi ketetanggaan dari himpunan sisi E.
     */
    private val RAW_EDGE_PAIRS: List<Pair<Int, Int>> = listOf(
        1 to 2,
        2 to 3,
        2 to 4,
        2 to 5,
        3 to 5,
        3 to 6,
        4 to 5,
        4 to 11,
        4 to 12,
        5 to 6,
        5 to 11,
        6 to 7,
        6 to 10,
        6 to 11,
        7 to 8,
        7 to 9,
        7 to 10,
        8 to 9,
        9 to 10,
        10 to 11,
        10 to 12,
        10 to 13,
        11 to 12,
        12 to 13,
        13 to 14,
        14 to 15
    )

    val GRAPH_EDGES: List<GraphEdge> = RAW_EDGE_PAIRS.mapNotNull { (u, v) ->
        val fromId = NODE_ID_BY_NUMBER[u] ?: return@mapNotNull null
        val toId = NODE_ID_BY_NUMBER[v] ?: return@mapNotNull null
        GraphEdge(fromId = fromId, toId = toId, fromNode = u, toNode = v)
    }

    val ADJACENCY_BY_ID: Map<String, List<String>> = buildMap {
        NODE_ID_BY_NUMBER.values.forEach { put(it, mutableListOf()) }
        for (edge in GRAPH_EDGES) {
            (getValue(edge.fromId) as MutableList<String>).add(edge.toId)
            (getValue(edge.toId) as MutableList<String>).add(edge.fromId)
        }
    }

    /**
     * Menjalankan algoritma pewarnaan graf Welch-Powell pada 15 simpul kecamatan.
     */
    fun computeColorAssignment(): Map<String, GraphColorGroup> {
        val availableColors = GraphColorGroup.entries
        val uncolored = WELCH_POWELL_NODE_ORDER
            .mapNotNull { NODE_ID_BY_NUMBER[it] }
            .sortedByDescending { id -> ADJACENCY_BY_ID[id]?.size ?: 0 }
            .toMutableList()

        val assignment = mutableMapOf<String, GraphColorGroup>()
        var colorIdx = 0

        while (uncolored.isNotEmpty() && colorIdx < availableColors.size) {
            val currentColor = availableColors[colorIdx]
            val coloredInRound = mutableListOf<String>()

            for (candidateId in uncolored) {
                val neighbors = ADJACENCY_BY_ID[candidateId].orEmpty()
                val conflictsWithCurrentRound = coloredInRound.any { it in neighbors }
                if (!conflictsWithCurrentRound) {
                    assignment[candidateId] = currentColor
                    coloredInRound.add(candidateId)
                }
            }

            uncolored.removeAll(coloredInRound.toSet())
            colorIdx++
        }

        return assignment
    }

    /**
     * Menghasilkan ringkasan bilangan kromatik χ(G) = 4, bukti subgraf roda W5, dan pengelompokan warna.
     */
    fun buildSummary(regions: List<Region>): GraphColoringSummary {
        val grouped = GraphColorGroup.entries.associateWith { color ->
            regions.filter { it.graphColor == color }.sortedByDescending { it.graphDegree }
        }
        val usedColors = grouped.count { it.value.isNotEmpty() }

        return GraphColoringSummary(
            chromaticNumber = usedColors,
            edgeCount = GRAPH_EDGES.size,
            edges = GRAPH_EDGES,
            proofNote = "Batas atas Welch-Powell menggunakan $usedColors warna (χ(G) ≤ 4). " +
                "Batas bawah: Simpul 5 (Majalaya) bertetangga dengan sirkuit ganjil 2-3-6-11-4-2 " +
                "membentuk graf roda W₅ dengan χ(W₅) = 4, sehingga χ(G) = 4 (Teorema 4 Warna).",
            colorGroups = grouped
        )
    }
}
