package com.guardy.guardyapp.data.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.guardy.guardyapp.model.Contact
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {

    @Query("SELECT * from contacts ORDER BY mail ASC")
    fun getContacts(): Flow<MutableList<Contact>>

    @Query("SELECT * from contacts WHERE mail = :mail")
    fun getContact(mail: String): Flow<Contact>

    @Insert
    suspend fun insert(contact: Contact)

    @Update
    suspend fun update(contact: Contact)

    @Delete
    suspend fun delete(contact: Contact)

    @Query("SELECT * from contacts WHERE owner_user_id = :userId")
    fun getContactsForUser(userId: String): Flow<MutableList<Contact>>
}