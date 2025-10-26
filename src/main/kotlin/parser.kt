import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

fun parseJsonRpcPacket(payload: String): LSPPacket {
    try {
        val request = Json.decodeFromString<JsonRpcRequest>(payload)
        if (request.jsonrpc != "2.0")
            throw UnsupportedOperationException("Unsupported JSON-RPC version: ${request.jsonrpc}")
        return parseJsonRpcMessage(request)
    } catch (_: SerializationException) {
    }

    try {
        val response = Json.decodeFromString<JsonRpcResponse>(payload)
        if (response.jsonrpc != "2.0")
            throw UnsupportedOperationException("Unsupported JSON-RPC version: ${response.jsonrpc}")
        return parseJsonRpcResponse(response)
    } catch (_: SerializationException) {
    }

    throw IllegalArgumentException("Invalid JSON-RPC packet:\n$payload")
}

private fun parseJsonRpcMessage(request: JsonRpcRequest): LSPPacket = when {
    request.id != null -> parseJsonRpcRequest(request)
    else -> parseJsonRpcNotification(request)
}

private fun parseJsonRpcRequest(request: JsonRpcRequest): LSPRequest {
    if (request.method.startsWith("$/"))
        throw LSPMethodNotFoundException("JSON-RPC requests may not start with $/")

    return when (request.method) {
        "TODO" -> {
            TODO()
        }
        else -> throw UnsupportedOperationException("Unknown LSP method: ${request.method}")
    }
}

private fun parseJsonRpcNotification(notif: JsonRpcRequest): LSPNotification {
    if (notif.method.startsWith("$/"))
        println("Received implementation-dependent notification (currently ignored):\n$notif")

    return when (notif.method) {
        "window/logMessage" -> {
            LSPLogMessage(
                LSPLogType.entries[notif.params.getValue("type").jsonPrimitive.content.toInt()],
                notif.params.getValue("message").jsonPrimitive.content
            )
        }
        else -> throw UnsupportedOperationException("Unknown LSP notification method: ${notif.method}")
    }
}

private fun parseJsonRpcResponse(response: JsonRpcResponse): LSPPacket = when {
    response.id == null -> throw IllegalArgumentException("JSON-RPC response must have an id")

    response.result != null -> LSPResult(
        response.id,
        response.result
    )

    response.error != null -> LSPError(
        response.id,
        LSPErrorCode.from(response.error.code),
        response.error.message,
        response.error.data
    )

    else -> throw UnsupportedOperationException(
        "Invalid JSON-RPC response message, neither 'result' nor 'error' are present: $response"
    )
}

@Serializable
private data class JsonRpcRequest(
    val jsonrpc: String,
    val id: Int? = null,
    val method: String,
    val params: JsonObject
)

@Serializable
private data class JsonRpcResponse(
    val jsonrpc: String,
    val id: Int? = null,
    val result: JsonElement? = null,
    val error: JsonRpcError? = null
)

@Serializable
private data class JsonRpcError(
    val code: Int,
    val message: String,
    val data: JsonElement? = null
)
