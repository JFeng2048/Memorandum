package com.jfeng2048.memorandum.domain.usecase

import java.util.Calendar

object DailyPrompt {
    private val prompts = listOf(
        "今天，有哪一刻想多停一会儿？", "现在想听哪首歌？", "今天的天空是什么颜色？",
        "有什么事，想留到明天再想？", "今天想起了谁？", "此刻，窗外有什么声音？",
        "哪句话，你还想再听一遍？", "最近常去的那条路，有什么变化？", "今天的你，想怎么休息？",
        "想和谁再去吃一次那家店？", "今天最想放下什么？", "最近，有什么想慢慢来？",
        "如果多出十分钟，想做什么？", "哪件小事让今天没那么累？", "今天记住了什么味道？",
        "和谁待着，安静也很舒服？", "今天想对自己说句什么？", "今天有哪句话没说出口？",
        "有没有一条想收藏的语音？", "想把今天的晚霞分给谁？", "如果今天是一种天气，会是什么？",
    )

    // 用本地日历日期，避免夏令时切换让同一天出现两个问题。
    fun day(calendar: Calendar = Calendar.getInstance()): Int {
        val year = calendar.get(Calendar.YEAR) - 1
        return year * 365 + year / 4 - year / 100 + year / 400 + calendar.get(Calendar.DAY_OF_YEAR)
    }

    fun question(day: Int, offset: Int = 0) = prompts[(day + offset).mod(prompts.size)]
}
