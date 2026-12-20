package com.example.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

sealed interface JsonParseResult {
    data class Valid(val quiz: QuizDocument, val formattedJson: String) : JsonParseResult
    data class Invalid(val errorTitle: String, val errorDetail: String, val hint: String) : JsonParseResult
}

object JsonQuizParser {

    const val GEMINI_PROMPT_TEMPLATE: String = """Bana Bilgi Arenası uyumlu, aşağıdaki JSON şemasına birebir uyan 8 soruluk bir test hazırla.
Konu: [BURAYA KONU YAZ]
Zorluk: orta (kolay / orta / zor)

Kurallar:
- Sadece geçerli JSON çıktısı ver.
- Her sorunun tam olarak 4 seçeneği olsun.
- correctIndex 0 ile 3 arasında (0=A, 1=B, 2=C, 3=D) tamsayı olsun.
- explanation alanında doğru cevabın kısa ve öğretici açıklamasını yaz.

Şema:
{
  "title": "Test Başlığı",
  "category": "Kategori",
  "difficulty": "orta",
  "timePerQuestion": 20,
  "questions": [
    {
      "id": 1,
      "question": "Soru metni?",
      "options": ["A şıkkı", "B şıkkı", "C şıkkı", "D şıkkı"],
      "correctIndex": 0,
      "explanation": "Kısa açıklama.",
      "difficulty": "orta"
    }
  ]
}"""

    /**
     * Parses structured JSON strictly (used directly for Gemini responseSchema output).
     */
    fun parseStrict(rawJson: String): JsonParseResult {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return JsonParseResult.Invalid(
                errorTitle = "JSON boş",
                errorDetail = "Giriş alanında hiç veri bulunamadı.",
                hint = "Bir Gemini testi oluşturun veya şablondan JSON yapıştırın."
            )
        }
        return parseObject(trimmed)
    }

    /**
     * Parses user-pasted JSON from external chat tools. Gently trims surrounding
     * markdown code fences only if the user pasted a copied chat block.
     */
    fun parseUserInput(rawInput: String): JsonParseResult {
        var cleaned = rawInput.trim()
        if (cleaned.startsWith("```")) {
            val firstNewline = cleaned.indexOf('\n')
            if (firstNewline != -1) {
                cleaned = cleaned.substring(firstNewline + 1)
            }
            if (cleaned.endsWith("```")) {
                cleaned = cleaned.substring(0, cleaned.length - 3)
            }
            cleaned = cleaned.trim()
        }
        return parseStrict(cleaned)
    }

    private fun parseObject(jsonText: String): JsonParseResult {
        return try {
            val root = JSONObject(jsonText)
            val title = root.optString("title", "").trim().ifEmpty { "İsimsiz JSON Testi" }.take(120)
            val category = root.optString("category", "Genel").trim().ifEmpty { "Genel" }.take(60)
            val difficultyRaw = root.optString("difficulty", "orta").trim().lowercase()
            val difficulty = when (difficultyRaw) {
                "kolay", "orta", "zor" -> difficultyRaw
                "easy" -> "kolay"
                "hard" -> "zor"
                else -> "orta"
            }
            val timePerQuestion = root.optInt("timePerQuestion", 20).coerceIn(5, 120)

            if (!root.has("questions")) {
                return JsonParseResult.Invalid(
                    errorTitle = "\"questions\" alanı eksik",
                    errorDetail = "Kök JSON nesnesinde mutlaka bir \"questions\" dizisi bulunmalıdır.",
                    hint = "Örnek: { \"title\": \"Test\", \"questions\": [ ... ] }"
                )
            }

            val questionsArray = root.optJSONArray("questions")
                ?: return JsonParseResult.Invalid(
                    errorTitle = "\"questions\" bir dizi değil",
                    errorDetail = "\"questions\" değeri köşeli parantez [ ... ] ile başlayan bir liste olmalıdır.",
                    hint = "Dizi sözdizimini kontrol edin."
                )

            if (questionsArray.length() == 0) {
                return JsonParseResult.Invalid(
                    errorTitle = "Soru listesi boş",
                    errorDetail = "\"questions\" dizisinde en az 1 soru bulunmalıdır.",
                    hint = "Örnek şablondan bir soru bloğu ekleyin."
                )
            }

            val parsedQuestions = mutableListOf<QuizQuestion>()
            for (i in 0 until questionsArray.length().coerceAtMost(200)) {
                val item = questionsArray.optJSONObject(i)
                    ?: return JsonParseResult.Invalid(
                        errorTitle = "${i + 1}. soru hatalı",
                        errorDetail = "Her soru öğesi { ... } şeklinde bir JSON nesnesi olmalıdır.",
                        hint = "${i + 1}. öğenin yapısını kontrol edin."
                    )

                val qText = item.optString("question", "").trim()
                if (qText.isEmpty()) {
                    return JsonParseResult.Invalid(
                        errorTitle = "${i + 1}. soruda metin eksik",
                        errorDetail = "\"question\" alanı boş bırakılamaz.",
                        hint = "Her soru için anlaşılır bir \"question\" metni ekleyin."
                    )
                }

                val optsArray = item.optJSONArray("options")
                    ?: return JsonParseResult.Invalid(
                        errorTitle = "${i + 1}. soruda \"options\" eksik",
                        errorDetail = "Her soru için \"options\" listesi gereklidir.",
                        hint = "Örnek: \"options\": [\"A\", \"B\", \"C\", \"D\"]"
                    )

                val options = (0 until optsArray.length()).map { idx ->
                    optsArray.optString(idx, "").trim()
                }.filter { it.isNotEmpty() }

                if (options.size < 2) {
                    return JsonParseResult.Invalid(
                        errorTitle = "${i + 1}. soruda yetersiz şık",
                        errorDetail = "En az 2 dolu seçenek gereklidir (önerilen: 4 seçenek).",
                        hint = "${i + 1}. sorunun \"options\" dizisine şıkları ekleyin."
                    )
                }

                val correctIndex = if (item.has("correctIndex") && !item.isNull("correctIndex")) {
                    item.optInt("correctIndex", -1)
                } else {
                    item.optInt("answerIndex", -1)
                }

                if (correctIndex !in options.indices) {
                    return JsonParseResult.Invalid(
                        errorTitle = "${i + 1}. soruda geçersiz \"correctIndex\"",
                        errorDetail = "\"correctIndex\" değeri 0 ile ${options.lastIndex} arasında olmalıdır (bulunan: $correctIndex).",
                        hint = "İlk şık 0, ikinci şık 1, üçüncü şık 2, dördüncü şık 3 olarak numaralanır."
                    )
                }

                val explanation = item.optString("explanation", "Doğru cevap: ${options[correctIndex]}")
                    .trim()
                    .ifEmpty { "Doğru cevap: ${options[correctIndex]}" }
                val qDiff = when (item.optString("difficulty", difficulty).lowercase()) {
                    "kolay", "orta", "zor" -> item.optString("difficulty", difficulty).lowercase()
                    else -> difficulty
                }

                val qTopic = item.optString("topic", category).trim().ifEmpty { category }

                parsedQuestions.add(
                    QuizQuestion(
                        id = item.optInt("id", i + 1),
                        question = qText,
                        options = options.take(6),
                        correctIndex = correctIndex,
                        explanation = explanation,
                        difficulty = qDiff,
                        topic = qTopic,
                    )
                )
            }

            val document = QuizDocument(
                title = title,
                category = category,
                difficulty = difficulty,
                timePerQuestion = timePerQuestion,
                questions = parsedQuestions,
            )
            JsonParseResult.Valid(document, toPrettyJson(document))
        } catch (e: JSONException) {
            JsonParseResult.Invalid(
                errorTitle = "JSON sözdizimi hatası",
                errorDetail = e.localizedMessage ?: "Bilinmeyen sözdizimi hatası.",
                hint = "Eksik virgül, tırnak işareti (\") veya kapanmamış süslü parantez (}) olup olmadığını kontrol edin."
            )
        }
    }

    fun toPrettyJson(doc: QuizDocument): String {
        val root = JSONObject().apply {
            put("title", doc.title)
            put("category", doc.category)
            put("difficulty", doc.difficulty)
            put("timePerQuestion", doc.timePerQuestion)
            put("questions", JSONArray().apply {
                doc.questions.forEachIndexed { index, q ->
                    put(
                        JSONObject().apply {
                            put("id", index + 1)
                            put("question", q.question)
                            put("options", JSONArray(q.options))
                            put("correctIndex", q.correctIndex)
                            put("explanation", q.explanation)
                            put("difficulty", q.difficulty)
                            if (q.topic.isNotBlank()) put("topic", q.topic)
                        }
                    )
                }
            })
        }
        return root.toString(2)
    }

    val buggySandboxJson: String = """{
  "title": "Hata Ayıklama Testi",
  "category": "JSON Lab",
  "difficulty": "kolay",
  "timePerQuestion": 15,
  "questions": [
    {
      "id": 1,
      "question": "JSON'da ilk seçeneğin indeksi kaçtır?",
      "options": ["0", "1", "2", "3"],
      "correctIndex": 5,
      "explanation": "İndeksler 0'dan başlar, 5 aralık dışındadır!"
    }
  ]
}"""

    val builtInQuizzes: List<QuizDocument> = listOf(
        QuizDocument(
            title = "Bilim & Teknoloji Şampiyonası",
            category = "Bilim",
            difficulty = "orta",
            timePerQuestion = 20,
            questions = listOf(
                QuizQuestion(
                    id = 1,
                    question = "JSON biçiminde anahtar (key) isimleri hangi karakterle çevrilmelidir?",
                    options = listOf("Çift tırnak (\" \")", "Tek tırnak (' ')", "Köşeli parantez ([ ])", "Tırnaksız yazılır"),
                    correctIndex = 0,
                    explanation = "JSON standardına (RFC 8259) göre tüm anahtar isimleri mutlaka çift tırnak içinde olmalıdır.",
                    difficulty = "kolay",
                    topic = "JSON Sözdizimi",
                ),
                QuizQuestion(
                    id = 2,
                    question = "Güneş Sistemi'nde en fazla uyduya sahip olduğu bilinen gezegen hangisidir?",
                    options = listOf("Mars", "Satürn", "Venüs", "Merkür"),
                    correctIndex = 1,
                    explanation = "Yapılan güncel keşiflerle birlikte Satürn, 140'ın üzerindeki uydusuyla lider konumdadır.",
                    difficulty = "orta",
                    topic = "Astronomi & Gezegenler",
                ),
                QuizQuestion(
                    id = 3,
                    question = "İnsan vücudunda kanı pompalayan kaslı organ hangisidir?",
                    options = listOf("Akciğer", "Karaciğer", "Kalp", "Böbrek"),
                    correctIndex = 2,
                    explanation = "Kalp, dakikada ortalama 60-100 kez atarak vücuttaki tüm dokulara oksijenli kan taşır.",
                    difficulty = "kolay",
                    topic = "İnsan Biyolojisi",
                ),
                QuizQuestion(
                    id = 4,
                    question = "HTTP protokolünde '404' durum kodu ne anlama gelir?",
                    options = listOf("Başarılı istek", "Yetkisiz erişim", "Kaynak bulunamadı", "Sunucu bakımda"),
                    correctIndex = 2,
                    explanation = "404 Not Found kodu, istenen sayfa veya kaynağın sunucuda bulunamadığını belirtir.",
                    difficulty = "kolay",
                    topic = "Web & HTTP",
                ),
                QuizQuestion(
                    id = 5,
                    question = "Bir yıldızın süpernova patlaması sonrası çok yoğunlaşmasıyla hangi gök cismi oluşabilir?",
                    options = listOf("Kuyruklu yıldız", "Nötron yıldızı", "Asteroit", "Cüce gezegen"),
                    correctIndex = 1,
                    explanation = "Büyük kütleli yıldızların çekirdeği çökerek nötron yıldızı veya kara delik oluşturabilir.",
                    difficulty = "zor",
                    topic = "Astronomi & Gezegenler",
                ),
                QuizQuestion(
                    id = 6,
                    question = "Python'da bir JSON metnini sözlüğe (dict) çevirmek için hangi fonksiyon kullanılır?",
                    options = listOf("json.loads()", "json.dumps()", "json.export()", "json.text()"),
                    correctIndex = 0,
                    explanation = "json.loads() ('load string') metin biçimindeki JSON verisini Python nesnesine dönüştürür.",
                    difficulty = "orta",
                    topic = "Python & JSON",
                ),
            ),
        ),
        QuizDocument(
            title = "Tarih & Genel Kültür Arenası",
            category = "Genel Kültür",
            difficulty = "kolay",
            timePerQuestion = 18,
            questions = listOf(
                QuizQuestion(
                    id = 1,
                    question = "Türkiye Cumhuriyeti hangi yılda ilan edilmiştir?",
                    options = listOf("1919", "1920", "1923", "1924"),
                    correctIndex = 2,
                    explanation = "Cumhuriyet, 29 Ekim 1923 tarihinde TBMM tarafından ilan edilmiştir.",
                    difficulty = "kolay",
                    topic = "Cumhuriyet Tarihi",
                ),
                QuizQuestion(
                    id = 2,
                    question = "Dünyanın en yüksek dağı olan Everest hangi sıradağlardadır?",
                    options = listOf("Alpler", "And Dağları", "Himalayalar", "Toroslar"),
                    correctIndex = 2,
                    explanation = "Everest (8.848 m), Asya kıtasındaki Himalaya Sıradağları'nda yer alır.",
                    difficulty = "kolay",
                    topic = "Dünya Coğrafyası",
                ),
                QuizQuestion(
                    id = 3,
                    question = "Yüzölçümü bakımından Türkiye'nin en büyük gölü hangisidir?",
                    options = listOf("Tuz Gölü", "Van Gölü", "Beyşehir Gölü", "Eğirdir Gölü"),
                    correctIndex = 1,
                    explanation = "Van Gölü, yaklaşık 3.713 km² yüzölçümüyle Türkiye'nin en büyük gölüdür.",
                    difficulty = "kolay",
                    topic = "Türkiye Coğrafyası",
                ),
                QuizQuestion(
                    id = 4,
                    question = "Leonardo da Vinci'nin ünlü 'Mona Lisa' tablosu hangi müzede sergilenmektedir?",
                    options = listOf("British Museum", "Louvre Müzesi", "Prado Müzesi", "Uffizi Galerisi"),
                    correctIndex = 1,
                    explanation = "Mona Lisa, Fransa'nın başkenti Paris'teki Louvre Müzesi'nde sergilenir.",
                    difficulty = "orta",
                    topic = "Sanat Tarihi",
                ),
                QuizQuestion(
                    id = 5,
                    question = "Işığın boşluktaki hızı saniyede yaklaşık kaç kilometredir?",
                    options = listOf("30.000 km", "150.000 km", "300.000 km", "1.000.000 km"),
                    correctIndex = 2,
                    explanation = "Işık boşlukta saniyede yaklaşık 299.792 kilometre (≈300.000 km) yol alır.",
                    difficulty = "orta",
                    topic = "Temel Fizik",
                ),
            ),
        ),
        QuizDocument(
            title = "Yapay Zeka & Kodlama Maratonu",
            category = "Yazılım",
            difficulty = "zor",
            timePerQuestion = 22,
            questions = listOf(
                QuizQuestion(
                    id = 1,
                    question = "Büyük dil modellerinden (LLM) deterministik JSON çıktısı almak için en güvenilir yöntem hangisidir?",
                    options = listOf("Yalnızca büyük harf yazmak", "Yapılandırılmış şema (responseSchema) kullanmak", "Sadece soru işareti eklemek", "Metni ters çevirmek"),
                    correctIndex = 1,
                    explanation = "responseMimeType='application/json' ve responseSchema tanımlamak modelin tam istenen alanlarla geçerli JSON döndürmesini garanti eder.",
                    difficulty = "orta",
                    topic = "Yapay Zeka & LLM",
                ),
                QuizQuestion(
                    id = 2,
                    question = "İkili arama (Binary Search) algoritmasının en kötü durum zaman karmaşıklığı nedir?",
                    options = listOf("O(1)", "O(log n)", "O(n)", "O(n²)"),
                    correctIndex = 1,
                    explanation = "Sıralı dizide her adımda arama alanı yarıya bölündüğü için karmaşıklık O(log n)'dir.",
                    difficulty = "orta",
                    topic = "Algoritmalar",
                ),
                QuizQuestion(
                    id = 3,
                    question = "JSON veri tipinde aşağıdakilerden hangisi GEÇERLİ değildir?",
                    options = listOf("string", "boolean", "array", "undefined"),
                    correctIndex = 3,
                    explanation = "JSON yalnızca string, number, object, array, boolean ve null değerlerini destekler; undefined geçersizdir.",
                    difficulty = "orta",
                    topic = "JSON Sözdizimi",
                ),
                QuizQuestion(
                    id = 4,
                    question = "Git'te son commit'i bozmadan yeni bir dal (branch) oluşturup geçiş yapmak için hangi komut kullanılır?",
                    options = listOf("git switch -c yeni-dal", "git push --force", "git rm -r", "git clone --new"),
                    correctIndex = 0,
                    explanation = "git switch -c (veya git checkout -b) yeni dal oluşturup hemen o dala geçer.",
                    difficulty = "orta",
                    topic = "Git & Sürüm Kontrolü",
                ),
                QuizQuestion(
                    id = 5,
                    question = "Bir REST API'de mevcut bir kaynağın sadece belirli alanlarını güncellemek için hangi HTTP metodu uygundur?",
                    options = listOf("GET", "PATCH", "DELETE", "HEAD"),
                    correctIndex = 1,
                    explanation = "PATCH kısmi güncelleme için kullanılırken PUT genellikle tüm kaynağı değiştirmek için tercih edilir.",
                    difficulty = "zor",
                    topic = "REST & HTTP",
                ),
            ),
        ),
    )

    val tutorialLessons: List<TutorialLesson> = listOf(
        TutorialLesson(
            id = "gemini_prompt",
            stepNumber = "01",
            title = "Gemini ile Kusursuz JSON Üretimi",
            subtitle = "İster uygulama içinde, ister kopyalanabilir prompt ile",
            accentKey = "cyan",
            summary = "Gemini modellerinden hatasız soru bankası almak için şemayı net tarif etmek gerekir. JSON Laboratuvarı'ndaki AI üretici bunu otomatik yapar; ayrıca aşağıdaki prompt şablonunu kopyalayıp herhangi bir sohbette de kullanabilirsiniz.",
            tips = listOf(
                "Ders, sınıf seviyesi ve zorluk derecesini promptta mutlaka belirtin.",
                "correctIndex değerinin 0 ile 3 arasında (0=A, 1=B, 2=C, 3=D) olması gerektiğini yazın.",
                "Kısa 'explanation' (açıklama) alanı öğrencilerin yanlıştan öğrenmesini sağlar."
            ),
            codeLabel = "Kopyalanabilir Gemini Promptu",
            codeSnippet = GEMINI_PROMPT_TEMPLATE,
            copyActionLabel = "Promptu Kopyala",
            copyPayload = GEMINI_PROMPT_TEMPLATE,
        ),
        TutorialLesson(
            id = "json_anatomy",
            stepNumber = "02",
            title = "JSON Şema Anatomisi",
            subtitle = "Her alanın görevi ve doğru veri tipleri",
            accentKey = "mint",
            summary = "Bilgi Arenası ve dışa aktarılan HTML oyun motoru tek bir temiz JSON yapısını okur. Kök nesnede test bilgileri, 'questions' dizisinde ise soru nesneleri bulunur.",
            tips = listOf(
                "Tüm anahtar isimleri çift tırnak (\" \") içinde olmalıdır.",
                "Son elemanın ardına fazla virgül (trailing comma) koymayın.",
                "timePerQuestion saniye cinsindendir (önerilen: 15 - 30 sn)."
            ),
            codeLabel = "Örnek Geçerli JSON",
            codeSnippet = """{
  "title": "Hızlı Örnek Test",
  "category": "Genel",
  "difficulty": "kolay",
  "timePerQuestion": 20,
  "questions": [
    {
      "id": 1,
      "question": "2 + 2 * 3 işleminin sonucu kaçtır?",
      "options": ["12", "8", "10", "6"],
      "correctIndex": 1,
      "explanation": "İşlem önceliği gereği önce 2*3=6, sonra 2+6=8 bulunur."
    }
  ]
}""",
            copyActionLabel = "Örnek JSON'u Kopyala",
            copyPayload = """{"title":"Hızlı Örnek Test","category":"Genel","difficulty":"kolay","timePerQuestion":20,"questions":[{"id":1,"question":"2 + 2 * 3 işleminin sonucu kaçtır?","options":["12","8","10","6"],"correctIndex":1,"explanation":"İşlem önceliği gereği önce 2*3=6, sonra 2+6=8 bulunur."}]}""",
        ),
        TutorialLesson(
            id = "three_lives",
            stepNumber = "03",
            title = "3 Canlık Yarışma ve Puan Sistemi",
            subtitle = "Kombo çarpanı, süre bonusu ve 3 joker",
            accentKey = "coral",
            summary = "Her öğrenci sahneye 3 kalp can ile çıkar. Yanlış cevap veya sürenin dolması 1 can götürür; 3 can bittiğinde yarışma sona erer ve skor bulut liderlik tablosuna kaydedilir.",
            tips = listOf(
                "Doğru cevap: 100 taban puan + (kalan saniye x 5) hız bonusu.",
                "Seri (Kombo): Art arda her doğru cevap çarpanı yükseltir (x1, x2, x3...).",
                "Jokerler: %50 Eleme, +15 Saniye ve Can Kaybetmeden Pas Geç."
            ),
            codeLabel = "Puan Formülü",
            codeSnippet = """puan = (100 + kalanSaniye * 5) * min(seri, 4)
canKaybi = (yanlisCevap || sureBitti) ? -1 : 0
oyunSonu = (can == 0 || sonSoruTamamlandi)""",
        ),
        TutorialLesson(
            id = "student_calling",
            stepNumber = "04",
            title = "Öğrenci Çağırma Taktikleri",
            subtitle = "Çark, kart çekme, adil sıra ve takım kurma",
            accentKey = "amber",
            summary = "Sınıf içi katılımı artırmak için 4 farklı çağırma motoru bulunur. Her çağrıda öğrencinin sayacı otomatik güncellenir, böylece kimse geride kalmaz.",
            tips = listOf(
                "Şans Çarkı: Akıllı tahta veya projektör için en heyecanlı seçim modu.",
                "Adil Sıra: En az çağrılan öğrenciyi öne çıkararak eşit fırsat sağlar.",
                "Toplu Ekleme: Excel veya WhatsApp listesini satır satır yapıştırıp anında sınıf kurun."
            ),
            codeLabel = "Toplu İsim Yapıştırma Örneği",
            codeSnippet = """Elif Kaya
Mert Demir
Zeynep Arslan
Kerem Öztürk
Defne Aydın""",
        ),
        TutorialLesson(
            id = "html_export",
            stepNumber = "05",
            title = "Tek Dosyalık HTML Uygulama Çıktısı",
            subtitle = "Tarayıcıda, akıllı tahtada, internetsiz çalıştırın",
            accentKey = "violet",
            summary = "JSON Laboratuvarı veya Ana Sayfa'dan 'HTML Dışa Aktar'a dokunduğunuzda testiniz ve öğrenci listeniz tek bir bağımsız .html dosyasına paketlenir. İnternet olmadan bile Chrome, Safari veya akıllı tahtada açılır!",
            tips = listOf(
                "Üretilen HTML dosyasında 3 canlık yarışma, çark ve ses efekti hazırdır.",
                "Canlı Önizleme ile dışa aktarmadan önce uygulama içinde deneyebilirsiniz.",
                "Paylaş butonu ile WhatsApp, Drive veya e-posta üzerinden öğrencilere gönderebilirsiniz."
            ),
            codeLabel = "Kullanım Akışı",
            codeSnippet = """1. Gemini ile JSON test üret veya yapıştır
2. JSON Lab > 'HTML Önizle / Paylaş' butonuna dokun
3. .html dosyasını bilgisayara/akıllı tahtaya aktar
4. Çift tıkla -> Yarışma başlasın!""",
        ),
    )
}
