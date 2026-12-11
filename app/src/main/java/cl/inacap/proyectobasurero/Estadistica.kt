package cl.inacap.proyectobasurero

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class Estadistica : AppCompatActivity() {

    private lateinit var tvusuestadistica: TextView
    private lateinit var tvestcon1: TextView
    private lateinit var tvestcon2: TextView
    private lateinit var tvestcon3: TextView
    private lateinit var tvestcon4: TextView
    private lateinit var tvestcon5: TextView
    private lateinit var btnvolest: Button

    // Objeto donde se recibirá el objeto "usu".
    private var usu: Usuario? = null

    private var ultimaFecha: String = ""
    private var ultimaHora: String = ""

    private val handler = Handler(Looper.getMainLooper())
    private val actualizadorTiempo = object : Runnable {
        override fun run() {
            tvestcon4.text = formatearTiempoUltimaApertura(ultimaFecha, ultimaHora)
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_estadistica)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        tvusuestadistica = findViewById(R.id.tvusuacciones7)
        tvestcon1 = findViewById(R.id.tvestcon1)
        tvestcon2 = findViewById(R.id.tvestcon2)
        tvestcon3 = findViewById(R.id.tvestcon3)
        tvestcon4 = findViewById(R.id.tvestcon4)
        tvestcon5 = findViewById(R.id.tvestcon5)
        btnvolest = findViewById(R.id.btnvolest)

        // Se recibe el objeto enviado desde la actividad anterior.
        usu = intent.getSerializableExtra("usu", Usuario::class.java)

        // Se muestra el dato solo si NO es NULL
        tvusuestadistica.text = "Bienvenido Usuario : " + usu?.nombre

        cargarEstadisticasFirebase()
        handler.post(actualizadorTiempo)
        volver()
        desactivarFlecha()
    } // Cierra el "onCreate".

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(actualizadorTiempo)
    }

    private fun cargarEstadisticasFirebase() {
        val dbDatos = FirebaseDatabase.getInstance().getReference("Datos")
        dbDatos.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var aperturasBoton = 0
                var aperturasSensor = 0
                var totalHoy = 0
                var fechaReciente = ""
                var horaReciente = ""

                val sdfHoy = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
                sdfHoy.timeZone = TimeZone.getTimeZone("America/Santiago")
                val hoy = sdfHoy.format(Date())

                for (x in snapshot.children) {
                    val desc = x.child("descripcion").value?.toString() ?: ""
                    val fecha = x.child("fecha").value?.toString() ?: ""
                    val hora = x.child("hora").value?.toString() ?: ""

                    val esBoton = desc.contains("Boton", ignoreCase = true)
                    val esSensor = desc.contains("Obstaculo", ignoreCase = true)
                    val esApp = desc.contains("Tapa Abierta", ignoreCase = true)

                    if (esBoton) aperturasBoton++
                    if (esSensor) aperturasSensor++

                    if (esBoton || esSensor || esApp) {
                        if (fecha == hoy) {
                            totalHoy++
                        }
                        if (hora.isNotEmpty()) {
                            fechaReciente = fecha
                            horaReciente = hora
                        }
                    }
                }

                ultimaFecha = fechaReciente
                ultimaHora = horaReciente

                tvestcon1.text = aperturasBoton.toString()
                tvestcon2.text = aperturasSensor.toString()
                tvestcon3.text = totalHoy.toString()
                tvestcon4.text = formatearTiempoUltimaApertura(ultimaFecha, ultimaHora)
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@Estadistica, "Error al cargar estadísticas", Toast.LENGTH_SHORT).show()
            }
        })

        // Escucha el estado actual de la tapa en tiempo real
        val dbEstado = FirebaseDatabase.getInstance().getReference("Basurero").child("estadoTapa")
        dbEstado.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val estado = snapshot.value?.toString() ?: "Cerrada"
                tvestcon5.text = estado
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun formatearTiempoUltimaApertura(fecha: String, hora: String): String {
        if (hora.isEmpty()) return "Sin registros"
        return try {
            val sdf = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault())
            sdf.timeZone = TimeZone.getTimeZone("America/Santiago")
            val fechaApertura = sdf.parse("$fecha $hora") ?: return hora
            val diffSeg = (Date().time - fechaApertura.time) / 1000
            when {
                diffSeg < 0 -> "$hora (hace 0s)"
                diffSeg < 60 -> "$hora (hace ${diffSeg}s)"
                diffSeg < 3600 -> "$hora (hace ${diffSeg / 60} min)"
                else -> "$hora (hace ${diffSeg / 3600} h)"
            }
        } catch (e: Exception) {
            hora
        }
    }

    fun volver() {
        btnvolest.setOnClickListener {
            val intent = Intent(this@Estadistica, Menu::class.java)
            intent.putExtra("usu", usu)
            startActivity(intent)
        }
    } // Cierra la función "volver".

    private fun desactivarFlecha() {
        onBackPressedDispatcher.addCallback(this) {
            // finish()
        }
    } // Cierra la función "desactivarFlecha".
} // Cierra la clase "Estadistica".
