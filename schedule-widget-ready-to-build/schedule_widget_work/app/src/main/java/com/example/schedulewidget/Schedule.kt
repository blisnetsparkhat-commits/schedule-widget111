
package com.example.schedulewidget

import java.util.Calendar

object Schedule {
    const val GROUP = 1

    private val starts = intArrayOf(480, 525, 575, 625, 670, 715, 760, 805)
    private val ends = intArrayOf(520, 565, 615, 665, 710, 755, 800, 845)

    private data class Lesson(
        val name: String,
        val room: String
    )

    private val info = Lesson("Информатика", "421")
    private val language = Lesson("Шетел тілі", "414")

    private val week: Map<Int, List<Lesson?>> = mapOf(
        Calendar.MONDAY to listOf(
            Lesson("Сынып сағаты", "311"),
            Lesson("Алгебра", "408"),
            Lesson("Химия", "331"),
            Lesson("К.тарих", "367"),
            Lesson("БАД", "216"),
            Lesson("Д/ш", "Спортзал"),
            Lesson("Биохимия", "435")
        ),
        Calendar.TUESDAY to listOf(
            info,
            Lesson("Орыс тілі", "310"),
            Lesson("Биология", "435"),
            Lesson("Физика", "422"),
            Lesson("Геометрия", "408"),
            language,
            Lesson("География", "430")
        ),
        Calendar.WEDNESDAY to listOf(
            Lesson("Қазақ тілі", "311"),
            Lesson("Химия", "312"),
            language,
            Lesson("Алгебра", "408"),
            Lesson("Д/ш", "Спортзал"),
            Lesson("Орыс тілі", "310"),
            Lesson("Геометрия", "408")
        ),
        Calendar.THURSDAY to listOf(
            Lesson("Алгебра", "408"),
            Lesson("География", "430"),
            Lesson("Биология", "435"),
            Lesson("Қазақ әдебиеті", "311"),
            info,
            language
        ),
        Calendar.FRIDAY to listOf(
            Lesson("Д.тарих", "367"),
            Lesson("Физика", "422"),
            Lesson("К.тарих", "367"),
            Lesson("Алгебра", "408"),
            Lesson("Қазақ әдебиеті", "311"),
            Lesson("Д/ш", "Спортзал")
        )
    )

    private data class Entry(
        val number: Int,
        val lesson: Lesson,
        val start: Int,
        val end: Int
    )

    data class WidgetState(
        val dayTitle: String,
        val status: String,
        val mood: String,
        val subject: String,
        val room: String,
        val time: String,
        val progress: Int,
        val progressLabel: String,
        val upcomingHeader: String,
        val upcomingRows: List<String>,
        val nextUpdate: Long
    )

    private fun fmt(value: Int) =
        "%02d:%02d".format(value / 60, value % 60)

    private fun dayTitle(day: Int) = when (day) {
        Calendar.MONDAY -> "ПОНЕДЕЛЬНИК"
        Calendar.TUESDAY -> "ВТОРНИК"
        Calendar.WEDNESDAY -> "СРЕДА"
        Calendar.THURSDAY -> "ЧЕТВЕРГ"
        Calendar.FRIDAY -> "ПЯТНИЦА"
        Calendar.SATURDAY -> "СУББОТА"
        Calendar.SUNDAY -> "ВОСКРЕСЕНЬЕ"
        else -> "РАСПИСАНИЕ"
    }

    private fun entries(day: Int): List<Entry> =
        (week[day] ?: emptyList()).mapIndexed { index, lesson ->
            Entry(index + 1, lesson!!, starts[index], ends[index])
        }

    private fun row(entry: Entry): String {
        val room = if (entry.lesson.room == "Спортзал") {
            "спортзал"
        } else {
            "каб. ${entry.lesson.room}"
        }
        return "${entry.number}  ${fmt(entry.start)}–${fmt(entry.end)}  ${entry.lesson.name} · $room"
    }

    private fun nextSchoolMorning(now: Calendar): Long {
        val target = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 7)
            set(Calendar.MINUTE, 55)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        do {
            target.add(Calendar.DAY_OF_YEAR, 1)
        } while (
            target.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
            target.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
        )
        return target.timeInMillis
    }

    private fun nextRefresh(now: Calendar, minute: Int): Long {
        val day = now.get(Calendar.DAY_OF_WEEK)
        val schoolDay = day in Calendar.MONDAY..Calendar.FRIDAY

        if (schoolDay && minute in 475..850) {
            return (now.timeInMillis / 60000L + 1L) * 60000L + 500L
        }

        val morning = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 7)
            set(Calendar.MINUTE, 55)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (schoolDay && minute < 475 && now.timeInMillis < morning.timeInMillis) {
            return morning.timeInMillis
        }

        return nextSchoolMorning(now)
    }

    fun widgetState(now: Calendar): WidgetState {
        val day = now.get(Calendar.DAY_OF_WEEK)
        val minute = now.get(Calendar.HOUR_OF_DAY) * 60 +
            now.get(Calendar.MINUTE)
        val precise = minute + now.get(Calendar.SECOND) / 60.0
        val today = entries(day)

        val current = today.firstOrNull {
            precise >= it.start && precise < it.end
        }

        val upcoming: List<Entry>
        val status: String
        val mood: String
        val subject: String
        val room: String
        val time: String
        val progress: Int
        val progressLabel: String

        if (current != null) {
            progress = (
                (precise - current.start) /
                    (current.end - current.start) * 100
                ).toInt().coerceIn(0, 99)

            mood = when {
                progress < 25 -> "😁"
                progress < 60 -> "🙂"
                progress < 85 -> "😎"
                else -> "🔥"
            }

            status = "ИДЁТ УРОК"
            subject = current.lesson.name
            room = if (current.lesson.room == "Спортзал") {
                "Спортзал"
            } else {
                "Каб. ${current.lesson.room}"
            }
            time = "${fmt(current.start)}–${fmt(current.end)}"
            progressLabel = "$progress% прошло"
            upcoming = today.filter { it.start > current.start }
        } else {
            upcoming = today.filter { it.start > minute }
            val next = upcoming.firstOrNull()
            progress = 0

            if (next != null) {
                val hadLesson = today.any { it.end <= minute }

                status = if (hadLesson) "☕ ПЕРЕМЕНА" else "СКОРО УРОК"
                mood = if (hadLesson) "☕" else "⏰"
                subject = next.lesson.name
                room = if (next.lesson.room == "Спортзал") {
                    "Спортзал"
                } else {
                    "Каб. ${next.lesson.room}"
                }
                time = if (hadLesson) {
                    "Следующий · ${fmt(next.start)}"
                } else {
                    "Начало · ${fmt(next.start)}"
                }
                progressLabel = "До звонка"
            } else {
                val weekend = day == Calendar.SATURDAY ||
                    day == Calendar.SUNDAY

                status = if (weekend) "ВЫХОДНОЙ" else "НА СЕГОДНЯ ВСЁ"
                mood = if (weekend) "🌙" else "😌"
                subject = if (weekend) "Отдыхай!" else "Уроки закончились"
                room = ""
                time = ""
                progressLabel = if (weekend) {
                    "Хороших выходных"
                } else {
                    "Можно отдыхать"
                }
            }
        }

        val rows = upcoming.take(7).map { row(it) }
        val header = "ДАЛЬШЕ · ${rows.size}"

        return WidgetState(
            dayTitle(day),
            status,
            mood,
            subject,
            room,
            time,
            progress,
            progressLabel,
            header,
            rows,
            nextRefresh(now, minute)
        )
    }
}
