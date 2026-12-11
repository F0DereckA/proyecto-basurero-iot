package cl.inacap.proyectobasurero

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.util.Collections

class Acciones : AppCompatActivity() {

    private lateinit var tvusuacciones: TextView
    private lateinit var lvdatos: ListView
    private lateinit var btnrefrescar: Button
    private lateinit var btnvolacc: Button

    // Objeto donde se recibirá el objeto "usu".
    private var usu: Usuario? = null

    private lateinit var dbref: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_acciones)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        tvusuacciones = findViewById(R.id.tvusuacciones)
        lvdatos = findViewById(R.id.lvdatos)
        btnrefrescar = findViewById(R.id.btnrefrescar)
        btnvolacc = findViewById(R.id.btnvolacc)

        // Se recibe el objeto enviado desde la actividad anterior.
        usu = intent.getSerializableExtra("usu", Usuario::class.java)

        // Se muestra el dato solo si NO es NULL
        tvusuacciones.text = "Bienvenido Usuario : " + usu?.nombre

        dbref = FirebaseDatabase.getInstance().getReference("Datos")
        dbref.keepSynced(true)

        listar_datos()
        btn_refrescar()
        volver()
        desactivarFlecha()
    } // Cierra el "onCreate".

    fun listar_datos() {
        val lisdat: ArrayList<Datos?> = ArrayList()
        val ada: ArrayAdapter<Datos?> = object : ArrayAdapter<Datos?>(
            this@Acciones,
            android.R.layout.simple_list_item_1,
            lisdat
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getView(position, convertView, parent)
                val item = getItem(position)
                val textView = view.findViewById<TextView>(android.R.id.text1)
                textView.setTextColor(Color.BLACK)

                if (item?.descripcion?.contains("[Offline]", ignoreCase = true) == true) {
                    // Tonalidad ámbar/naranja suave para registros sincronizados tras estar sin conexión
                    view.setBackgroundColor(Color.parseColor("#FFE0B2"))
                } else {
                    // Tonalidad verde muy suave / normal para registros en línea
                    view.setBackgroundColor(Color.parseColor("#F1F8E9"))
                }
                return view
            }
        }
        lvdatos.adapter = ada

        // Lectura manual (una sola vez al abrir o al presionar Refrescar Listado)
        dbref.get().addOnSuccessListener { snapshot ->
            cargarSnapshotEnLista(snapshot, lisdat, ada)
        }.addOnFailureListener {
            // Si no hay red, lee desde la caché local
            dbref.addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    cargarSnapshotEnLista(snapshot, lisdat, ada)
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(
                        this@Acciones,
                        "¡ Error al Obtener Datos !",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
        }
    } // Cierra la función "listar_datos".

    private fun cargarSnapshotEnLista(
        snapshot: DataSnapshot,
        lisdat: ArrayList<Datos?>,
        ada: ArrayAdapter<Datos?>
    ) {
        lisdat.clear()
        for (x in snapshot.children) {
            val descripcion = x.child("descripcion").value?.toString() ?: ""
            val distancia = x.child("distancia").value?.toString() ?: ""
            val fecha = x.child("fecha").value?.toString() ?: ""
            val hora = x.child("hora").value?.toString() ?: ""

            val datos = Datos(descripcion, distancia, fecha, hora)
            lisdat.add(datos)
        }
        Collections.reverse(lisdat)
        ada.notifyDataSetChanged()
    }

    fun btn_refrescar() {
        btnrefrescar.setOnClickListener {
            listar_datos()
            Toast.makeText(this@Acciones, "¡ Pantalla Refrescada !", Toast.LENGTH_SHORT).show()
        }
    } // Cierra la función "btn_refrescar".

    fun volver() {
        btnvolacc.setOnClickListener {
            val intent = Intent(this@Acciones, Menu::class.java)
            intent.putExtra("usu", usu)
            startActivity(intent)
        }
    } // Cierra la función "volver".

    private fun desactivarFlecha() {
        onBackPressedDispatcher.addCallback(this) {
            // finish()
        }
    } // Cierra la función "desactivarFlecha".
} // Cierra la clase "Acciones".
