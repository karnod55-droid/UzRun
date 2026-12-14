package uz.karnod.uzrun;

/** Every phrase in Uzbek and Russian. */
public class Texts {
    public static String lang = "uz";
    public static String t(String uz, String ru) { return lang.equals("uz") ? uz : ru; }

    private static final String[][] STREETS = {
        {"Toshkent, Sayilgoh ko'chasi", "Ташкент, улица Сайилгох"},
        {"Toshkent, Amir Temur xiyoboni", "Ташкент, сквер Амира Темура"},
        {"Toshkent, Chorsu bozori", "Ташкент, базар Чорсу"},
        {"Shahrisabz, Oqsaroy", "Шахрисабз, Аксарай"},
        {"Buxoro, Labi Hovuz", "Бухара, Ляби-Хауз"},
        {"Buxoro, Ark qal'asi", "Бухара, крепость Арк"},
        {"Xiva, Ichan Qal'a", "Хива, Ичан-Кала"},
        {"Samarqand, Go'ri Amir", "Самарканд, Гур-Эмир"},
        {"Samarqand, Registon", "Самарканд, Регистан"},
        {"Toshkent teleminorasi, tungi poyga", "Ташкентская телебашня, ночной забег"},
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
        {"Xiyobon markazida kimning haykali bor?", "Чей памятник стоит в центре сквера?", "Amir Temur|Амиру Темуру", "Navoiy|Навои", "Bobur|Бабуру"},
        {"Chorsu nimasi bilan mashhur?", "Чем знаменит Чорсу?", "Qadimiy bozor|Старинным базаром", "Dengiz porti|Морским портом", "Vulqon|Вулканом"},
        {"Oqsaroyni kim qurdirgan?", "Кто велел построить Аксарай?", "Amir Temur|Амир Темур", "Navoiy|Навои", "Al-Xorazmiy|Аль-Хорезми"},
        {"Labi Hovuz nomi nimani bildiradi?", "Что означает название Ляби-Хауз?", "Hovuz bo'yi|У водоёма", "Tog' etagi|У подножия горы", "Bozor yoni|У базара"},
        {"Buxoro Arki nima?", "Что такое бухарский Арк?", "Qadimiy qal'a|Древняя крепость", "Stadion|Стадион", "Vokzal|Вокзал"},
        {"Ichan Qal'a qaysi shaharda?", "В каком городе находится Ичан-Кала?", "Xiva|В Хиве", "Qo'qon|В Коканде", "Jizzax|В Джизаке"},
        {"Go'ri Amirda kim dafn etilgan?", "Кто похоронен в Гур-Эмире?", "Amir Temur|Амир Темур", "Ibn Sino|Ибн Сина", "Navoiy|Навои"},
        {"Registonda nechta madrasa bor?", "Сколько медресе на площади Регистан?", "Uchta|Три", "Beshta|Пять", "Yettita|Семь"},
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

    public static final int LEVELS = 20, UZ_LEVELS = 10;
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
