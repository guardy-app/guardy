package com.guardy.guardyapp.utils

import java.text.SimpleDateFormat
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object TimeFormatterUtil {


    fun convertTimestampToUserTimezone(timestamp: String): String {
        // Parse the timestamp string to a LocalDateTime object
        val parsedDateTime = LocalDateTime.parse(
            timestamp,
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX")
        )

        // Convert the LocalDateTime object to a ZonedDateTime object, using the UTC time zone
        val utcZonedDateTime = parsedDateTime.atZone(ZoneId.of("UTC"))

        // Convert the UTC ZonedDateTime object to the user's time zone
        val tz = TimeZone.getDefault()
        val userZonedDateTime = utcZonedDateTime.withZoneSameInstant(ZoneId.of(tz.id))

        // Format the ZonedDateTime object to the desired format
        return userZonedDateTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))
    }

    fun convertTimestampToUserTimezone2(timestamp: String): String {
        // Parse the timestamp string to a LocalDateTime object
        val parsedDateTime = LocalDateTime.parse(
            timestamp,
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
        )

        // Convert the LocalDateTime object to a ZonedDateTime object, using the UTC time zone
        val utcZonedDateTime = parsedDateTime.atZone(ZoneId.of("UTC"))

        // Convert the UTC ZonedDateTime object to the user's time zone
        val tz = TimeZone.getDefault()
        val userZonedDateTime = utcZonedDateTime.withZoneSameInstant(ZoneId.of(tz.id))

        // Format the ZonedDateTime object to the desired format
        return userZonedDateTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))
    }


    fun unixTimestampToUserTimezone(timestamp: Long, pattern:String = "dd/MM HH:mm"): String {

        // Format the date and time
        val formatter = SimpleDateFormat(pattern, Locale.getDefault())
        formatter.timeZone = TimeZone.getDefault()  // Set the user's default time zone

        return formatter.format(Date(timestamp))
    }

    fun convertExifDateToUnixTimestamp(exifDate: String?): Long? {
        val exifDateFormat = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.getDefault())
        val date: Date? = exifDateFormat.parse(exifDate ?: return null)

        return date?.time
    }
}