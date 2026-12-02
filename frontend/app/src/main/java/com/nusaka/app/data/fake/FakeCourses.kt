package com.nusaka.app.data.fake

import com.nusaka.app.domain.model.Exercise
import com.nusaka.app.domain.model.MatchPair
import com.nusaka.app.domain.model.Option
import java.util.Random

internal object FakeCourses {
    class FakeLesson(val id: String, val title: String, val exercises: List<Exercise>)
    class FakeChapter(val id: String, val title: String, val lessons: List<FakeLesson>)
    class FakeUnit(val id: String, val order: Int, val title: String, val chapters: List<FakeChapter>)
    class FakeCourse(val code: String, val name: String, val units: List<FakeUnit>)

    private fun mc(id: String, q: String, correct: String, vararg wrong: String) = Exercise.MultipleChoice(
        id, q, (listOf(correct) + wrong).mapIndexed { i, t -> Option("o$i", t) }.shuffled(Random(id.hashCode().toLong())),
        correctOptionId = "o0",
    )
    private fun tr(id: String, source: String, vararg answers: String) =
        Exercise.Translation(id, "Terjemahkan ke Bahasa Indonesia", source, answers.toList())
    private fun fill(id: String, sentence: String, vararg answers: String) =
        Exercise.FillBlank(id, "Isi bagian yang kosong", sentence, answers.toList())
    private fun order(id: String, prompt: String, vararg words: String): Exercise.WordOrder {
        val tokens = words.mapIndexed { i, w -> Option("t$i", w) }
        return Exercise.WordOrder(id, prompt, tokens.shuffled(Random(id.hashCode().toLong() + 7)), tokens.map { it.id })
    }
    private fun match(id: String, vararg pairs: Pair<String, String>): Exercise.Matching {
        val left = pairs.mapIndexed { i, p -> Option("l$i", p.first) }
        val right = pairs.mapIndexed { i, p -> Option("r$i", p.second) }
        return Exercise.Matching(id, "Pasangkan kata dengan artinya", left,
            right.shuffled(Random(id.hashCode().toLong() + 3)), pairs.indices.map { MatchPair("l$it", "r$it") })
    }
    private fun lesson(id: String, title: String, vararg ex: Exercise) = FakeLesson(id, title, ex.toList())

    val courses: List<FakeCourse> = listOf(
        FakeCourse("jav", "Jawa", listOf(
            FakeUnit("unit-1", 1, "Salam & Perkenalan", listOf(
                FakeChapter("ch-1", "Sapaan", listOf(
                    lesson("lesson-1", "Salam Sehari-hari",
                        mc("ex-1-1", "Apa arti \"sugeng enjing\"?", "Selamat pagi", "Terima kasih", "Selamat tinggal", "Selamat malam"),
                        tr("ex-1-2", "Sugeng dalu", "selamat malam"),
                        order("ex-1-3", "Susun kata untuk mengucapkan \"Selamat pagi\"", "Sugeng", "enjing")),
                    lesson("lesson-2", "Memperkenalkan Diri",
                        mc("ex-2-1", "Apa arti \"jenengku\"?", "Namaku", "Rumahku", "Temanku", "Ibuku"),
                        tr("ex-2-2", "Aku saka Jogja", "aku dari jogja", "saya dari jogja"),
                        order("ex-2-3", "Susun kalimat \"Namaku Budi\"", "Jenengku", "Budi")),
                    lesson("lesson-3", "Menanyakan Kabar",
                        mc("ex-3-1", "Apa arti \"Piye kabare?\"", "Apa kabar?", "Siapa namamu?", "Mau ke mana?", "Sudah makan?"),
                        fill("ex-3-2", "Kabarku ___ (baik)", "apik"),
                        tr("ex-3-3", "Kabarku apik", "kabarku baik")),
                )),
                FakeChapter("ch-2", "Pamit & Angka", listOf(
                    lesson("lesson-4", "Berpamitan",
                        mc("ex-4-1", "Apa arti \"pamit\"?", "Berpamitan", "Berterima kasih", "Memperkenalkan diri", "Minta tolong"),
                        fill("ex-4-2", "Matur ___ (terima kasih)", "nuwun"),
                        match("ex-4-3", "Sugeng" to "Selamat", "Dalu" to "Malam", "Enjing" to "Pagi")),
                    lesson("lesson-5", "Angka 1–5",
                        mc("ex-5-1", "Apa arti \"siji\"?", "Satu", "Dua", "Tiga", "Empat"),
                        match("ex-5-2", "Loro" to "Dua", "Telu" to "Tiga", "Papat" to "Empat", "Lima" to "Lima"),
                        tr("ex-5-3", "Telu", "tiga")),
                )),
            )),
            FakeUnit("unit-2", 2, "Keluarga", listOf(
                FakeChapter("ch-3", "Keluarga inti", listOf(
                    lesson("lesson-6", "Anggota Keluarga",
                        mc("ex-6-1", "Apa arti \"simbah\"?", "Kakek atau nenek", "Paman", "Sepupu", "Cucu"),
                        tr("ex-6-2", "Adhiku", "adikku"),
                        match("ex-6-3", "Bapak" to "Ayah", "Simbah" to "Kakek/nenek", "Adhi" to "Adik")),
                    lesson("lesson-7", "Kakak dan Adik",
                        mc("ex-7-1", "Apa arti \"mbakyu\"?", "Kakak perempuan", "Adik laki-laki", "Ibu", "Bibi"),
                        mc("ex-7-2", "Apa arti \"kangmas\"?", "Kakak laki-laki", "Adik perempuan", "Kakek", "Ayah"),
                        order("ex-7-3", "Susun kalimat \"Kakakku dua\"", "Mbakyuku", "loro")),
                )),
                FakeChapter("ch-4", "Keluarga besar", listOf(
                    lesson("lesson-8", "Di Rumah",
                        mc("ex-8-1", "Apa arti \"omah\"?", "Rumah", "Sekolah", "Pasar", "Sawah"),
                        tr("ex-8-2", "Bapak ana ing omah", "ayah ada di rumah", "bapak ada di rumah")),
                    lesson("lesson-9", "Paman dan Bibi",
                        mc("ex-9-1", "Apa arti \"pakdhe\"?", "Paman (kakak orang tua)", "Kakek", "Sepupu", "Tetangga"),
                        mc("ex-9-2", "Apa arti \"bulik\"?", "Bibi (adik orang tua)", "Nenek", "Kakak", "Ibu"),
                        match("ex-9-3", "Pakdhe" to "Paman", "Bulik" to "Bibi", "Putu" to "Cucu")),
                )),
            )),
            FakeUnit("unit-3", 3, "Pasar & Makanan", listOf(
                FakeChapter("ch-5", "Makan dan minum", listOf(
                    lesson("lesson-10", "Makan & Minum",
                        mc("ex-10-1", "Apa arti \"mangan\"?", "Makan", "Minum", "Tidur", "Mandi"),
                        match("ex-10-2", "Sega" to "Nasi", "Banyu" to "Air", "Ngombe" to "Minum"),
                        tr("ex-10-3", "Aku mangan sega", "aku makan nasi", "saya makan nasi")),
                    lesson("lesson-11", "Wedang Hangat",
                        mc("ex-11-1", "Apa arti \"wedang\"?", "Minuman hangat", "Sayur", "Kue", "Buah"),
                        fill("ex-11-2", "Aku ___ wedang jahe (minum)", "ngombe")),
                )),
                FakeChapter("ch-6", "Di pasar", listOf(
                    lesson("lesson-12", "Menawar Harga",
                        mc("ex-12-1", "Apa arti \"Pira regane?\"", "Berapa harganya?", "Di mana pasarnya?", "Ini apa?", "Kapan buka?"),
                        match("ex-12-2", "Larang" to "Mahal", "Murah" to "Murah", "Dhuwit" to "Uang"),
                        tr("ex-12-3", "Iki larang banget", "ini mahal sekali")),
                    lesson("lesson-13", "Membeli Buah",
                        mc("ex-13-1", "Apa arti \"tuku\"?", "Beli", "Jual", "Bawa", "Cari"),
                        order("ex-13-2", "Susun kalimat \"Aku beli pisang\"", "Aku", "tuku", "gedhang")),
                )),
            )),
            FakeUnit("unit-4", 4, "Waktu & Hari", listOf(
                FakeChapter("ch-7", "Waktu", listOf(
                    lesson("lesson-14", "Pagi, Siang, Malam",
                        match("ex-14-1", "Esuk" to "Pagi", "Awan" to "Siang", "Bengi" to "Malam"),
                        mc("ex-14-2", "Apa arti \"sore\"?", "Sore", "Pagi", "Tengah malam", "Subuh")),
                    lesson("lesson-15", "Kemarin & Besok",
                        mc("ex-15-1", "Apa arti \"sesuk\"?", "Besok", "Kemarin", "Hari ini", "Lusa"),
                        mc("ex-15-2", "Apa arti \"wingi\"?", "Kemarin", "Besok", "Nanti", "Minggu depan"),
                        tr("ex-15-3", "Dina iki", "hari ini")),
                    lesson("lesson-16", "Jam Berapa?",
                        mc("ex-16-1", "Apa arti \"Jam pira?\"", "Jam berapa?", "Hari apa?", "Berapa harganya?", "Ke mana?"),
                        fill("ex-16-2", "Saiki jam ___ (lima)", "lima")),
                )),
            )),
        )),
        FakeCourse("sun", "Sunda", listOf(
            FakeUnit("sun-unit-1", 1, "Wawanohan", listOf(
                FakeChapter("sun-ch-1", "Salam", listOf(
                    lesson("sun-1", "Salam Sunda",
                        mc("ex-s1-1", "Apa arti \"wilujeng enjing\"?", "Selamat pagi", "Selamat malam", "Terima kasih", "Sampai jumpa"),
                        tr("ex-s1-2", "Hatur nuhun", "terima kasih")),
                    lesson("sun-2", "Ngenalkeun Diri",
                        mc("ex-s2-1", "Apa arti \"nami abdi\"?", "Nama saya", "Rumah saya", "Teman saya", "Ibu saya"),
                        tr("ex-s2-2", "Kumaha damang?", "apa kabar?", "apa kabar")),
                    lesson("sun-3", "Kabar Sae",
                        mc("ex-s3-1", "Apa arti \"sae\"?", "Baik", "Sakit", "Lapar", "Lelah"),
                        fill("ex-s3-2", "Abdi ___ (baik)", "sae")),
                )),
            )),
            FakeUnit("sun-unit-2", 2, "Kulawarga", listOf(
                FakeChapter("sun-ch-2", "Kulawarga", listOf(
                    lesson("sun-4", "Bapa jeung Ibu",
                        match("ex-s4-1", "Bapa" to "Ayah", "Indung" to "Ibu", "Budak" to "Anak")),
                    lesson("sun-5", "Lanceuk jeung Adi",
                        mc("ex-s5-1", "Apa arti \"lanceuk\"?", "Kakak", "Adik", "Paman", "Nenek"),
                        match("ex-s5-2", "Aki" to "Kakek", "Nini" to "Nenek", "Adi" to "Adik")),
                )),
            )),
        )),
        FakeCourse("ban", "Bali", listOf(
            FakeUnit("ban-unit-1", 1, "Salam Bali", listOf(
                FakeChapter("ban-ch-1", "Salam", listOf(
                    lesson("ban-1", "Om Swastyastu",
                        mc("ex-b1-1", "\"Om Swastyastu\" dipakai untuk…", "Memberi salam", "Berterima kasih", "Minta maaf", "Berpamitan"),
                        tr("ex-b1-2", "Suksma", "terima kasih")),
                    lesson("ban-2", "Kenken Kabare?",
                        mc("ex-b2-1", "Apa arti \"Kenken kabare?\"", "Apa kabar?", "Siapa namamu?", "Mau ke mana?", "Sudah makan?"),
                        fill("ex-b2-2", "Tiang ___ (baik)", "becik")),
                    lesson("ban-3", "Keluarga Bali",
                        match("ex-b3-1", "Meme" to "Ibu", "Bapa" to "Ayah", "Pianak" to "Anak")),
                )),
            )),
        )),
        FakeCourse("min", "Minangkabau", listOf(
            FakeUnit("min-unit-1", 1, "Salam Minang", listOf(
                FakeChapter("min-ch-1", "Salam", listOf(
                    lesson("min-1", "Apo Kaba?",
                        mc("ex-m1-1", "Apa arti \"Apo kaba?\"", "Apa kabar?", "Mau ke mana?", "Siapa namamu?", "Berapa harganya?"),
                        tr("ex-m1-2", "Tarimo kasih", "terima kasih")),
                    lesson("min-2", "Namo Ambo",
                        mc("ex-m2-1", "Apa arti \"namo ambo\"?", "Nama saya", "Rumah saya", "Kampung saya", "Ibu saya"),
                        order("ex-m2-2", "Susun kalimat \"Nama saya Rina\"", "Namo", "ambo", "Rina")),
                    lesson("min-3", "Amak jo Apak",
                        match("ex-m3-1", "Amak" to "Ibu", "Apak" to "Ayah", "Uda" to "Kakak laki-laki", "Uni" to "Kakak perempuan")),
                )),
            )),
        )),
    )

    val lessons: Map<String, FakeLesson> = courses.flatMap { c -> c.units.flatMap { u -> u.chapters.flatMap { it.lessons } } }.associateBy { it.id }

    fun unitOf(lessonId: String): Pair<String, Int>? = courses.firstNotNullOfOrNull { c ->
        c.units.firstOrNull { u -> u.chapters.any { ch -> ch.lessons.any { it.id == lessonId } } }?.let { c.code to it.order }
    }
}
