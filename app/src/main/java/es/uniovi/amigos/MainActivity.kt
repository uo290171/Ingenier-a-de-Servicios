package es.uniovi.amigos

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.EditText
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

class MainActivity : AppCompatActivity() {
    private var map: MapView? = null // Referencia al objeto MapView
    private val viewModel: MainViewModel by viewModels()

    // --- DEFINE EL OBJETO de tipo BroadcastReceiver ---
    private val updateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            // Comprueba que es el aviso que nos interesa
            if (intent?.action == "updateFromServer") {
                Log.d("MainActivity", "¡Aviso de FCM recibido! hay que actualizar amigos...")
                viewModel.getAmigosList()
            }
        }
    }

    private val requestPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            // Este bloque se ejecuta cuando el usuario responde al diálogo
            if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
                // Permiso concedido
                Log.d("Permissions", "Permiso de GPS CONCEDIDO")
                viewModel.startLocationUpdates()
            } else {
                // Permiso denegado
                Log.d("Permissions", "Permiso de GPS DENEGADO")
            }
        }

    private fun checkAndRequestLocationPermissions() {
        val permissionsToRequest = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        // Comprueba si ya tenemos los permisos
        if (permissionsToRequest.all
            { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }
        ) {
            Log.d("Permissions", "Permisos ya concedidos. Iniciando GPS.")
            viewModel.startLocationUpdates()
        } else {
            // Si no los tenemos, lanzamos el diálogo para pedirlos
            Log.d("Permissions", "No tenemos permisos. Solicitándolos...")
            requestPermissionLauncher.launch(permissionsToRequest)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Cargar el layout
        setContentView(R.layout.activity_main)

        // 2. Leer la configuración de la aplicación e inicializar mapa
        // Esta es una operación de E/S en disco, para no bloquear el hilo GUI lo lanzamos
        // en un hilo separado, via una corutina
        lifecycleScope.launch {
            // Dentro de la corutina, usamos un hilo del pool de hilos I/O
            withContext(Dispatchers.IO) {
                val ctx: Context = applicationContext
                Configuration.getInstance().load(ctx, PreferenceManager.getDefaultSharedPreferences(ctx))
            }
            // Una vez cargada la configuración, inicializamos el mapa
            map = findViewById(R.id.map)
            map?.setTileSource(TileSourceFactory.MAPNIK)
            centrarMapaEnEuropa()
        }

        viewModel.amigosList.observe(this) { listaDeAmigos ->
            // Este bloque de código se ejecutará automáticamente
            // cada vez que el ViewModel actualice la lista
            Log.d("MainActivity", "¡Observer notificado! Amigos: $listaDeAmigos")
            paintAmigosList(listaDeAmigos)
        }

        checkAndRequestLocationPermissions()
        askUserName()
    }

    override fun onResume() {
        super.onResume()
        map?.onResume()
        // --- REGISTRA EL RECEPTOR ---
        Log.d("MainActivity", "Registrando el receptor de avisos...")
        val filter = IntentFilter("updateFromServer")
        registerReceiver(updateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
    }

    override fun onPause() {
        super.onPause()
        map?.onPause()
        // --- DESREGISTRA EL RECEPTOR ---
        Log.d("MainActivity", "Desregistrando el receptor de avisos...")
        unregisterReceiver(updateReceiver)
    }
    fun centrarMapaEnEuropa() {
        // Esta función mueve el centro del mapa a Paris y ajusta el zoom
        // para que se vea Europa
        val mapController = map?.controller
        mapController?.setZoom(5.5)
        val startPoint = GeoPoint(48.8583, 2.2944)
        mapController?.setCenter(startPoint)
    }

    private fun addMarker(latitud: Double, longitud: Double, name: String?) {
        map?.let { mapaNoNulo ->
            val coords = GeoPoint(latitud, longitud)
            val startMarker = Marker(mapaNoNulo)
            startMarker.position = coords
            startMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            startMarker.title = name
            mapaNoNulo.overlays.add(startMarker)
        }
    }

    private fun paintAmigosList(amigos: List<Amigo>) {
        // se borran las chinchetas anteriores antes de pintar las nuevas
        map?.overlays?.clear()
        for (amigo in amigos) {
            val lat = amigo.lati.toDoubleOrNull()
            val lon = amigo.longi.toDoubleOrNull()
            if (lat != null && lon != null) {
                addMarker(lat, lon, amigo.name)
            }
        }
        map?.invalidate()
    }

    private fun askUserName() {
        // 1. Crear el constructor del diálogo
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Identificación")
        builder.setMessage("Introduce tu nombre de usuario:")

        // 2. Crear un EditText para que el usuario escriba
        val input = EditText(this)
        builder.setView(input)

        // 3. Configurar el botón "OK"
        builder.setPositiveButton("Aceptar") { dialog, which ->
            val name = input.text.toString()
            // 4. Si el usuario escribió un nombre, se lo pasamos al ViewModel
            if (name.isNotBlank()) {
                viewModel.setUserName(name)
            }
        }

        // 5. Mostrar el diálogo
        builder.show()
    }
}
