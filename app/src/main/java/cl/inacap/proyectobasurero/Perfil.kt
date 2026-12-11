package cl.inacap.proyectobasurero

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class Perfil : AppCompatActivity() {

    private lateinit var tvusuperfil: TextView
    private lateinit var tvnomper: TextView
    private lateinit var tvemaper: TextView
    private lateinit var tvtipper: TextView
    private lateinit var tvconper: TextView
    private lateinit var btnvolper: Button

    // Controles adicionales definidos en el layout
    private lateinit var tvrutper: TextView
    private lateinit var tvapeper: TextView

    // Objeto donde se recibirá el objeto "usu".
    private var usu: Usuario? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_perfil)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        tvusuperfil = findViewById(R.id.tvusuperfil)
        tvnomper = findViewById(R.id.tvnomper)
        tvemaper = findViewById(R.id.tvemaper)
        tvtipper = findViewById(R.id.tvncarer)
        tvconper = findViewById(R.id.tvconper)
        btnvolper = findViewById(R.id.btnvolper)

        tvrutper = findViewById(R.id.tvrutper)
        tvapeper = findViewById(R.id.tvapeper)

        // Se recibe el objeto enviado desde la actividad anterior.
        usu = intent.getSerializableExtra("usu", Usuario::class.java)

        // Se muestra el dato solo si NO es NULL
        tvusuperfil.setText("Bienvenido Usuario : " + usu?.nombre)
        tvrutper.setText(usu?.rut)
        tvnomper.setText(usu?.nombre?.lowercase())
        tvapeper.setText(usu?.apellido?.lowercase())
        tvemaper.setText(usu?.email?.lowercase())
        tvtipper.setText(usu?.tipo?.lowercase())
        // Muestra el hash SHA-256 de la contraseña (nunca texto plano)
        val hashCon = usu?.contraseña ?: ""
        tvconper.setText(if (hashCon.length > 20) hashCon.substring(0, 20) + "..." else hashCon)

        volver()
        desactivarFlecha()
    } // Cierra el "onCreate".

    fun volver() {
        btnvolper.setOnClickListener {
            var intent = Intent(this@Perfil, Menu::class.java)
            intent.putExtra("usu", usu)
            startActivity(intent)
        }
    } // Cierra la función "volver".

    private fun desactivarFlecha() {
        onBackPressedDispatcher.addCallback(this) {
            // finish()
        }
    } // Cierra la función "desactivarFlecha".
} // Cierra la clase "Perfil".
