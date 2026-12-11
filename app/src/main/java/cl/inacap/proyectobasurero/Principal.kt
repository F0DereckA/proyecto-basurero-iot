package cl.inacap.proyectobasurero

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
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

class Principal : AppCompatActivity() {

    private lateinit var txtusu: EditText
    private lateinit var txtcon: EditText
    private lateinit var btnini: Button
    private lateinit var btncrear: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true)
        } catch (_: Exception) {
            // Ya habilitado en esta instancia de la app
        }
        enableEdgeToEdge()
        setContentView(R.layout.activity_principal)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        txtusu = findViewById(R.id.txtusu)
        txtcon = findViewById(R.id.txtcon)
        btnini = findViewById(R.id.btnini)
        btncrear = findViewById(R.id.btncrear)

        val idlogin = findViewById<TextView>(R.id.idlogin)
        idlogin.setOnClickListener {
            val intent = Intent(this@Principal, Registrar::class.java)
            startActivity(intent)
        }

        botonLogin()
        botonCrearCuenta()
        desactivarFlecha()
    } // Cierra el "onCreate".

    fun botonCrearCuenta() {
        btncrear.setOnClickListener {
            var intent = Intent(this@Principal, Registrar::class.java)
            startActivity(intent)
        }
    }

    fun botonLogin() {
        btnini.setOnClickListener {
            if (txtusu.text.toString().trim().isEmpty() || txtcon.text.toString().trim().isEmpty()) {
                Toast.makeText(
                    this@Principal,
                    "¡ Complete Los Campos Faltantes !",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                var nom = txtusu.text.toString().trim().uppercase()
                var conPlano = txtcon.text.toString().trim()
                // Se cifra la contraseña ingresada con SHA-256 (Norma ISO/IEC 27400)
                var conCifrada = Seguridad.cifrarSHA256(conPlano)
                var ema = ""
                var tip = ""
                var rut = ""
                var ape = ""
                var estado = false

                var dbref = FirebaseDatabase.getInstance().getReference("Usuario")

                dbref.addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        for (x in snapshot.children) {
                            val dbNom = x.child("nombre").value?.toString() ?: ""
                            val dbCon = x.child("contraseña").value?.toString() ?: ""

                            // Compara exclusivamente contra el hash SHA-256 almacenado en Firebase
                            if (nom.equals(dbNom, ignoreCase = true) && conCifrada.equals(dbCon, ignoreCase = true)) {
                                estado = true
                                ema = x.child("email").value?.toString() ?: ""
                                tip = x.child("tipo").value?.toString() ?: ""
                                rut = x.child("rut").value?.toString() ?: ""
                                ape = x.child("apellido").value?.toString() ?: ""

                                var usu = Usuario(nom, ema, tip, conCifrada, rut, ape)

                                var intent = Intent(this@Principal, Menu::class.java)
                                intent.putExtra("usu", usu)
                                startActivity(intent)
                                break
                            }
                        }

                        if (estado == false) {
                            txtusu.setText("")
                            txtcon.setText("")
                            ocultarTeclado()

                            Toast.makeText(
                                this@Principal,
                                "¡ Error de Usuario y/o Contraseña !",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } // Cierra el onDataChange

                    override fun onCancelled(error: DatabaseError) {
                        Toast.makeText(this@Principal, "Error de conexión con Firebase", Toast.LENGTH_SHORT).show()
                    }
                })
            } // Cierra el if/else.
        } // Cierra el evento onClick.
    } // Cierra la función "botonLogin".

    private fun desactivarFlecha() {
        onBackPressedDispatcher.addCallback(this) {

        }
    }

    private fun ocultarTeclado() {
        val view = currentFocus
        if (view != null) {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(view.windowToken, 0)
        }
    } // Cierra la función "ocultarTeclado".
} // Cierra la clase "Principal".
