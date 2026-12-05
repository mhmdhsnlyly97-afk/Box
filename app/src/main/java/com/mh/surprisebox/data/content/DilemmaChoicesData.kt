package com.mh.surprisebox.data.content

import com.mh.surprisebox.domain.model.SurpriseCategory
import com.mh.surprisebox.domain.model.SurpriseItem

internal object DilemmaChoicesData {
    val items: List<SurpriseItem> = listOf(
        SurpriseItem(
            id = "choice_01",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "قوة الماضي أم المستقبل",
            content = "أيهما تختار، ولماذا تظن أن خيارك سيكون أكثر فائدة أو متعة لك؟",
            options = listOf(
                "امتلاك آلة للعودة يوماً واحداً إلى الماضي للمشاهدة فقط",
                "امتلاك نظرة خاطفة مدتها دقيقة واحدة إلى المستقبل بعد عشر سنوات",
            ),
        ),
        SurpriseItem(
            id = "choice_02",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "اللغات أم الآلات الموسيقية",
            content = "اختر قدرة واحدة تتقنها فوراً، وفكّر في السبب الذي جعلك تميل إليها:",
            options = listOf(
                "التحدث بطلاقة بكل لغات العالم الحية",
                "العزف بإتقان على جميع الآلات الموسيقية",
            ),
        ),
        SurpriseItem(
            id = "choice_03",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "إطلالة الجبل أم البحر",
            content = "لو خُيّرت في منزل أحلامك للعيش الدائم، فأي موقع تختار ولماذا؟",
            options = listOf(
                "كوخ دافئ على سفح جبل هادئ وسط الأشجار",
                "بيت مشرق يطل مباشرة على شاطئ البحر",
            ),
        ),
        SurpriseItem(
            id = "choice_04",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "حفظ الكتب أم حفظ الوجوه",
            content = "أي ميزة ذاكرة تفضل لو مُنحت لك اليوم، وما المواقف التي ستنفعك فيها أكثر؟",
            options = listOf(
                "تذكّر كل صفحة تقرؤها في أي كتاب بدقة",
                "عدم نسيان اسم أو وجه أي شخص تقابله أبداً",
            ),
        ),
        SurpriseItem(
            id = "choice_05",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "الرحلة الطويلة أم الفورية",
            content = "أيهما تفضل في سفرك وإجازاتك، وما السبب الأهم وراء اختيارك؟",
            options = listOf(
                "السفر لأي مكان في العالم بلمح البصر دون طائرة",
                "الاستمتاع برحلة قطار مريحة ومناظر طبيعية خلابة",
            ),
        ),
        SurpriseItem(
            id = "choice_06",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "الطبخ أم التذوق",
            content = "تخيّل عالم الطعام أمامك؛ أي دور تختار لنفسك فيه ولماذا؟",
            options = listOf(
                "القدرة على طهي أي طبق عالمي بإتقان شديد",
                "تذوق وجبة مختلفة مجاناً كل يوم من أفضل مطابخ العالم",
            ),
        ),
        SurpriseItem(
            id = "choice_07",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "صيف دائم أم شتاء لطيف",
            content = "لو أمكنك تثبيت الطقس في مدينتك طوال السنة، فأي خيار تفضل؟ فكّر في أنشطتك المفضلة:",
            options = listOf(
                "طقس ربيعي دافئ مشمس أغلب العام",
                "طقس شتوي معتدل البرودة مع أمطار لطيفة",
            ),
        ),
        SurpriseItem(
            id = "choice_08",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "قراءة الأفكار أم الاختفاء",
            content = "في قصص الخيال، أيهما أكثر إثارة برأيك، وما التحفظ الذي قد يرافق اختيارك؟",
            options = listOf(
                "سماع ما يدور في بال الشخص المقابل عند الضرورة فقط",
                "القدرة على الاختفاء عن الأنظار لمدة عشر دقائق يومياً",
            ),
        ),
        SurpriseItem(
            id = "choice_09",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "اكتشاف الفضاء أم أعماق البحار",
            content = "لو دُعيت للانضمام إلى بعثة علمية استكشافية آمنة تماماً، فأين تذهب ولماذا؟",
            options = listOf(
                "رحلة حول المدار لمشاهدة الأرض من الفضاء",
                "غواصة بحثية لاستكشاف الشعاب المرجانية العميقة",
            ),
        ),
        SurpriseItem(
            id = "choice_10",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "مكتبة لا تنتهي أم تذاكر سفر",
            content = "هدية مجانية مدى الحياة: أيهما يضيف لقيمتك ومتعتك أكثر؟",
            options = listOf(
                "مكتبة تضم أي كتاب تطلبه ورقياً أو رقمياً مدى الحياة",
                "تذكرة سفر واحدة مجانية كل عام لأي وجهة تختارها",
            ),
        ),
        SurpriseItem(
            id = "choice_11",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "العيش بلا ازدحام أم وسط الحيوية",
            content = "فكّر في إيقاع حياتك اليومي؛ أي بيئة تشبهك أكثر؟",
            options = listOf(
                "بلدة صغيرة هادئة يعرف فيها الجيران بعضهم",
                "مدينة كبرى نابضة بالحياة والفعاليات والمتاحف",
            ),
        ),
        SurpriseItem(
            id = "choice_12",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "نوم أقل أم طاقة مضاعفة",
            content = "أي ميزة يومية تمنحك شعوراً أفضل بالإنجاز والراحة، ولماذا؟",
            options = listOf(
                "الاكتفاء بأربع ساعات نوم فقط مع نشاط كامل طوال اليوم",
                "النوم ثماني ساعات مريحة مع تركيز مضاعف في ساعات العمل",
            ),
        ),
        SurpriseItem(
            id = "choice_13",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "التصوير أم الرسم",
            content = "لو امتلكت موهبة فنية احترافية في مجال واحد لتوثيق الجمال، فماذا تختار؟",
            options = listOf(
                "عين فنان تلتقط صوراً فوتوغرافية ساحرة في أي لحظة",
                "ريشة رسام تحول المشاهد والخيال إلى لوحات بديعة",
            ),
        ),
        SurpriseItem(
            id = "choice_14",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "أسبوع بلا إنترنت أم بلا سيارة",
            content = "في تحدٍ بسيط لمدة أسبوع واحد، أيهما سيكون أسهل عليك ولماذا؟",
            options = listOf(
                "أسبوع كامل دون إنترنت مع استخدام المواصلات المعتادة",
                "أسبوع كامل بالمشي والدراجة فقط مع بقاء الإنترنت متاحاً",
            ),
        ),
        SurpriseItem(
            id = "choice_15",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "عمل فردي أم فريق متناغم",
            content = "في المشاريع الإبداعية التي تحبها، أي أسلوب عمل يمنحك أفضل نتائجك؟",
            options = listOf(
                "العمل بهدوء بمفردي وبقراراتي الكاملة",
                "العمل ضمن فريق صغير يتقاسم الأفكار والحماس",
            ),
        ),
        SurpriseItem(
            id = "choice_16",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "كتاب ورقي أم صوتي",
            content = "في رحلة طويلة مريحة، بأي طريقة تفضل الاستمتاع بقصة رائعة ولماذا؟",
            options = listOf(
                "تصفح كتاب ورقي برائحة الورق وتقليب الصفحات",
                "الاستماع إلى كتاب صوتي بصوت راوٍ متقن",
            ),
        ),
        SurpriseItem(
            id = "choice_17",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "لقاء الأمس أم الغد",
            content = "أيهما يشدّ فضولك أكثر في جلسة حوار ممتعة لا تُنسى؟",
            options = listOf(
                "الحديث ساعة مع جدّك أو شخصية حكيمة من الماضي",
                "الحديث ساعة مع حفيد من مئة عام قادمة عن شكل الحياة",
            ),
        ),
        SurpriseItem(
            id = "choice_18",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "ساعة إضافية صباحاً أم مساءً",
            content = "لو أُضيفت ساعة مجانية هادئة ليومك، متى تحب أن توضع ولماذا؟",
            options = listOf(
                "في الصباح الباكر قبل أن يبدأ ضجيج العالم",
                "في آخر المساء بعد أن تنتهي جميع الالتزامات",
            ),
        ),
        SurpriseItem(
            id = "choice_19",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "مهارة الحوار أم الصمت الحكيم",
            content = "أي مهارة اجتماعية تشعر أنها تفتح لك أبواباً أوسع في الحياة؟",
            options = listOf(
                "القدرة على إلقاء حديث ملهم ومقنع أمام أي جمهور",
                "القدرة على الاستماع العميق وفهم ما بين السطور",
            ),
        ),
        SurpriseItem(
            id = "choice_20",
            category = SurpriseCategory.PERPLEXING_CHOICES,
            title = "حفظ الذكريات أم تخطي الإحراج",
            content = "اختر بين هاتين الميزتين الطريفتين، وفكر كيف ستتغير نظرتك للمواقف:",
            options = listOf(
                "استرجاع أي موقف سعيد في حياتك وكأنك تعيشه من جديد",
                "نسيان المواقف المحرجة الصغيرة فور حدوثها بابتسامة",
            ),
        ),
    )
}
