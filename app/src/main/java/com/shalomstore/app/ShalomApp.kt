package com.shalomstore.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Punto de entrada de la aplicación. Hilt arma acá todas las dependencias. */
@HiltAndroidApp
class ShalomApp : Application()
