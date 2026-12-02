package cat.institut.dam.contactes

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class ContacteDetallActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "extra_id"
        private const val REQUEST_FOTO = 200
    }

    private val filPrincipal = Handler(Looper.getMainLooper())
    private lateinit var contacte: Contacte
    private lateinit var ivFoto: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detall)
        Finestres.aplica(this, findViewById<View>(R.id.arrel))

        val id = intent.getIntExtra(EXTRA_ID, -1)
        val trobat = ContactesRepository.contacte(id)
        if (trobat == null) {
            Toast.makeText(this, R.string.error_contacte, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        contacte = trobat

        ivFoto = findViewById(R.id.ivFoto)
        findViewById<TextView>(R.id.tvNom).text = contacte.nom
        findViewById<TextView>(R.id.tvEmail).text = contacte.email
        findViewById<TextView>(R.id.tvTelefon).text = contacte.telefon
        findViewById<TextView>(R.id.tvAdreca).text = contacte.adrecaCompleta
        findViewById<TextView>(R.id.tvWeb).text = contacte.web

        val chk = findViewById<CheckBox>(R.id.chkFavorit)
        chk.isChecked = ContactesRepository.esFavorit(contacte.id)
        chk.setOnCheckedChangeListener { _, _ ->
            ContactesRepository.alternaFavorit(contacte.id)
        }

        mostraFoto()
        configuraBotons()
    }

    private fun mostraFoto() {
        ivFoto.setImageResource(R.drawable.ic_contacte)
        val propia = ContactesRepository.foto(contacte.id)
        if (propia != null) {
            ivFoto.setImageURI(propia)
            return
        }
        Thread {
            val bitmap = ContactesService.baixaImatge(contacte.urlAvatar)
            filPrincipal.post {
                if (bitmap != null && !isFinishing && !isDestroyed) {
                    ivFoto.setImageBitmap(bitmap)
                }
            }
        }.start()
    }

    private fun obre(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.error_app_no_disponible, Toast.LENGTH_LONG).show()
        } catch (e: SecurityException) {
            Toast.makeText(this, R.string.error_app_no_disponible, Toast.LENGTH_LONG).show()
        }
    }

    private fun configuraBotons() {
        findViewById<Button>(R.id.btnTrucar).setOnClickListener {
            obre(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contacte.telefon}")))
        }
        findViewById<Button>(R.id.btnCorreu).setOnClickListener {
            obre(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${contacte.email}")))
        }
        findViewById<Button>(R.id.btnMapa).setOnClickListener {
            val etiqueta = Uri.encode(contacte.nom)
            obre(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(
                        "geo:${contacte.latitud},${contacte.longitud}" +
                                "?q=${contacte.latitud},${contacte.longitud}($etiqueta)"
                    )
                )
            )
        }
        findViewById<Button>(R.id.btnWeb).setOnClickListener {
            var web = contacte.web
            if (!web.startsWith("http")) web = "https://$web"
            obre(Intent(Intent.ACTION_VIEW, Uri.parse(web)))
        }
        findViewById<Button>(R.id.btnAlarma).setOnClickListener {
            val alarma = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, 9)
                putExtra(AlarmClock.EXTRA_MINUTES, 0)
                putExtra(
                    AlarmClock.EXTRA_MESSAGE,
                    getString(R.string.alarma_missatge, contacte.nom)
                )
            }
            obre(alarma)
        }
        findViewById<Button>(R.id.btnGaleria).setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
                addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                )
            }
            startActivityForResult(intent, REQUEST_FOTO)
        }
    }

    @Deprecated("Se mantiene para seguir el enunciado")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_FOTO || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (e: SecurityException) {
            // algunos selectores no conceden permiso persistente
        }
        ContactesRepository.desaFoto(contacte.id, uri)
        ivFoto.setImageURI(uri)
    }
}