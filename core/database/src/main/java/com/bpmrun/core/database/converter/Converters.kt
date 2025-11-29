package com.bpmrun.core.database.converter

import androidx.room.TypeConverter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Room type converters for complex data types.
 *
 * Provides conversion methods for types that Room cannot store directly,
 * such as lists and custom objects. Registered in [com.bpmrun.core.database.BpmRunDatabase].
 *
 * @see com.bpmrun.core.database.BpmRunDatabase
 */
class Converters {

    /**
     * Converts a list of strings to a comma-separated string for database storage.
     *
     * @param value The list of strings to convert.
     * @return A comma-separated string representation.
     */
    @TypeConverter
    fun fromStringList(value: List<String>): String {
        return value.joinToString(",")
    }

    /**
     * Converts a comma-separated string from the database back to a list of strings.
     *
     * @param value The comma-separated string to convert.
     * @return A list of strings, or an empty list if the input is empty.
     */
    @TypeConverter
    fun toStringList(value: String): List<String> {
        return if (value.isEmpty()) emptyList() else value.split(",")
    }
}
