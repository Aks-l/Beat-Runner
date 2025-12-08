package com.bpmrun.core.common.exception

/**
 * Base sealed class for all BeatRunner application exceptions.
 *
 * All domain-specific exceptions should extend this class to enable
 * exhaustive `when` handling and consistent error messaging.
 *
 * @param message Human-readable description of the error.
 */
sealed class BpmRunException(message: String) : Exception(message)

/**
 * Thrown when a required hardware sensor is not available on the device.
 *
 * This may occur when step detector, step counter, or accelerometer sensors
 * are not present or cannot be accessed.
 *
 * @param message Description of which sensor is unavailable.
 */
class SensorNotAvailableException(message: String = "Required sensor not available") :
    BpmRunException(message)

/**
 * Thrown when an audio track fails to load.
 *
 * This may occur due to invalid URI, unsupported format, corrupted file,
 * or missing read permissions.
 *
 * @param message Description of the load failure.
 */
class AudioLoadException(message: String = "Failed to load audio track") :
    BpmRunException(message)

/**
 * Thrown when a required runtime permission is denied by the user.
 *
 * @property permission The Android permission string that was denied
 *                      (e.g., `Manifest.permission.ACTIVITY_RECOGNITION`).
 */
class PermissionDeniedException(val permission: String) :
    BpmRunException("Permission denied: $permission")

/**
 * Thrown when a database operation fails.
 *
 * Wraps underlying Room/SQLite exceptions with a descriptive message.
 *
 * @param message Description of what database operation failed.
 * @param cause The underlying exception that caused the failure, if any.
 */
class DatabaseException(message: String, cause: Throwable? = null) :
    BpmRunException(message) {
    init {
        if (cause != null) initCause(cause)
    }
}
