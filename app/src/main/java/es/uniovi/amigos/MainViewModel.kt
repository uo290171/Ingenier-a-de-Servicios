package es.uniovi.amigos

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val locationFlow = application.createLocationFlow()

    // Privada: Solo el ViewModel puede modificar esta lista
    private val _amigosList = MutableLiveData<List<Amigo>>()
    // Pública: La Activity la "verá", pero no podrá modificarla
    val amigosList: LiveData<List<Amigo>> = _amigosList

    private var userName: String? = null
    var userId: Int? = null

    init {
        Log.d("MainViewModel", "MainViewModel created")
        // ya no hay polling: se pide la lista al arrancar y cuando llega un aviso fcm
        getAmigosList()    }

    fun getAmigosList() {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.api.getAmigos()
                if (!response.isSuccessful) {
                    Log.e("MainViewModel", "Error al pedir los amigos: ${response.code()}")
                    return@launch
                }
                val lista = response.body()
                if (lista == null) {
                    Log.e("MainViewModel", "La lista de amigos ha llegado vacia")
                    return@launch
                }
                _amigosList.setValue(lista)
                Log.d("MainViewModel", "Amigos: ${amigosList.value}")
            } catch (e: Exception) {
                Log.e("MainViewModel", "Excepcion al pedir los amigos", e)
            }
        }
    }



    fun startLocationUpdates() {
        // Lanzamos una corutina para consumir asíncronamente del Flow
        viewModelScope.launch {
            locationFlow.collect { result ->
                // Este bloque se llamará cada vez que el Flow emita un valor
                if (result is LocationResult.NewLocation) {
                    val location = result.location
                    Log.d("GPS", "Nueva ubicación: ${location.latitude}, ${location.longitude}")
                    // solo se actualiza si ya tenemos el id del usuario
                    userId?.let { idNoNulo ->
                        try {
                            val payload = LocationPayload(
                                location.latitude.toString(),
                                location.longitude.toString()
                            )
                            val response = RetrofitClient.api.updateAmigoPosition(idNoNulo, payload)
                            Log.d("GPS", "Posicion enviada al servidor: ${response.code()}")
                        } catch (e: Exception) {
                            Log.e("GPS", "Error al enviar la posicion", e)
                        }
                    }
                } else if (result is LocationResult.ProviderDisabled) {
                    Log.w("GPS", "El proveedor de GPS está desactivado.")
                } else if (result is LocationResult.PermissionDenied) {
                    Log.e("GPS", "Permiso de ubicación denegado.")
                    // Esto no debería pasar si la Activity lo hizo bien
                }
            }
        }
    }

    fun setUserName(name: String) {
        userName = name
        Log.d("MainViewModel", "Nombre de usuario establecido: $userName")
        // se busca el id del usuario en el backend
        viewModelScope.launch {
            try {
                val response = RetrofitClient.api.getAmigoByName(name)
                val amigo = response.body()
                if (!response.isSuccessful || amigo == null) {
                    Log.e("MainViewModel", "No se encuentra el amigo $name: ${response.code()}")
                    return@launch
                }
                userId = amigo.id
                Log.d("MainViewModel", "Id del usuario $userName: $userId")

                // token del dispositivo para las notificaciones fcm
                val token = FirebaseMessaging.getInstance().token.await()
                Log.d("MainViewModel", "Usuario: $userName, Id: $userId, Token: $token")

                // se guarda el token en el campo device del amigo
                val respuestaToken = RetrofitClient.api.updateAmigoDeviceToken(
                    amigo.id, DeviceTokenPayload(token)
                )
                Log.d("MainViewModel", "Token enviado al servidor: ${respuestaToken.code()}")
            } catch (e: Exception) {
                Log.e("MainViewModel", "Excepcion al pedir el id del usuario", e)
            }
        }
    }
}
