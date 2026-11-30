package com.nehuronal.modularmusicstudio

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.documentfile.provider.DocumentFile

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var list: LinearLayout
    private var player: MediaPlayer? = null
    private var currentStorage = "Interno"
    private var style = 0
    private val prefs by lazy { getSharedPreferences("modular_music", MODE_PRIVATE) }
    private val pickCode = 71
    private val palettes = arrayOf(
        intArrayOf(Color.rgb(8, 13, 35), Color.rgb(0, 224, 210), Color.WHITE),
        intArrayOf(Color.rgb(9, 25, 30), Color.rgb(60, 255, 190), Color.rgb(225, 255, 247)),
        intArrayOf(Color.rgb(20, 8, 30), Color.rgb(255, 65, 210), Color.WHITE)
    )

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); render() }

    private fun render() {
        val p = palettes[style]
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 18)
            setBackgroundColor(p[0])
        }
        setContentView(root)
        root.addView(TextView(this).apply {
            text = "MODULAR\nMUSIC STUDIO"
            textSize = 25f
            setTextColor(p[1])
            gravity = Gravity.CENTER
            letterSpacing = 0.12f
        }, LinearLayout.LayoutParams(-1, -2))
        label("AUDIO WORKSPACE  •  MP3 / WAV", p[2])
        val styles = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("COSMIC", "LIQUID", "NEON").forEachIndexed { index, name ->
            styles.addView(button(name, p[1]) { style = index; render() },
                LinearLayout.LayoutParams(0, 48, 1f).apply { setMargins(3, 10, 3, 10) })
        }
        root.addView(styles)
        val storage = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        storage.addView(button("INTERNO", p[1]) { chooseFolder("Interno") },
            LinearLayout.LayoutParams(0, 52, 1f).apply { setMargins(3, 4, 3, 4) })
        storage.addView(button("TARJETA SD", p[1]) { chooseFolder("Tarjeta SD") },
            LinearLayout.LayoutParams(0, 52, 1f).apply { setMargins(3, 4, 3, 4) })
        root.addView(storage)
        root.addView(button("EXPLORAR " + currentStorage.uppercase(), p[1]) { loadSavedFolder() })
        root.addView(button("DETENER REPRODUCCIÓN", p[1]) { stopAudio() })
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 12, 0, 12) }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        label("Autoriza una carpeta de cada almacenamiento. El acceso se conserva.", p[2])
    }

    private fun label(text: String, color: Int) {
        root.addView(TextView(this).apply {
            this.text = text; textSize = 12f; setTextColor(color)
            gravity = Gravity.CENTER; setPadding(4, 10, 4, 10)
        })
    }

    private fun button(text: String, accent: Int, action: () -> Unit) = Button(this).apply {
        this.text = text; textSize = 11f; setTextColor(accent); setOnClickListener { action() }
    }

    private fun chooseFolder(storage: String) {
        currentStorage = storage
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, pickCode)
    }

    @Deprecated("Compatibility with Android 6+")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pickCode && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            try { contentResolver.takePersistableUriPermission(uri, flags) } catch (_: Exception) { }
            prefs.edit().putString(currentStorage, uri.toString()).apply()
            showFiles(uri)
        }
    }

    private fun loadSavedFolder() {
        val uri = prefs.getString(currentStorage, null)?.let { Uri.parse(it) }
        if (uri == null) Toast.makeText(this, "Selecciona primero la carpeta de $currentStorage", Toast.LENGTH_LONG).show()
        else showFiles(uri)
    }

    private fun showFiles(uri: Uri) {
        list.removeAllViews()
        val folder = DocumentFile.fromTreeUri(this, uri)
        if (folder == null || !folder.canRead()) { addItem("No se puede leer. Vuelve a seleccionar la carpeta."); return }
        addItem("CARPETA: $currentStorage / ${folder.name ?: "Audio"}")
        val found = mutableListOf<DocumentFile>()
        scan(folder, found, 0)
        if (found.isEmpty()) addItem("No se encontraron MP3 o WAV en esta carpeta ni sus subcarpetas.")
        found.forEach { file ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            row.addView(TextView(this).apply {
                text = "♫  ${file.name ?: "Audio"}"; textSize = 14f
                setTextColor(palettes[style][2]); setPadding(8, 12, 4, 12)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(button("▶", palettes[style][1]) { play(file.uri) })
            list.addView(row)
        }
        addItem("Total: ${found.size} archivos")
    }

    private fun scan(folder: DocumentFile, found: MutableList<DocumentFile>, depth: Int) {
        if (depth > 20 || found.size >= 2000) return
        val children = try { folder.listFiles() } catch (_: Exception) { emptyArray() }
        for (child in children) {
            if (child.isDirectory) scan(child, found, depth + 1)
            else {
                val name = child.name?.lowercase() ?: ""
                if (child.isFile && (name.endsWith(".mp3") || name.endsWith(".wav"))) found.add(child)
            }
            if (found.size >= 2000) return
        }
    }

    private fun addItem(text: String) {
        list.addView(TextView(this).apply {
            this.text = text; textSize = 13f; setTextColor(palettes[style][2]); setPadding(8, 12, 8, 12)
        })
    }

    private fun play(uri: Uri) {
        stopAudio()
        try {
            player = MediaPlayer().apply {
                setDataSource(this@MainActivity, uri)
                setOnPreparedListener { it.start(); Toast.makeText(this@MainActivity, "Reproduciendo", Toast.LENGTH_SHORT).show() }
                setOnCompletionListener { stopAudio() }
                setOnErrorListener { _, _, _ ->
                    Toast.makeText(this@MainActivity, "No se pudo reproducir este audio.", Toast.LENGTH_LONG).show()
                    stopAudio(); true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error al abrir audio: ${e.localizedMessage ?: "formato no compatible"}", Toast.LENGTH_LONG).show()
        }
    }

    private fun stopAudio() {
        try { player?.stop() } catch (_: Exception) { }
        try { player?.release() } catch (_: Exception) { }
        player = null
    }

    override fun onDestroy() { stopAudio(); super.onDestroy() }
}
