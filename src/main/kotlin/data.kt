import kotlinx.serialization.json.JsonElement

interface LSPPacket

interface LSPNotification : LSPPacket

enum class LSPLogType { Error, Warning, Info, Log, Debug }
data class LSPLogMessage(val type: LSPLogType, val message: String) : LSPNotification

interface LSPMessage : LSPPacket {
    val id: Int
}

interface LSPRequest : LSPMessage {
    val method: String
    val params: List<String>
}

abstract class LSPResponse : LSPMessage

data class LSPResult(
    override val id: Int,
    val result: JsonElement,
) : LSPResponse()

data class LSPError(
    override val id: Int,
    val code: LSPErrorCode,
    val message: String,
    val data: JsonElement?
) : LSPResponse()

enum class LSPErrorCode(val code: Int) {
    ParseError(-32700),
    InvalidRequest(-37600),
    MethodNotFound(-32601),
    InvalidParams(-32602),
    InternalError(-32603),

    RequestFailed(-32803),
    ServerCancelled(-32802),
    ContentModified(-32801),
    RequestCancelled(-32800);

    companion object {
        fun from(code: Int) = entries.single { it.code == code }
    }
}
