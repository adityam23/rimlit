package app.rimlit.model

import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()
