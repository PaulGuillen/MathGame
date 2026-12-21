package devpaul.business.piensarapido.model

class User(
    var userId: String? = null,
    var name: String? = null,
    var rol: String = "alumno",
    val email: String? = null,
    val created: String? = null
) {
    override fun toString(): String = name.orEmpty()
}
