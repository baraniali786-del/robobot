package com.example.data.rubika

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RubikaBotInfo(
    @Json(name = "bot_id") val botId: String? = null,
    @Json(name = "bot_title") val botTitle: String? = null,
    @Json(name = "username") val username: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "start_message") val startMessage: String? = null,
    @Json(name = "share_url") val shareUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class RubikaButton(
    @Json(name = "id") val id: String,
    @Json(name = "type") val type: String = "Simple",
    @Json(name = "button_text") val buttonText: String
)

@JsonClass(generateAdapter = true)
data class RubikaKeypadRow(
    @Json(name = "buttons") val buttons: List<RubikaButton>
)

@JsonClass(generateAdapter = true)
data class RubikaKeypad(
    @Json(name = "rows") val rows: List<RubikaKeypadRow>,
    @Json(name = "resize_keyboard") val resizeKeyboard: Boolean? = null,
    @Json(name = "one_time_keyboard") val oneTimeKeyboard: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class RubikaBotCommand(
    @Json(name = "command") val command: String,
    @Json(name = "description") val description: String
)

@JsonClass(generateAdapter = true)
data class RubikaAuxData(
    @Json(name = "start_id") val startId: String? = null,
    @Json(name = "button_id") val buttonId: String? = null
)

@JsonClass(generateAdapter = true)
data class RubikaMessage(
    @Json(name = "message_id") val messageId: String? = null,
    @Json(name = "text") val text: String? = null,
    @Json(name = "time") val time: Long? = null,
    @Json(name = "is_edited") val isEdited: Boolean? = null,
    @Json(name = "sender_type") val senderType: String? = null,
    @Json(name = "sender_id") val senderId: String? = null,
    @Json(name = "aux_data") val auxData: RubikaAuxData? = null
)

@JsonClass(generateAdapter = true)
data class RubikaUpdate(
    @Json(name = "type") val type: String? = null,
    @Json(name = "chat_id") val chatId: String? = null,
    @Json(name = "removed_message_id") val removedMessageId: String? = null,
    @Json(name = "new_message") val newMessage: RubikaMessage? = null,
    @Json(name = "updated_message") val updatedMessage: RubikaMessage? = null
)

@JsonClass(generateAdapter = true)
data class RubikaGetUpdatesResult(
    val updates: List<RubikaUpdate> = emptyList(),
    val nextOffsetId: String? = null
)

@JsonClass(generateAdapter = true)
data class RubikaChatInfo(
    @Json(name = "chat_id") val chatId: String? = null,
    @Json(name = "chat_type") val chatType: String? = null,
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "username") val username: String? = null
)
