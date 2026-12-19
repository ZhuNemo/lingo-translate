package app.lingotranslate.core.dictionary

import app.lingotranslate.core.model.DictionaryEntry
import app.lingotranslate.core.model.VocabularyEntry

data class PhrasePair(val zh: String, val en: String)

/** Built-in offline dictionary, phrasebook and demo vocabulary. No network or API key required. */
object SeedData {

    private fun splitTags(csv: String): List<String> =
        csv.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    private fun d(
        word: String,
        phonetic: String,
        pos: String,
        zh: String,
        en: String,
        exEn: String,
        exZh: String,
        tags: String,
        band: String = ""
    ) = DictionaryEntry(
        word = word,
        phonetic = phonetic,
        partOfSpeech = pos,
        definitionZh = zh,
        definitionEn = en,
        exampleEn = exEn,
        exampleZh = exZh,
        examTags = splitTags(tags),
        band = band
    )

    val dictionary: List<DictionaryEntry> = listOf(
        d("abandon", "/əˈbændən/", "v.", "放弃；抛弃", "to leave somebody or something completely", "Never abandon your dreams when things get difficult.", "遇到困难时，永远不要放弃你的梦想。", "CET4,CET6,KAOYAN", "高频"),
        d("ability", "/əˈbɪləti/", "n.", "能力；才能", "the power or skill to do something", "Reading widely can improve your ability to express ideas.", "广泛阅读能提高你表达思想的能力。", "ZHONGKAO,GAOKAO,CET4", "基础"),
        d("absorb", "/əbˈzɔːb/", "v.", "吸收；使全神贯注", "to take in liquid, gas or information", "Plants absorb water through their roots.", "植物通过根部吸收水分。", "CET6,IELTS,TOEFL", "阅读"),
        d("academic", "/ˌækəˈdemɪk/", "adj.", "学术的；学院的", "connected with education, especially at college level", "She has made great academic progress this term.", "这学期她在学业上取得了很大进步。", "CET4,CET6,KAOYAN,IELTS", "高频"),
        d("accomplish", "/əˈkʌmplɪʃ/", "v.", "完成；实现", "to succeed in doing or completing something", "A clear plan helps you accomplish more in less time.", "清晰的计划能帮你用更少的时间完成更多事情。", "CET4,CET6,KAOYAN", "写作"),
        d("accurate", "/ˈækjərət/", "adj.", "精确的；准确的", "correct and exact in every detail", "The report gives an accurate picture of the local market.", "这份报告准确地反映了当地市场的情况。", "CET4,IELTS,TOEFL", "阅读"),
        d("achieve", "/əˈtʃiːv/", "v.", "实现；达到", "to succeed in reaching a goal after effort", "With daily practice, you can achieve your goals.", "坚持每天练习，你就能实现自己的目标。", "ZHONGKAO,GAOKAO,CET4", "基础"),
        d("adapt", "/əˈdæpt/", "v.", "适应；改编", "to change your behaviour to deal with a new situation", "New students usually need a few weeks to adapt to campus life.", "新生通常需要几周时间适应校园生活。", "CET4,CET6,IELTS", "高频"),
        d("admire", "/ədˈmaɪə(r)/", "v.", "钦佩；欣赏", "to respect somebody for what they have done", "I admire her courage to speak in front of the whole school.", "我钦佩她在全校面前发言的勇气。", "ZHONGKAO,GAOKAO", "基础"),
        d("advantage", "/ədˈvɑːntɪdʒ/", "n.", "优势；有利条件", "something that helps you to be more successful", "Living near the library is a great advantage for a student.", "住在图书馆附近对学生来说是一个很大的优势。", "GAOKAO,CET4", "写作"),
        d("ambition", "/æmˈbɪʃn/", "n.", "雄心；抱负", "a strong desire to achieve something", "Her ambition is to become a translator and bridge cultures.", "她的抱负是成为一名翻译，架起文化沟通的桥梁。", "CET6,KAOYAN,IELTS", "写作"),
        d("analyze", "/ˈænəlaɪz/", "v.", "分析", "to examine something carefully in order to understand it", "Before answering the question, analyze what it is really asking.", "回答问题前，先分析题目真正在问什么。", "CET4,KAOYAN,TOEFL", "阅读"),
        d("ancient", "/ˈeɪnʃənt/", "adj.", "古代的；古老的", "belonging to a time long ago in history", "The museum displays many ancient Chinese inventions.", "这家博物馆展出了许多中国古代发明。", "GAOKAO,CET4", "基础"),
        d("appreciate", "/əˈpriːʃieɪt/", "v.", "欣赏；感激；理解", "to recognize the value of something and be grateful for it", "I really appreciate your help with my English essay.", "我非常感激你帮我修改英语作文。", "GAOKAO,CET4,CET6", "高频"),
        d("approach", "/əˈprəʊtʃ/", "n. / v.", "方法；途径；接近", "a way of dealing with something; to come near", "This task-based approach makes grammar easier to understand.", "这种任务型教学法让语法更容易理解。", "CET4,CET6,KAOYAN", "高频"),
        d("assume", "/əˈsjuːm/", "v.", "假定；承担", "to think that something is true without having proof", "Do not assume that a longer answer is always a better one.", "不要想当然地认为答案越长越好。", "CET6,KAOYAN,IELTS", "阅读"),
        d("attitude", "/ˈætɪtjuːd/", "n.", "态度；看法", "the way you think and feel about somebody or something", "A positive attitude towards mistakes helps you learn faster.", "积极对待错误的态度能让你学得更快。", "GAOKAO,CET4", "写作"),
        d("available", "/əˈveɪləbl/", "adj.", "可获得的；有空的", "able to be used or obtained; free to see somebody", "Free online courses are available to every student in our school.", "我们学校的每个学生都可以使用免费在线课程。", "CET4,IELTS", "高频"),
        d("benefit", "/ˈbenɪfɪt/", "n. / v.", "好处；使受益", "an advantage that something gives you; to be helped by something", "Both students and teachers benefit from bilingual reading.", "学生和老师都能从双语阅读中受益。", "CET4,CET6", "写作"),
        d("challenge", "/ˈtʃælɪndʒ/", "n. / v.", "挑战；向……挑战", "a new or difficult task that tests your ability", "Learning a language well is a challenge worth accepting.", "学好一门语言是一个值得接受的挑战。", "ZHONGKAO,GAOKAO,CET4", "基础"),
        d("circumstance", "/ˈsɜːkəmstæns/", "n.", "环境；情况", "the conditions and facts connected with a situation", "Under no circumstances should you give up halfway.", "在任何情况下你都不应该半途而废。", "CET6,KAOYAN,IELTS", "高频"),
        d("communicate", "/kəˈmjuːnɪkeɪt/", "v.", "交流；传达", "to share or exchange information, ideas or feelings", "A good translator must communicate meaning, not just words.", "优秀的译者传达的是意思，而不只是词语。", "GAOKAO,CET4", "写作"),
        d("community", "/kəˈmjuːnəti/", "n.", "社区；群体", "a group of people living in the same area or sharing interests", "Our class volunteered at the community library last weekend.", "上周末我们班在社区图书馆做志愿服务。", "CET4,IELTS", "阅读"),
        d("confident", "/ˈkɒnfɪdənt/", "adj.", "自信的；确信的", "feeling sure about your own abilities", "Speak slowly and you will feel more confident in the interview.", "说话慢一点，你在面试中会更有自信。", "GAOKAO,CET4", "写作"),
        d("consequence", "/ˈkɒnsɪkwəns/", "n.", "结果；后果", "a result of a particular action or situation", "Every decision has a consequence, so think before you act.", "每个决定都会带来后果，因此要三思而后行。", "CET6,KAOYAN,TOEFL", "阅读"),
        d("contribute", "/kənˈtrɪbjuːt/", "v.", "贡献；促成", "to help to cause something or give something to a shared effort", "Reading English news every day contributes to vocabulary growth.", "每天阅读英语新闻有助于词汇量增长。", "CET4,CET6,KAOYAN", "写作"),
        d("curious", "/ˈkjʊəriəs/", "adj.", "好奇的", "having a strong desire to know or learn something", "Curious students always ask questions in class.", "好奇的学生在课堂上总会提问。", "ZHONGKAO,GAOKAO", "基础"),
        d("determine", "/dɪˈtɜːmɪn/", "v.", "决定；确定", "to decide something or discover the facts about it", "Your daily habits often determine how much progress you make.", "你的日常习惯往往决定你能取得多大进步。", "CET4,CET6,KAOYAN", "高频"),
        d("dilemma", "/dɪˈlemə/", "n.", "进退两难的处境；困境", "a situation in which a difficult choice has to be made", "Choosing between two good universities put him in a dilemma.", "在两所好大学之间做选择让他陷入了两难。", "CET6,KAOYAN,IELTS,TOEFL", "易混"),
        d("efficient", "/ɪˈfɪʃnt/", "adj.", "高效的；有能力的", "working well and quickly without wasting time or energy", "Making a study plan is an efficient way to prepare for exams.", "制定学习计划是备考的高效方法。", "CET4,IELTS,TOEFL", "写作"),
        d("encourage", "/ɪnˈkʌrɪdʒ/", "v.", "鼓励；促进", "to give somebody support or confidence to do something", "Teachers should encourage students to express their own ideas.", "老师应该鼓励学生表达自己的想法。", "ZHONGKAO,GAOKAO,CET4", "基础"),
        d("environment", "/ɪnˈvaɪrənmənt/", "n.", "环境", "the natural world or the conditions around a person", "We can do small things every day to protect the environment.", "我们每天都能做小事来保护环境。", "ZHONGKAO,GAOKAO,CET4", "基础"),
        d("essential", "/ɪˈsenʃl/", "adj.", "必不可少的；本质的", "completely necessary; extremely important", "Vocabulary is essential to reading comprehension.", "词汇量对阅读理解至关重要。", "CET4,CET6,IELTS", "高频"),
        d("evaluate", "/ɪˈvæljueɪt/", "v.", "评价；评估", "to form an opinion about something after careful thought", "A good essay should evaluate different points of view.", "一篇好的议论文应当评价不同的观点。", "CET6,KAOYAN,TOEFL", "写作"),
        d("expand", "/ɪkˈspænd/", "v.", "扩大；扩展", "to become larger or make something larger", "Reading widely is one of the best ways to expand your vocabulary.", "广泛阅读是扩大词汇量的最佳方法之一。", "CET4,CET6", "阅读"),
        d("explore", "/ɪkˈsplɔː(r)/", "v.", "探索；勘探", "to travel or study something to learn more about it", "The course encourages students to explore local history.", "这门课程鼓励学生探索当地历史。", "GAOKAO,CET4,IELTS", "基础"),
        d("genuine", "/ˈdʒenjuɪn/", "adj.", "真正的；真诚的", "real and exactly what it appears to be; sincere", "Genuine interest is the best reason to keep learning.", "真正的兴趣是坚持学习的最好理由。", "CET6,IELTS,TOEFL", "阅读"),
        d("hesitate", "/ˈhezɪteɪt/", "v.", "犹豫；踌躇", "to be slow to speak or act because you are not sure", "Do not hesitate to ask your teacher when you are confused.", "有疑问时，不要犹豫，去问老师。", "CET4,CET6", "基础"),
        d("innovation", "/ˌɪnəˈveɪʃn/", "n.", "创新；革新", "a new idea or method, or the introduction of one", "Technological innovation has changed the way we study.", "科技创新改变了我们的学习方式。", "CET6,KAOYAN,IELTS,TOEFL", "高频"),
        d("inspire", "/ɪnˈspaɪə(r)/", "v.", "激励；启发", "to give somebody the desire or confidence to do something", "Her speech inspired many students to volunteer in the community.", "她的演讲激励了许多学生去社区做志愿者。", "GAOKAO,CET4,CET6", "写作"),
        d("maintain", "/meɪnˈteɪn/", "v.", "维持；保养；坚持", "to keep something at the same level or in good condition", "It takes discipline to maintain a daily reading habit.", "保持每天阅读的习惯需要自律。", "CET4,CET6,KAOYAN", "高频"),
        d("motivate", "/ˈməʊtɪveɪt/", "v.", "激励；促使", "to make somebody want to do something", "Clear goals motivate learners to keep going.", "清晰的目标能激励学习者坚持下去。", "CET6,IELTS,TOEFL", "写作"),
        d("opportunity", "/ˌɒpəˈtjuːnəti/", "n.", "机会；时机", "a time or situation that makes it possible to do something", "Every mistake is an opportunity to learn something new.", "每个错误都是学习新东西的机会。", "GAOKAO,CET4", "基础"),
        d("perspective", "/pəˈspektɪv/", "n.", "视角；观点", "a particular way of thinking about something", "Bilingual reading allows us to see the world from a new perspective.", "双语阅读让我们能从新的视角看世界。", "CET6,KAOYAN,IELTS,TOEFL", "写作"),
        d("phenomenon", "/fəˈnɒmɪnən/", "n.", "现象", "a fact or event that can be observed, especially an unusual one", "The rise of short videos is a social phenomenon worth studying.", "短视频的兴起是一个值得研究的社会现象。", "CET6,KAOYAN,IELTS,TOEFL", "易混"),
        d("potential", "/pəˈtenʃl/", "adj. / n.", "潜在的；潜力", "possible in the future; qualities that can be developed", "Every student has the potential to become a confident speaker.", "每个学生都有成为自信演讲者的潜力。", "CET4,CET6,KAOYAN", "高频"),
        d("preserve", "/prɪˈzɜːv/", "v.", "保护；保存", "to keep something in its original state or in good condition", "We should preserve traditional culture while embracing new ideas.", "我们应在接纳新思想的同时保护传统文化。", "CET6,KAOYAN,IELTS", "阅读"),
        d("resilient", "/rɪˈzɪliənt/", "adj.", "有韧性的；能迅速恢复的", "able to recover quickly after something difficult or unpleasant", "Resilient learners treat failure as feedback rather than defeat.", "有韧性的学习者把失败当作反馈，而不是挫败。", "KAOYAN,IELTS,TOEFL", "高级"),
        d("significant", "/sɪɡˈnɪfɪkənt/", "adj.", "重要的；显著的", "large or important enough to have a noticeable effect", "There has been a significant improvement in her listening skills.", "她的听力水平有了显著提高。", "CET4,CET6,KAOYAN,IELTS", "高频"),
        d("sustainable", "/səˈsteɪnəbl/", "adj.", "可持续的", "able to continue for a long time without damaging the environment", "A sustainable study routine matters more than one sleepless night.", "可持续的学习节奏比一个不眠之夜更重要。", "CET6,IELTS,TOEFL", "阅读"),
        d("apple", "/ˈæpl/", "n.", "苹果", "a round fruit with red, green or yellow skin and firm white flesh", "An apple a day keeps the doctor away.", "一天一苹果，医生远离我。", "ZHONGKAO", "基础"),
        d("knowledge", "/ˈnɒlɪdʒ/", "n.", "知识；学问", "the information and understanding gained through learning", "Knowledge is power, but only when it is put into practice.", "知识就是力量，但只有当它被付诸实践时才是如此。", "ZHONGKAO,GAOKAO,CET4", "基础"),
        d("practice", "/ˈpræktɪs/", "n. / v.", "练习；实践", "regular activity done to improve a skill", "Practice makes perfect, especially in spoken English.", "熟能生巧，在英语口语中尤其如此。", "ZHONGKAO,GAOKAO", "基础"),
        d("progress", "/ˈprəʊɡres/", "n.", "进步；进展", "the process of improving or developing over time", "Small steps every day can lead to great progress.", "每天迈出一小步，最终会取得巨大进步。", "ZHONGKAO,GAOKAO,CET4", "基础"),
        d("responsible", "/rɪˈspɒnsəbl/", "adj.", "有责任的；负责的", "having a duty to be in charge of something", "Each group member is responsible for one part of the project.", "每个小组成员负责项目的一个部分。", "GAOKAO,CET4,CET6", "基础"),
        d("tradition", "/trəˈdɪʃn/", "n.", "传统；惯例", "a custom or belief passed down from one generation to another", "Making dumplings together is a family tradition during the Spring Festival.", "春节期间一起包饺子是一项家庭传统。", "ZHONGKAO,GAOKAO,CET4", "基础"),
        d("volunteer", "/ˌvɒlənˈtɪə(r)/", "n. / v.", "志愿者；自愿做", "a person who does work without being paid; to offer to do something", "Many students volunteer to help at the school sports meeting.", "许多学生自愿在学校运动会上帮忙。", "GAOKAO,CET4", "基础"),
        d("focus", "/ˈfəʊkəs/", "v. / n.", "集中（注意力）；焦点", "to give all your attention to something; the centre of interest", "Turn off your phone and focus on one task at a time.", "关掉手机，一次只专注于一项任务。", "ZHONGKAO,GAOKAO,CET4", "基础"),
        d("graduate", "/ˈɡrædʒuət/", "n. / v.", "毕业生；毕业", "a person who has finished a course at a school or university", "She plans to graduate from college and become a teacher.", "她计划大学毕业后成为一名教师。", "GAOKAO,CET4", "基础"),
        d("confidence", "/ˈkɒnfɪdəns/", "n.", "信心；信任", "the feeling that you can do things well or succeed", "Speaking in public builds confidence step by step.", "公开发言能一步步建立自信。", "GAOKAO,CET4,CET6", "写作")
    )

    val phrases: List<PhrasePair> = listOf(
        PhrasePair("你好", "Hello"),
        PhrasePair("早上好", "Good morning"),
        PhrasePair("谢谢", "Thank you"),
        PhrasePair("不客气", "You're welcome"),
        PhrasePair("再见", "Goodbye"),
        PhrasePair("对不起", "I'm sorry"),
        PhrasePair("没关系", "It doesn't matter"),
        PhrasePair("请问图书馆在哪里？", "Excuse me, where is the library?"),
        PhrasePair("我喜欢学习英语。", "I enjoy learning English."),
        PhrasePair("今天天气真好。", "The weather is really nice today."),
        PhrasePair("我正在准备考试。", "I am preparing for an exam."),
        PhrasePair("你能再说一遍吗？", "Could you say that again?"),
        PhrasePair("这个用英语怎么说？", "How do you say this in English?"),
        PhrasePair("请慢一点说。", "Please speak a little more slowly."),
        PhrasePair("我想提高我的英语水平。", "I want to improve my English."),
        PhrasePair("知识就是力量。", "Knowledge is power."),
        PhrasePair("熟能生巧。", "Practice makes perfect."),
        PhrasePair("有志者事竟成。", "Where there is a will, there is a way."),
        PhrasePair("活到老，学到老。", "It is never too old to learn."),
        PhrasePair("祝你考试顺利！", "Good luck with your exam!")
    )

    private fun sample(
        word: String,
        tags: List<String>,
        mastery: Int,
        favorite: Boolean = false,
        reviewCount: Int = 0,
        correct: Int = 0,
        wrong: Int = 0
    ): VocabularyEntry {
        val entry = dictionary.first { it.word == word }
        return VocabularyEntry(
            word = entry.word,
            phonetic = entry.phonetic,
            partOfSpeech = entry.partOfSpeech,
            meaning = entry.definitionZh,
            example = entry.exampleEn,
            exampleTranslation = entry.exampleZh,
            tags = tags,
            examTags = entry.examTags,
            mastery = mastery,
            isFavorite = favorite,
            reviewCount = reviewCount,
            correctCount = correct,
            wrongCount = wrong,
            lastReviewedAt = if (reviewCount > 0) System.currentTimeMillis() - 86_400_000L else null
        )
    }

    /** A small curated set for first-run demos and for the "一键添加示例生词" action. */
    val sampleVocabulary: List<VocabularyEntry> = listOf(
        sample("abandon", listOf("高频", "写作"), mastery = 1, favorite = true, reviewCount = 3, correct = 2, wrong = 1),
        sample("achieve", listOf("中考", "写作"), mastery = 2, reviewCount = 4, correct = 4),
        sample("challenge", listOf("高频"), mastery = 0, favorite = true, reviewCount = 1, wrong = 1),
        sample("dilemma", listOf("易混", "阅读"), mastery = 1, reviewCount = 2, correct = 1, wrong = 1),
        sample("efficient", listOf("写作"), mastery = 3, reviewCount = 5, correct = 5),
        sample("phenomenon", listOf("易混", "阅读"), mastery = 1, reviewCount = 4, correct = 2, wrong = 2),
        sample("resilient", listOf("高级词汇"), mastery = 0, reviewCount = 1, wrong = 1),
        sample("sustainable", listOf("阅读"), mastery = 2, reviewCount = 2, correct = 2)
    )
}
