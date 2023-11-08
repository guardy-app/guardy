package com.guardy.guardyapp.model.active_routine

import com.guardy.guardyapp.model.FileData
import com.squareup.moshi.Json

data class UserLiveDataPublication(
    @Json(name = "user_live_data_list") val userLiveDataList: List<UserLiveData>,
    @Json(name = "file_data_list") val fileDataList: List<FileData>,
    @Json(name = "alarm_id") val alarmId: String,
    @Json(name = "routine_id") val routineId: String,
) {
    fun bucketing(): List<UserLiveDataPublication> {
        // Create one UserLiveDataPublication instance for each FileData instance
        // Bucket all UserLiveData into a single UserLiveDataPublication instance
        // Return a list of all UserLiveDataPublication instances

        val bucketedPublications = mutableListOf<UserLiveDataPublication>()

        // Add all UserLiveData to a single UserLiveDataPublication instance
        if (userLiveDataList.isNotEmpty()) {
            bucketedPublications.add(UserLiveDataPublication(userLiveDataList, emptyList(), alarmId, routineId))
        }

        // Add individual FileData to separate UserLiveDataPublication instances
        for (file in fileDataList) {
            bucketedPublications.add(UserLiveDataPublication(emptyList(), listOf(file), alarmId, routineId))
        }

        return bucketedPublications
    }

}