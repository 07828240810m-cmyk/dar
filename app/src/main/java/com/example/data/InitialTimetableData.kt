package com.example.data

import com.example.model.GradeLevel
import com.example.model.SchoolDay
import com.example.model.SectionLetter
import com.example.model.TimetableCell
import com.example.utils.OcrAndImportHelper

object InitialTimetableData {

    const val AL_ALIA_SCHOOL_NAME = "متوسطة العلياء للبنين"

    private val legacySeededTeacherNames = setOf(
        "نجلاء", "هدى", "صافي", "صائب", "علاء", "وليد", "عمر/د", "عمر", "فتاح",
        "محمد/م", "شهد", "بتول", "مصطفى", "أحمد", "إياد", "رياض", "زينة",
        "بسعاد", "خالد", "وسام", "مشتاق", "أحمد/ح", "رحاب", "عقيل", "عبير",
        "علي أحمد", "أيمن", "محمد/د", "زياد", "علي/ح", "محمد عادل", "هاله",
        "أمجد", "وليد/خ", "سياد", "علي/ع", "سجاد", "آيات", "رانيا", "محمد/ع",
        "ابو امير"
    )

    /**
     * Fresh app installations start with a clean empty timetable so every teacher
     * adds their own name, working days, class times, and lessons freely.
     */
    fun buildDefaultTimetable(): List<TimetableCell> = emptyList()

    /**
     * Complete weekly timetable for متوسطة العلياء للبنين (Grades 1–3, Sections أ–د).
     */
    fun buildAlAliaSchoolTimetable(): List<TimetableCell> {
        val cells = mutableListOf<TimetableCell>()
        fun add(
            grade: GradeLevel,
            section: SectionLetter,
            day: SchoolDay,
            period: Int,
            subject: String,
            teacher: String
        ) {
            cells += TimetableCell(
                id = "alia_${grade.id}_${section.name}_${day.id}_$period",
                day = day,
                periodNumber = period,
                gradeLevel = grade,
                section = section,
                subject = subject,
                teacherName = teacher
            )
        }

        // الصف الأول أ
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.SUNDAY, 1, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.SUNDAY, 2, "انكليزي", "نجلاء")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.SUNDAY, 3, "عربي", "صافي")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.SUNDAY, 4, "اجتماعيات", "علاء")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.SUNDAY, 5, "اسلامية", "وليد")

        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.MONDAY, 1, "انكليزي", "نجلاء")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.MONDAY, 2, "عربي", "صافي")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.MONDAY, 3, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.MONDAY, 4, "كيمياء", "عقيل")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.MONDAY, 5, "اجتماعيات", "علاء")

        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.TUESDAY, 1, "اجتماعيات", "علاء")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.TUESDAY, 2, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.TUESDAY, 3, "انكليزي", "نجلاء")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.TUESDAY, 4, "عربي", "صافي")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.TUESDAY, 5, "فيزياء", "أيمن")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.TUESDAY, 6, "رياضة", "أمجد")

        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.WEDNESDAY, 1, "اسلامية", "وليد")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.WEDNESDAY, 2, "كيمياء", "عقيل")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.WEDNESDAY, 3, "انكليزي", "نجلاء")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.WEDNESDAY, 4, "عربي", "صافي")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.WEDNESDAY, 5, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.WEDNESDAY, 6, "أحياء", "آيات")

        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.THURSDAY, 1, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.THURSDAY, 2, "اجتماعيات", "علاء")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.THURSDAY, 3, "أحياء", "آيات")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.THURSDAY, 4, "انكليزي", "نجلاء")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.THURSDAY, 5, "فيزياء", "أيمن")
        add(GradeLevel.FIRST, SectionLetter.A, SchoolDay.THURSDAY, 6, "عربي", "صافي")

        // الصف الأول ب
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.SUNDAY, 1, "انكليزي", "نجلاء")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.SUNDAY, 2, "عربي", "صافي")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.SUNDAY, 3, "اجتماعيات", "علاء")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.SUNDAY, 4, "اسلامية", "وليد")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.SUNDAY, 5, "رياضيات", "هدى")

        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.MONDAY, 1, "عربي", "صافي")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.MONDAY, 2, "كيمياء", "عقيل")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.MONDAY, 3, "انكليزي", "نجلاء")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.MONDAY, 4, "اجتماعيات", "علاء")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.MONDAY, 5, "رياضيات", "هدى")

        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.TUESDAY, 1, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.TUESDAY, 2, "اجتماعيات", "علاء")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.TUESDAY, 3, "عربي", "صافي")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.TUESDAY, 4, "رياضة", "أمجد")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.TUESDAY, 5, "انكليزي", "نجلاء")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.TUESDAY, 6, "فيزياء", "أيمن")

        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.WEDNESDAY, 1, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.WEDNESDAY, 2, "أحياء", "آيات")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.WEDNESDAY, 3, "عربي", "صافي")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.WEDNESDAY, 4, "انكليزي", "نجلاء")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.WEDNESDAY, 5, "كيمياء", "عقيل")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.WEDNESDAY, 6, "اسلامية", "وليد")

        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.THURSDAY, 1, "عربي", "صافي")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.THURSDAY, 2, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.THURSDAY, 3, "اجتماعيات", "علاء")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.THURSDAY, 4, "فيزياء", "أيمن")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.THURSDAY, 5, "انكليزي", "نجلاء")
        add(GradeLevel.FIRST, SectionLetter.B, SchoolDay.THURSDAY, 6, "أحياء", "آيات")

        // الصف الأول ج
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.SUNDAY, 1, "عربي", "صائب")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.SUNDAY, 2, "اجتماعيات", "رياض")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.SUNDAY, 3, "اسلامية", "أحمد")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.SUNDAY, 4, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.SUNDAY, 5, "انكليزي", "زينة")

        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.MONDAY, 1, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.MONDAY, 2, "انكليزي", "زينة")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.MONDAY, 3, "اجتماعيات", "رياض")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.MONDAY, 4, "عربي", "صائب")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.MONDAY, 5, "كيمياء", "أحمد/ح")

        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.TUESDAY, 1, "فيزياء", "أيمن")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.TUESDAY, 2, "انكليزي", "زينة")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.TUESDAY, 3, "اجتماعيات", "رياض")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.TUESDAY, 4, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.TUESDAY, 5, "رياضة", "أمجد")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.TUESDAY, 6, "عربي", "صائب")

        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.WEDNESDAY, 1, "انكليزي", "زينة")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.WEDNESDAY, 2, "اسلامية", "أحمد")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.WEDNESDAY, 3, "أحياء", "رانيا")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.WEDNESDAY, 4, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.WEDNESDAY, 5, "عربي", "صائب")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.WEDNESDAY, 6, "كيمياء", "أحمد")

        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.THURSDAY, 1, "فيزياء", "أيمن")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.THURSDAY, 2, "عربي", "صائب")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.THURSDAY, 3, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.THURSDAY, 4, "اجتماعيات", "رياض")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.THURSDAY, 5, "أحياء", "رانيا")
        add(GradeLevel.FIRST, SectionLetter.C, SchoolDay.THURSDAY, 6, "انكليزي", "زينة")

        // الصف الأول د
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.SUNDAY, 1, "اسلامية", "أحمد")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.SUNDAY, 2, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.SUNDAY, 3, "انكليزي", "زينة")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.SUNDAY, 4, "عربي", "عمر")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.SUNDAY, 5, "اجتماعيات", "رياض")

        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.MONDAY, 1, "كيمياء", "أحمد/ح")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.MONDAY, 2, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.MONDAY, 3, "عربي", "عمر")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.MONDAY, 4, "انكليزي", "زينة")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.MONDAY, 5, "اجتماعيات", "رياض")

        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.TUESDAY, 1, "انكليزي", "زينة")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.TUESDAY, 2, "عربي", "عمر")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.TUESDAY, 3, "فيزياء", "أيمن")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.TUESDAY, 4, "اجتماعيات", "رياض")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.TUESDAY, 5, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.TUESDAY, 6, "رياضة", "زياد")

        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.WEDNESDAY, 1, "أحياء", "سجاد")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.WEDNESDAY, 2, "عربي", "عمر")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.WEDNESDAY, 3, "كيمياء", "أحمد")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.WEDNESDAY, 4, "اسلامية", "أحمد")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.WEDNESDAY, 5, "انكليزي", "زينة")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.WEDNESDAY, 6, "رياضيات", "هدى")

        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.THURSDAY, 1, "أحياء", "سجاد")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.THURSDAY, 2, "انكليزي", "زينة")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.THURSDAY, 3, "فيزياء", "أيمن")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.THURSDAY, 4, "رياضيات", "هدى")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.THURSDAY, 5, "عربي", "عمر")
        add(GradeLevel.FIRST, SectionLetter.D, SchoolDay.THURSDAY, 6, "اجتماعيات", "رياض")

        // الصف الثاني أ
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.SUNDAY, 1, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.SUNDAY, 2, "اجتماعيات", "وليد")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.SUNDAY, 3, "كيمياء", "بسعاد")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.SUNDAY, 4, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.SUNDAY, 5, "عربي", "مشتاق")

        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.MONDAY, 1, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.MONDAY, 2, "عربي", "مشتاق")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.MONDAY, 3, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.MONDAY, 4, "اجتماعيات", "وليد")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.MONDAY, 5, "أحياء", "عبير")

        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.TUESDAY, 1, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.TUESDAY, 2, "اسلامية", "محمد/د")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.TUESDAY, 3, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.TUESDAY, 4, "فيزياء", "هالة")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.TUESDAY, 5, "عربي", "مشتاق")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.TUESDAY, 6, "اجتماعيات", "وليد")

        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.WEDNESDAY, 1, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.WEDNESDAY, 2, "فيزياء", "هالة")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.WEDNESDAY, 3, "عربي", "مشتاق")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.WEDNESDAY, 4, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.WEDNESDAY, 5, "اجتماعيات", "وليد")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.WEDNESDAY, 6, "كيمياء", "بسعاد")

        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.THURSDAY, 1, "عربي", "مشتاق")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.THURSDAY, 2, "اسلامية", "محمد/د")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.THURSDAY, 3, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.THURSDAY, 4, "رياضة", "زياد")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.THURSDAY, 5, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.A, SchoolDay.THURSDAY, 6, "أحياء", "عبير")

        // الصف الثاني ب
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.SUNDAY, 1, "اجتماعيات", "فتاح")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.SUNDAY, 2, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.SUNDAY, 3, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.SUNDAY, 4, "عربي", "مشتاق")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.SUNDAY, 5, "كيمياء", "بسعاد")

        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.MONDAY, 1, "عربي", "مشتاق")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.MONDAY, 2, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.MONDAY, 3, "أحياء", "عبير")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.MONDAY, 4, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.MONDAY, 5, "اجتماعيات", "فتاح")

        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.TUESDAY, 1, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.TUESDAY, 2, "اجتماعيات", "فتاح")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.TUESDAY, 3, "اسلامية", "محمد/د")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.TUESDAY, 4, "عربي", "مشتاق")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.TUESDAY, 5, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.TUESDAY, 6, "فيزياء", "هالة")

        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.WEDNESDAY, 1, "كيمياء", "بسعاد")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.WEDNESDAY, 2, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.WEDNESDAY, 3, "فيزياء", "هالة")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.WEDNESDAY, 4, "عربي", "مشتاق")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.WEDNESDAY, 5, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.WEDNESDAY, 6, "اجتماعيات", "فتاح")

        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.THURSDAY, 1, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.THURSDAY, 2, "عربي", "مشتاق")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.THURSDAY, 3, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.THURSDAY, 4, "اسلامية", "محمد/د")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.THURSDAY, 5, "أحياء", "عبير")
        add(GradeLevel.SECOND, SectionLetter.B, SchoolDay.THURSDAY, 6, "رياضة", "زياد")

        // الصف الثاني ج
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.SUNDAY, 1, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.SUNDAY, 2, "عربي", "شهد")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.SUNDAY, 3, "رياضيات", "عمر")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.SUNDAY, 4, "كيمياء", "بسعاد")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.SUNDAY, 5, "اجتماعيات", "وليد")

        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.MONDAY, 1, "اجتماعيات", "وليد")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.MONDAY, 2, "أحياء", "عبير")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.MONDAY, 3, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.MONDAY, 4, "عربي", "شهد")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.MONDAY, 5, "رياضيات", "عمر/د")

        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.TUESDAY, 1, "عربي", "شهد")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.TUESDAY, 2, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.TUESDAY, 3, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.TUESDAY, 4, "اجتماعيات", "وليد")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.TUESDAY, 5, "رياضة", "زياد")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.TUESDAY, 6, "اسلامية", "وليد/خ")

        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.WEDNESDAY, 1, "عربي", "شهد")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.WEDNESDAY, 2, "اجتماعيات", "وليد")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.WEDNESDAY, 3, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.WEDNESDAY, 4, "كيمياء", "بسعاد")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.WEDNESDAY, 5, "فيزياء", "هالة")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.WEDNESDAY, 6, "رياضيات", "عمر/د")

        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.THURSDAY, 1, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.THURSDAY, 2, "أحياء", "سجاد")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.THURSDAY, 3, "فيزياء", "هالة")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.THURSDAY, 4, "عربي", "شهد")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.THURSDAY, 5, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.C, SchoolDay.THURSDAY, 6, "اسلامية", "وليد/خ")

        // الصف الثاني د
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.SUNDAY, 1, "عربي", "شهد")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.SUNDAY, 2, "كيمياء", "بسعاد")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.SUNDAY, 3, "اجتماعيات", "وسام")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.SUNDAY, 4, "رياضيات", "عمر")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.SUNDAY, 5, "انكليزي", "محمد/م")

        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.MONDAY, 1, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.MONDAY, 2, "اجتماعيات", "وسام")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.MONDAY, 3, "عربي", "شهد")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.MONDAY, 4, "أحياء", "عبير")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.MONDAY, 5, "انكليزي", "محمد/م")

        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.TUESDAY, 1, "اجتماعيات", "وسام")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.TUESDAY, 2, "رياضة", "زياد")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.TUESDAY, 3, "عربي", "شهد")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.TUESDAY, 4, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.TUESDAY, 5, "اسلامية", "وليد/خ")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.TUESDAY, 6, "انكليزي", "محمد/م")

        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.WEDNESDAY, 1, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.WEDNESDAY, 2, "عربي", "شهد")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.WEDNESDAY, 3, "كيمياء", "بسعاد")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.WEDNESDAY, 4, "اجتماعيات", "وسام")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.WEDNESDAY, 5, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.WEDNESDAY, 6, "فيزياء", "هالة")

        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.THURSDAY, 1, "فيزياء", "هالة")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.THURSDAY, 2, "انكليزي", "محمد/م")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.THURSDAY, 3, "عربي", "شهد")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.THURSDAY, 4, "رياضيات", "عمر/د")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.THURSDAY, 5, "اسلامية", "وليد/خ")
        add(GradeLevel.SECOND, SectionLetter.D, SchoolDay.THURSDAY, 6, "أحياء", "سجاد")

        // الصف الثالث أ
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.SUNDAY, 1, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.SUNDAY, 2, "عربي", "خالد")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.SUNDAY, 3, "فيزياء", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.SUNDAY, 4, "رياضيات", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.SUNDAY, 5, "اجتماعيات", "إياد")

        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.MONDAY, 1, "أحياء", "رحاب")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.MONDAY, 2, "عربي", "خالد")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.MONDAY, 3, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.MONDAY, 4, "رياضيات", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.MONDAY, 5, "اجتماعيات", "إياد")

        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.TUESDAY, 1, "فيزياء", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.TUESDAY, 2, "كيمياء", "علي/ح")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.TUESDAY, 3, "اسلامية", "محمد عادل")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.TUESDAY, 4, "عربي", "خالد")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.TUESDAY, 5, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.TUESDAY, 6, "رياضيات", "مصطفى")

        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.WEDNESDAY, 1, "أحياء", "رحاب")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.WEDNESDAY, 2, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.WEDNESDAY, 3, "رياضيات", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.WEDNESDAY, 4, "رياضة", "أمجد")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.WEDNESDAY, 5, "اجتماعيات", "إياد")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.WEDNESDAY, 6, "عربي", "خالد")

        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.THURSDAY, 1, "رياضيات", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.THURSDAY, 2, "اجتماعيات", "إياد")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.THURSDAY, 3, "عربي", "خالد")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.THURSDAY, 4, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.THURSDAY, 5, "اسلامية", "محمد عادل")
        add(GradeLevel.THIRD, SectionLetter.A, SchoolDay.THURSDAY, 6, "كيمياء", "علي/ع")

        // الصف الثالث ب
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.SUNDAY, 1, "فيزياء", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.SUNDAY, 2, "اجتماعيات", "إياد")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.SUNDAY, 3, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.SUNDAY, 4, "عربي", "خالد")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.SUNDAY, 5, "رياضيات", "مصطفى")

        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.MONDAY, 1, "عربي", "خالد")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.MONDAY, 2, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.MONDAY, 3, "اجتماعيات", "إياد")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.MONDAY, 4, "أحياء", "رحاب")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.MONDAY, 5, "رياضيات", "مصطفى")

        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.TUESDAY, 1, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.TUESDAY, 2, "فيزياء", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.TUESDAY, 3, "عربي", "خالد")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.TUESDAY, 4, "اسلامية", "محمد عادل")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.TUESDAY, 5, "رياضيات", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.TUESDAY, 6, "كيمياء", "علي/ع")

        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.WEDNESDAY, 1, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.WEDNESDAY, 2, "رياضيات", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.WEDNESDAY, 3, "رياضة", "أمجد")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.WEDNESDAY, 4, "اجتماعيات", "إياد")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.WEDNESDAY, 5, "عربي", "خالد")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.WEDNESDAY, 6, "أحياء", "رحاب")

        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.THURSDAY, 1, "اجتماعيات", "إياد")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.THURSDAY, 2, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.THURSDAY, 3, "رياضيات", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.THURSDAY, 4, "اسلامية", "محمد/ع")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.THURSDAY, 5, "كيمياء", "علي/ع")
        add(GradeLevel.THIRD, SectionLetter.B, SchoolDay.THURSDAY, 6, "عربي", "خالد")

        // الصف الثالث ج
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.SUNDAY, 1, "رياضيات", "أحمد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.SUNDAY, 2, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.SUNDAY, 3, "عربي", "خالد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.SUNDAY, 4, "اجتماعيات", "إياد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.SUNDAY, 5, "رياضة", "زياد")

        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.MONDAY, 1, "رياضيات", "أحمد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.MONDAY, 2, "اجتماعيات", "إياد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.MONDAY, 3, "كيمياء", "علي أحمد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.MONDAY, 4, "عربي", "خالد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.MONDAY, 5, "انكليزي", "بتول")

        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.TUESDAY, 1, "عربي", "خالد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.TUESDAY, 2, "رياضيات", "أحمد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.TUESDAY, 3, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.TUESDAY, 4, "فيزياء", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.TUESDAY, 5, "كيمياء", "علي أحمد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.TUESDAY, 6, "اسلامية", "سياد")

        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.WEDNESDAY, 1, "رياضيات", "أحمد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.WEDNESDAY, 2, "أحياء", "رحاب")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.WEDNESDAY, 3, "اجتماعيات", "إياد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.WEDNESDAY, 4, "عربي", "خالد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.WEDNESDAY, 5, "فيزياء", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.WEDNESDAY, 6, "انكليزي", "بتول")

        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.THURSDAY, 1, "أحياء", "رحاب")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.THURSDAY, 2, "رياضيات", "أحمد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.THURSDAY, 3, "اسلامية", "سياد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.THURSDAY, 4, "اجتماعيات", "إياد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.THURSDAY, 5, "عربي", "خالد")
        add(GradeLevel.THIRD, SectionLetter.C, SchoolDay.THURSDAY, 6, "انكليزي", "بتول")

        // الصف الثالث د
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.SUNDAY, 1, "اجتماعيات", "إياد")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.SUNDAY, 2, "فيزياء", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.SUNDAY, 3, "رياضيات", "أحمد")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.SUNDAY, 4, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.SUNDAY, 5, "عربي", "مشتاق")

        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.MONDAY, 1, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.MONDAY, 2, "رياضيات", "أحمد")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.MONDAY, 3, "عربي", "مشتاق")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.MONDAY, 4, "اجتماعيات", "إياد")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.MONDAY, 5, "كيمياء", "علي أحمد")

        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.TUESDAY, 1, "رياضيات", "أحمد")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.TUESDAY, 2, "عربي", "خالد")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.TUESDAY, 3, "فيزياء", "مصطفى")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.TUESDAY, 4, "كيمياء", "علي أحمد")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.TUESDAY, 5, "اسلامية", "سياد")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.TUESDAY, 6, "انكليزي", "بتول")

        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.WEDNESDAY, 1, "عربي", "مشتاق")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.WEDNESDAY, 2, "اجتماعيات", "إياد")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.WEDNESDAY, 3, "أحياء", "رحاب")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.WEDNESDAY, 4, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.WEDNESDAY, 5, "رياضيات", "أحمد")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.WEDNESDAY, 6, "رياضة", "زياد")

        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.THURSDAY, 1, "اسلامية", "سياد")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.THURSDAY, 2, "أحياء", "رحاب")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.THURSDAY, 3, "انكليزي", "بتول")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.THURSDAY, 4, "عربي", "مشتاق")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.THURSDAY, 5, "رياضيات", "أحمد")
        add(GradeLevel.THIRD, SectionLetter.D, SchoolDay.THURSDAY, 6, "اجتماعيات", "إياد")

        return cells
    }

    fun filterTimetableForTeacherAndGrade(
        teacherName: String,
        preferredGrade: GradeLevel? = null,
        filterByGrade: Boolean = false
    ): List<TimetableCell> {
        val full = buildAlAliaSchoolTimetable()
        val normTeacher = OcrAndImportHelper.normalizeArabicForSearch(teacherName)
        return full.filter { cell ->
            val gradeOk = !filterByGrade || preferredGrade == null || cell.gradeLevel == preferredGrade
            val teacherOk = normTeacher.isBlank() ||
                OcrAndImportHelper.normalizeArabicForSearch(cell.teacherName).contains(normTeacher) ||
                normTeacher.contains(OcrAndImportHelper.normalizeArabicForSearch(cell.teacherName))
            gradeOk && teacherOk
        }
    }

    /**
     * One-time cleanup migration for installations upgrading from the old
     * hardcoded school roster: removes legacy third-party teacher names while
     * keeping any cells belonging to the current user's own name.
     */
    fun stripLegacySeededTeachers(
        cells: List<TimetableCell>,
        currentTeacherName: String
    ): List<TimetableCell> {
        val ownName = currentTeacherName.trim()
        return cells.filter { cell ->
            val t = cell.teacherName.trim()
            val isOwn = ownName.isNotEmpty() && t.equals(ownName, ignoreCase = true)
            isOwn || t !in legacySeededTeacherNames
        }
    }

    fun extractUniqueTeachers(cells: List<TimetableCell>): List<String> =
        cells.map { it.teacherName.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
}
