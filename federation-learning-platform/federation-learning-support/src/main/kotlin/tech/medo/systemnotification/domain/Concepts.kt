package tech.medo.systemnotification.domain

object Concepts {
    data object RecipientNotificationAcknowledgement {
        const val NAME = "RecipientNotificationAcknowledgement"
        val slices = listOf("MarkAllSystemNotificationsRead")
        val states = emptyList<String>()
    }

    data object SystemNotification {
        const val NAME = "SystemNotification"
        val slices = listOf("PublishSystemNotification", "MarkSystemNotificationRead", "SystemNotificationCatalog")
        val states = listOf("Unread", "Read")
    }
}
