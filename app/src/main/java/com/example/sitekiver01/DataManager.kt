package com.example.sitekiver01

import android.util.Log
import androidx.compose.runtime.*
import com.example.sitekiver01.DataManager.fetchCekData
import com.example.sitekiver01.DataManager.fetchListrikData
import com.example.sitekiver01.DataManager.listrikData
import com.example.sitekiver01.DataManager.orderData
import com.example.sitekiver01.DataManager.perawatanData
import com.example.sitekiver01.DataManager.rawatMasterData
import com.example.sitekiver01.DataManager.userList
import com.example.sitekiver01.screens.CombinedSheetData
import com.example.sitekiver01.screens.RekapData
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

object DataManager {
    // Shared Data States
    var rawatMasterData by mutableStateOf<JSONArray?>(null)
    var perawatanData by mutableStateOf<JSONArray?>(null)
    var orderData by mutableStateOf<JSONArray?>(null)
    var userList by mutableStateOf<JSONArray?>(null)
    var listrikData: JSONArray? = null
    var cekData by mutableStateOf<JSONObject?>(null)    // Untuk CekListrik (Form)

    // Fungsi untuk tabel (DataListrik) - MEMAKSA action=getData


    // Fungsi untuk form (CekListrik) - TANPA action=getData



    // Status
    var isInitialLoading by mutableStateOf(false)
    var loadProgress by mutableStateOf(0f)
    var lastUpdate by mutableStateOf(0L)
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun refreshAll(onComplete: () -> Unit = {}) {
        if (isInitialLoading) return
        isInitialLoading = true
        loadProgress = 0f

        scope.launch {
            try {
                // Perbarui totalTasks menjadi 6 (karena sekarang ada ListrikData & CekData)
                val totalTasks = 6
                var completedTasks = 0

                fun updateProgress() {
                    completedTasks++
                    loadProgress = completedTasks.toFloat() / totalTasks
                }

                // Jalankan semua fungsi fetch secara bersamaan
                val jobs = listOf(
                    launch { fetchRawatMaster(); updateProgress() },
                    launch { fetchPerawatan(); updateProgress() },
                    launch { fetchOrders(); updateProgress() },
                    launch { fetchUsers(); updateProgress() },
                    launch { fetchListrikData(APIConfig.LISTRIK_URL); updateProgress() },// Gunakan fungsi baru
                    launch { fetchCekData(); updateProgress() }    // Ambil data form
                )

                jobs.joinAll()
                lastUpdate = System.currentTimeMillis()

                withContext(Dispatchers.Main) {
                    isInitialLoading = false
                    onComplete()
                }
            } catch (e: Exception) {
                Log.e("DataManager", "Error refreshing: ${e.message}")
                withContext(Dispatchers.Main) {
                    isInitialLoading = false
                    onComplete()
                }
            }
        }
    }

    suspend fun fetchCekData() {
        try {
            val response = safeFetch(APIConfig.LISTRIK_URL) // Tanpa parameter
            if (response != null) {
                cekData = JSONObject(response) // Sukses jadi Object
            }
        } catch (e: Exception) {
            Log.e("DataManager", "Cek Error: ${e.message}")
        }
    }
    suspend fun fetchListrikData(url: String) {
        withContext(Dispatchers.IO) {
            try {
                val response = URL(url).readText()

                // Cek apakah respons berupa Array atau Objek
                val jsonElement = JSONTokener(response).nextValue()

                if (jsonElement is JSONArray) {
                    // Jika "getData", kita langsung pakai
                    listrikData = jsonElement
                } else if (jsonElement is JSONObject) {
                    // Jika "default", ambil bagian prevData (atau sesuaikan kebutuhan)
                    val prevData = jsonElement.optJSONObject("prevData")
                    if (prevData != null) {
                        listrikData = JSONArray().put(prevData)
                    }
                }
                Log.d("DEBUG_DATA", "Data berhasil diproses")
            } catch (e: Exception) {
                Log.e("DEBUG_DATA", "Error parsing: ${e.message}")
            }
        }
    }
    private suspend fun fetchRawatMaster() {
        try {
            val response = safeFetch(APIConfig.RAWAT_MASTER_URL + "?action=getRawatMaster")
            if (response != null) rawatMasterData = JSONArray(response)
        } catch (e: Exception) {
            Log.e("DataManager", "RawatMaster: ${e.message}")
        }
    }

    private suspend fun fetchPerawatan() {
        try {
            val response = safeFetch(APIConfig.PERAWATAN_URL + "?action=getPerawatan")
            if (response != null) perawatanData = JSONArray(response)
        } catch (e: Exception) {
            Log.e("DataManager", "Perawatan: ${e.message}")
        }
    }

    private suspend fun fetchOrders() {
        try {
            val response = safeFetch(APIConfig.DAFTAR_ORDER_URL)
            if (response != null) orderData = JSONArray(response)
        } catch (e: Exception) {
            Log.e("DataManager", "Orders: ${e.message}")
        }
    }

    private suspend fun fetchUsers() {
        try {
            val response = safeFetch(APIConfig.USER_MANAGEMENT_URL + "?action=getAllUser")
            if (response != null) userList = JSONArray(response)
        } catch (e: Exception) {
            Log.e("DataManager", "Users: ${e.message}")
        }
    }

    private suspend fun safeFetch(urlString: String): String? {
        return withContext(Dispatchers.IO) {
            try {
                val url = URL(urlString)
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.connectTimeout = 15000
                conn.readTimeout = 15000
                conn.instanceFollowRedirects = true

                if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else null
            } catch (e: Exception) {
                Log.e("DataManager", "Fetch failed: $urlString -> ${e.message}")
                null
            }
        }
    }

    var rekapData by mutableStateOf<List<RekapData>>(emptyList())
    var combinedData by mutableStateOf<List<CombinedSheetData>>(emptyList())

    // Tambahkan fungsi fetch baru
    suspend fun fetchKPI() {
        Log.d("DataManager", "Mulai mengambil data KPI...")
        try {
            val resP = safeFetch(APIConfig.PENCAPAIAN_TAHUNAN_URL)
            if (resP != null) {
                val arr = JSONArray(resP)
                rekapData = (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    RekapData(
                        obj.getString("bulan"),
                        (obj.optDouble("pencapaian", 0.0) * 100).toFloat(),
                        (obj.optDouble("target", 0.8) * 100).toFloat()
                    )
                }
            }

            val resC = safeFetch(APIConfig.KPI_COMBINED_URL)
            if (resC != null) {
                val jsonC = JSONObject(resC)
                val arrC = jsonC.getJSONArray("rekap")
                combinedData = (0 until arrC.length()).map { i ->
                    val obj = arrC.getJSONObject(i)
                    CombinedSheetData(
                        obj.getString("bulan"),
                        obj.optDouble("jam", 0.0).toFloat(),
                        obj.optDouble("target", 500.0).toFloat(),
                        obj.optDouble("order", 0.0).toFloat(),
                        obj.optDouble("bagus", 0.0).toFloat(),
                        obj.optDouble("cukup", 0.0).toFloat(),
                        obj.optDouble("tidakBagus", 0.0).toFloat()
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("DataManager", "KPI Error: ${e.message}")
        }
    }
}
