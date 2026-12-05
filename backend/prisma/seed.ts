import 'dotenv/config';
import { PrismaPg } from '@prisma/adapter-pg';
import { PrismaClient } from '../src/generated/prisma/client.js';

const connectionString = process.env.DIRECT_URL;
const prisma = new PrismaClient({
  adapter: new PrismaPg({ connectionString }),
});

type SeedExercise = ReturnType<
  typeof multipleChoice | typeof translation | typeof wordOrder | typeof fillBlank | typeof matching
>;

interface SeedCourse {
  code: string;
  units: {
    title: string;
    chapters: {
      title: string;
      lessons: {
        title: string;
        exercises: SeedExercise[];
      }[];
    }[];
  }[];
}

function multipleChoice(prompt: string, options: [string, string, string, string], correctIndex: 0 | 1 | 2 | 3) {
  const optionIds = ['a', 'b', 'c', 'd'];

  return {
    type: 'MULTIPLE_CHOICE' as const,
    question: {
      prompt,
      options: options.map((text, index) => ({ id: optionIds[index], text })),
    },
    answer: { correctOptionId: optionIds[correctIndex] },
  };
}

function translation(text: string, acceptedAnswers: string[]) {
  return {
    type: 'TRANSLATION' as const,
    question: { prompt: 'Terjemahkan ke Bahasa Indonesia', text },
    answer: { acceptedAnswers },
  };
}

function wordOrder(prompt: string, words: string[]) {
  const tokens = words.map((text, index) => ({ id: `t${index + 1}`, text }));

  return {
    type: 'WORD_ORDER' as const,
    question: { prompt, tokens: [...tokens].reverse() },
    answer: { correctTokenIds: tokens.map((token) => token.id) },
  };
}

function fillBlank(sentence: string, acceptedAnswers: string[]) {
  return {
    type: 'FILL_BLANK' as const,
    question: { prompt: 'Isi bagian yang kosong', sentence },
    answer: { acceptedAnswers },
  };
}

function matching(pairs: [string, string][]) {
  return {
    type: 'MATCHING' as const,
    question: {
      prompt: 'Pasangkan kata dengan artinya',
      left: pairs.map(([text], index) => ({ id: `l${index + 1}`, text })),
      right: pairs.map(([, text], index) => ({ id: `r${index + 1}`, text })).reverse(),
    },
    answer: {
      pairs: pairs.map((_, index) => ({
        leftId: `l${index + 1}`,
        rightId: `r${index + 1}`,
      })),
    },
  };
}

async function seedAchievements() {
  await prisma.achievement.upsert({
    where: { code: 'FIRST_STEP' },
    update: {
      name: 'Langkah Pertama',
      description: 'Buat akun pertamamu',
    },
    create: {
      code: 'FIRST_STEP',
      name: 'Langkah Pertama',
      description: 'Buat akun pertamamu',
    },
  });
}

async function seedLanguages() {
  const languages = [
    { code: 'jav', name: 'Jawa' },
    { code: 'sun', name: 'Sunda' },
    { code: 'ban', name: 'Bali' },
    { code: 'min', name: 'Minangkabau' },
  ];

  for (const language of languages) {
    await prisma.language.upsert({
      where: { code: language.code },
      update: { name: language.name },
      create: language,
    });
  }
}

async function seedLessons() {
  const courses: SeedCourse[] = [
    {
      code: 'jav',
      units: [
        {
          title: 'Salam & Perkenalan',
          chapters: [
            {
              title: 'Sapaan',
              lessons: [
                {
                  title: 'Salam Sehari-hari',
                  exercises: [
                    multipleChoice(
                      'Apa arti "sugeng enjing"?',
                      ['Selamat pagi', 'Terima kasih', 'Selamat tinggal', 'Selamat malam'],
                      0,
                    ),
                    translation('Sugeng dalu', ['Selamat malam']),
                    wordOrder('Susun kata untuk mengucapkan "Selamat pagi"', ['Sugeng', 'enjing']),
                  ],
                },
                {
                  title: 'Memperkenalkan Diri',
                  exercises: [
                    multipleChoice('Apa arti "jenengku"?', ['Rumahku', 'Namaku', 'Temanku', 'Ibuku'], 1),
                    translation('Aku saka Jogja', ['Aku dari Jogja', 'Saya dari Jogja']),
                    wordOrder('Susun kalimat "Namaku Budi"', ['Jenengku', 'Budi']),
                  ],
                },
                {
                  title: 'Menanyakan Kabar',
                  exercises: [
                    multipleChoice(
                      'Apa arti "Piye kabare?"',
                      ['Siapa namamu?', 'Mau ke mana?', 'Apa kabar?', 'Sudah makan?'],
                      2,
                    ),
                    fillBlank('Kabarku ___ (baik)', ['apik']),
                    translation('Kabarku apik', ['Kabarku baik']),
                  ],
                },
              ],
            },
            {
              title: 'Pamit & Angka',
              lessons: [
                {
                  title: 'Berpamitan',
                  exercises: [
                    multipleChoice(
                      'Apa arti "pamit"?',
                      ['Berterima kasih', 'Berpamitan', 'Memperkenalkan diri', 'Minta tolong'],
                      1,
                    ),
                    fillBlank('Matur ___ (terima kasih)', ['nuwun']),
                    matching([
                      ['Sugeng', 'Selamat'],
                      ['Dalu', 'Malam'],
                      ['Enjing', 'Pagi'],
                    ]),
                  ],
                },
                {
                  title: 'Angka 1–5',
                  exercises: [
                    multipleChoice('Apa arti "siji"?', ['Satu', 'Dua', 'Tiga', 'Empat'], 0),
                    matching([
                      ['Loro', 'Dua'],
                      ['Telu', 'Tiga'],
                      ['Papat', 'Empat'],
                      ['Lima', 'Lima'],
                    ]),
                    translation('Telu', ['Tiga', '3']),
                  ],
                },
              ],
            },
          ],
        },
        {
          title: 'Keluarga',
          chapters: [
            {
              title: 'Keluarga Inti',
              lessons: [
                {
                  title: 'Anggota Keluarga',
                  exercises: [
                    multipleChoice('Apa arti "simbah"?', ['Kakek atau nenek', 'Paman', 'Sepupu', 'Cucu'], 0),
                    translation('Adhiku', ['Adikku']),
                    matching([
                      ['Bapak', 'Ayah'],
                      ['Simbah', 'Kakek/nenek'],
                      ['Adhi', 'Adik'],
                    ]),
                  ],
                },
                {
                  title: 'Kakak dan Adik',
                  exercises: [
                    multipleChoice('Apa arti "mbakyu"?', ['Kakak perempuan', 'Adik laki-laki', 'Ibu', 'Bibi'], 0),
                    multipleChoice('Apa arti "kangmas"?', ['Adik perempuan', 'Kakak laki-laki', 'Kakek', 'Ayah'], 1),
                    wordOrder('Susun kalimat "Kakakku dua"', ['Mbakyuku', 'loro']),
                  ],
                },
              ],
            },
            {
              title: 'Keluarga Besar',
              lessons: [
                {
                  title: 'Di Rumah',
                  exercises: [
                    multipleChoice('Apa arti "omah"?', ['Sekolah', 'Pasar', 'Rumah', 'Sawah'], 2),
                    translation('Bapak ana ing omah', ['Ayah ada di rumah', 'Bapak ada di rumah']),
                  ],
                },
                {
                  title: 'Paman dan Bibi',
                  exercises: [
                    multipleChoice(
                      'Apa arti "pakdhe"?',
                      ['Paman (kakak orang tua)', 'Kakek', 'Sepupu', 'Tetangga'],
                      0,
                    ),
                    multipleChoice('Apa arti "bulik"?', ['Nenek', 'Bibi (adik orang tua)', 'Kakak', 'Ibu'], 1),
                    matching([
                      ['Pakdhe', 'Paman'],
                      ['Bulik', 'Bibi'],
                      ['Putu', 'Cucu'],
                    ]),
                  ],
                },
              ],
            },
          ],
        },
        {
          title: 'Pasar & Makanan',
          chapters: [
            {
              title: 'Makan dan Minum',
              lessons: [
                {
                  title: 'Makan & Minum',
                  exercises: [
                    multipleChoice('Apa arti "mangan"?', ['Makan', 'Minum', 'Tidur', 'Mandi'], 0),
                    matching([
                      ['Sega', 'Nasi'],
                      ['Banyu', 'Air'],
                      ['Ngombe', 'Minum'],
                    ]),
                    translation('Aku mangan sega', ['Aku makan nasi', 'Saya makan nasi']),
                  ],
                },
                {
                  title: 'Wedang Hangat',
                  exercises: [
                    multipleChoice('Apa arti "wedang"?', ['Sayur', 'Minuman hangat', 'Kue', 'Buah'], 1),
                    fillBlank('Aku ___ wedang jahe (minum)', ['ngombe']),
                  ],
                },
              ],
            },
            {
              title: 'Di Pasar',
              lessons: [
                {
                  title: 'Menawar Harga',
                  exercises: [
                    multipleChoice(
                      'Apa arti "Pira regane?"',
                      ['Di mana pasarnya?', 'Ini apa?', 'Berapa harganya?', 'Kapan buka?'],
                      2,
                    ),
                    matching([
                      ['Larang', 'Mahal'],
                      ['Murah', 'Murah'],
                      ['Dhuwit', 'Uang'],
                    ]),
                    translation('Iki larang banget', ['Ini mahal sekali']),
                  ],
                },
                {
                  title: 'Membeli Buah',
                  exercises: [
                    multipleChoice('Apa arti "tuku"?', ['Jual', 'Beli', 'Bawa', 'Cari'], 1),
                    wordOrder('Susun kalimat "Aku beli pisang"', ['Aku', 'tuku', 'gedhang']),
                  ],
                },
              ],
            },
          ],
        },
        {
          title: 'Waktu & Hari',
          chapters: [
            {
              title: 'Waktu',
              lessons: [
                {
                  title: 'Pagi, Siang, Malam',
                  exercises: [
                    matching([
                      ['Esuk', 'Pagi'],
                      ['Awan', 'Siang'],
                      ['Bengi', 'Malam'],
                    ]),
                    multipleChoice('Apa arti "sore"?', ['Sore', 'Pagi', 'Tengah malam', 'Subuh'], 0),
                  ],
                },
                {
                  title: 'Kemarin & Besok',
                  exercises: [
                    multipleChoice('Apa arti "sesuk"?', ['Kemarin', 'Besok', 'Hari ini', 'Lusa'], 1),
                    multipleChoice('Apa arti "wingi"?', ['Kemarin', 'Besok', 'Nanti', 'Minggu depan'], 0),
                    translation('Dina iki', ['Hari ini']),
                  ],
                },
                {
                  title: 'Jam Berapa?',
                  exercises: [
                    multipleChoice(
                      'Apa arti "Jam pira?"',
                      ['Hari apa?', 'Berapa harganya?', 'Jam berapa?', 'Ke mana?'],
                      2,
                    ),
                    fillBlank('Saiki jam ___ (lima)', ['lima']),
                  ],
                },
              ],
            },
          ],
        },
      ],
    },
    {
      code: 'sun',
      units: [
        {
          title: 'Wawanohan',
          chapters: [
            {
              title: 'Salam',
              lessons: [
                {
                  title: 'Salam Sunda',
                  exercises: [
                    multipleChoice(
                      'Apa arti "wilujeng enjing"?',
                      ['Selamat pagi', 'Selamat malam', 'Terima kasih', 'Sampai jumpa'],
                      0,
                    ),
                    translation('Hatur nuhun', ['Terima kasih']),
                  ],
                },
                {
                  title: 'Ngenalkeun Diri',
                  exercises: [
                    multipleChoice('Apa arti "nami abdi"?', ['Rumah saya', 'Nama saya', 'Teman saya', 'Ibu saya'], 1),
                    translation('Kumaha damang?', ['Apa kabar?', 'Apa kabar']),
                  ],
                },
                {
                  title: 'Kabar Sae',
                  exercises: [
                    multipleChoice('Apa arti "sae"?', ['Sakit', 'Lapar', 'Baik', 'Lelah'], 2),
                    fillBlank('Abdi ___ (baik)', ['sae']),
                  ],
                },
              ],
            },
          ],
        },
        {
          title: 'Kulawarga',
          chapters: [
            {
              title: 'Kulawarga',
              lessons: [
                {
                  title: 'Bapa jeung Ibu',
                  exercises: [
                    matching([
                      ['Bapa', 'Ayah'],
                      ['Indung', 'Ibu'],
                      ['Budak', 'Anak'],
                    ]),
                  ],
                },
                {
                  title: 'Lanceuk jeung Adi',
                  exercises: [
                    multipleChoice('Apa arti "lanceuk"?', ['Kakak', 'Adik', 'Paman', 'Nenek'], 0),
                    matching([
                      ['Aki', 'Kakek'],
                      ['Nini', 'Nenek'],
                      ['Adi', 'Adik'],
                    ]),
                  ],
                },
              ],
            },
          ],
        },
      ],
    },
    {
      code: 'ban',
      units: [
        {
          title: 'Salam Bali',
          chapters: [
            {
              title: 'Salam',
              lessons: [
                {
                  title: 'Om Swastyastu',
                  exercises: [
                    multipleChoice(
                      '"Om Swastyastu" dipakai untuk…',
                      ['Memberi salam', 'Berterima kasih', 'Minta maaf', 'Berpamitan'],
                      0,
                    ),
                    translation('Suksma', ['Terima kasih']),
                  ],
                },
                {
                  title: 'Kenken Kabare?',
                  exercises: [
                    multipleChoice(
                      'Apa arti "Kenken kabare?"',
                      ['Siapa namamu?', 'Apa kabar?', 'Mau ke mana?', 'Sudah makan?'],
                      1,
                    ),
                    fillBlank('Tiang ___ (baik)', ['becik']),
                  ],
                },
                {
                  title: 'Keluarga Bali',
                  exercises: [
                    matching([
                      ['Meme', 'Ibu'],
                      ['Bapa', 'Ayah'],
                      ['Pianak', 'Anak'],
                    ]),
                  ],
                },
              ],
            },
          ],
        },
      ],
    },
    {
      code: 'min',
      units: [
        {
          title: 'Salam Minang',
          chapters: [
            {
              title: 'Salam',
              lessons: [
                {
                  title: 'Apo Kaba?',
                  exercises: [
                    multipleChoice(
                      'Apa arti "Apo kaba?"',
                      ['Apa kabar?', 'Mau ke mana?', 'Siapa namamu?', 'Berapa harganya?'],
                      0,
                    ),
                    translation('Tarimo kasih', ['Terima kasih']),
                  ],
                },
                {
                  title: 'Namo Ambo',
                  exercises: [
                    multipleChoice(
                      'Apa arti "namo ambo"?',
                      ['Rumah saya', 'Nama saya', 'Kampung saya', 'Ibu saya'],
                      1,
                    ),
                    wordOrder('Susun kalimat "Nama saya Rina"', ['Namo', 'ambo', 'Rina']),
                  ],
                },
                {
                  title: 'Amak jo Apak',
                  exercises: [
                    matching([
                      ['Amak', 'Ibu'],
                      ['Apak', 'Ayah'],
                      ['Uda', 'Kakak laki-laki'],
                      ['Uni', 'Kakak perempuan'],
                    ]),
                  ],
                },
              ],
            },
          ],
        },
      ],
    },
  ];

  const languages = await prisma.language.findMany({
    where: { code: { in: courses.map((course) => course.code) } },
    select: { id: true, code: true },
  });
  const languageIdByCode = new Map(languages.map((language) => [language.code, language.id]));

  for (const course of courses) {
    const languageId = languageIdByCode.get(course.code);
    if (!languageId) {
      throw new Error(`Language '${course.code}' not found`);
    }

    for (const [unitIndex, unitData] of course.units.entries()) {
      const unit = await prisma.unit.upsert({
        where: { languageId_order: { languageId, order: unitIndex + 1 } },
        update: { title: unitData.title },
        create: { languageId, order: unitIndex + 1, title: unitData.title },
      });

      for (const [chapterIndex, chapterData] of unitData.chapters.entries()) {
        const chapter = await prisma.chapter.upsert({
          where: { unitId_order: { unitId: unit.id, order: chapterIndex + 1 } },
          update: { title: chapterData.title },
          create: { unitId: unit.id, order: chapterIndex + 1, title: chapterData.title },
        });

        for (const [lessonIndex, lessonData] of chapterData.lessons.entries()) {
          const lesson = await prisma.lesson.upsert({
            where: { chapterId_order: { chapterId: chapter.id, order: lessonIndex + 1 } },
            update: { title: lessonData.title },
            create: { chapterId: chapter.id, order: lessonIndex + 1, title: lessonData.title },
          });

          for (const [exerciseIndex, exerciseData] of lessonData.exercises.entries()) {
            await prisma.exercise.upsert({
              where: { lessonId_order: { lessonId: lesson.id, order: exerciseIndex + 1 } },
              update: exerciseData,
              create: { lessonId: lesson.id, order: exerciseIndex + 1, ...exerciseData },
            });
          }
        }
      }
    }
  }
}

async function seedStories() {
  const stories = [
    {
      id: '8c17f03a-9241-4e8d-a6d4-000000000001',
      slug: 'malin-kundang',
      languageCode: 'min',
      title: 'Malin Kundang',
      description: 'Anak nelayan miskin yang merantau dan menjadi kaya, tetapi malu mengakui ibunya sendiri.',
      pages: [
        'Di sabuah kampuang di tapi pantai, iduik surang induak jo anaknyo nan banamo Malin Kundang. Malin anak nan rajin, tapi iduiknyo sangaik miskin.',
        'Malin pamit ka induaknyo untuak marantau. Inyo naiak kapa gadang ka nagari urang. Induaknyo manangih di tapi pantai.',
        'Bataun-taun kudian, Malin pulang jadi saudagar kayo. Induaknyo malompek suko. Tapi Malin malu: "Ambo indak punyo induak bansaik!"',
        'Induaknyo badoa jo hati nan sakik. Langik mandung, patia manyambar. Kapa Malin karam, dan Malin barubah manjadi batu.',
      ],
    },
    {
      id: '8c17f03a-9241-4e8d-a6d4-000000000002',
      slug: 'timun-mas',
      languageCode: 'jav',
      title: 'Timun Mas',
      description: 'Gadis pemberani yang lolos dari raksasa dengan empat bungkusan ajaib.',
      pages: [
        'Biyen ana randha jenenge Mbok Srini. Dheweke kepengin banget duwe anak. Sawijining dina, buta ijo menehi wiji timun.',
        'Saka timun emas metu bayi wadon sing ayu. Mbok Srini menehi jeneng Timun Mas. Nanging buta ijo arep njupuk bocah kuwi.',
        'Timun Mas mlayu menyang alas. Dheweke nyebar wiji timun, banjur dadi kebon timun. Buta ijo mangan timun nganti wareg.',
        'Timun Mas nyebar uyah, banjur dadi segara. Buta ijo klelep lan ora bisa ngoyak maneh. Timun Mas bali kanthi slamet.',
      ],
    },
    {
      id: '8c17f03a-9241-4e8d-a6d4-000000000003',
      slug: 'sangkuriang',
      languageCode: 'sun',
      title: 'Sangkuriang',
      description: 'Asal-usul Gunung Tangkuban Perahu dari tanah Pasundan.',
      pages: [
        'Baheula, aya putri geulis ngaranna Dayang Sumbi. Anjeunna gaduh putra ngaranna Sangkuriang.',
        'Sangkuriang indit ti imah. Mangtaun-taun saterusna, manehna balik deui sarta hayang ngawin Dayang Sumbi.',
        'Dayang Sumbi menta parahu dina sapeuting. Parahu teu anggeus, Sangkuriang ambek, tuluy najong parahu nepi ka jadi gunung.',
      ],
    },
    {
      id: '8c17f03a-9241-4e8d-a6d4-000000000004',
      slug: 'roro-jonggrang',
      languageCode: 'jav',
      title: 'Roro Jonggrang',
      description: 'Seribu candi dalam semalam dan putri yang menjadi arca di Prambanan.',
      pages: [
        'Bandung Bondowoso kepengin ngrabi Roro Jonggrang, putri ayu saka Prambanan.',
        'Roro Jonggrang njaluk sewu candhi digawe ing sawengi. Bandung Bondowoso njaluk tulung para jin.',
        'Roro Jonggrang nggugah wong-wong supaya numbuk pari, kaya-kaya wis esuk. Candhi kurang siji, lan Roro Jonggrang dadi reca.',
      ],
    },
    {
      id: '8c17f03a-9241-4e8d-a6d4-000000000005',
      slug: 'i-siap-selem',
      languageCode: 'ban',
      title: 'I Siap Selem',
      description: 'Induk ayam hitam yang cerdik menyelamatkan anak-anaknya dari kucing jahat.',
      pages: [
        'Kacerita ada siap selem madan Men Siap Selem. Ia ngelah pianak pepitu.',
        'Men Siap Selem ajak pianakne kaundang ka umah Meng Kuuk, meong ane jahat.',
        'Men Siap Selem dueg. Ia ngajak pianakne makeber ngejohin Meng Kuuk.',
      ],
    },
    {
      id: '8c17f03a-9241-4e8d-a6d4-000000000006',
      slug: 'keong-mas',
      languageCode: 'jav',
      title: 'Keong Mas',
      description: 'Putri yang dikutuk menjadi keong emas dan ditemukan seorang nenek baik hati.',
      pages: [
        'Ana putri ayu jenenge Candra Kirana. Ana penyihir sing drengki, banjur ngowahi putri dadi keong emas.',
        'Keong emas kuwi kegawa banyu kali. Mbok Dadapan nemokake keong kuwi nalika golek iwak.',
        'Saben Mbok Dadapan lunga, omahe dadi resik lan ana panganan enak. Jebul putri metu saka keong.',
        'Raden Inu Kertapati teka nggoleki putri. Kutukan ilang, lan kabeh urip seneng bebarengan.',
      ],
    },
    {
      id: '8c17f03a-9241-4e8d-a6d4-000000000007',
      slug: 'lutung-kasarung',
      languageCode: 'sun',
      title: 'Lutung Kasarung',
      description: 'Pangeran berwujud lutung yang setia membantu Purbasari merebut haknya.',
      pages: [
        'Baheula aya dua putri raja, Purbararang jeung Purbasari. Purbasari bageur, tapi diusir ka leuweung.',
        'Di leuweung, Purbasari papanggih jeung lutung nu bisa ngomong. Lutung teh ngajaga Purbasari.',
        'Lutung Kasarung tetela pangeran. Purbasari meunang deui hakna, sarta hirup bagja.',
      ],
    },
  ];

  const languages = await prisma.language.findMany({
    where: { code: { in: stories.map((story) => story.languageCode) } },
    select: { id: true, code: true },
  });
  const languageIdByCode = new Map(languages.map((language) => [language.code, language.id]));

  for (const storyData of stories) {
    const languageId = languageIdByCode.get(storyData.languageCode);
    if (!languageId) {
      throw new Error(`Language '${storyData.languageCode}' not found`);
    }

    const coverImageUrl = `https://picsum.photos/seed/nusaka-${storyData.slug}-cover/600/800`;

    const story = await prisma.story.upsert({
      where: { id: storyData.id },
      update: {
        languageId,
        title: storyData.title,
        description: storyData.description,
        coverImageUrl,
      },
      create: {
        id: storyData.id,
        languageId,
        title: storyData.title,
        description: storyData.description,
        coverImageUrl,
      },
    });

    for (const [index, content] of storyData.pages.entries()) {
      const order = index + 1;
      const imageUrl = `https://picsum.photos/seed/nusaka-${storyData.slug}-p${order}/800/600`;

      await prisma.storyPage.upsert({
        where: {
          storyId_order: {
            storyId: story.id,
            order,
          },
        },
        update: { content, imageUrl },
        create: {
          storyId: story.id,
          order,
          content,
          imageUrl,
        },
      });
    }
  }
}

async function seedShopItems() {
  const items = [
    {
      code: 'ENERGY_5',
      type: 'ENERGY' as const,
      name: '5 Energi',
      description: 'Tambah 5 energi untuk lanjut belajar',
      amount: 5,
      price: 10,
      sortOrder: 1,
    },
    {
      code: 'ENERGY_15',
      type: 'ENERGY' as const,
      name: '15 Energi',
      description: 'Paket hemat untuk sesi belajar lebih lama',
      amount: 15,
      price: 25,
      sortOrder: 2,
    },
    {
      code: 'ENERGY_30',
      type: 'ENERGY' as const,
      name: '30 Energi',
      description: 'Paket penuh untuk maraton belajar',
      amount: 30,
      price: 45,
      sortOrder: 3,
    },
    {
      code: 'STREAK_FREEZE_1',
      type: 'STREAK_FREEZE' as const,
      name: '1 Pembeku Beruntun',
      description: 'Lindungi beruntunmu selama 1 hari libur',
      amount: 1,
      price: 20,
      sortOrder: 1,
    },
    {
      code: 'STREAK_FREEZE_3',
      type: 'STREAK_FREEZE' as const,
      name: '3 Pembeku Beruntun',
      description: 'Lindungi beruntunmu hingga 3 hari libur',
      amount: 3,
      price: 50,
      sortOrder: 2,
    },
    {
      code: 'STREAK_FREEZE_7',
      type: 'STREAK_FREEZE' as const,
      name: '7 Pembeku Beruntun',
      description: 'Perlindungan beruntun selama seminggu',
      amount: 7,
      price: 100,
      sortOrder: 3,
    },
  ];

  for (const item of items) {
    await prisma.shopItem.upsert({
      where: { code: item.code },
      update: item,
      create: item,
    });
  }
}

async function seedQuests() {
  const quests = [
    {
      code: 'DAILY_LESSONS_1',
      name: 'Selesaikan 1 pelajaran',
      period: 'DAILY' as const,
      metric: 'LESSONS_COMPLETED' as const,
      target: 1,
      rewardXp: 10,
      rewardGems: 5,
      rewardEnergy: 0,
      sortOrder: 1,
    },
    {
      code: 'DAILY_LESSONS_2',
      name: 'Selesaikan 2 pelajaran',
      period: 'DAILY' as const,
      metric: 'LESSONS_COMPLETED' as const,
      target: 2,
      rewardXp: 15,
      rewardGems: 5,
      rewardEnergy: 0,
      sortOrder: 2,
    },
    {
      code: 'DAILY_LESSONS_3',
      name: 'Selesaikan 3 pelajaran',
      period: 'DAILY' as const,
      metric: 'LESSONS_COMPLETED' as const,
      target: 3,
      rewardXp: 20,
      rewardGems: 10,
      rewardEnergy: 0,
      sortOrder: 3,
    },
    {
      code: 'DAILY_PERFECT_1',
      name: 'Selesaikan 1 pelajaran sempurna',
      period: 'DAILY' as const,
      metric: 'PERFECT_LESSONS_COMPLETED' as const,
      target: 1,
      rewardXp: 15,
      rewardGems: 5,
      rewardEnergy: 0,
      sortOrder: 4,
    },
    {
      code: 'DAILY_PERFECT_2',
      name: 'Selesaikan 2 pelajaran sempurna',
      period: 'DAILY' as const,
      metric: 'PERFECT_LESSONS_COMPLETED' as const,
      target: 2,
      rewardXp: 25,
      rewardGems: 10,
      rewardEnergy: 0,
      sortOrder: 5,
    },
    {
      code: 'DAILY_STORIES_1',
      name: 'Baca 1 cerita hingga selesai',
      period: 'DAILY' as const,
      metric: 'STORIES_COMPLETED' as const,
      target: 1,
      rewardXp: 10,
      rewardGems: 5,
      rewardEnergy: 0,
      sortOrder: 6,
    },
    {
      code: 'DAILY_XP_20',
      name: 'Kumpulkan 20 XP',
      period: 'DAILY' as const,
      metric: 'XP_EARNED' as const,
      target: 20,
      rewardXp: 10,
      rewardGems: 5,
      rewardEnergy: 0,
      sortOrder: 7,
    },
    {
      code: 'DAILY_XP_50',
      name: 'Kumpulkan 50 XP',
      period: 'DAILY' as const,
      metric: 'XP_EARNED' as const,
      target: 50,
      rewardXp: 20,
      rewardGems: 10,
      rewardEnergy: 1,
      sortOrder: 8,
    },
    {
      code: 'WEEKLY_LESSONS_5',
      name: 'Selesaikan 5 pelajaran',
      period: 'WEEKLY' as const,
      metric: 'LESSONS_COMPLETED' as const,
      target: 5,
      rewardXp: 30,
      rewardGems: 15,
      rewardEnergy: 0,
      sortOrder: 1,
    },
    {
      code: 'WEEKLY_LESSONS_10',
      name: 'Selesaikan 10 pelajaran',
      period: 'WEEKLY' as const,
      metric: 'LESSONS_COMPLETED' as const,
      target: 10,
      rewardXp: 50,
      rewardGems: 25,
      rewardEnergy: 2,
      sortOrder: 2,
    },
    {
      code: 'WEEKLY_PERFECT_3',
      name: 'Selesaikan 3 pelajaran sempurna',
      period: 'WEEKLY' as const,
      metric: 'PERFECT_LESSONS_COMPLETED' as const,
      target: 3,
      rewardXp: 40,
      rewardGems: 20,
      rewardEnergy: 0,
      sortOrder: 3,
    },
    {
      code: 'WEEKLY_PERFECT_5',
      name: 'Selesaikan 5 pelajaran sempurna',
      period: 'WEEKLY' as const,
      metric: 'PERFECT_LESSONS_COMPLETED' as const,
      target: 5,
      rewardXp: 60,
      rewardGems: 30,
      rewardEnergy: 2,
      sortOrder: 4,
    },
    {
      code: 'WEEKLY_STORIES_2',
      name: 'Baca 2 cerita hingga selesai',
      period: 'WEEKLY' as const,
      metric: 'STORIES_COMPLETED' as const,
      target: 2,
      rewardXp: 30,
      rewardGems: 15,
      rewardEnergy: 0,
      sortOrder: 5,
    },
    {
      code: 'WEEKLY_STORIES_4',
      name: 'Baca 4 cerita hingga selesai',
      period: 'WEEKLY' as const,
      metric: 'STORIES_COMPLETED' as const,
      target: 4,
      rewardXp: 50,
      rewardGems: 25,
      rewardEnergy: 1,
      sortOrder: 6,
    },
    {
      code: 'WEEKLY_XP_100',
      name: 'Kumpulkan 100 XP',
      period: 'WEEKLY' as const,
      metric: 'XP_EARNED' as const,
      target: 100,
      rewardXp: 35,
      rewardGems: 15,
      rewardEnergy: 0,
      sortOrder: 7,
    },
    {
      code: 'WEEKLY_XP_250',
      name: 'Kumpulkan 250 XP',
      period: 'WEEKLY' as const,
      metric: 'XP_EARNED' as const,
      target: 250,
      rewardXp: 60,
      rewardGems: 30,
      rewardEnergy: 2,
      sortOrder: 8,
    },
  ];

  for (const quest of quests) {
    await prisma.quest.upsert({
      where: { code: quest.code },
      update: quest,
      create: quest,
    });
  }
}

async function main() {
  try {
    await seedAchievements();
    await seedLanguages();
    await seedLessons();
    await seedStories();
    await seedShopItems();
    await seedQuests();
  } finally {
    await prisma.$disconnect();
  }
}

await main();
