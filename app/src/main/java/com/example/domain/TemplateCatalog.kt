package com.example.domain

import com.example.data.rubika.RubikaBotCommand

data class BotTemplate(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val commands: List<RubikaBotCommand>,
    val nodes: List<FlowNode>,
    val edges: List<FlowEdge>,
    val scriptCode: String
)

object TemplateCatalog {
    val allTemplates: List<BotTemplate> = listOf(
        BotTemplate(
            id = "tpl_shop",
            title = "ربات فروشگاهی هوشمند",
            category = "تجارت الکترونیک",
            description = "نمایش محصولات با دکمه‌های شیشه‌ای، ثبت سفارش و پاسخ هوشمند به سوالات مشتریان.",
            commands = listOf(
                RubikaBotCommand("start", "شروع و نمایش ویترین"),
                RubikaBotCommand("catalog", "مشاهده محصولات"),
                RubikaBotCommand("support", "ارتباط با فروش")
            ),
            nodes = listOf(
                FlowNode("n1", BlockType.START, "شروع /start", "/start", 60f, 40f),
                FlowNode("n2", BlockType.SEND_TEXT, "پیام خوشامد فروشگاه", "به فروشگاه روبیکا خوش آمدید. محصول مورد نظر خود را انتخاب کنید:", 60f, 210f),
                FlowNode("n3", BlockType.SEND_BUTTONS, "منوی ویترین", "مشاهده محصولات | پیگیری سفارش | مشاوره خرید", 60f, 380f),
                FlowNode("n4", BlockType.AI_REPLY, "پاسخ هوشمند کالا", "پاسخ درباره موجودی و قیمت", 310f, 380f)
            ),
            edges = listOf(
                FlowEdge("e1", "n1", "n2"),
                FlowEdge("e2", "n2", "n3"),
                FlowEdge("e3", "n3", "n4")
            ),
            scriptCode = """
bot.setCommands("/start:شروع فروشگاه", "/catalog:لیست محصولات", "/support:پشتیبانی")

bot.onCommand("start") {
  bot.sendMessage("به فروشگاه ما خوش آمدید!", buttons="لیست محصولات,پیگیری سفارش,پشتیبانی")
}

bot.onMessage("محصول") {
  bot.sendMessage("پرفروش‌ترین محصولات امروز آماده سفارش هستند.", buttons="ثبت سفارش,بازگشت")
}

bot.onAnyMessage() {
  bot.askAi()
}
            """.trimIndent()
        ),
        BotTemplate(
            id = "tpl_support",
            title = "ربات پشتیبانی و تیکتینگ",
            category = "خدمات مشتریان",
            description = "دریافت تیکت، دسته‌بندی درخواست‌ها، ثبت یادداشت و پاسخ سریع به سوالات پرتکرار.",
            commands = listOf(
                RubikaBotCommand("start", "شروع پشتیبانی"),
                RubikaBotCommand("ticket", "ثبت تیکت جدید"),
                RubikaBotCommand("faq", "سوالات متداول")
            ),
            nodes = listOf(
                FlowNode("n1", BlockType.START, "شروع پشتیبانی", "/start", 60f, 40f),
                FlowNode("n2", BlockType.SEND_BUTTONS, "دکمه‌های پشتیبانی", "ثبت تیکت جدید | سوالات متداول | وضعیت تیکت", 60f, 210f),
                FlowNode("n3", BlockType.GET_USER_DATA, "دریافت شرح مشکل", "لطفاً شرح درخواست خود را ارسال کنید تا ثبت شود.", 60f, 380f),
                FlowNode("n4", BlockType.SAVE_DATA, "ذخیره تیکت", "ticket_status=open", 60f, 550f)
            ),
            edges = listOf(
                FlowEdge("e1", "n1", "n2"),
                FlowEdge("e2", "n2", "n3"),
                FlowEdge("e3", "n3", "n4")
            ),
            scriptCode = """
bot.setCommands("/start:شروع پشتیبانی", "/ticket:ثبت تیکت", "/faq:سوالات متداول")

bot.onCommand("start") {
  bot.sendMessage("سامانه پشتیبانی ۲۴ ساعته آماده پاسخگویی است.", buttons="ثبت تیکت,سوالات متداول")
}

bot.onCommand("ticket") {
  bot.sendMessage("پیام خود را بنویسید؛ شناسه پیگیری فوراً صادر می‌شود.")
  bot.saveData("ticket_open", "{input}")
}
            """.trimIndent()
        ),
        BotTemplate(
            id = "tpl_edu",
            title = "ربات آموزشی و آزمون",
            category = "آموزش",
            description = "ارائه سرفصل‌های آموزشی، برگزاری نظرسنجی و آزمون‌های چندگزینه‌ای با جمنای.",
            commands = listOf(
                RubikaBotCommand("start", "ورود به کلاس"),
                RubikaBotCommand("quiz", "آزمون کوتاه"),
                RubikaBotCommand("lessons", "فهرست دروس")
            ),
            nodes = listOf(
                FlowNode("n1", BlockType.START, "شروع آموزش", "/start", 60f, 40f),
                FlowNode("n2", BlockType.SEND_TEXT, "معرفی دوره", "به دستیار آموزشی خوش آمدید. درس یا آزمون را انتخاب کنید.", 60f, 210f),
                FlowNode("n3", BlockType.SEND_POLL, "آزمون نمونه", "کدام متد برای دریافت پیام‌های جدید روبیکا است؟ | getUpdates | sendMessage | getMe", 60f, 380f)
            ),
            edges = listOf(
                FlowEdge("e1", "n1", "n2"),
                FlowEdge("e2", "n2", "n3")
            ),
            scriptCode = """
bot.setCommands("/start:شروع آموزش", "/quiz:آزمون نمونه", "/lessons:دروس")

bot.onCommand("start") {
  bot.sendMessage("به ربات آموزشی خوش آمدید!", buttons="دروس جدید,آزمون کوتاه")
}

bot.onCommand("quiz") {
  bot.sendPoll("بهترین روش دریافت رویداد آنی در روبیکا چیست؟", "Webhook,Long Polling")
}
            """.trimIndent()
        ),
        BotTemplate(
            id = "tpl_download",
            title = "ربات دانلود و مدیریت فایل",
            category = "رسانه و فایل",
            description = "جستجوی فایل‌ها، ارسال بسته‌های محتوایی و مدیریت دانلود کاربران.",
            commands = listOf(
                RubikaBotCommand("start", "منوی فایل‌ها"),
                RubikaBotCommand("files", "لیست فایل‌ها")
            ),
            nodes = listOf(
                FlowNode("n1", BlockType.START, "شروع ربات فایل", "/start", 60f, 40f),
                FlowNode("n2", BlockType.SEND_BUTTONS, "دسته‌بندی فایل", "فایل‌های PDF | ویدئوهای آموزشی | بسته‌های صوتی", 60f, 210f),
                FlowNode("n3", BlockType.SEND_FILE, "ارسال فایل راهنما", "راهنمای_کاربر.pdf", 60f, 380f)
            ),
            edges = listOf(
                FlowEdge("e1", "n1", "n2"),
                FlowEdge("e2", "n2", "n3")
            ),
            scriptCode = """
bot.setCommands("/start:شروع", "/files:لیست فایل‌ها")

bot.onCommand("start") {
  bot.sendMessage("بخش دریافت فایل‌ها آماده است.", buttons="فایل PDF,جزوه آموزشی")
}
            """.trimIndent()
        ),
        BotTemplate(
            id = "tpl_notify",
            title = "ربات اطلاع‌رسانی و اخبار",
            category = "رسانه و کانال",
            description = "ارسال اطلاعیه‌های زمان‌بندی‌شده، اخبار فوری و خلاصه‌سازی هوشمند.",
            commands = listOf(
                RubikaBotCommand("start", "عضویت در خبرنامه"),
                RubikaBotCommand("latest", "آخرین اطلاعیه‌ها")
            ),
            nodes = listOf(
                FlowNode("n1", BlockType.START, "شروع خبرنامه", "/start", 60f, 40f),
                FlowNode("n2", BlockType.SCHEDULE, "زمان‌بندی صبحگاهی", "08:30", 60f, 210f),
                FlowNode("n3", BlockType.SEND_TEXT, "ارسال خبر روز", "گزارش و اطلاعیه‌های امروز منتشر شد.", 60f, 380f)
            ),
            edges = listOf(
                FlowEdge("e1", "n1", "n2"),
                FlowEdge("e2", "n2", "n3")
            ),
            scriptCode = """
bot.setCommands("/start:عضویت", "/latest:آخرین خبرها")

bot.onCommand("start") {
  bot.sendMessage("شما در سامانه اطلاع‌رسانی عضو شدید.", buttons="آخرین خبرها")
}
            """.trimIndent()
        ),
        BotTemplate(
            id = "tpl_orders",
            title = "ربات مدیریت سفارش",
            category = "کسب‌وکار",
            description = "ثبت کد پیگیری، دریافت آدرس و شماره تماس و اطلاع‌رسانی وضعیت سفارش.",
            commands = listOf(
                RubikaBotCommand("start", "مدیریت سفارش"),
                RubikaBotCommand("track", "پیگیری کد سفارش")
            ),
            nodes = listOf(
                FlowNode("n1", BlockType.START, "شروع سفارش", "/start", 60f, 40f),
                FlowNode("n2", BlockType.GET_USER_DATA, "دریافت کد سفارش", "کد پیگیری ۱۰ رقمی خود را ارسال کنید:", 60f, 210f),
                FlowNode("n3", BlockType.SAVE_DATA, "ثبت درخواست پیگیری", "order_lookup=requested", 60f, 380f)
            ),
            edges = listOf(
                FlowEdge("e1", "n1", "n2"),
                FlowEdge("e2", "n2", "n3")
            ),
            scriptCode = """
bot.setCommands("/start:شروع", "/track:پیگیری سفارش")

bot.onCommand("track") {
  bot.sendMessage("لطفاً شماره سفارش خود را ارسال کنید.")
}
            """.trimIndent()
        ),
        BotTemplate(
            id = "tpl_ai",
            title = "ربات دستیار هوش مصنوعی جمنای",
            category = "هوش مصنوعی",
            description = "پاسخگویی مکالمه‌ای فارسی با درک زبان طبیعی و پایگاه دانش اختصاصی مدیر.",
            commands = listOf(
                RubikaBotCommand("start", "شروع گفتگو با هوش مصنوعی"),
                RubikaBotCommand("reset", "شروع گفتگوی جدید")
            ),
            nodes = listOf(
                FlowNode("n1", BlockType.START, "شروع گفتگو", "/start", 60f, 40f),
                FlowNode("n2", BlockType.SEND_TEXT, "معرفی دستیار", "سلام! من دستیار هوشمند روبیکا هستم. هر سوالی دارید بپرسید.", 60f, 210f),
                FlowNode("n3", BlockType.RECEIVE_MESSAGE, "دریافت پیام کاربر", "", 300f, 210f),
                FlowNode("n4", BlockType.AI_REPLY, "پاسخ جمنای", "تولید پاسخ فارسی با Gemini", 300f, 380f)
            ),
            edges = listOf(
                FlowEdge("e1", "n1", "n2"),
                FlowEdge("e2", "n3", "n4")
            ),
            scriptCode = """
bot.setCommands("/start:شروع گفتگو", "/reset:پاکسازی مکالمه")

bot.onCommand("start") {
  bot.sendMessage("سلام! سوال خود را به فارسی بنویسید تا فوراً پاسخ دهم.")
}

bot.onAnyMessage() {
  bot.askAi()
}
            """.trimIndent()
        ),
        BotTemplate(
            id = "tpl_poll",
            title = "ربات نظرسنجی و بازخورد",
            category = "تعامل",
            description = "ایجاد نظرسنجی‌های رسمی روبیکا با متد sendPoll و جمع‌آوری دیدگاه مخاطبان.",
            commands = listOf(
                RubikaBotCommand("start", "شروع نظرسنجی"),
                RubikaBotCommand("vote", "شرکت در نظرسنجی")
            ),
            nodes = listOf(
                FlowNode("n1", BlockType.START, "شروع نظرسنجی", "/start", 60f, 40f),
                FlowNode("n2", BlockType.SEND_POLL, "ارسال نظرسنجی روبیکا", "ساعت مناسب برگزاری وبینار؟ | ۱۸:۰۰ | ۲۰:۰۰ | ۲۱:۳۰", 60f, 210f)
            ),
            edges = listOf(
                FlowEdge("e1", "n1", "n2")
            ),
            scriptCode = """
bot.setCommands("/start:شروع", "/vote:ارسال نظرسنجی")

bot.onCommand("vote") {
  bot.sendPoll("کیفیت خدمات ما را چطور ارزیابی می‌کنید؟", "بسیار عالی,خوب,نیاز به بهبود")
}
            """.trimIndent()
        ),
        BotTemplate(
            id = "tpl_auto_reply",
            title = "ربات پاسخ‌گوی خودکار کلمات کلیدی",
            category = "اتوماسیون",
            description = "تشخیص هوشمند کلمات کلیدی و پاسخ فوری بر اساس قوانین شرطی.",
            commands = listOf(
                RubikaBotCommand("start", "شروع"),
                RubikaBotCommand("hours", "ساعات کاری")
            ),
            nodes = listOf(
                FlowNode("n1", BlockType.RECEIVE_MESSAGE, "دریافت پیام", "", 60f, 40f),
                FlowNode("n2", BlockType.CONDITION, "شرط کلمه قیمت", "قیمت", 60f, 210f),
                FlowNode("n3", BlockType.SEND_TEXT, "پاسخ قیمت", "برای دریافت تعرفه‌ها دکمه زیر را لمس کنید.", 60f, 380f)
            ),
            edges = listOf(
                FlowEdge("e1", "n1", "n2"),
                FlowEdge("e2", "n2", "n3")
            ),
            scriptCode = """
bot.onMessage("سلام") {
  bot.sendMessage("سلام و وقت بخیر! در چه موردی می‌توانم کمکتان کنم؟")
}

bot.onMessage("قیمت") {
  bot.sendMessage("تعرفه‌های به‌روز در منوی اصلی قابل مشاهده است.")
}
            """.trimIndent()
        ),
        BotTemplate(
            id = "tpl_form",
            title = "ربات ثبت‌نام و فرم‌ساز",
            category = "جمع‌آوری داده",
            description = "ساخت فرم‌های چندمرحله‌ای دریافت مشخصات کاربر و ذخیره ایمن در پنل.",
            commands = listOf(
                RubikaBotCommand("start", "فرم ثبت‌نام"),
                RubikaBotCommand("register", "شروع ثبت‌نام")
            ),
            nodes = listOf(
                FlowNode("n1", BlockType.START, "شروع فرم", "/start", 60f, 40f),
                FlowNode("n2", BlockType.GET_USER_DATA, "مرحله ۱: نام کامل", "لطفاً نام و نام خانوادگی خود را ارسال کنید:", 60f, 210f),
                FlowNode("n3", BlockType.WAIT_REPLY, "انتظار پاسخ کاربر", "120", 60f, 380f),
                FlowNode("n4", BlockType.SAVE_DATA, "ذخیره فرم", "registration=completed", 60f, 550f),
                FlowNode("n5", BlockType.END, "پایان ثبت‌نام", "", 60f, 710f)
            ),
            edges = listOf(
                FlowEdge("e1", "n1", "n2"),
                FlowEdge("e2", "n2", "n3"),
                FlowEdge("e3", "n3", "n4"),
                FlowEdge("e4", "n4", "n5")
            ),
            scriptCode = """
bot.setCommands("/start:شروع", "/register:ثبت‌نام")

bot.onCommand("register") {
  bot.sendMessage("لطفاً نام و شماره تماس خود را در یک پیام ارسال کنید.")
  bot.saveData("form_entry", "{input}")
}
            """.trimIndent()
        )
    )
}
