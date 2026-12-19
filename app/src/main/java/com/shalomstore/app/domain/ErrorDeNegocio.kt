package com.shalomstore.app.domain

/** Error esperable con un mensaje claro para mostrarle a la persona (ej.: "Ese número de caja ya existe"). */
class ErrorDeNegocio(mensaje: String) : Exception(mensaje)
