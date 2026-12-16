package es.uniovi.converter

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class MainViewModel : ViewModel() {
    // ahora la tasa de cambio esta en el viewmodel en vez de en la activity
    var euroToDollar: Double = 1.16
    var yaDescargado: Boolean = false  // para evitar multiples descargas

    // se ejecuta una sola vez, aunque la activity se destruya y se cree otra
    init {
        Log.d("MainViewModel", "ViewModel created! Fetching data...")
    }

    fun fetchExchangeRate() {
        // si ya se descargo no se hace nada
        if (yaDescargado) return

        viewModelScope.launch {
            try {
                val response = RetrofitClient.api.convert("EUR", "USD", 1.0)
                val exchangeRateResponse = response.body()
                if (!response.isSuccessful || exchangeRateResponse == null) {
                    Log.e("MainViewModel", "Error al obtener el cambio: ${response.code()}")
                    return@launch
                }
                euroToDollar = exchangeRateResponse.rates.USD
                yaDescargado = true
                Log.d("MainViewModel", "Cambio actualizado: $euroToDollar")
            } catch (e: Exception) {
                Log.e("MainViewModel", "Excepción al obtener el cambio", e)
            }
        }
    }
}
