package com.daymate.graphics.compositor

data class Layer(
    val id: String,
    val zOrder: Int,
    val visible: Boolean,
)

class LayerStack(layers: Collection<Layer>) {
    private val layers = layers.toMutableList()

    fun add(layer: Layer): Boolean {
        if (layers.any { it.id == layer.id }) return false
        layers.add(layer)
        return true
    }

    fun bringToFront(id: String): Boolean {
        val index = layers.indexOfFirst { it.id == id }
        if (index < 0) return false
        val layer = layers.removeAt(index)
        layers.add(layer.copy(zOrder = layers.size))
        return true
    }

    fun visibleLayers(): List<Layer> = layers.filter { it.visible }.sortedBy { it.zOrder }
}
