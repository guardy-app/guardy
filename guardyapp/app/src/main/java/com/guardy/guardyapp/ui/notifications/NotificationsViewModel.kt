package com.guardy.guardyapp.ui.notifications

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.model.FileData
import com.guardy.guardyapp.model.FileDataCRUD
import com.guardy.guardyapp.model.NotificationItem
import com.guardy.guardyapp.model.RoutineSensibleData
import com.guardy.guardyapp.model.active_routine.AlarmStatus
import com.guardy.guardyapp.model.active_routine.UserLiveData
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.alarms.EncryptedUserLiveDataPost
import com.guardy.guardyapp.services.NotificationEventHolder
import com.guardy.guardyapp.utils.CryptoUtils
import com.guardy.guardyapp.utils.KeystoreUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.launch

class NotificationsViewModel : ViewModel() {

    private val _notificationItems = MutableLiveData<List<NotificationItem>>()
    val notificationItems: LiveData<List<NotificationItem>> get() = _notificationItems

    private val _userLiveData = mutableMapOf<String, MutableLiveData<List<UserLiveData>>>()
    private val _userFileData = mutableMapOf<String, MutableLiveData<List<FileData>>>()

    private val _retrieveStatus = MutableLiveData<GuardyTransactionResult<Unit>>()
    val retrieveStatus: LiveData<GuardyTransactionResult<Unit>> get() = _retrieveStatus

    val incomingAlarms get() = _notificationItems.value?.filterIsInstance<NotificationItem.IncomingAlarm>()
    val friendRequests get() = _notificationItems.value?.filterIsInstance<NotificationItem.FriendRequest>()

    // This LiveData is updated to reflect the current status of the saveRoutine operation
    private val _notificationStatus =
        MutableLiveData<GuardyTransactionResult<List<NotificationItem>>>()
    val notificationStatus: LiveData<GuardyTransactionResult<List<NotificationItem>>> get() = _notificationStatus

    private val keystoreUtils by lazy { KeystoreUtils() }
    private val lastCreatedTimeForAlarm = mutableMapOf<String, String?>()


    init {
        fetchNotifications()
        // This observer is triggered when a notification is received that need to update notifications screen
        NotificationEventHolder.newNotificationEvent.observeForever {
            if (it) {
                fetchNotifications()
                NotificationEventHolder.friendRequestAcceptedEvent.postValue(false)
            }
        }
    }

    fun getFileLiveDataForAlarm(alertId: String): LiveData<List<FileData>> {
        return _userFileData.getOrPut(alertId) { MutableLiveData() }
    }

    fun getUserLiveDataForAlarm(alertId: String): LiveData<List<UserLiveData>> {
        return _userLiveData.getOrPut(alertId) { MutableLiveData() }
    }

    fun getFilesForAlarm(alertId: String): List<FileData> {
        return getFileLiveDataForAlarm(alertId).value ?: emptyList()
    }


    fun getAlertById(id: String): NotificationItem.IncomingAlarm? {
        Log.d("NotificationsViewModel", "getAlertById: $id")
        Log.d("NotificationsViewModel", "alerts: $incomingAlarms")
        Log.d("NotificationsViewModel", "_notificationItems: ${_notificationItems.value}")
        return incomingAlarms?.find { it.alarmId == id }
    }

    fun fetchNotifications() {
        Log.d(
            "NotificationsViewModel",
            "Loading Notifications livedata for user: ${TokenManager.getUserId()}"
        )
        _notificationStatus.value = GuardyTransactionResult.Loading("Consultando notificaciones")
        viewModelScope.launch {

            try {
                val alerts = if (TokenManager.getDebugMode()) {
                    fetchAlertsDummy()
                } else {
                    fetchAlerts()
                }

                val friendRequests = if (TokenManager.getDebugMode()) {
                    fetchFriendRequestsDummy()
                } else {
                    fetchFriendRequests()
                }

                val items = mutableListOf<NotificationItem>()
                if (alerts.isNotEmpty()) {
                    items.add(NotificationItem.Header("Alertas"))
                    items.addAll(alerts)
                }
                if (friendRequests.isNotEmpty()) {
                    items.add(NotificationItem.Header("Solicitudes de amistad"))
                    items.addAll(friendRequests)
                }

                _notificationItems.value = items
                _notificationStatus.value = GuardyTransactionResult.Success(items)

            } catch (e: Exception) {
                _notificationStatus.value = GuardyTransactionResult.Error(e)
                e.printStackTrace()
            }
        }
    }

    private suspend fun fetchAlerts(): List<NotificationItem.IncomingAlarm> {
        Log.d("NotificationsViewModel", "fetchAlerts")
        val res =
            ServerApi.retrofitService.getIncomingAlarms(
                "Bearer ${
                    TokenManager.getToken().toString()
                }"
            )

        if (!res.isSuccessful) {
            Log.d("NotificationsViewModel", "Error fetching alerts: $res")
            throw Exception("Error fetching alerts from server ${res.code()}: ${res.errorBody()}")
        }

        val incomingAlarmList = res.body()!!
        Log.d("NotificationsViewModel", "alerts: $incomingAlarmList")

        // decrypt sensible data for each alert
        // TODO: move to a separate function and exception handling

        Log.d("NotificationsViewModel", "Decrypting sensible data for each alert")
        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
        val jsonAdapter = moshi.adapter(RoutineSensibleData::class.java)

        incomingAlarmList.forEach { incomingAlarm ->

            try {
                val keyPair = keystoreUtils.loadKeyPair(TokenManager.getUserId())
                val privateKey = keyPair?.private ?: throw Exception("Failed to load private key")

                val routineSensibleDataString = CryptoUtils.hybridDecrypt(
                    privateKey,
                    incomingAlarm.encryptedData,
                    incomingAlarm.encryptedSecretKey,
                    incomingAlarm.encryptedIv
                )
                incomingAlarm.routineSensibleData = jsonAdapter.fromJson(routineSensibleDataString)
                Log.d(
                    "NotificationsViewModel",
                    "Decrypted sensible data for alert ${incomingAlarm.alarmId}: ${incomingAlarm.routineSensibleData}"
                )
            } catch (e: Exception) {
                Log.d(
                    "NotificationsViewModel",
                    "Error decrypting sensible data for alert ${incomingAlarm.alarmId}: $e"
                )
                e.printStackTrace()
            }
        }

        return incomingAlarmList
    }


    private suspend fun fetchFriendRequests(): List<NotificationItem.FriendRequest> {
        Log.d("NotificationsViewModel", "fetchFriendRequests")
        val res =
            ServerApi.retrofitService.getFriendshipRequests(
                "Bearer ${
                    TokenManager.getToken().toString()
                }"
            )

        if (!res.isSuccessful) {
            Log.d("NotificationsViewModel", "Error fetching Friend requests: $res")
            throw Exception("Error fetching alerts from server ${res.code()}: ${res.errorBody()}")
        }

        return res.body()!!
    }

    private fun fetchAlertsDummy(): List<NotificationItem.IncomingAlarm> {
        // Dummy hardcoded list of alerts
        return listOf(
            NotificationItem.IncomingAlarm(
                alarmId = "asd",
                alarmCreatedTime = "2021-05-01T00:00:00.000Z",
                routineName = "Morning Routine",
                routineUserName = "Jorge",
                routineUserLastName = "Gutierres",
                routineUserEmail = "jorge@mail.com",
                routineIsTimeBased = false,
                routineIsLocationBased = false,
                routineShareLocationHistory = false,
                routineShareEvents = false,
                alarmStatus = AlarmStatus.MANUALLY_TRIGGERED,
                executionTime = "10:30 AM",
                encryptedData = "encryptedData1",
                encryptedSecretKey = "secretKey1",
                encryptedIv = "iv1"
            ),
            NotificationItem.IncomingAlarm(
                alarmId = "asdd",
                alarmCreatedTime = "2021-05-01T00:00:00.000Z",
                routineName = "Workout Routine",
                routineUserName = "aaad",
                routineUserLastName = "LastName",
                routineUserEmail = "asdsadsa@mail.com",
                routineIsTimeBased = false,
                routineIsLocationBased = false,
                routineShareLocationHistory = false,
                routineShareEvents = false,
                alarmStatus = AlarmStatus.MANUALLY_TRIGGERED,
                executionTime = "11:30 AM",
                encryptedData = "encryptedData2",
                encryptedSecretKey = "secretKey2",
                encryptedIv = "iv2"
            ),
            NotificationItem.IncomingAlarm(
                alarmId = "asddd",
                alarmCreatedTime = "2021-05-01T00:00:00.000Z",
                routineName = "Evening Routine",
                routineUserName = "UserName",
                routineUserLastName = "LastName",
                routineUserEmail = "email@mail.com",
                routineIsTimeBased = false,
                routineIsLocationBased = false,
                routineShareLocationHistory = false,
                routineShareEvents = false,
                alarmStatus = AlarmStatus.TIME_TRIGGERED,
                executionTime = "6:30 PM",
                encryptedData = "encryptedData3",
                encryptedSecretKey = "secretKey3",
                encryptedIv = "iv3"
            )
        )
    }


    private fun fetchFriendRequestsDummy(): List<NotificationItem.FriendRequest> {
        // Return dummy list of friend requests
        return listOf(
            NotificationItem.FriendRequest(
                "58425424",
                "Alice@outlook.com",
                "Alice",
                "Mastoe",
                "2023-01-01T00:00:00.000Z",
                "ACTIVE"
            ),
            NotificationItem.FriendRequest(
                "58425424",
                "aFSA@outlook.com",
                "Justin",
                "Blue",
                "2023-01-01T00:00:00.000Z",
                "ACTIVE"
            ),
            NotificationItem.FriendRequest(
                "58425424",
                "Marce@outlook.com",
                "Marcelo",
                "Tinelli",
                "2023-01-01T00:00:00.000Z",
                "ACTIVE"
            ),
        )
    }

    fun fetchUserLiveData(alertId: String) {
        Log.d("NotificationsViewModel", "fetchLocation")
        _retrieveStatus.value = GuardyTransactionResult.Loading("Consultando datos compartidos...")

        viewModelScope.launch {

            while (true) {

                val response = ServerApi.retrofitService.getAlarmUserLiveData(
                    "Bearer ${
                        TokenManager.getToken().toString()
                    }",
                    alertId,
                    lastCreatedTimeForAlarm[alertId]
                )

                if (response.isSuccessful) {
                    val posts = response.body()
                    var decryptionExceptionsCount = 0

                    if (
                        posts.isNullOrEmpty()
                    ) {
                        // No new posts
                        _retrieveStatus.value =
                            GuardyTransactionResult.Success(Unit)
                        return@launch
                    }

                    _retrieveStatus.value =
                        GuardyTransactionResult.Loading("Desencriptando información...")

                    Log.d(
                        "NotificationsViewModel",
                        "queried new posts amount '${posts.size}': $posts"
                    )

                    val keyPair = keystoreUtils.loadKeyPair(TokenManager.getUserId())
                    val privateKey =
                        keyPair?.private ?: throw Exception("Failed to load private key")

                    // Step 1: Initialize a mutable list with the already fetched UserLiveData for this alarm
                    val mergedUserDataList =
                        _userLiveData[alertId]?.value?.toMutableList() ?: mutableListOf()
                    val mergedFileDataList =
                        _userFileData[alertId]?.value?.toMutableSet() ?: linkedSetOf()


                    // Step 2: Iterate over each EncryptedLocationPost, decrypt them, and add the decrypted UserLiveData objects to mergedUserDataList
                    posts.forEach { post ->
                        try{
                            Log.d("NotificationsViewModel", "EncryptedUserLiveDataPost: $post")

                            val userLiveDataPublication =
                                EncryptedUserLiveDataPost.decryptToUserLiveData(post, privateKey)

                            Log.d(
                                "NotificationsViewModel",
                                "DecryptedUserLiveDataPost: $userLiveDataPublication"
                            )
                            mergedUserDataList.addAll(userLiveDataPublication.userLiveDataList)

                            // Remove deleted files from the merged set
                            mergedFileDataList.addAll(userLiveDataPublication.fileDataList)
                            userLiveDataPublication.fileDataList
                                .filter { it.fileDataCRUD == FileDataCRUD.DELETE }
                                .forEach { fileToDelete ->
                                    mergedFileDataList.removeIf { it.fileName == fileToDelete.fileName }
                                }

                        } catch (e: Exception) {
                            Log.d("NotificationsViewModel", "Error decrypting post: $e")
                            decryptionExceptionsCount += 1
                            e.printStackTrace()
                        }

                    }
                    Log.d(
                        "NotificationsViewModel",
                        "'${mergedUserDataList.size}' new mergedUserDataList: $mergedUserDataList"
                    )
                    Log.d(
                        "NotificationsViewModel",
                        "'${mergedFileDataList.size}' new mergedFileDataList: $mergedFileDataList"
                    )

                    // Step 3: Sort the mergedUserDataList by timestamp + the already fetched posts
                    val sortedUserDataList = mergedUserDataList.sortedBy { it.timestamp }

                    // Step 4: Update alreadyFetchedUUIDsForAlarm with the UUIDs of the posts we just fetched + the ones we already had
                    val newCreatedTimes = posts.map { it.createdTime!! }
                    lastCreatedTimeForAlarm[alertId] = newCreatedTimes.maxOrNull()

                    Log.d("NotificationsViewModel", "lastCreatedTimeForAlarm: $lastCreatedTimeForAlarm")

                    // Step 5: Update _userLiveData with the sortedUserDataList
                    _userLiveData.getOrPut(alertId) { MutableLiveData() }.value = sortedUserDataList
                    _userFileData.getOrPut(alertId) { MutableLiveData() }.value =
                        mergedFileDataList.toList()

                    Log.d(
                        "NotificationsViewModel",
                        "new _userLiveData for alertId '$alertId': ${getUserLiveDataForAlarm(alertId).value}"
                    )

                    if (decryptionExceptionsCount > 0) {
                    _retrieveStatus.value = GuardyTransactionResult.Error(
                        Exception(
                            "Error desencriptando $decryptionExceptionsCount paquetes de datos en vivo"
                        ) )
                    } else {
                        _retrieveStatus.value = GuardyTransactionResult.Success(Unit)
                    }

                } else {
                    _retrieveStatus.value = GuardyTransactionResult.UserError(response.message())
                    return@launch
                }
            }

        }
    }

    fun informHasBeenSeen(alarmId: String) {
        viewModelScope.launch {
            ServerApi.retrofitService.putSeenAlarm(
                "Bearer ${
                    TokenManager.getToken().toString()
                }",
                alarmId
            )
        }
    }
}
