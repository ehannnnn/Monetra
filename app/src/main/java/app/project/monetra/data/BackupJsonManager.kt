package app.project.monetra.data

import com.google.gson.Gson
import com.google.gson.GsonBuilder

class BackupJsonManager {

    private val gson: Gson = GsonBuilder()
        .setPrettyPrinting()
        .create()

    fun toJson(backupData: BackupData): String {
        return gson.toJson(backupData)
    }

    fun fromJson(json: String): BackupData {
        return gson.fromJson(json, BackupData::class.java)
    }
}