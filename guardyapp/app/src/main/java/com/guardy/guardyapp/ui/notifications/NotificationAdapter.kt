package com.guardy.guardyapp.ui.notifications

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.R
import com.guardy.guardyapp.model.NotificationItem

class NotificationAdapter(
    var items: List<NotificationItem>,
    private val onAlertClicked: (NotificationItem.IncomingAlarm) -> Unit,
    private val onAcceptClicked: (NotificationItem.FriendRequest) -> Unit,
    private val onDeclineClicked: (NotificationItem.FriendRequest) -> Unit

) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_ALERT = 1
        private const val TYPE_FRIEND_REQUEST = 2
    }

    fun updateItems(newItems: List<NotificationItem>) {
        this.items = newItems
        notifyDataSetChanged()
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_HEADER -> HeaderViewHolder(inflater.inflate(R.layout.notification_header_item, parent, false))
            TYPE_ALERT -> AlertViewHolder(inflater.inflate(R.layout.notification_alert_item, parent, false))
            TYPE_FRIEND_REQUEST -> FriendRequestViewHolder(inflater.inflate(R.layout.notification_friend_request_item, parent, false))
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = items[position]
        when (holder) {
            is HeaderViewHolder -> holder.bind(item as NotificationItem.Header)
            is AlertViewHolder -> holder.bind(item as NotificationItem.IncomingAlarm)
            is FriendRequestViewHolder -> holder.bind(item as NotificationItem.FriendRequest)
        }
    }

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is NotificationItem.Header -> TYPE_HEADER
            is NotificationItem.IncomingAlarm -> TYPE_ALERT
            is NotificationItem.FriendRequest -> TYPE_FRIEND_REQUEST
        }
    }

    override fun getItemCount(): Int {
        return items.size
    }


    inner class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleTextView: TextView = itemView.findViewById(R.id.headerTitle)

        fun bind(header: NotificationItem.Header) {
            titleTextView.text = header.title
        }
    }

    inner class AlertViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val notificationAlertCard = itemView.findViewById<View>(R.id.notificationAlertCard)

        private val alertDetailsTextView: TextView = itemView.findViewById(R.id.text_notification_alert)

        private val alertTextTextView: TextView = itemView.findViewById(R.id.text_notification_name)


        private val alertImageView: ImageButton = itemView.findViewById(R.id.arrowImageButton)

        fun bind(incomingAlarm: NotificationItem.IncomingAlarm) {
            alertDetailsTextView.text = itemView.context.getString(R.string.income_alert_message, incomingAlarm.routineUserName)
            alertTextTextView.text = incomingAlarm.routineName

            alertImageView.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val item = items[position] as? NotificationItem.IncomingAlarm
                    item?.let {
                        onAlertClicked(it)
                    }
                }
            }

            notificationAlertCard.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val item = items[position] as? NotificationItem.IncomingAlarm
                    item?.let {
                        onAlertClicked(it)
                    }
                }
            }
        }
    }

    inner class FriendRequestViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val friendRequestDetailsTextView: TextView = itemView.findViewById(R.id.friend_request_main_text)
        private val friendRequestExtraTextView: TextView = itemView.findViewById(R.id.friend_request_extra_text)
        private val acceptButton: ImageButton = itemView.findViewById(R.id.acceptFriend)
        private val denyButton: ImageButton = itemView.findViewById(R.id.declineFriend)

        fun bind(friendRequest: NotificationItem.FriendRequest) {
            friendRequestDetailsTextView.text = itemView.context.getString(R.string.friend_request_message, friendRequest.fromFirstName, friendRequest.fromLastName)
            friendRequestExtraTextView.text = itemView.context.getString(R.string.friend_request_extra_message, friendRequest.fromEmail)


            acceptButton.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val item = items[position] as? NotificationItem.FriendRequest
                    item?.let {
                        onAcceptClicked(it)
                    }
                }
            }

            denyButton.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val item = items[position] as? NotificationItem.FriendRequest
                    item?.let {
                        onDeclineClicked(it)
                    }
                }
            }

        }
    }

}
