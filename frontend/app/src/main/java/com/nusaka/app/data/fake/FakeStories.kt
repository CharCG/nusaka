package com.nusaka.app.data.fake

import com.nusaka.app.data.repository.StorySource
import com.nusaka.app.domain.model.Story
import com.nusaka.app.domain.model.StoryCompletion
import com.nusaka.app.domain.model.StoryContent
import com.nusaka.app.domain.model.StoryPage
import kotlinx.coroutines.delay
import javax.inject.Inject

class FakeStorySource @Inject constructor(private val db: FakeDatabase) : StorySource {
    private suspend fun network() = delay(400)

    override suspend fun getStories(): Result<List<Story>> {
        network()
        return Result.success(FakeStories.all.map { (meta, content) ->
            Story(
                id = content.id, title = content.title, description = meta.description,
                languageCode = content.languageCode, languageName = content.languageName,
                pageCount = content.pages.size, unlockPrice = UNLOCK_PRICE,
                isUnlocked = content.id in db.unlockedStories, isCompleted = content.id in db.completedStories,
            )
        })
    }

    override suspend fun getStoryPages(storyId: String): Result<StoryContent> {
        network()
        val story = FakeStories.all.firstOrNull { it.second.id == storyId }?.second
            ?: return Result.failure(Exception("Cerita tidak ditemukan"))
        if (storyId !in db.unlockedStories) return Result.failure(Exception("Cerita masih terkunci"))
        return Result.success(story)
    }

    override suspend fun unlockStory(storyId: String): Result<Unit> {
        network()
        if (storyId in db.unlockedStories) return Result.success(Unit)
        if (db.stats.gems < UNLOCK_PRICE) return Result.failure(Exception("Permata tidak cukup"))
        db.stats = db.stats.copy(gems = db.stats.gems - UNLOCK_PRICE)
        db.unlockedStories += storyId
        return Result.success(Unit)
    }

    override suspend fun completeStory(storyId: String): Result<StoryCompletion> {
        network()
        if (storyId !in db.unlockedStories) return Result.failure(Exception("Cerita masih terkunci"))
        val first = db.completedStories.add(storyId)
        val xp = if (first) COMPLETION_XP else 0
        db.recordActivity(xp, storyId = storyId)
        return Result.success(StoryCompletion(xpReward = xp, firstCompletion = first, totalXp = db.stats.xp))
    }

    private companion object {
        const val UNLOCK_PRICE = 25
        const val COMPLETION_XP = 10
    }
}

private data class Meta(val description: String)

private object FakeStories {
    private fun page(n: Int, content: String, translation: String) = StoryPage("p$n", n, content, translation)

    val all: List<Pair<Meta, StoryContent>> = listOf(
        Meta("Anak nelayan miskin yang merantau dan menjadi kaya, tetapi malu mengakui ibunya sendiri.") to StoryContent(
            id = "story-1", title = "Malin Kundang", languageCode = "min", languageName = "Minangkabau",
            pages = listOf(
                page(
                    1,
                    "Di sabuah kampuang di tapi pantai, iduik surang induak jo anaknyo nan banamo Malin Kundang. Malin anak nan rajin, tapi iduiknyo sangaik miskin.",
                    "Di sebuah kampung di tepi pantai, hiduplah seorang ibu dengan anaknya yang bernama Malin Kundang. Malin anak yang rajin, tetapi hidupnya sangat miskin.",
                ),
                page(
                    2,
                    "Malin pamit ka induaknyo untuak marantau. Inyo naiak kapa gadang ka nagari urang. Induaknyo manangih di tapi pantai.",
                    "Malin berpamitan kepada ibunya untuk merantau. Ia naik kapal besar ke negeri orang. Ibunya menangis di tepi pantai.",
                ),
                page(
                    3,
                    "Bataun-taun kudian, Malin pulang jadi saudagar kayo. Induaknyo malompek suko. Tapi Malin malu: \"Ambo indak punyo induak bansaik!\"",
                    "Bertahun-tahun kemudian, Malin pulang sebagai saudagar kaya. Ibunya melompat kegirangan. Tetapi Malin malu: \"Aku tidak punya ibu yang miskin!\"",
                ),
                page(
                    4,
                    "Induaknyo badoa jo hati nan sakik. Langik mandung, patia manyambar. Kapa Malin karam, dan Malin barubah manjadi batu.",
                    "Ibunya berdoa dengan hati yang terluka. Langit mendung, petir menyambar. Kapal Malin karam, dan Malin berubah menjadi batu.",
                ),
            ),
        ),
        Meta("Gadis pemberani yang lolos dari raksasa dengan empat bungkusan ajaib.") to StoryContent(
            id = "story-2", title = "Timun Mas", languageCode = "jav", languageName = "Jawa",
            pages = listOf(
                page(
                    1,
                    "Biyen ana randha jenenge Mbok Srini. Dheweke kepengin banget duwe anak. Sawijining dina, buta ijo menehi wiji timun.",
                    "Dahulu ada seorang janda bernama Mbok Srini. Ia sangat ingin mempunyai anak. Suatu hari, buto ijo memberinya biji timun.",
                ),
                page(
                    2,
                    "Saka timun emas metu bayi wadon sing ayu. Mbok Srini menehi jeneng Timun Mas. Nanging buta ijo arep njupuk bocah kuwi.",
                    "Dari timun emas keluar bayi perempuan yang cantik. Mbok Srini menamainya Timun Mas. Namun buto ijo ingin mengambil anak itu.",
                ),
                page(
                    3,
                    "Timun Mas mlayu menyang alas. Dheweke nyebar wiji timun, banjur dadi kebon timun. Buta ijo mangan timun nganti wareg.",
                    "Timun Mas lari ke hutan. Ia menebar biji timun, lalu tumbuhlah kebun timun. Buto ijo makan timun sampai kenyang.",
                ),
                page(
                    4,
                    "Timun Mas nyebar uyah, banjur dadi segara. Buta ijo klelep lan ora bisa ngoyak maneh. Timun Mas bali kanthi slamet.",
                    "Timun Mas menebar garam, lalu terbentuklah lautan. Buto ijo tenggelam dan tidak bisa mengejar lagi. Timun Mas pulang dengan selamat.",
                ),
            ),
        ),
        Meta("Asal-usul Gunung Tangkuban Perahu dari tanah Pasundan.") to StoryContent(
            id = "story-3", title = "Sangkuriang", languageCode = "sun", languageName = "Sunda",
            pages = listOf(
                page(
                    1,
                    "Baheula, aya putri geulis ngaranna Dayang Sumbi. Anjeunna gaduh putra ngaranna Sangkuriang.",
                    "Dahulu kala, ada seorang putri cantik bernama Dayang Sumbi. Ia mempunyai putra bernama Sangkuriang.",
                ),
                page(
                    2,
                    "Sangkuriang indit ti imah. Mangtaun-taun saterusna, manéhna balik deui sarta hayang ngawin Dayang Sumbi.",
                    "Sangkuriang pergi dari rumah. Bertahun-tahun kemudian, ia kembali dan ingin menikahi Dayang Sumbi.",
                ),
                page(
                    3,
                    "Dayang Sumbi ménta parahu dina sapeuting. Parahu teu anggeus, Sangkuriang ambek, tuluy najong parahu nepi ka jadi gunung.",
                    "Dayang Sumbi meminta dibuatkan perahu dalam semalam. Perahu itu tidak selesai, Sangkuriang marah, lalu menendang perahu itu hingga menjadi gunung.",
                ),
            ),
        ),
        Meta("Seribu candi dalam semalam dan putri yang menjadi arca di Prambanan.") to StoryContent(
            id = "story-4", title = "Roro Jonggrang", languageCode = "jav", languageName = "Jawa",
            pages = listOf(
                page(
                    1,
                    "Bandung Bondowoso kepengin ngrabi Roro Jonggrang, putri ayu saka Prambanan.",
                    "Bandung Bondowoso ingin menikahi Roro Jonggrang, putri cantik dari Prambanan.",
                ),
                page(
                    2,
                    "Roro Jonggrang njaluk sewu candhi digawe ing sawengi. Bandung Bondowoso njaluk tulung para jin.",
                    "Roro Jonggrang meminta dibuatkan seribu candi dalam semalam. Bandung Bondowoso meminta bantuan para jin.",
                ),
                page(
                    3,
                    "Roro Jonggrang nggugah wong-wong supaya numbuk pari, kaya-kaya wis esuk. Candhi kurang siji, lan Roro Jonggrang dadi reca.",
                    "Roro Jonggrang membangunkan orang-orang untuk menumbuk padi, seolah-olah hari sudah pagi. Candinya kurang satu, dan Roro Jonggrang berubah menjadi arca.",
                ),
            ),
        ),
        Meta("Induk ayam hitam yang cerdik menyelamatkan anak-anaknya dari kucing jahat.") to StoryContent(
            id = "story-5", title = "I Siap Selem", languageCode = "ban", languageName = "Bali",
            pages = listOf(
                page(
                    1,
                    "Kacerita ada siap selem madan Men Siap Selem. Ia ngelah pianak pepitu.",
                    "Alkisah, ada seekor ayam hitam bernama Men Siap Selem. Ia mempunyai tujuh ekor anak.",
                ),
                page(
                    2,
                    "Men Siap Selem ajak pianakne kaundang ka umah Meng Kuuk, meong ane jahat.",
                    "Men Siap Selem dan anak-anaknya diundang ke rumah Meng Kuuk, kucing yang jahat.",
                ),
                page(
                    3,
                    "Men Siap Selem dueg. Ia ngajak pianakne makeber ngejohin Meng Kuuk.",
                    "Men Siap Selem cerdik. Ia mengajak anak-anaknya terbang menjauh dari Meng Kuuk.",
                ),
            ),
        ),
        Meta("Putri yang dikutuk menjadi keong emas dan ditemukan seorang nenek baik hati.") to StoryContent(
            id = "story-6", title = "Keong Mas", languageCode = "jav", languageName = "Jawa",
            pages = listOf(
                page(
                    1,
                    "Ana putri ayu jenenge Candra Kirana. Ana penyihir sing drengki, banjur ngowahi putri dadi keong emas.",
                    "Ada seorang putri cantik bernama Candra Kirana. Seorang penyihir yang iri hati mengubah sang putri menjadi keong emas.",
                ),
                page(
                    2,
                    "Keong emas kuwi kegawa banyu kali. Mbok Dadapan nemokake keong kuwi nalika golek iwak.",
                    "Keong emas itu hanyut terbawa air sungai. Mbok Dadapan menemukan keong itu ketika sedang mencari ikan.",
                ),
                page(
                    3,
                    "Saben Mbok Dadapan lunga, omahe dadi resik lan ana panganan enak. Jebul putri metu saka keong.",
                    "Setiap kali Mbok Dadapan pergi, rumahnya menjadi bersih dan tersedia makanan lezat. Ternyata sang putri keluar dari keong itu.",
                ),
                page(
                    4,
                    "Raden Inu Kertapati teka nggoleki putri. Kutukan ilang, lan kabeh urip seneng bebarengan.",
                    "Raden Inu Kertapati datang mencari sang putri. Kutukannya hilang, dan mereka semua hidup bahagia bersama.",
                ),
            ),
        ),
        Meta("Pangeran berwujud lutung yang setia membantu Purbasari merebut haknya.") to StoryContent(
            id = "story-7", title = "Lutung Kasarung", languageCode = "sun", languageName = "Sunda",
            pages = listOf(
                page(
                    1,
                    "Baheula aya dua putri raja, Purbararang jeung Purbasari. Purbasari bageur, tapi diusir ka leuweung.",
                    "Dahulu ada dua putri raja, Purbararang dan Purbasari. Purbasari baik hati, tetapi ia diusir ke hutan.",
                ),
                page(
                    2,
                    "Di leuweung, Purbasari papanggih jeung lutung nu bisa ngomong. Lutung teh ngajaga Purbasari.",
                    "Di hutan, Purbasari bertemu dengan seekor lutung yang bisa berbicara. Lutung itu menjaga Purbasari.",
                ),
                page(
                    3,
                    "Lutung Kasarung tétéla pangeran. Purbasari meunang deui hakna, sarta hirup bagja.",
                    "Lutung Kasarung ternyata seorang pangeran. Purbasari mendapatkan kembali haknya dan hidup bahagia.",
                ),
            ),
        ),
    )
}
