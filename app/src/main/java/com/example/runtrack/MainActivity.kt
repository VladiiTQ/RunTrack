package com.example.runtrack

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale
import kotlin.math.abs

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var acelerometro: Sensor? = null
    private var giroscopio: Sensor? = null

    private lateinit var tvEstadoSensores: TextView
    private lateinit var tvAcelerometro: TextView
    private lateinit var tvGiroscopio: TextView
    private lateinit var tvMetricasFiltro: TextView
    private lateinit var btnAlternarMonitoreo: Button

    private var monitoreoActivo = true

    private var ultimoAccelX = 0f
    private var ultimoAccelY = 0f
    private var ultimoAccelZ = 0f

    private var ultimoGyroX = 0f
    private var ultimoGyroY = 0f
    private var ultimoGyroZ = 0f

    private var lecturasTotales = 0
    private var lecturasFiltradas = 0
    private var ultimaActualizacionMs = 0L

    private val umbralMovimiento = 0.25f
    private val intervaloMinimoMs = 150L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvEstadoSensores = findViewById(R.id.tvEstadoSensores)
        tvAcelerometro = findViewById(R.id.tvAcelerometro)
        tvGiroscopio = findViewById(R.id.tvGiroscopio)
        tvMetricasFiltro = findViewById(R.id.tvMetricasFiltro)
        btnAlternarMonitoreo = findViewById(R.id.btnAlternarMonitoreo)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        acelerometro = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        giroscopio = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

        val estadoAccel = if (acelerometro != null) "Disponible (${acelerometro?.name})" else "No disponible"
        val estadoGyro = if (giroscopio != null) "Disponible (${giroscopio?.name})" else "No disponible"
        tvEstadoSensores.text = "Hardware detectado:\n• Acelerómetro: $estadoAccel\n• Giroscopio: $estadoGyro"

        btnAlternarMonitoreo.setOnClickListener {
            monitoreoActivo = !monitoreoActivo
            if (monitoreoActivo) {
                registrarSensores()
                btnAlternarMonitoreo.text = "Pausar Monitoreo"
            } else {
                sensorManager.unregisterListener(this)
                btnAlternarMonitoreo.text = "Reanudar Monitoreo"
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (monitoreoActivo) {
            registrarSensores()
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    private fun registrarSensores() {
        acelerometro?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        giroscopio?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        lecturasTotales++

        val tiempoActual = System.currentTimeMillis()
        if (tiempoActual - ultimaActualizacionMs < intervaloMinimoMs) {
            lecturasFiltradas++
            actualizarMetricas()
            return
        }

        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                val delta = abs(x - ultimoAccelX) + abs(y - ultimoAccelY) + abs(z - ultimoAccelZ)
                if (delta >= umbralMovimiento) {
                    ultimoAccelX = x
                    ultimoAccelY = y
                    ultimoAccelZ = z
                    ultimaActualizacionMs = tiempoActual
                    tvAcelerometro.text = String.format(
                        Locale.getDefault(),
                        "Acelerómetro (m/s²):\nX: %.2f  |  Y: %.2f  |  Z: %.2f",
                        x, y, z
                    )
                } else {
                    lecturasFiltradas++
                }
            }

            Sensor.TYPE_GYROSCOPE -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                val delta = abs(x - ultimoGyroX) + abs(y - ultimoGyroY) + abs(z - ultimoGyroZ)
                if (delta >= umbralMovimiento) {
                    ultimoGyroX = x
                    ultimoGyroY = y
                    ultimoGyroZ = z
                    ultimaActualizacionMs = tiempoActual
                    tvGiroscopio.text = String.format(
                        Locale.getDefault(),
                        "Giroscopio (rad/s):\nX: %.2f  |  Y: %.2f  |  Z: %.2f",
                        x, y, z
                    )
                } else {
                    lecturasFiltradas++
                }
            }
        }

        actualizarMetricas()
    }

    private fun actualizarMetricas() {
        val porcentajeAhorro = if (lecturasTotales > 0) {
            (lecturasFiltradas * 100) / lecturasTotales
        } else {
            0
        }
        tvMetricasFiltro.text =
            "Control de Eventos y Batería:\n" +
                    "• Eventos recibidos del hardware: $lecturasTotales\n" +
                    "• Lecturas duplicadas descartadas: $lecturasFiltradas\n" +
                    "• Reducción de carga en UI/Batería: $porcentajeAhorro%"
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }
}