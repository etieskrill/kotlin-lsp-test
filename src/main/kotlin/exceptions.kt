open class LSPException(message: String? = null, cause: Throwable? = null) : RuntimeException(message, cause)

class LSPMethodNotFoundException(message: String, cause: Throwable? = null) : LSPException(message, cause)
