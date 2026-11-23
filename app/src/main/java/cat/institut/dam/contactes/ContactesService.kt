package cat.institut.dam.contactes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

object ContactesService {
    const val URL_CONTACTES = "https://jsonplaceholder.typicode.com/users"

    fun desDeXarxa(): List<Contacte> {
        val connexio = URL(URL_CONTACTES).openConnection() as HttpURLConnection
        try {
            connexio.requestMethod = "GET"
            connexio.connectTimeout = 8000
            connexio.readTimeout = 8000
            if (connexio.responseCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("El servidor ha respost amb ${connexio.responseCode}")
            }
            val text = connexio.inputStream.bufferedReader().use { it.readText() }
            return parseja(text)
        } finally {
            connexio.disconnect()
        }
    }

    fun desDeRecurs(context: Context): List<Contacte> {
        val text = context.assets.open("contactes.json")
            .bufferedReader().use { it.readText() }
        return parseja(text)
    }

    fun parseja(text: String): List<Contacte> {
        val array = JSONArray(text)
        val resultat = mutableListOf<Contacte>()
        for (i in 0 until array.length()) {
            resultat.add(Contacte.desDeJson(array.getJSONObject(i)))
        }
        return resultat
    }

    fun baixaImatge(url: String): Bitmap? {
        return try {
            val connexio = URL(url).openConnection() as HttpURLConnection
            connexio.connectTimeout = 8000
            connexio.readTimeout = 8000
            try {
                BitmapFactory.decodeStream(connexio.inputStream)
            } finally {
                connexio.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }
}