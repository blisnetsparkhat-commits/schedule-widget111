package com.example.schedulewidget

import java.util.Calendar

// Расписание и логика: какой сейчас урок, где он и когда следующее обновление.
object Schedule {
    const val GROUP = 1 // поставь 2, если ты во 2 группе (меняет кабинеты информатики и шетел тілі)

    private val START = intArrayOf(480, 540, 600, 660, 720, 780, 840, 900) // начало уроков в минутах от полуночи
    private const val LEN = 45

    // r1 = кабинет для 1 группы, r2 = для 2 группы. Пустая строка = кабинет не указан в расписании.
    class L(val name: String, val r1: String, val r2: String = r1) {
        val room: String get() = if (GROUP == 2) r2 else r1
    }

    private val inf = L("Информатика", "421", "423")
    private val fl = L("Шетел тілі", "414", "333")

    // null = урока нет. Впиши недостающие кабинеты вместо "".
    private val week: Map<Int, List<L?>> = mapOf(
        Calendar.MONDAY to listOf(L("Сынып сағаты", "311"), L("Алгебра", "408"), L("Химия", "331"), L("К.тарих", ""), L("БАД", "216"), L("Д/ш", ""), L("Биохимия", ""), L("Кауіпсіздік II апта", "")),
        Calendar.TUESDAY to listOf(inf, L("Орыс тілі", "310"), L("Биология", ""), L("Физика", "422"), L("Геометрия", "408"), fl, L("География", "430"), L("Зан III апта", "324")),
        Calendar.WEDNESDAY to listOf(L("Казак тілі", "311"), L("Химия", ""), fl, L("Алгебра", "408"), L("Д/ш", ""), L("Орыс тілі", "310"), L("Геометрия", "408"), L("Зан III апта", "")),
        Calendar.THURSDAY to listOf(L("Алгебра", "408"), L("География", "430"), L("Биология", ""), L("Казак адебиет", "311"), inf, fl, L("Кауіпсіздік II апта", ""), null),
        Calendar.FRIDAY to listOf(L("Д.тарих", "324"), L("Физика", "422"), L("К.тарих", ""), L("Алгебра", "408"), L("Казак адебиет", "311"), L("Д/ш", ""), L("Кукык", ""), L("Химия В", ""))
    )

    class State(
        val status: String,
        val subject: String,
        val room: String,
        val countdownTo: Long?, // время (мс), до которого идёт обратный отсчёт
        val footer: String,
        val nextUpdate: Long    // когда виджету пора обновиться
    )

    private fun roomTxt(l: L) = if (l.room.isEmpty()) "каб. —" else "каб. ${l.room}"
    private fun fmt(m: Int) = "%02d:%02d".format(m / 60, m % 60)

    fun state(now: Calendar): State {
        val midnight = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        fun at(m: Int) = midnight + m * 60_000L
        val min = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val dow = now.get(Calendar.DAY_OF_WEEK)

        // список (номер, урок, начало в минутах) для дня недели
        fun lessons(d: Int) = (week[d] ?: emptyList()).mapIndexedNotNull { i, l -> l?.let { Triple(i, it, START[i]) } }

        val today = lessons(dow)

        // 1. Идёт урок
        val cur = today.firstOrNull { min >= it.third && min < it.third + LEN }
        if (cur != null) {
            val end = cur.third + LEN
            val next = today.firstOrNull { it.third > cur.third }
            return State(
                "Идёт урок", cur.second.name, roomTxt(cur.second), at(end),
                if (next != null) "Дальше: ${next.second.name}, ${roomTxt(next.second)}, ${fmt(next.third)}" else "Это последний урок",
                at(end)
            )
        }

        // 2. Перемена или время до первого урока
        val nxt = today.firstOrNull { it.third > min }
        if (nxt != null) {
            val wasLesson = today.any { it.third + LEN <= min }
            return State(
                if (wasLesson) "Перемена, следующий урок" else "Первый урок",
                nxt.second.name, roomTxt(nxt.second), at(nxt.third),
                "Звонок в ${fmt(nxt.third)}", at(nxt.third)
            )
        }

        // 3. Уроки закончились или выходной: показываем первый урок следующего учебного дня
        var d = dow
        var add = 0
        do { d = d % 7 + 1; add++ } while (d == Calendar.SATURDAY || d == Calendar.SUNDAY)
        val first = lessons(d).first()
        val school = dow in Calendar.MONDAY..Calendar.FRIDAY
        return State(
            if (school) "Уроки закончились" else "Выходной",
            first.second.name, roomTxt(first.second), null,
            (if (add == 1) "Завтра" else "В понедельник") + " в ${fmt(first.third)}",
            at(24 * 60) + 60_000L
        )
    }
}
