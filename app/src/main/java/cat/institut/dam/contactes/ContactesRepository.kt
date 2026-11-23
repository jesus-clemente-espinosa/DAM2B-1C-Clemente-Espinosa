package cat.institut.dam.contactes

import android.net.Uri

object ContactesRepository {
    private val contactes = mutableListOf<Contacte>()
    private val favorits = mutableSetOf<Int>()
    private val fotos = mutableMapOf<Int, Uri>()

    val llista: List<Contacte>
        get() = contactes

    fun actualitza(novs: List<Contacte>) {
        contactes.clear()
        contactes.addAll(novs)
    }

    fun contacte(id: Int): Contacte? = contactes.firstOrNull { it.id == id }

    fun esFavorit(id: Int): Boolean = id in favorits

    fun alternaFavorit(id: Int) {
        if (!favorits.add(id)) favorits.remove(id)
    }

    fun cerca(texte: String): List<Contacte> {
        if (texte.isBlank()) return contactes.toList()
        return contactes.filter {
            it.nom.contains(texte, ignoreCase = true) ||
                    it.ciutat.contains(texte, ignoreCase = true) ||
                    it.email.contains(texte, ignoreCase = true)
        }
    }

    fun desaFoto(id: Int, uri: Uri) {
        fotos[id] = uri
    }

    fun foto(id: Int): Uri? = fotos[id]
}