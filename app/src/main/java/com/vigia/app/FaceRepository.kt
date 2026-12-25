package com.vigia.app

import android.content.Context
import android.graphics.Bitmap
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class RegisteredFace(
    val id: String,
    val nome: String,
    val photoPath: String,
    val timestamp: Long
)

class FaceRepository(context: Context) {
    private val prefs = context.getSharedPreferences("vigia_faces", Context.MODE_PRIVATE)
    private val dir = File(context.filesDir, "faces")
    private val gson = Gson()

    init {
        if (!dir.exists()) dir.mkdirs()
    }

    fun list(): MutableList<RegisteredFace> {
        val json = prefs.getString("faces", null) ?: return mutableListOf()
        return try {
            val type = object : TypeToken<MutableList<RegisteredFace>>() {}.type
            gson.fromJson<MutableList<RegisteredFace>>(json, type) ?: mutableListOf()
        } catch (e: Exception) {
            mutableListOf()
        }
    }

    private fun saveAll(faces: List<RegisteredFace>) {
        prefs.edit().putString("faces", gson.toJson(faces)).apply()
    }

    fun add(nome: String, photo: Bitmap?): RegisteredFace {
        val id = UUID.randomUUID().toString()
        val file = File(dir, "$id.png")
        if (photo != null) {
            try {
                FileOutputStream(file).use { out ->
                    photo.compress(Bitmap.CompressFormat.PNG, 90, out)
                }
            } catch (_: Exception) {
            }
        }
        val face = RegisteredFace(
            id = id,
            nome = nome,
            photoPath = file.absolutePath,
            timestamp = System.currentTimeMillis()
        )
        val faces = list()
        faces.add(face)
        saveAll(faces)
        return face
    }

    fun rename(id: String, novoNome: String) {
        val faces = list()
        val idx = faces.indexOfFirst { it.id == id }
        if (idx >= 0) {
            faces[idx] = faces[idx].copy(nome = novoNome)
            saveAll(faces)
        }
    }

    fun delete(id: String) {
        val faces = list()
        val face = faces.firstOrNull { it.id == id }
        if (face != null) {
            try { File(face.photoPath).delete() } catch (_: Exception) {}
            faces.removeAll { it.id == id }
            saveAll(faces)
        }
    }
}
