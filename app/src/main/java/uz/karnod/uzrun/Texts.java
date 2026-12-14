package uz.karnod.uzrun;

/** Every phrase in Uzbek and Russian. */
public class Texts {
    public static String lang = "uz";
    public static String t(String uz, String ru) { return lang.equals("uz") ? uz : ru; }

    private static final String[][] STREETS = {
        {"Toshkent, Sayilgoh ko'chasi", "Ташкент, улица Сайилгох"},
        {"Toshkent, Navoiy ko'chasi", "Ташкент, улица Навои"},
        {"Toshkent, Amir Temur shoh ko'chasi", "Ташкент, проспект Амира Темура"},
        {"Chilonzor, Bunyodkor shoh ko'chasi", "Чиланзар, проспект Бунёдкор"},
        {"Farg'ona, Al-Farg'oniy ko'chasi", "Фергана, улица Аль-Фергани"},
        {"Andijon, Bobur shoh ko'chasi", "Андижан, проспект Бабура"},
        {"Namangan, Bobur maydoni", "Наманган, площадь Бабура"},
        {"Samarqand, Universitet xiyoboni", "Самарканд, Университетский бульвар"},
        {"Samarqand, Registon", "Самарканд, Регистан"},
        {"Shahrisabz, Oqsaroy", "Шахрисабз, Аксарай"},
        {"Termiz, At-Termiziy ko'chasi", "Термез, улица Ат-Термизи"},
        {"Buxoro, Labi Hovuz", "Бухара, Ляби-Хауз"},
        {"Nukus markazi", "Центр Нукуса"},
        {"Xiva, Ichan Qal'a", "Хива, Ичан-Кала"},
        {"Toshkent, tungi yakuniy poyga", "Ташкент, ночной финал"},
        {"Moskva, Arbat ko'chasi", "Москва, улица Арбат"},
        {"Istanbul, Istiqlol ko'chasi", "Стамбул, улица Истикляль"},
        {"Dubay, Shayx Zoyid yo'li", "Дубай, шоссе шейха Зайда"},
        {"Rim, Via del Korso", "Рим, Виа дель Корсо"},
        {"Barselona, La Rambla", "Барселона, бульвар Рамбла"},
        {"Parij, Yelisey maydonlari", "Париж, Елисейские поля"},
        {"London, Oksford ko'chasi", "Лондон, Оксфорд-стрит"},
        {"Nyu-York, Brodvey", "Нью-Йорк, Бродвей"},
        {"Shanxay, Nankin yo'li", "Шанхай, Нанкинская улица"},
        {"Tokio, Sibuya", "Токио, Сибуя"}
    };

    // question uz, question ru, then three answers as uz|ru; the first answer is correct.
    private static final String[][] QUIZ = {
        {"Sayilgoh ko'chasini xalq nima deb ataydi?", "Как в народе называют улицу Сайилгох?", "Brodvey|Бродвей", "Arbat|Арбат", "Chorsu|Чорсу"},
        {"Alisher Navoiy kim bo'lgan?", "Кем был Алишер Навои?", "Shoir|Поэт", "Dengizchi|Мореплаватель", "Rassom|Художник"},
        {"Amir Temur qaysi shahar yaqinida tug'ilgan?", "Близ какого города родился Амир Темур?", "Shahrisabz|Шахрисабз", "Xiva|Хива", "Nukus|Нукус"},
        {"Chilonzor qaysi shaharning tumani?", "Районом какого города является Чиланзар?", "Toshkent|Ташкента", "Samarqand|Самарканда", "Buxoro|Бухары"},
        {"Al-Farg'oniy qaysi fan bilan mashhur?", "Какой наукой прославился Аль-Фергани?", "Astronomiya|Астрономией", "Botanika|Ботаникой", "Kimyo|Химией"},
        {"Bobur qayerda tug'ilgan?", "Где родился Бабур?", "Andijon|В Андижане", "Termiz|В Термезе", "Urganch|В Ургенче"},
        {"Namangan qaysi vodiyda?", "В какой долине находится Наманган?", "Farg'ona vodiysi|В Ферганской", "Zarafshon vodiysi|В Зарафшанской", "Surxon vohasi|В Сурхандарьинской"},
        {"Samarqanddan o'tadigan daryo vodiysi qaysi?", "В долине какой реки стоит Самарканд?", "Zarafshon|Зарафшан", "Sirdaryo|Сырдарья", "Chirchiq|Чирчик"},
        {"Registonda nechta madrasa bor?", "Сколько медресе на площади Регистан?", "Uchta|Три", "Beshta|Пять", "Yettita|Семь"},
        {"Oqsaroyni kim qurdirgan?", "Кто велел построить Аксарай?", "Amir Temur|Амир Темур", "Navoiy|Навои", "Al-Xorazmiy|Аль-Хорезми"},
        {"Termiz qaysi daryo bo'yida?", "На какой реке стоит Термез?", "Amudaryo|Амударья", "Sirdaryo|Сырдарья", "Zarafshon|Зарафшан"},
        {"Labi Hovuz nomi nimani bildiradi?", "Что означает название Ляби-Хауз?", "Hovuz bo'yi|У водоёма", "Tog' etagi|У подножия горы", "Bozor yoni|У базара"},
        {"Nukus qaysi respublikaning poytaxti?", "Столицей какой республики является Нукус?", "Qoraqalpog'iston|Каракалпакстана", "Tojikiston|Таджикистана", "Qozog'iston|Казахстана"},
        {"Ichan Qal'a qaysi shaharda?", "В каком городе находится Ичан-Кала?", "Xiva|В Хиве", "Qo'qon|В Коканде", "Jizzax|В Джизаке"},
        {"O'zbekiston poytaxti qaysi?", "Какой город — столица Узбекистана?", "Toshkent|Ташкент", "Samarqand|Самарканд", "Buxoro|Бухара"},
        {"Moskva qaysi davlatning poytaxti?", "Столицей какой страны является Москва?", "Rossiya|России", "Belarus|Беларуси", "Qozog'iston|Казахстана"},
        {"Istanbul qaysi bo'g'oz bo'yida?", "На каком проливе стоит Стамбул?", "Bosfor|Босфор", "Gibraltar|Гибралтар", "La-Mansh|Ла-Манш"},
        {"Dubaydagi eng baland bino qaysi?", "Какое здание самое высокое в Дубае?", "Burj Xalifa|Бурдж-Халифа", "Eyfel minorasi|Эйфелева башня", "Big Ben|Биг-Бен"},
        {"Kolizey qaysi shaharda?", "В каком городе находится Колизей?", "Rim|В Риме", "Afina|В Афинах", "Madrid|В Мадриде"},
        {"Barselona qaysi davlatda?", "В какой стране находится Барселона?", "Ispaniya|В Испании", "Italiya|В Италии", "Portugaliya|В Португалии"},
        {"Eyfel minorasi qaysi shaharda?", "В каком городе стоит Эйфелева башня?", "Parij|В Париже", "London|В Лондоне", "Berlin|В Берлине"},
        {"Londondan qaysi daryo oqib o'tadi?", "Какая река течёт через Лондон?", "Temza|Темза", "Sena|Сена", "Dunay|Дунай"},
        {"Brodvey nimasi bilan mashhur?", "Чем знаменит Бродвей?", "Teatrlar|Театрами", "Vulqonlar|Вулканами", "Piramidalar|Пирамидами"},
        {"Shanxay qaysi davlatda?", "В какой стране находится Шанхай?", "Xitoy|В Китае", "Yaponiya|В Японии", "Koreya|В Корее"},
        {"Tokio qaysi davlatning poytaxti?", "Столицей какой страны является Токио?", "Yaponiya|Японии", "Xitoy|Китая", "Tailand|Таиланда"}
    };

    public static final int LEVELS = 25, UZ_LEVELS = 15;
    public static String street(int i) { return t(STREETS[i][0], STREETS[i][1]); }
    public static String question(int i) { return t(QUIZ[i][0], QUIZ[i][1]); }
    public static String answer(int level, int n) {
        String[] p = QUIZ[level][2 + n].split("\\|");
        return t(p[0], p[1]);
    }

    public static String item(int type) {
        switch (type) {
            case Game.LOW: return t("Past to'siq, sakrang", "Низкий барьер, прыгайте");
            case Game.HIGH: return t("Baland to'siq, engashing", "Высокий барьер, пригнитесь");
            case Game.TRAM: return t("Tramvay, yo'lakni almashtiring", "Трамвай, смените дорожку");
            case Game.BUS: return t("Avtobus, tomiga sakrang yoki qoching", "Автобус, прыгайте на крышу или уходите");
            case Game.COIN: return t("Tanga", "Монета");
            case Game.NON: return t("Non", "Лепёшка");
            case Game.MELON: return t("Qovun", "Дыня");
            case Game.SOMSA: return t("Somsa", "Самса");
            default: return t("Imkoniyat", "Бонус");
        }
    }

    public static String power(int p) {
        switch (p) {
            case Game.SPEED: return t("Tezlik", "Ускорение");
            case Game.IMMORTAL: return t("O'lmaslik", "Бессмертие");
            case Game.MAGNET: return t("Magnit", "Магнит");
            case Game.SHIELD: return t("Qalqon", "Щит");
            case Game.DOUBLE: return t("Ikki hissa", "Двойные очки");
            default: return t("Uchish", "Полёт");
        }
    }

    public static String lane(int l) {
        return l == 0 ? t("chapda", "слева") : l == 1 ? t("o'rtada", "по центру") : t("o'ngda", "справа");
    }
}
