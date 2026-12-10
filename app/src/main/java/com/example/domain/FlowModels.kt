package com.example.domain

enum class BlockType(
    val titleFa: String,
    val categoryFa: String,
    val defaultPayload: String
) {
    START("شروع جریان", "محرک", "/start"),
    RECEIVE_MESSAGE("دریافت پیام", "محرک", ""),
    COMMAND("دریافت دستور", "محرک", "/help"),
    CONDITION("بررسی شرط", "منطق", "سلام"),
    SEND_TEXT("پاسخ متنی", "اقدام", "سلام! چطور می‌توانم کمکتان کنم؟"),
    SEND_IMAGE("ارسال تصویر", "رسانه", "https://rubika.ir/botapi"),
    SEND_FILE("ارسال فایل", "رسانه", "کاتالوگ.pdf"),
    SEND_BUTTONS("نمایش دکمه", "تعامل", "منوی اصلی | پشتیبانی | درباره ما"),
    SEND_POLL("ارسال نظرسنجی", "تعامل", "رضایت شما از ربات؟ | عالی | خوب | متوسط"),
    GET_USER_DATA("دریافت اطلاعات", "داده", "نام و شماره تماس خود را ارسال کنید"),
    SAVE_DATA("ذخیره اطلاعات", "داده", "user_registered=true"),
    AI_REPLY("اتصال به هوش مصنوعی", "هوش", "پاسخ هوشمند جمنای"),
    WAIT_REPLY("انتظار برای پاسخ", "منطق", "60"),
    SCHEDULE("عملیات زمان‌بندی", "اتوماسیون", "09:00"),
    END("پایان عملیات", "منطق", "")
}

data class FlowNode(
    val id: String,
    val type: BlockType,
    val title: String,
    val payload: String,
    val x: Float,
    val y: Float
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "type" to type.name,
        "title" to title,
        "payload" to payload,
        "x" to x.toDouble(),
        "y" to y.toDouble()
    )

    companion object {
        fun fromMap(map: Map<String, Any>): FlowNode? {
            val id = map["id"] as? String ?: return null
            val rawType = map["type"] as? String ?: BlockType.SEND_TEXT.name
            val type = BlockType.entries.firstOrNull { it.name == rawType } ?: BlockType.SEND_TEXT
            val title = map["title"] as? String ?: type.titleFa
            val payload = map["payload"] as? String ?: ""
            val x = (map["x"] as? Number)?.toFloat() ?: 40f
            val y = (map["y"] as? Number)?.toFloat() ?: 40f
            return FlowNode(id = id, type = type, title = title, payload = payload, x = x, y = y)
        }
    }
}

data class FlowEdge(
    val id: String,
    val fromId: String,
    val toId: String
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "fromId" to fromId,
        "toId" to toId
    )

    companion object {
        fun fromMap(map: Map<String, Any>): FlowEdge? {
            val id = map["id"] as? String ?: return null
            val fromId = map["fromId"] as? String ?: return null
            val toId = map["toId"] as? String ?: return null
            return FlowEdge(id = id, fromId = fromId, toId = toId)
        }
    }
}

data class FlowDiagnostic(
    val isError: Boolean,
    val message: String
)

object FlowValidator {
    fun validate(nodes: List<FlowNode>, edges: List<FlowEdge>): List<FlowDiagnostic> {
        val issues = mutableListOf<FlowDiagnostic>()
        if (nodes.isEmpty()) {
            issues.add(FlowDiagnostic(true, "بوم طراحی خالی است. حداقل یک بلوک شروع اضافه کنید."))
            return issues
        }
        val hasStart = nodes.any { it.type == BlockType.START || it.type == BlockType.COMMAND || it.type == BlockType.RECEIVE_MESSAGE }
        if (!hasStart) {
            issues.add(FlowDiagnostic(true, "حداقل یک بلوک محرک (شروع، دستور یا دریافت پیام) لازم است."))
        }
        nodes.forEach { node ->
            if (node.type in listOf(BlockType.SEND_TEXT, BlockType.SEND_BUTTONS, BlockType.SEND_POLL, BlockType.COMMAND) && node.payload.isBlank()) {
                issues.add(FlowDiagnostic(true, "بلوک «${node.title}» مقدار یا متن خالی دارد."))
            }
        }
        if (nodes.size > 1) {
            val connected = edges.flatMap { listOf(it.fromId, it.toId) }.toSet()
            nodes.filter { it.id !in connected }.forEach { orphan ->
                issues.add(FlowDiagnostic(false, "بلوک «${orphan.title}» به هیچ بلوک دیگری متصل نیست."))
            }
        }
        if (issues.isEmpty()) {
            issues.add(FlowDiagnostic(false, "ساختار جریان معتبر و آماده انتشار روی روبیکا است."))
        }
        return issues
    }
}
