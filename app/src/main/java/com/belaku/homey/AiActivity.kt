package com.belaku.homey


import AppsAdapter
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Bundle
import android.renderscript.Allocation
import android.renderscript.Element
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsicBlur
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.text.method.ScrollingMovementMethod
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.navigation.ui.AppBarConfiguration
import com.belaku.homey.MainActivity.Companion.apps
import com.belaku.homey.MainActivity.Companion.makeToast
import com.belaku.homey.NewAppWidget.Companion.blurWallBitmap
import com.belaku.homey.NewAppWidget.Companion.isblurWallBitmapInitialized
import com.belaku.homey.databinding.ActivityAiBinding
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.launch
import java.util.Locale


class AiActivity : AppCompatActivity(), AppsAdapter.RvEvent, TextToSpeech.OnInitListener {


    private lateinit var aiContx: Context
    private val generativeModel: GenerativeModel get() = generativeModelInstance
    private val REQUEST_CODE_SPEECH_INPUT: Int = 1
    private lateinit var tts: TextToSpeech
    private lateinit var playAI: ImageButton
    private lateinit var voiceAI: ImageView
    private lateinit var prompt: String
    private lateinit var txAi: TextView
    private lateinit var edtxAi: EditText
    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityAiBinding

      
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAiBinding.inflate(layoutInflater)

        setContentView(binding.root)

        aiContx = applicationContext

        tts = TextToSpeech(this, this)


        val rootLayout = findViewById<RelativeLayout>(R.id.ai_layout)

        rootLayout.background = BitmapDrawable(resources, NewAppWidget.getSafeBlurWallBitmap(this))


        voiceAI = findViewById<ImageView>(R.id.imgv_mic)
        playAI = findViewById<ImageButton>(R.id.play_ai)
        edtxAi = findViewById<EditText>(R.id.edtx_ai)
        txAi = findViewById<TextView>(R.id.tx_ai_response)
     //   txAi.setTextColor(NewAppWidget.tertianaryColor)
        txAi.movementMethod = ScrollingMovementMethod()


        voiceAI.setOnClickListener {

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, Locale.getDefault().toString())
            intent.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, Locale.getDefault().toString())
            intent.putExtra(
                RecognizerIntent.EXTRA_PROMPT, "Speak now..."
            ) // Optional: prompt for the user
            startActivityForResult(intent, REQUEST_CODE_SPEECH_INPUT)



        }


        edtxAi.setOnEditorActionListener(TextView.OnEditorActionListener { v, actionId, event ->
            if ((event != null && (event.keyCode == KeyEvent.KEYCODE_ENTER)) || (actionId == EditorInfo.IME_ACTION_DONE)) {
                //do what you want on the press of 'done'
                try {
                    generateAIresponse(generativeModel, edtxAi.text.toString())
                } catch (ex: Exception) {
                     makeToast(aiContx, "Gemini Exception - $ex")
                }
            }
            false
        })

    }

    private fun generateAIresponse(generativeModel: GenerativeModel, prompt: String) {
        txAi.setText("Generating AI response, please wait...")
        val progressDialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Gemini AI")
            .setMessage("Generating AI response, please wait...")
            .setCancelable(false)
            .create()
        progressDialog.show()

        lifecycleScope.launch {
            try {
                val modelsToTry = listOf("gemini-3.8-flash", "gemini-3.7-flash", "gemini-3.5-flash-lite")
                var responseText: String? = null
                var lastException: Exception? = null

                for (modelName in modelsToTry) {
                    var success = false
                    val model = if (modelName == "gemini-3.8-flash") {
                        generativeModel
                    } else {
                        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(modelName)
                    }

                    for (attempt in 1..3) {
                        try {
                            val res = model.generateContent(prompt)
                            responseText = res.text
                            if (!responseText.isNullOrEmpty()) {
                                success = true
                                break
                            }
                        } catch (ex: Exception) {
                            lastException = ex
                            val msg = (ex.message ?: "").lowercase()
                            val isHighDemand = msg.contains("high demand") || msg.contains("overloaded") || msg.contains("503") || msg.contains("resource_exhausted")
                            if (isHighDemand && attempt < 3) {
                                kotlinx.coroutines.delay(1000L * attempt)
                                continue
                            }
                            break
                        }
                    }
                    if (success) break
                }

                val finalResponse = responseText ?: throw lastException ?: Exception("This model is currently experiencing high demand.")

                Toast.makeText(applicationContext, finalResponse, Toast.LENGTH_LONG).show()
                txAi.setText(finalResponse)

                playAI.visibility = View.VISIBLE

                playAI.setOnClickListener(View.OnClickListener {
                    if (tts.isSpeaking) {
                        tts.stop()
                        playAI.setImageResource(android.R.drawable.ic_media_play)
                    } else {
                        speakLongText(finalResponse)
                        playAI.setImageResource(android.R.drawable.ic_media_pause)
                    }
                })
            } catch (ex: Exception) {
                 val msg = ex.message ?: ""
                 val errorText = if (msg.contains("high demand") || msg.contains("overloaded") || msg.contains("503")) {
                     "The AI model is currently experiencing high demand. Please try again in a moment."
                 } else {
                     "Gemini AI exception - $ex"
                 }
                 makeToast(aiContx, errorText)
                 txAi.setText(errorText)
            } finally {
                try {
                    progressDialog.dismiss()
                } catch (_: Exception) {}
            }
        }
    }

    override fun onDestroy() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        super.onDestroy()
    }

    fun speakLongText(longText: String) {
        tts?.let {
            val maxLength = 4000 // Get max length supported by engine
            if (longText.length <= maxLength) {
                it.speak(longText, TextToSpeech.QUEUE_FLUSH, null, "unique_utterance_id")
            } else {
                // Split the long text into smaller parts
                val chunks = longText.chunked(maxLength)
                for (chunk in chunks) {
                    it.speak(chunk, TextToSpeech.QUEUE_FLUSH, null, "unique_utterance_id_part_${chunks.indexOf(chunk)}")
                }
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_CODE_SPEECH_INPUT) {
            if (resultCode == RESULT_OK && data != null) {
                val result = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                if (result != null && !result.isEmpty()) {
                    val recognizedText = result[0] // Get the most likely recognized phrase
                    edtxAi.setText(recognizedText)
                    try {
                        generateAIresponse(generativeModel, recognizedText)
                    } catch (ex: Exception) {
                         makeToast(aiContx, "Gemini Exception - $ex")
                    }
                }
            }
        }
    }


    override fun onItemClick(pos: Int) {
        val launchIntent = packageManager.getLaunchIntentForPackage(apps[pos].pName)
        startActivity(launchIntent)
    }

    override fun onInit(status: Int) {
        // TODO Auto-generated method stub
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale.UK)

            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Toast.makeText(this, "Language Not Supported", Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object {
        // Use a singleton for GenerativeModel to reuse the underlying gRPC channel
        // and avoid "Previous channel was garbage collected without being shut down" warnings.
        private val generativeModelInstance: GenerativeModel by lazy {
            Firebase.ai(backend = GenerativeBackend.googleAI())
                .generativeModel("gemini-3.8-flash")
        }
    }


}