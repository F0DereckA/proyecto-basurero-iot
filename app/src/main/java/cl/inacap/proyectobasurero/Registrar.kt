package cl.inacap.proyectobasurero

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.database.FirebaseDatabase

class Registrar : AppCompatActivity() {

    private lateinit var btnregcrear: Button
    private lateinit var btnvolcrear: Button
    private lateinit var txtrutcrear: EditText
    private lateinit var tvnomcrear: EditText
    private lateinit var tvapecrear: EditText
    private lateinit var tvcorcrear: EditText
    private lateinit var tvcarcrear: EditText
    private lateinit var tvconcrear: EditText
    private lateinit var tvrepcrear: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_registrar)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        btnregcrear = findViewById(R.id.btnregcrear)
        btnvolcrear = findViewById(R.id.btnvolcrear)
        txtrutcrear = findViewById(R.id.txtrutcrear2)
        tvnomcrear = findViewById(R.id.tvnomcrear)
        tvapecrear = findViewById(R.id.tvapecrear)
        tvcorcrear = findViewById(R.id.tvcorcrear)
        tvcarcrear = findViewById(R.id.tvcarcrear)
        tvconcrear = findViewById(R.id.tvconcrear)
        tvrepcrear = findViewById(R.id.tvrepcrear)

        botonRegistrar()
        botonVolver()
        desactivarFlecha()
    }

    private fun botonRegistrar() {
        btnregcrear.setOnClickListener {
            val rut = txtrutcrear.text.toString().trim()
            val nom = tvnomcrear.text.toString().trim()
            val ape = tvapecrear.text.toString().trim()
            val cor = tvcorcrear.text.toString().trim()
            val car = tvcarcrear.text.toString().trim()
            val con = tvconcrear.text.toString().trim()
            val rep = tvrepcrear.text.toString().trim()

            if (rut.isEmpty() || nom.isEmpty() || ape.isEmpty() || cor.isEmpty() || car.isEmpty() || con.isEmpty() || rep.isEmpty()) {
                Toast.makeText(this, "¡Complete todos los campos!", Toast.LENGTH_SHORT).show()
            } else if (con != rep) {
                Toast.makeText(this, "¡Las contraseñas no coinciden!", Toast.LENGTH_SHORT).show()
            } else {
                // Cifra la contraseña con SHA-256 antes de guardarla (Norma ISO/IEC 27400)
                val conCifrada = Seguridad.cifrarSHA256(con)

                val nuevoUsuario = Usuario(
                    nombre = nom.uppercase(),
                    email = cor.uppercase(),
                    tipo = car.uppercase(),
                    contraseña = conCifrada,
                    rut = rut,
                    apellido = ape.uppercase()
                )

                val dbref = FirebaseDatabase.getInstance().getReference("Usuario")
                val key = dbref.push().key ?: nom.uppercase()
                dbref.child(key).setValue(nuevoUsuario)

                Toast.makeText(this, "¡Cuenta creada con contraseña cifrada para ${nom}!", Toast.LENGTH_SHORT).show()
                val intent = Intent(this@Registrar, Principal::class.java)
                startActivity(intent)
                finish()
            }
        }
    }

    private fun botonVolver() {
        btnvolcrear.setOnClickListener {
            val intent = Intent(this@Registrar, Principal::class.java)
            startActivity(intent)
            finish()
        }
    }

    private fun desactivarFlecha() {
        onBackPressedDispatcher.addCallback(this) {
            val intent = Intent(this@Registrar, Principal::class.java)
            startActivity(intent)
            finish()
        }
    }
}
