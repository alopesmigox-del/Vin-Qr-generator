package pt.vindatamatrix.app

import android.app.Activity
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.*
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.datamatrix.encoder.SymbolShapeHint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var vinInput: EditText
    private lateinit var status: TextView
    private lateinit var preview: ImageView
    private lateinit var saveButton: Button
    private var generated: Bitmap? = null
    private val prefs by lazy { getSharedPreferences("vin_history", MODE_PRIVATE) }

    private val pickImage = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) readVinFromImage(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
    }

    private fun buildUi() {
        val navy = Color.rgb(16, 38, 59)
        val blue = Color.rgb(22, 119, 210)
        val bg = Color.rgb(242, 245, 248)
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(22, 28, 22, 24)
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val header = TextView(this).apply {
            text = "VIN → DATA MATRIX\\nGerador industrial ECC200"
            textSize = 23f; setTextColor(Color.WHITE); setPadding(20, 22, 20, 22)
            setBackgroundColor(navy)
        }
        content.addView(header, matchWrap())
        content.addView(label("Introduzir VIN"))
        vinInput = EditText(this).apply {
            hint = "Ex.: VXKUHZKX5T4122078"
            textSize = 18f
            singleLine = true
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        }
        content.addView(vinInput, matchWrap())
        status = label("O VIN deve ter 17 caracteres válidos.")
        content.addView(status)
        val generate = Button(this).apply {
            text = "GERAR DATA MATRIX ECC200"
            setTextColor(Color.WHITE); setBackgroundColor(blue)
            setOnClickListener { generateCode() }
        }
        content.addView(generate, matchWrap())
        val photo = Button(this).apply {
            text = "📷  LER VIN DE UMA FOTOGRAFIA"
            setOnClickListener { pickImage.launch("image/*") }
        }
        content.addView(photo, matchWrap())
        preview = ImageView(this).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(8, 18, 8, 8)
        }
        content.addView(preview, LinearLayout.LayoutParams(-1, 650))
        saveButton = Button(this).apply {
            text = "GUARDAR PNG"
            visibility = View.GONE
            setOnClickListener { savePng() }
        }
        content.addView(saveButton, matchWrap())
        content.addView(label("Histórico recente"))
        val history = TextView(this).apply {
            textSize = 13f; setTextColor(Color.DKGRAY); setPadding(8, 8, 8, 8)
            text = prefs.getString("items", "Ainda sem códigos gerados.") ?: "Ainda sem códigos gerados."
        }
        content.addView(history, matchWrap())
        content.addView(label("A leitura OCR pode falhar. Confirma sempre os 17 caracteres antes de gerar."))
        scroll.addView(content)
        outer.addView(scroll)
        setContentView(outer)
        vinInput.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val v = clean(s.toString())
                status.text = if (valid(v)) "✓ Formato válido — 17 caracteres." else "${v.length}/17 caracteres. Confirma o VIN."
                status.setTextColor(if (valid(v)) Color.rgb(20,130,70) else Color.DKGRAY)
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }

    private fun label(t: String) = TextView(this).apply {
        text = t; textSize = 15f; setTextColor(Color.rgb(45,60,75))
        setPadding(2, 18, 2, 8)
    }
    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 8 }
    private fun clean(s: String) = s.uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }
    private fun valid(v: String) = v.matches(Regex("^[A-HJ-NPR-Z0-9]{17}$"))

    private fun generateCode() {
        val vin = clean(vinInput.text.toString())
        if (!valid(vin)) {
            status.text = "VIN inválido: são necessários 17 caracteres."
            return
        }
        try {
            val hints = mapOf(
                EncodeHintType.DATA_MATRIX_SHAPE to SymbolShapeHint.FORCE_SQUARE,
                EncodeHintType.MARGIN to 2
            )
            val matrix = MultiFormatWriter().encode(vin, BarcodeFormat.DATA_MATRIX, 420, 420, hints)
            val bmp = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
            for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
                bmp.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
            }
            generated = bmp
            preview.setImageBitmap(bmp)
            saveButton.visibility = View.VISIBLE
            status.text = "Data Matrix ECC200 gerado para $vin"
            val old = prefs.getString("items", "") ?: ""
            val line = "${SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())}  $vin"
            prefs.edit().putString("items", (line + if (old.isBlank()) "" else "\n$old").lines().take(20).joinToString("\n")).apply()
            Toast.makeText(this, "Código gerado. Testa a leitura antes de usar.", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            status.text = "Erro ao gerar: ${e.localizedMessage}"
        }
    }

    private fun readVinFromImage(uri: Uri) {
        status.text = "A analisar fotografia…"
        try {
            val image = InputImage.fromFilePath(this, uri)
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(image)
                .addOnSuccessListener { result ->
                    val all = result.text.uppercase(Locale.ROOT)
                    val candidates = Regex("[A-HJ-NPR-Z0-9]{17}").findAll(all.replace(Regex("\\s"), "")).map { it.value }.toList()
                    if (candidates.isNotEmpty()) {
                        vinInput.setText(candidates.first())
                        status.text = "VIN sugerido pelo OCR. Confirma visualmente antes de gerar."
                    } else status.text = "Não encontrei um VIN. Introduz os 17 caracteres manualmente."
                }
                .addOnFailureListener { status.text = "Falha na leitura. Introduz o VIN manualmente." }
        } catch (e: Exception) {
            status.text = "Não foi possível abrir a imagem."
        }
    }

    private fun savePng() {
        val bmp = generated ?: return
        val vin = clean(vinInput.text.toString())
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "datamatrix-$vin.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/VIN-DataMatrix")
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            Toast.makeText(this, "PNG guardado em Pictures/VIN-DataMatrix", Toast.LENGTH_LONG).show()
        } else Toast.makeText(this, "Não foi possível guardar o PNG.", Toast.LENGTH_LONG).show()
    }
}
