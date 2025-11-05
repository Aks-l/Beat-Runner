package com.bpmrun.core.common.exception

/**
 * Base exception for BPM Run app
 */
sealed class BpmRunException(message: String) : Exception(message)

class SensorNotAvailableException(message: String = "Required sensor not available") : 
    BpmRunException(message)

class AudioLoadException(message: String = "Failed to load audio track") : 
    BpmRunException(message)

class PermissionDeniedException(val permission: String) : 
    BpmRunException("Permission denied: $permission")

class DatabaseException(message: String, cause: Throwable? = null) : 
    BpmRunException(message) {
    init {
        if (cause != null) initCause(cause)
    }
}
