package at.projektmichi.willhabendealfinder

data class Deal(
    val id: String,
    val title: String,
    val price: String,
    val date: String,
    val source: String,
    val url: String,
    val description: String = ""
)
