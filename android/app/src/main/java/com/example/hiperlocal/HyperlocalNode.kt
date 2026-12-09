package com.example.hiperlocal

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy

class HyperlocalNode(
    context: Context,
    private val roomId: String,   // ex: "CINE-SALA3"
    private val nick: String      // ex: "anon-7f3a"
) {
    private val client: ConnectionsClient = Nearby.getConnectionsClient(context)
    private val serviceId = "com.example.hiperlocal"   // igual em todos os aparelhos
    private val strategy = Strategy.P2P_CLUSTER        // muitos-para-muitos
    private val myName = "$roomId|$nick"

    // endpointId -> "sala|nick"
    private val peers = mutableMapOf<String, String>()

    var onMessage: ((from: String, text: String) -> Unit)? = null
    var onPeersChanged: ((count: Int) -> Unit)? = null
    var onStatus: ((message: String) -> Unit)? = null

    fun start() {
        client.startAdvertising(
            myName, serviceId, connectionLifecycle,
            AdvertisingOptions.Builder().setStrategy(strategy).build()
        )
            .addOnSuccessListener { onStatus?.invoke("Anunciando na sala $roomId") }
            .addOnFailureListener { onStatus?.invoke("Erro ao anunciar: ${it.message}") }

        client.startDiscovery(
            serviceId, endpointDiscovery,
            DiscoveryOptions.Builder().setStrategy(strategy).build()
        )
            .addOnSuccessListener { onStatus?.invoke("Procurando pessoas...") }
            .addOnFailureListener { onStatus?.invoke("Erro ao buscar: ${it.message}") }
    }

    fun stop() {
        client.stopAdvertising()
        client.stopDiscovery()
        client.stopAllEndpoints()
        peers.clear()
        onPeersChanged?.invoke(0)
    }

    fun send(text: String) {
        if (peers.isEmpty()) return
        val payload = Payload.fromBytes(text.toByteArray(Charsets.UTF_8))
        peers.keys.forEach { client.sendPayload(it, payload) }
    }

    private fun parse(name: String): Pair<String, String>? {
        val parts = name.split("|", limit = 2)
        return if (parts.size == 2) parts[0] to parts[1] else null
    }

    private val endpointDiscovery = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            val (room, peerNick) = parse(info.endpointName) ?: return
            if (room != roomId) return                 // ignora outras salas
            // Desempate: só o lado com nick "menor" pede a conexão
            if (nick < peerNick) {
                client.requestConnection(myName, endpointId, connectionLifecycle)
                    .addOnFailureListener { onStatus?.invoke("Falha ao conectar: ${it.message}") }
            }
        }

        override fun onEndpointLost(endpointId: String) {}
    }

    private val connectionLifecycle = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            val parsed = parse(info.endpointName)
            if (parsed == null || parsed.first != roomId) {
                client.rejectConnection(endpointId)    // sala diferente: recusa
                return
            }
            // PoC: aceita automaticamente.
            // Produção: validar info.authenticationDigits com o usuário.
            peers[endpointId] = info.endpointName
            client.acceptConnection(endpointId, payloadCallback)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (!result.status.isSuccess) peers.remove(endpointId)
            onPeersChanged?.invoke(peers.size)
        }

        override fun onDisconnected(endpointId: String) {
            peers.remove(endpointId)
            onPeersChanged?.invoke(peers.size)
        }
    }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            val bytes = payload.asBytes() ?: return
            val from = peers[endpointId]?.substringAfter("|") ?: endpointId
            onMessage?.invoke(from, String(bytes, Charsets.UTF_8))
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {}
    }
}