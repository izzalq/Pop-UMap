package com.example.myapplication.data.repository

import com.example.myapplication.data.model.Region
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Kontrak repository untuk mengambil daftar wilayah beserta data demografi & poligonnya.
 */
interface RegionRepository {
    fun getAllRegions(): List<Region>
    fun getRegionById(id: String): Region?
}

/**
 * Repository data wilayah berbasis JSON mock berisi 10 desa/kelurahan berdekatan
 * di kawasan Cekungan Bandung Utara–Timur dengan luas wilayah, populasi, dan poligon bervariasi.
 */
class MockRegionRepository(
    private val gson: Gson = Gson()
) : RegionRepository {

    private val cachedRegions: List<Region> by lazy {
        val listType = object : TypeToken<List<Region>>() {}.type
        gson.fromJson(MOCK_REGIONS_JSON, listType)
    }

    override fun getAllRegions(): List<Region> = cachedRegions

    override fun getRegionById(id: String): Region? =
        cachedRegions.firstOrNull { it.id == id }

    companion object {
        /**
         * Mock JSON 10 wilayah/desa berdekatan dengan batas poligon yang saling bertetangga
         * serta data luas (km²) & populasi bervariasi (5 padat di atas rata-rata, 5 lengang di bawah rata-rata).
         */
        val MOCK_REGIONS_JSON = """
            [
              {
                "id": "reg_ledeng",
                "name": "Desa Ledeng",
                "description": "Kawasan gerbang utara dengan kontur berbukit, area pendidikan, dan ruang hijau penyangga kota.",
                "area_km2": 4.4,
                "population": 16200,
                "center_lat_lng": { "lat": -6.8575, "lng": 107.5865 },
                "polygon_points": [
                  { "lat": -6.8465, "lng": 107.5765 },
                  { "lat": -6.8475, "lng": 107.5960 },
                  { "lat": -6.8680, "lng": 107.5955 },
                  { "lat": -6.8690, "lng": 107.5815 },
                  { "lat": -6.8595, "lng": 107.5760 }
                ]
              },
              {
                "id": "reg_ciumbuleuit",
                "name": "Desa Ciumbuleuit",
                "description": "Wilayah perbukitan asri di barat Dago dengan kawasan hutan kota dan kepadatan hunian relatif rendah.",
                "area_km2": 3.6,
                "population": 18400,
                "center_lat_lng": { "lat": -6.8605, "lng": 107.6050 },
                "polygon_points": [
                  { "lat": -6.8475, "lng": 107.5960 },
                  { "lat": -6.8515, "lng": 107.6140 },
                  { "lat": -6.8725, "lng": 107.6135 },
                  { "lat": -6.8710, "lng": 107.5955 },
                  { "lat": -6.8680, "lng": 107.5955 }
                ]
              },
              {
                "id": "reg_dago",
                "name": "Kelurahan Dago",
                "description": "Koridor utama utara dengan konsentrasi tinggi permukiman, kampus, komersial, dan aktivitas jasa.",
                "area_km2": 3.2,
                "population": 34500,
                "center_lat_lng": { "lat": -6.8675, "lng": 107.6230 },
                "polygon_points": [
                  { "lat": -6.8515, "lng": 107.6140 },
                  { "lat": -6.8535, "lng": 107.6320 },
                  { "lat": -6.8795, "lng": 107.6310 },
                  { "lat": -6.8805, "lng": 107.6135 },
                  { "lat": -6.8725, "lng": 107.6135 }
                ]
              },
              {
                "id": "reg_ciburial",
                "name": "Desa Ciburial",
                "description": "Desa penyangga Taman Hutan Raya dengan lahan terbuka luas, pertanian dataran tinggi, dan kepadatan rendah.",
                "area_km2": 6.5,
                "population": 14200,
                "center_lat_lng": { "lat": -6.8575, "lng": 107.6440 },
                "polygon_points": [
                  { "lat": -6.8425, "lng": 107.6325 },
                  { "lat": -6.8460, "lng": 107.6565 },
                  { "lat": -6.8720, "lng": 107.6555 },
                  { "lat": -6.8730, "lng": 107.6310 },
                  { "lat": -6.8535, "lng": 107.6320 }
                ]
              },
              {
                "id": "reg_mekarsaluyu",
                "name": "Desa Mekarsaluyu",
                "description": "Wilayah timur laut dengan hamparan lahan agroforestri yang masih lapang dan berpotensi dikembangkan untuk hunian terencana.",
                "area_km2": 5.8,
                "population": 11800,
                "center_lat_lng": { "lat": -6.8675, "lng": 107.6680 },
                "polygon_points": [
                  { "lat": -6.8495, "lng": 107.6565 },
                  { "lat": -6.8540, "lng": 107.6805 },
                  { "lat": -6.8825, "lng": 107.6790 },
                  { "lat": -6.8815, "lng": 107.6550 },
                  { "lat": -6.8720, "lng": 107.6555 }
                ]
              },
              {
                "id": "reg_hegarmanah",
                "name": "Kelurahan Hegarmanah",
                "description": "Kawasan permukiman menengah-padat di koridor Cihampelas–Setiabudi dengan akses fasilitas publik lengkap.",
                "area_km2": 2.9,
                "population": 22500,
                "center_lat_lng": { "lat": -6.8820, "lng": 107.5945 },
                "polygon_points": [
                  { "lat": -6.8690, "lng": 107.5815 },
                  { "lat": -6.8710, "lng": 107.5955 },
                  { "lat": -6.8725, "lng": 107.6065 },
                  { "lat": -6.8945, "lng": 107.6060 },
                  { "lat": -6.8935, "lng": 107.5825 }
                ]
              },
              {
                "id": "reg_lebakgede",
                "name": "Kelurahan Lebakgede",
                "description": "Pusat aktivitas pendidikan dan kos mahasiswa dengan kepadatan penduduk tertinggi dan ketersediaan lahan sempit.",
                "area_km2": 2.4,
                "population": 36200,
                "center_lat_lng": { "lat": -6.8910, "lng": 107.6175 },
                "polygon_points": [
                  { "lat": -6.8805, "lng": 107.6065 },
                  { "lat": -6.8795, "lng": 107.6285 },
                  { "lat": -6.9015, "lng": 107.6275 },
                  { "lat": -6.9025, "lng": 107.6060 },
                  { "lat": -6.8945, "lng": 107.6060 }
                ]
              },
              {
                "id": "reg_cigadung",
                "name": "Kelurahan Cigadung",
                "description": "Kawasan hunian perkotaan padat di lereng tengah dengan pertumbuhan perumahan vertikal dan klaster yang cepat.",
                "area_km2": 2.8,
                "population": 29400,
                "center_lat_lng": { "lat": -6.8820, "lng": 107.6395 },
                "polygon_points": [
                  { "lat": -6.8730, "lng": 107.6310 },
                  { "lat": -6.8720, "lng": 107.6500 },
                  { "lat": -6.8915, "lng": 107.6490 },
                  { "lat": -6.8925, "lng": 107.6280 },
                  { "lat": -6.8795, "lng": 107.6285 }
                ]
              },
              {
                "id": "reg_sukaluyu",
                "name": "Kelurahan Sukaluyu",
                "description": "Wilayah permukiman padat di pusat timur kota dengan intensitas hunian tinggi dan kebutuhan pemerataan ruang.",
                "area_km2": 2.1,
                "population": 31800,
                "center_lat_lng": { "lat": -6.9015, "lng": 107.6365 },
                "polygon_points": [
                  { "lat": -6.8925, "lng": 107.6280 },
                  { "lat": -6.8915, "lng": 107.6490 },
                  { "lat": -6.9115, "lng": 107.6475 },
                  { "lat": -6.9125, "lng": 107.6245 },
                  { "lat": -6.9015, "lng": 107.6275 }
                ]
              },
              {
                "id": "reg_cikadut",
                "name": "Desa Cikadut",
                "description": "Kawasan timur dengan lahan luas, perbukitan landai, dan kapasitas daya tampung pengembangan pemukiman baru.",
                "area_km2": 5.2,
                "population": 13500,
                "center_lat_lng": { "lat": -6.8965, "lng": 107.6625 },
                "polygon_points": [
                  { "lat": -6.8815, "lng": 107.6500 },
                  { "lat": -6.8825, "lng": 107.6765 },
                  { "lat": -6.9105, "lng": 107.6745 },
                  { "lat": -6.9115, "lng": 107.6475 },
                  { "lat": -6.8915, "lng": 107.6490 }
                ]
              }
            ]
        """.trimIndent()
    }
}
