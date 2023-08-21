package com.guardy.guardyapp.model

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Junction
import androidx.room.Relation

@Entity(primaryKeys = ["routineId", "contactId"])
data class RoutineContactCrossRef(
    val routineId: String,
    val contactId: String
)

data class RoutineWithContacts(
    @Embedded val routine: Routine,
    @Relation(
        parentColumn = "routineId",
        entityColumn = "contactId",
        associateBy = Junction(RoutineContactCrossRef::class)
    )
    val contacts: List<Contact>
)

data class ContactsWithRoutines(
    @Embedded val contact: Contact,
    @Relation(
        parentColumn = "contactId",
        entityColumn = "routineId",
        associateBy = Junction(RoutineContactCrossRef::class)
    )
    val routines: List<Routine>
)
