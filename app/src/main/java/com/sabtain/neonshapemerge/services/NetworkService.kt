package com.sabtain.neonshapemerge.services

import com.sabtain.neonshapemerge.engine.GameConstants
import com.sabtain.neonshapemerge.engine.LeaderboardEntry
import com.sabtain.neonshapemerge.engine.RivalInfo
import com.sabtain.neonshapemerge.engine.utcDateSeed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max
import kotlin.random.Random

class NetworkService(private val storage: StorageService) {
    var playerId: String = ""
    var username: String = ""
    var totalPlayers: Int = 0
    var classicBoard: List<LeaderboardEntry> = emptyList()
    var dailyBoard: List<LeaderboardEntry> = emptyList()
    var ticker: List<String> = emptyList()

    private var bestSubmittedClassic = 0
    private var bestSubmittedDaily = 0
    private var lastSubmitMs = 0L
    private var lastTickerMs = 0L
    private var lastTickerMsg = ""

    fun sanitizeName(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9 _-]"), "").trim()
        return if (cleaned.isNotEmpty()) cleaned.take(15) else "Guest_${Random.nextInt(100, 1000)}"
    }

    fun getOrCreatePlayerId(): String {
        val saved = storage.getString("neon_player_id")
        if (saved != null && saved.length in 6..32) return saved
        val ts = System.currentTimeMillis().toString(36)
        val salt = Random.nextInt(1000, Int.MAX_VALUE).toString(36)
        val generated = "p_${ts}_$salt"
        storage.setString("neon_player_id", generated)
        return generated
    }

    suspend fun initProfile(): Boolean {
        playerId = getOrCreatePlayerId()
        val savedName = (storage.getString("neon_username") ?: "").trim()
        if (savedName.isNotEmpty()) {
            registerProfile(savedName)
            return true
        }
        return false
    }

    suspend fun registerProfile(rawName: String) {
        playerId = getOrCreatePlayerId()
        username = sanitizeName(rawName)
        storage.setString("neon_username", username)
        val nowMs = System.currentTimeMillis()
        requestJson(
            "PUT",
            "${GameConstants.FIREBASE_DB_URL}/players/$playerId.json",
            JSONObject().put("name", username).put("time", nowMs).toString()
        )
        syncLeaderboardName("/leaderboard_classic/$playerId.json")
        syncLeaderboardName("/leaderboard_daily/${utcDateSeed()}/$playerId.json")
        fetchNetworkData()
    }

    private suspend fun syncLeaderboardName(path: String) {
        val raw = requestJson("GET", "${GameConstants.FIREBASE_DB_URL}$path") ?: return
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return
        if (obj.has("score")) {
            val sc = obj.optInt("score", 0)
            val body = JSONObject().put("name", username).put("score", sc).put("time", System.currentTimeMillis())
            requestJson("PUT", "${GameConstants.FIREBASE_DB_URL}$path", body.toString())
        }
    }

    suspend fun fetchNetworkData() {
        val dayKey = utcDateSeed().toString()
        val shallow = requestJson("GET", "${GameConstants.FIREBASE_DB_URL}/players.json?shallow=true")
        val classic = requestJson("GET", "${GameConstants.FIREBASE_DB_URL}/leaderboard_classic.json?orderBy=%22score%22&limitToLast=10")
        val daily = requestJson("GET", "${GameConstants.FIREBASE_DB_URL}/leaderboard_daily/$dayKey.json?orderBy=%22score%22&limitToLast=10")
        val tick = requestJson("GET", "${GameConstants.FIREBASE_DB_URL}/ticker.json?orderBy=%22time%22&limitToLast=5")

        shallow?.let { runCatching { JSONObject(it) }.getOrNull()?.let { obj -> totalPlayers = obj.length() } }
        classic?.let {
            val obj = runCatching { JSONObject(it) }.getOrNull()
            if (obj != null && !obj.has("error")) classicBoard = parseBoardJson(obj)
        }
        daily?.let {
            val obj = runCatching { JSONObject(it) }.getOrNull()
            if (obj != null && !obj.has("error")) dailyBoard = parseBoardJson(obj)
        }
        tick?.let {
            val obj = runCatching { JSONObject(it) }.getOrNull()
            if (obj != null && !obj.has("error")) ticker = parseTickerJson(obj)
        }
    }

    suspend fun submitScore(isDaily: Boolean, score: Int) {
        if (playerId.isEmpty() || username.isEmpty() || score <= 0 || score > 500_000) return
        val best = if (isDaily) bestSubmittedDaily else bestSubmittedClassic
        if (score <= best) return
        val now = System.currentTimeMillis()
        if (now - lastSubmitMs < 3000L) return
        lastSubmitMs = now

        val path = if (isDaily) "/leaderboard_daily/${utcDateSeed()}/$playerId.json" else "/leaderboard_classic/$playerId.json"
        val body = JSONObject().put("name", username).put("score", score).put("time", now)
        val res = requestJson("PUT", "${GameConstants.FIREBASE_DB_URL}$path", body.toString())
        if (res != null) {
            if (isDaily) bestSubmittedDaily = max(bestSubmittedDaily, score)
            else bestSubmittedClassic = max(bestSubmittedClassic, score)
            fetchNetworkData()
        }
    }

    suspend fun pushMergeTicker(tier: Int) {
        if (username.isEmpty()) return
        val now = System.currentTimeMillis()
        val msg = if (tier >= 10) "$username hit SUPERNOVA!" else "$username forged Tier $tier!"
        val diff = now - lastTickerMs
        if (diff < 5000L || (msg == lastTickerMsg && diff < 30_000L)) return
        lastTickerMs = now
        lastTickerMsg = msg
        val body = JSONObject().put("text", msg.take(44)).put("time", now)
        requestJson("POST", "${GameConstants.FIREBASE_DB_URL}/ticker.json", body.toString())
        fetchNetworkData()
    }

    fun computeNextRival(isDaily: Boolean, currentScore: Int): RivalInfo {
        val board = if (isDaily) dailyBoard else classicBoard
        for (i in board.lastIndex downTo 0) {
            val e = board[i]
            if (e.id != playerId && e.score > currentScore) {
                return RivalInfo(name = e.name, pointsNeeded = e.score - currentScore)
            }
        }
        return if (currentScore > 0 && board.isNotEmpty()) RivalInfo(isRankOne = true) else RivalInfo()
    }

    private suspend fun requestJson(method: String, urlStr: String, body: String? = null): String? =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = 6000
                    readTimeout = 8000
                    setRequestProperty("Content-Type", "application/json")
                    if (body != null) {
                        doOutput = true
                        OutputStreamWriter(outputStream, Charsets.UTF_8).use { it.write(body) }
                    }
                }
                if (conn.responseCode in 200..299) {
                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                    if (text.isEmpty() || text == "null") null else text
                } else null
            } catch (_: Exception) {
                null
            } finally {
                conn?.disconnect()
            }
        }

    companion object {
        fun parseBoardJson(obj: JSONObject): List<LeaderboardEntry> {
            val list = mutableListOf<LeaderboardEntry>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = obj.optJSONObject(key) ?: continue
                val name = item.optString("name", "Anon").take(15)
                val sc = item.optInt("score", 0)
                if (sc in 1..500_000) list.add(LeaderboardEntry(key, name, sc))
            }
            return list.sortedByDescending { it.score }.take(10)
        }

        fun parseTickerJson(obj: JSONObject): List<String> {
            val list = mutableListOf<Pair<Long, String>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val item = obj.optJSONObject(keys.next()) ?: continue
                val text = item.optString("text", "").take(44)
                val time = item.optLong("time", 0L)
                if (text.isNotEmpty()) list.add(time to text)
            }
            return list.sortedByDescending { it.first }.take(5).map { it.second }
        }
    }
}
