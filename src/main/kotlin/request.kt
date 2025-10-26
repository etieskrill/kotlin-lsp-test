import org.intellij.lang.annotations.Language
import java.io.BufferedReader
import kotlin.io.path.Path
import kotlin.io.path.absolutePathString
import kotlin.time.Duration.Companion.seconds

fun main() {
    val process = ProcessBuilder(".\\server\\bin\\kotlin-language-server.bat").start()

    Thread {
        val input = process.inputReader()

        val chars = CharArray(2048)
        var lastString = ""
        fun BufferedReader.read(num: Int): String {
            read(chars, 0, num)
            lastString = chars.sliceArray(0..num - 1).joinToString("")
            return lastString
        }

        while (true) {
            if (!input.ready()) continue
            if (input.read("Content-Length: ".length) != "Content-Length: ")
                throw IllegalArgumentException("Malformed Content-Length header: $lastString")
            
            val contentLength = input.readLine().toIntOrNull() ?:
                throw IllegalArgumentException("Malformed Content-Length header value: $lastString")

            if (input.readLine().isNotBlank())
                throw IllegalArgumentException("Newline required after header segment")

            val payload = input.read(contentLength)

            val rpcMessage = parseJsonRpcPacket(payload)
            when (rpcMessage) {
                is LSPLogMessage -> println("Server message [${rpcMessage.type.name}]: ${rpcMessage.message}")
                else -> println("Received packet: $rpcMessage")
            }
        }
    }.start()

    Thread {
        while (true) {
//            println("SERVER LOG: ${process.errorReader().readLine()}")
            process.errorReader().readLine()
        }
    }.start()

    try {
        init(process)
        Thread.sleep(20.seconds.inWholeMilliseconds)
        hover(process)
    } finally {
        process.waitFor()
    }
}

fun init(process: Process) {
    @Language("JSON") val content = """
            {
                "jsonrpc": "2.0",
                "id": 0,
                "method": "initialize",
                "params": {
                    "processId": ${ProcessHandle.current().pid().toInt()},
                    "clientInfo": {
                        "name": "wololo",
                        "version": "1.0.0"
                    },
                    "capabilities": {},
                    "workspaceFolders": [
                        {
                            "uri": "file:///${Path(".").absolutePathString().removeSuffix("\\.").replace("\\", "/")}",
                            "name": "wololo"
                        }
                    ]
                }
            }""".trimIndent()
    val message = "Content-Length: ${content.toByteArray().size + 1}\n\r\n\r$content"

    println("Sending message:\n$message")
    process.outputWriter().write(message)
    process.outputWriter().flush()
}

fun hover(process: Process) {
    @Language("JSON") val content = """
        {
          "jsonrpc": "2.0",
          "id": 1,
          "method": "textDocument/hover",
          "params": {
            "textDocument": {
              "uri": "file:///${Path(".").absolutePathString().removeSuffix("\\.").replace("\\", "/")}/src/main/kotlin/testibus.kt"
            },
            "position": {
              "line": 1,
              "character": 8
            }
          }
        }
    """.trimIndent()

    val message = "Content-Length: ${content.toByteArray().size + 1}\n\r\n\r$content"

    println("Sending message:\n$message")
    process.outputWriter().write(message)
    process.outputWriter().flush()
}
