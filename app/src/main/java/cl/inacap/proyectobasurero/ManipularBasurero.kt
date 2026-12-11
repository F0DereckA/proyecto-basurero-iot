package cl.inacap.proyectobasurero

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ManipularBasurero : AppCompatActivity() {

    private lateinit var tvusumanipular: TextView
    private lateinit var btnvolman: Button
    private lateinit var btnon: Button
    private lateinit var btnoff: Button

    // Objeto donde se recibirá el objeto "usu".
    private var usu: Usuario? = null
    private var conectadoAFirebase: Boolean = true
    private var huboDesconexion: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_manipular_basurero)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        tvusumanipular = findViewById(R.id.tvusumanipular)
        btnon = findViewById(R.id.btnon)
        btnoff = findViewById(R.id.btnoff)
        btnvolman = findViewById(R.id.btnvolman)

        // Se recibe el objeto enviado desde la actividad anterior.
        usu = intent.getSerializableExtra("usu", Usuario::class.java)

        // Se muestra el dato solo si NO es NULL
        tvusumanipular.text = "Bienvenido Usuario : " + usu?.nombre

        observarConexionFirebase()
        botonOn()
        botonOff()
        volver()
        desactivarFlecha()
    } // Cierra el "onCreate".

    private fun observarConexionFirebase() {
        val connectedRef = FirebaseDatabase.getInstance().getReference(".info/connected")
        connectedRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val conectado = snapshot.getValue(Boolean::class.java) ?: false
                conectadoAFirebase = conectado
                if (!conectado) {
                    huboDesconexion = true
                } else if (huboDesconexion) {
                    huboDesconexion = false
                    Toast.makeText(
                        this@ManipularBasurero,
                        "Conexión restablecida: datos sincronizados con Firebase",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun enviarComandoFirebase(comando: String, estadoTapa: String, descripcionLog: String) {
        val dbBasurero = FirebaseDatabase.getInstance().getReference("Basurero")
        val actualizaciones = HashMap<String, Any>()
        actualizaciones["comando"] = comando
        actualizaciones["estadoTapa"] = estadoTapa
        if (comando == "ON") {
            actualizaciones["aperturas"] = ServerValue.increment(1)
        }
        dbBasurero.updateChildren(actualizaciones)

        val ahora = Date()
        val fecha = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(ahora)
        val hora = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(ahora)

        val dbDatos = FirebaseDatabase.getInstance().getReference("Datos")
        val nuevoRegistro = Datos(
            descripcion = descripcionLog,
            distancia = "0",
            fecha = fecha,
            hora = hora
        )
        dbDatos.push().setValue(nuevoRegistro)
    }

    fun botonOn() {
        btnon.setOnClickListener {
            val desc = if (conectadoAFirebase) "Tapa Abierta (App)" else "Tapa Abierta (App) [Offline]"
            enviarComandoFirebase("ON", "Abierta", desc)
            val extra = if (!conectadoAFirebase) "\nSin red: guardado temporalmente" else ""
            Toast.makeText(
                this@ManipularBasurero,
                "Basurero ESP32: Tapa Abierta (ON)$extra",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun botonOff() {
        btnoff.setOnClickListener {
            val desc = if (conectadoAFirebase) "Tapa Cerrada (App)" else "Tapa Cerrada (App) [Offline]"
            enviarComandoFirebase("OFF", "Cerrada", desc)
            val extra = if (!conectadoAFirebase) "\nSin red: guardado temporalmente" else ""
            Toast.makeText(
                this@ManipularBasurero,
                "Basurero ESP32: Tapa Cerrada (OFF)$extra",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun volver() {
        btnvolman.setOnClickListener {
            val intent = Intent(this@ManipularBasurero, Menu::class.java)
            intent.putExtra("usu", usu)
            startActivity(intent)
        }
    } // Cierra la función "volver".

    private fun desactivarFlecha() {
        onBackPressedDispatcher.addCallback(this) {
            // finish()
        }
    } // Cierra la función "desactivarFlecha".
} // Cierra la clase "ManipularBasurero".
