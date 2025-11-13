package com.imovelpro.performance

import android.app.Activity
import android.os.Bundle
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import kotlin.system.measureTimeMillis

/**
 * Performance Monitor para acompanhar métricas de performance em tempo real
 * Monitora FPS, tempo de renderização, uso de memória e outros indicadores críticos
 */
class PerformanceMonitor {
    private var isMonitoring = false
    private val metrics = mutableMapOf<String, Any>()
    private var frameCount = 0
    private var lastFrameTime = 0L
    private var fps = 0f
    private val performanceCallbacks = mutableListOf<PerformanceCallback>()
    
    /**
     * Inicia monitoramento de performance
     */
    fun startMonitoring(activity: Activity) {
        isMonitoring = true
        metrics["start_time"] = System.currentTimeMillis()
        metrics["activity_name"] = activity.javaClass.simpleName
        
        CoroutineScope(Dispatchers.Main).launch {
            monitorFPS()
            monitorMemory()
            monitorRenderTime()
        }
        
        // Setup frame rate monitoring
        activity.window.decorView.setOnSystemUiVisibilityChangeListener { visibility ->
            // Handle system UI visibility changes
        }
    }
    
    /**
     * Para monitoramento
     */
    fun stopMonitoring() {
        isMonitoring = false
        metrics["end_time"] = System.currentTimeMillis()
        notifyCallbacks()
    }
    
    /**
     * Mede tempo de execução de uma operação
     */
    inline fun <T> measureExecutionTime(operation: String, block: () -> T): T {
        val startTime = System.currentTimeMillis()
        val result = block()
        val endTime = System.currentTimeMillis()
        val executionTime = endTime - startTime
        
        metrics[operation] = executionTime
        
        if (executionTime > 1000) { // > 1 segundo
            notifySlowOperation(operation, executionTime)
        }
        
        return result
    }
    
    /**
     * Registra evento de performance
     */
    fun logEvent(eventName: String, properties: Map<String, Any> = emptyMap()) {
        val event = PerformanceEvent(
            name = eventName,
            timestamp = System.currentTimeMillis(),
            properties = properties
        )
        
        notifyCallbacks()
    }
    
    /**
     * Adiciona callback para notificações de performance
     */
    fun addCallback(callback: PerformanceCallback) {
        performanceCallbacks.add(callback)
    }
    
    /**
     * Remove callback
     */
    fun removeCallback(callback: PerformanceCallback) {
        performanceCallbacks.remove(callback)
    }
    
    private suspend fun monitorFPS() {
        while (isMonitoring) {
            frameCount++
            val currentTime = System.currentTimeMillis()
            
            if (currentTime - lastFrameTime >= 1000) { // A cada segundo
                fps = frameCount / ((currentTime - lastFrameTime) / 1000f)
                metrics["current_fps"] = fps
                
                if (fps < 30f) {
                    notifyLowFPS(fps)
                }
                
                frameCount = 0
                lastFrameTime = currentTime
            }
            
            delay(16) // ~60fps
        }
    }
    
    private suspend fun monitorMemory() {
        while (isMonitoring) {
            val runtime = Runtime.getRuntime()
            val usedMemory = runtime.totalMemory() - runtime.freeMemory()
            val maxMemory = runtime.maxMemory()
            val memoryUsagePercentage = (usedMemory * 100f) / maxMemory
            
            metrics["memory_usage_mb"] = usedMemory / (1024 * 1024)
            metrics["memory_usage_percentage"] = memoryUsagePercentage
            
            if (memoryUsagePercentage > 80f) {
                notifyHighMemoryUsage(memoryUsagePercentage)
            }
            
            delay(5000) // A cada 5 segundos
        }
    }
    
    private suspend fun monitorRenderTime() {
        while (isMonitoring) {
            val renderStart = System.nanoTime()
            
            // Simulate render time measurement
            delay(16) // ~60fps
            val renderTime = (System.nanoTime() - renderStart) / 1_000_000 // ms
            
            metrics["render_time_ms"] = renderTime
            
            if (renderTime > 16.67f) { // > 60fps frame time
                notifySlowRender(renderTime)
            }
            
            delay(100) // A cada 100ms
        }
    }
    
    private fun notifyCallbacks() {
        performanceCallbacks.forEach { callback ->
            callback.onMetricsUpdated(metrics.toMap())
        }
    }
    
    private fun notifySlowOperation(operation: String, time: Long) {
        performanceCallbacks.forEach { callback ->
            callback.onSlowOperation(operation, time)
        }
    }
    
    private fun notifyLowFPS(fps: Float) {
        performanceCallbacks.forEach { callback ->
            callback.onLowFPS(fps)
        }
    }
    
    private fun notifyHighMemoryUsage(percentage: Float) {
        performanceCallbacks.forEach { callback ->
            callback.onHighMemoryUsage(percentage)
        }
    }
    
    private fun notifySlowRender(renderTime: Float) {
        performanceCallbacks.forEach { callback ->
            callback.onSlowRender(renderTime)
        }
    }
    
    /**
     * Gera relatório de performance
     */
    fun generateReport(): PerformanceReport {
        val startTime = metrics["start_time"] as? Long ?: 0
        val endTime = metrics["end_time"] as? Long ?: System.currentTimeMillis()
        val duration = endTime - startTime
        
        return PerformanceReport(
            duration = duration,
            averageFPS = metrics["average_fps"] as? Float ?: 0f,
            currentFPS = metrics["current_fps"] as? Float ?: 0f,
            peakMemoryUsage = metrics["peak_memory_mb"] as? Float ?: 0f,
            averageRenderTime = metrics["average_render_time_ms"] as? Float ?: 0f,
            slowOperations = metrics.filter { (key, _) ->
                key.startsWith("slow_") || (key !in listOf("start_time", "end_time", "activity_name"))
            },
            recommendations = generateRecommendations()
        )
    }
    
    private fun generateRecommendations(): List<String> {
        val recommendations = mutableListOf<String>()
        
        val currentFPS = metrics["current_fps"] as? Float ?: 60f
        if (currentFPS < 30f) {
            recommendations.add("Considere otimizar a renderização da UI - FPS baixo detectado")
        }
        
        val memoryUsage = metrics["memory_usage_percentage"] as? Float ?: 0f
        if (memoryUsage > 70f) {
            recommendations.add("Alto uso de memória - considere implementar garbage collection mais agressivo")
        }
        
        val renderTime = metrics["render_time_ms"] as? Float ?: 0f
        if (renderTime > 16.67f) {
            recommendations.add("Tempo de renderização alto - otimize composables complexos")
        }
        
        return recommendations
    }
}

/**
 * Callback para eventos de performance
 */
interface PerformanceCallback {
    fun onMetricsUpdated(metrics: Map<String, Any>)
    fun onSlowOperation(operation: String, time: Long)
    fun onLowFPS(fps: Float)
    fun onHighMemoryUsage(percentage: Float)
    fun onSlowRender(renderTime: Float)
}

/**
 * Dados de evento de performance
 */
data class PerformanceEvent(
    val name: String,
    val timestamp: Long,
    val properties: Map<String, Any> = emptyMap()
)

/**
 * Relatório completo de performance
 */
data class PerformanceReport(
    val duration: Long,
    val averageFPS: Float,
    val currentFPS: Float,
    val peakMemoryUsage: Float,
    val averageRenderTime: Float,
    val slowOperations: Map<String, Any>,
    val recommendations: List<String>
)

/**
 * Composable para monitoramento em tempo real
 */
@Composable
fun PerformanceMonitorScreen(
    monitor: PerformanceMonitor,
    isVisible: Boolean
) {
    val metrics by remember { mutableStateOf(monitor.metrics) }
    
    if (isVisible) {
        DisposableEffect(monitor) {
            val callback = object : PerformanceCallback {
                override fun onMetricsUpdated(updatedMetrics: Map<String, Any>) {
                    // Update composable state
                }
                
                override fun onSlowOperation(operation: String, time: Long) {
                    // Handle slow operation
                }
                
                override fun onLowFPS(fps: Float) {
                    // Handle low FPS
                }
                
 override fun onHighMemoryUsage(percentage: Float) {
                    // Handle high memory usage
                }
                
                override fun onSlowRender(renderTime: Float) {
                    // Handle slow render
                }
            }
            
            monitor.addCallback(callback)
            
            onDispose {
                monitor.removeCallback(callback)
            }
        }
        
        // Performance overlay for development
        if (BuildConfig.DEBUG) {
            PerformanceOverlay(metrics)
        }
    }
}

/**
 * Overlay de performance para desenvolvimento
 */
@Composable
fun PerformanceOverlay(metrics: Map<String, Any>) {
    androidx.compose.foundation.Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                }
            }
    ) {
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.argb(180, 0, 0, 0)
            isAntiAlias = true
        }
        
        drawRoundRect(
            color = android.graphics.Color.argb(100, 0, 0, 0),
            topLeft = androidx.compose.ui.geometry.Offset.Zero,
            size = androidx.compose.ui.geometry.Size(200f, 120f)
        )
        
        // Draw performance metrics
        metrics.forEachIndexed { index, (key, value) ->
            drawString(
                text = "$key: $value",
                x = 10f,
                y = 20f + (index * 15),
                paint = paint
            )
        }
    }
}