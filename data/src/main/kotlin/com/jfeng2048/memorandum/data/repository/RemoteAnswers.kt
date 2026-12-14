package com.jfeng2048.memorandum.data.repository

import com.jfeng2048.memorandum.domain.repository.AnswerEndpoint
import com.jfeng2048.memorandum.domain.repository.AnswerPage
import com.jfeng2048.memorandum.domain.repository.AnswerRateLimited
import com.jfeng2048.memorandum.domain.repository.AnswerRepository
import java.net.URL
import javax.inject.Inject
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** 只有用户翻页才发起 GET，无查询参数，不传递本地记录。 */
class RemoteAnswers @Inject constructor() : AnswerRepository {
    override suspend fun draw(server: String): AnswerPage = withContext(Dispatchers.IO) {
        val base = requireNotNull(AnswerEndpoint.normalize(server))
        val request = URL(base + AnswerEndpoint.PATH).openConnection() as HttpsURLConnection
        try {
            request.instanceFollowRedirects = false
            request.connectTimeout = 5000
            request.readTimeout = 6000
            request.useCaches = false
            request.setRequestProperty("Accept", "application/json")
            val status = request.responseCode
            if (status == 429) throw AnswerRateLimited()
            check(status == 200)
            val text = request.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val buffer = CharArray(8192)
                var used = 0
                while (used < buffer.size) {
                    val count = reader.read(buffer, used, buffer.size - used)
                    if (count == -1) break
                    used += count
                }
                require(used < buffer.size)
                String(buffer, 0, used)
            }
            val response = JSONObject(text)
            if (response.optInt("code") == 429) throw AnswerRateLimited()
            require(response.getInt("code") == 200)
            val data = response.getJSONObject("data")
            val answer = (data.get("answer") as String).trim()
            require(answer.length in 1..160)
            AnswerPage(
                number = data.optString("id").takeIf { it.length in 1..8 && it.all(Char::isDigit) }.orEmpty(),
                answer = answer,
                english = (data.opt("answer_en") as? String)?.trim()?.take(240).orEmpty(),
            )
        } finally {
            request.disconnect()
        }
    }
}
