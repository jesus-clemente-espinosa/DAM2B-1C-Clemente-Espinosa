package cat.institut.dam.contactes

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * MainActivity — la llista de contactes.
 */
class MainActivity : AppCompatActivity() {

    companion object {
        /** Codi de la petició de permís de notificacions. */
        private const val REQUEST_NOTIFICACIONS = 100
    }

    private lateinit var etCerca: EditText
    private lateinit var btnActualitza: Button
    private lateinit var pbCarga: ProgressBar
    private lateinit var txtBuit: TextView
    private lateinit var txtAvis: TextView
    private lateinit var rvContactes: RecyclerView

    private val filPrincipal = Handler(Looper.getMainLooper())

    private val adapter = ContacteAdapter(
        onContacteClick = { contacte ->
            val intent = Intent(this, ContacteDetallActivity::class.java)
            intent.putExtra(ContacteDetallActivity.EXTRA_ID, contacte.id)
            startActivity(intent)
        },
        onFavoritClick = { contacte ->
            ContactesRepository.alternaFavorit(contacte.id)
        }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        Finestres.aplica(this, findViewById<View>(R.id.arrel))

        etCerca = findViewById(R.id.etCerca)
        btnActualitza = findViewById(R.id.btnActualitza)
        pbCarga = findViewById(R.id.pbCarga)
        txtBuit = findViewById(R.id.txtBuit)
        txtAvis = findViewById(R.id.txtAvis)
        rvContactes = findViewById(R.id.rvContactes)

        // TODO 1
        rvContactes.layoutManager = LinearLayoutManager(this)
        rvContactes.adapter = adapter

        // TODO 2
        etCerca.doAfterTextChanged { text ->
            mostraLlista(ContactesRepository.cerca(text?.toString().orEmpty()))
        }

        // TODO 3
        btnActualitza.setOnClickListener { carrega() }

        carrega()
    }

    override fun onResume() {
        super.onResume()
        // Al volver de la ficha, repinta para reflejar los favoritos
        mostraLlista(ContactesRepository.cerca(etCerca.text?.toString().orEmpty()))
    }

    /** Pone la lista en el adapter y muestra el texto adecuado si está vacía. */
    private fun mostraLlista(llista: List<Contacte>) {
        adapter.actualitza(llista)
        if (llista.isEmpty()) {
            val hiHaCerca = etCerca.text?.isNotBlank() == true
            txtBuit.setText(if (hiHaCerca) R.string.txt_buit_cerca else R.string.txt_buit)
            txtBuit.visibility = View.VISIBLE
        } else {
            txtBuit.visibility = View.GONE
        }
    }

    /** TODO 5: carga en segundo plano; si falla la red, usa el archivo local. */
    private fun carrega() {
        pbCarga.visibility = View.VISIBLE
        txtAvis.visibility = View.GONE
        btnActualitza.isEnabled = false

        Thread {
            var locals = false
            var error = false
            val dades: List<Contacte> = try {
                ContactesService.desDeXarxa()
            } catch (e: Exception) {
                locals = true
                try {
                    ContactesService.desDeRecurs(this)
                } catch (e2: Exception) {
                    error = true
                    emptyList<Contacte>()
                }
            }

            filPrincipal.post {
                if (isFinishing || isDestroyed) return@post
                ContactesRepository.actualitza(dades)
                mostraLlista(ContactesRepository.cerca(etCerca.text?.toString().orEmpty()))
                pbCarga.visibility = View.GONE
                btnActualitza.isEnabled = true
                txtAvis.visibility = if (locals && !error) View.VISIBLE else View.GONE

                if (error) {
                    Toast.makeText(this, R.string.error_carrega, Toast.LENGTH_LONG).show()
                } else if (!locals) {
                    demanaPermisNotificacions()
                }
            }
        }.start()
    }

    /** Pide el permiso (Android 13+) y, si ya está concedido, muestra la notificación. */
    private fun demanaPermisNotificacions() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Notificacions.mostra(this, ContactesRepository.llista.size)
            return
        }
        val permissio = Manifest.permission.POST_NOTIFICATIONS
        if (ContextCompat.checkSelfPermission(this, permissio) == PackageManager.PERMISSION_GRANTED) {
            Notificacions.mostra(this, ContactesRepository.llista.size)
            return
        }
        requestPermissions(arrayOf(permissio), REQUEST_NOTIFICACIONS)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICACIONS) {
            val concedit = grantResults.isNotEmpty() &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED
            if (concedit) {
                Notificacions.mostra(this, ContactesRepository.llista.size)
            } else {
                // TODO 6
                Toast.makeText(this, R.string.permis_denegada, Toast.LENGTH_LONG).show()
            }
        }
    }
}