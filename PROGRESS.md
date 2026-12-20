# Ish holati

## 0-bosqich — ochiq

Mahalliy integratsiya branchlari yaratildi. Backend diffida 27 fayl ziddiyatsiz, 9 fayl ziddiyatli deb aniqlandi. O'zgarishlarni birlashtirish, sirlarni tekshirish va regression sinovlari hali yakunlanmagan.

Avvalgi holat: [Google Play](GOOGLE_PLAY_PROGRESS.md), [4.1 audit](STAGE_4_1_PROGRESS.md), [hisobni o'chirish](ACCOUNT_DELETION_PROGRESS.md).

Backend: 36 fayldagi patch ko'rib chiqildi, 9 ziddiyat yopildi, 14 noyob fayl qo'shildi. Java 17 kompilyatsiyasi, ikki Python faylining sintaksisi va Git diff tekshiruvi o'tdi. WSL E_ACCESSDENIED sabab recovery regressiyasi bajarilmadi.

Backend integratsiyasi mahalliy 8ef7f4e commitida saqlandi. Frontend integratsiyasiga mavjud payment-proof-image-test.html sinov sahifasi qo'shildi.

Frontend lint, Vite build va git diff --cached --check muvaffaqiyatli. App Links va src f6ca927 bilan aynan bir xil. Chrome sinov runneri timeout sabab rasm sinovi natijasini bermadi.

Frontend b458ce6 va mobil 95d014b mahalliy commit qilindi. Mobil lint, Vite build va Git diff tekshiruvi o'tdi. Android debug APK build urinishida muhit xatosi qaytdi.

## Oson Market 1.1 — Backend va ma’lumotlar bazasi

- `integration/stage0-backend` ishchi nusxasida to‘lov tizimi tanlovi, HamyonAPI sozlamasi, skrinshot urinishiga tizimni biriktirish va naqd to‘lovni himoyalash amalga oshirildi.
- **PASSED** — `mvn -o -B package` ajratilgan build papkasida, JDK 21 orqali Java 17 targetiga. Asosiy `target` papkasida yozish ruxsati bilan bog‘liq xato qaytdi.
- **PASSED** — ajratilgan PostgreSQL 17 bazasiga `20261229_electronic_payment_settings.sql` migratsiyasi. Sintetik skrinshot, naqd va reviewer to‘lov yozuvlari saqlanishi, `SCREENSHOT` boshlang‘ich holati, naqd to‘lovni o‘chirishga DB taqiqi, yagona sozlama yozuvi, muddatidan oldin faollashtirishga DB taqiqi va shifrlangan maydonning saqlanishi tekshirildi.
- **PASSED** — Java AES-GCM shifrlashni mustaqil ochish, tasodifiy nonce va naqd to‘lovni o‘chirishga servis taqiqi.
- **MOCK TESTED** — `ElectronicPaymentSettingsService` uchun sozlama va bank karta repositorylari almashtirilib, UZCARD/HUMO qabul qilinishi, VISA rad etilishi, saqlanadigan qiymatlar va muddatidan oldin faollashtirish taqiqi tekshirildi.
- **NOT TESTED** — Spring/JPA orqali real PostgreSQLga sozlamani saqlash va parallel DB ulanishlarida blokirovka. Muhitning TCP cheklovi localhost ulanishini rad etdi (10013). SQL sinovlari PostgreSQLning single-user rejimida o‘tkazildi.
- 0-bosqichdagi to‘liq API, recovery, brauzer va qurilma regressiyalari ochiq.

## Oson Market 1.2 — ADMIN to‘lov API

- Yetti ADMIN amali qo‘shildi. Endpoint shartnomasi va JSON namunalari PROJECT_MASTER.md da.
- **PASSED** — ajratilgan papkada `mvn -o -B package`, Java 17 target.
- **MOCK TESTED** — Spring MVC, haqiqiy SecurityConfig va sinov JWT imzosi bilan yetti endpoint. Sozlama, karta, foydalanuvchi va refresh sessiya ma’lumotlari uchun test almashtirgichlari ishlatildi. 401/403, ADMIN uchun muvaffaqiyatli javob, 400/409 validatsiyasi, kalitni saqlash/almashtirish, AES-GCM bilan mustaqil tekshiruv, javob va logda sir yo‘qligi hamda tayyorlik tekshirildi.
- 1.1 Spring/JPA saqlash va parallel DB sinovlari, shuningdek 0-bosqich regressiyalari ochiq.

## Oson Market 2.1 — HamyonAPI ichki create

- Ichki POST client va to‘lov yaratish servisi qo‘shildi. Buyurtma egasi tekshiriladi, summa mavjud qoldiqdan olinadi, rekvizitlar javobdagi qiymatlar tekshirilgach qaytariladi. HAMYON_API faollashuvi bloklangan.
- **PASSED** — Maven package, Java 17 target. **PASSED** — ajratilgan PostgreSQL 17 single-user rejimida `20261230_hamyon_payment_attempts.sql` hamda idempotency, bir do‘konning bir xil summasi va noaniq urinish blokirovkasi tekshirildi.
- **MOCK TESTED** — JDK HttpClient transporti, JdbcTemplate va tranzaksiya menejeri test almashtirgichlari orqali form parametrlari, javob va muddat, aniq summa, karta va provayder nomuvofiqligi, credential va API xatolari, timeout, sirni xato matniga chiqarmaslik hamda timeoutdan keyin qayta yubormaslik tekshirildi.
- **NOT TESTED** — localhost mock HTTP server bilan socket orqali ishlash. Windows TCP loopback ulanishini rad etdi. Haqiqiy HamyonAPI so‘rovi bajarilmadi. 1.1 Spring/JPA va parallel PostgreSQL, oldingi brauzer sinovlari hamda 0-bosqich regressiyalari ochiq.

## Oson Market 2.2 — Individual urinish va FIFO navbat

- Mavjud urinish jadvali foydalanuvchi, FIFO navbati, mahalliy rezerv, tekshiruv sabablari hamda tasdiqlangan vaqt maydonlari bilan kengaytirildi. Muddati tugagan provider urinishlari `REVIEW`da mos summani band qiladi.
- **PASSED** — Maven package Java 17 target. **PASSED** — ajratilgan PostgreSQL 17 single-user klonida migratsiya, FIFO, turli summalarga birgalikda rezerv, boshqa Shop ID orqali bir xil karta blokirovkasi, bir xil kalitning noyobligi, navbatdan chiqish, bekor qilingan buyurtma, muddati tugagan va noma’lum urinishlar, hamda jarayon qayta ochilganda saqlangan holat tekshirildi. Test konfiguratsiyasi faqat sintetik klonda ishlatildi.
- **MOCK TESTED** — JdbcTemplate test almashtirgichi yordamida navbat o‘rni, 100 soniya qoldiq, noma’lum holatda taxminsiz javob, egasi bo‘yicha so‘rov va rezervning vaqti tekshirildi.
- **NOT TESTED** — bir nechta bir vaqtli PostgreSQL/JPA sessiyasi. Windows localhost TCP ulanishini rad etganligi sababli SQL tekshiruvlar ketma-ket single-user sessiyalarida bajarildi. 1.1, 2.1 va 0-bosqichning boshqa ochiq sinovlari saqlandi.

## Oson Market 2.3 — Status API va avtomatik tekshirish

- Ichki polling, umumiy so‘rov oralig‘i, lease, backoff va doimiy taymer qo‘shildi. Provider holatlari va vaqtlarini saqlash uchun `20270101_hamyon_payment_status.sql` yaratildi.
- **PASSED** — Maven package (Java 17 target), ajratilgan PostgreSQL migratsiyasi, muddati tugagan pending holati, stale lease rad etilishi, kechikkan paid/cancel tekshiruvi, FIFO bandligi va qayta ochilganda saqlangan holat.
- **MOCK TESTED** — HttpClient va JdbcTemplate test almashtirgichlari bilan pending/paid/cancel, mos kelmaydigan ma’lumot, taymer chegarasi, timeout, HTTP 429, lease oldindan commit qilinishi va bekor qilishning egasi/to‘langanlik tekshiruvi.
- **BLOCKED** — POST cancel transporti. Ochiq rasmiy qo‘llanmada endpoint mavjud, parametrlar va javob formati yo‘q.
- **NOT TESTED** — real provayder, parallel PostgreSQL/JPA ulanishlari va to‘liq restart integratsiyasi. Windows loopback avvalgi sinovda rad etilgan. Oldingi ochiq sinovlar saqlandi.

## Oson Market 2.4 — HamyonAPI webhook

- `20270102_hamyon_webhook_receipts.sql` callback receipt va tekshiruv talabini mavjud urinish jadvaliga qo‘shdi.
- **PASSED** — Maven package Java 17 target. Ajratilgan PostgreSQL 17 da migratsiya, callback receipt, davom etayotgan polling javobida kutayotgan callback talabi saqlanishi, terminal provider holatlari va FIFO bandligi tekshirildi.
- **MOCK TESTED** — haqiqiy Spring MVC/Security va JDBC test almashtirgichi bilan prepare/complete, to‘g‘ri/noto‘g‘ri imzo, summa va identifikatorlar, takroriy callback, aniq autentifikatsiya istisnolari va reviewer filtri.
- **BLOCKED** — avtomatik moliyaviy tasdiqlash, UZ/RU muvaffaqiyat xabari va navbatni bo‘shatish. Mavjud provider ma’lumotida bank operatsiyasi egasini mustaqil ajratish imkoni tasdiqlanmagan.
- **NOT TESTED** — haqiqiy HamyonAPI webhook kontrakti, parallel PostgreSQL/JPA sessiyalari, yakuniy tasdiqlash, tizim xabari deduplikatsiyasi va xabar xatosidan tiklanish. Cancel API kontrakti va oldingi sinovlar ochiq.

## Oson Market 2.5 — HamyonAPI xavfsizligi

- Yangi ADMIN o‘qish API’si va PostgreSQL guard qo‘shildi. 3.1–3.3 shartnomasi va provayder savollari alohida hujjatda.
- **PASSED** — Maven package va sintetik PostgreSQL’da migratsiya, CONFIRMED/RELEASED bloklari hamda FIFO bandligi.
- **MOCK TESTED** — status javobi, summa toifalari, 100 soniyali muddat, timeout va retry.
- **BLOCKED** — bank operatsiyasini mustaqil ajratish dalili mavjud bo‘lmagani sababli atomar tasdiqlashning ledger va xabar oqimi. **NOT TESTED** — parallel PostgreSQL/JPA, real provayder va ADMIN marshrutining HTTP integratsiyasi. Oldingi ochiq sinovlar saqlandi.

## Oson Market 3.1

- **PASSED** — Maven package (Java 17), frontend TypeScript/lint va Vite build.
- **MOCK TESTED** — Spring MVC orqali 5 marshrut, JWT egasini servisga yetkazish, idempotency kaliti, o‘nlik summa, 409 va 503. Chrome komponent sinovida skrinshot va naqd tanlovi, backend HamyonAPI’ni rad etganda yashirish, ruxsat bilan urinish ochish va REVIEW’ni tekshiruv sifatida ko‘rsatish.
- **NOT TESTED** — real PostgreSQL/JPA, real provayder va to‘liq foydalanuvchi oqimi. Oldingi ochiq sinovlar saqlandi.

## Oson Market 4.1

- **PASSED** — Maven package, TypeScript (`npm run lint`), Vite build va diff tekshiruvi. Ajratilgan PostgreSQL fixture’da `20270104_hamyon_admin_updates.sql`, vaqt triggeri va ADMIN SQL proyeksiyalari tekshirildi.
- **MOCK TESTED** — Spring MVC va amaldagi Spring Security zanjiri, JWT dekoderi va JDBC fixture bilan. Anonim 401, USER 403, ADMIN 200, eski DTO, urinish DTO’si, noto‘g‘ri status va urinish eksporti uchun 400.
- **MOCK TESTED** — Chrome 375 va 1262 px, RU/UZ. Skrinshot arizasi paneli, HamyonAPI REVIEW va paid, maskalangan karta, tafsilotlar, bo‘sh qidiruv natijasi va 403.
- **NOT TESTED** — to‘liq Spring/JDBC oqimi (mahalliy socket ruxsati) va real provayder. Oldingi ochiq sinovlar saqlandi.

## Oson Market 4.2

- **PASSED** — Maven package, TypeScript (`npm run lint`), Vite build va diff tekshiruvi.
- **PASSED** — ajratilgan PostgreSQL sintetik fixture. Sana va tizim filtrlari, mavjud ledger bo‘yicha tasdiqlangan tushum, naqd to‘lov, qaytarim va reversallar, reviewer yozuvlari va tasdiqlanmagan HamyonAPI urinishlarining daromaddan istisnosi tekshirildi.
- **MOCK TESTED** — amaldagi Spring Security va Spring MVC, JWT dekoderi va JDBC fixture bilan. Anonim 401, USER 403, ADMIN 200, statistika tizim filtri uchun 400 validatsiyasi va tekshiruv DTO’si tekshirildi.
- **MOCK TESTED** — Chrome 375 va 1262 px, RU/UZ. Statistika kartalari, sana va tizim filtrlari, dalil turlari, cursor pagination, bo‘sh natija, 403 va retry tekshirildi.
- **NOT TESTED** — to‘liq Spring/JDBC integratsiyasi va real provayder. Oldingi ochiq sinovlar saqlandi. Yangi migratsiya kiritilmadi.

## Oson Market 6.1.1

- **PASSED** — backend Maven package (Java release 17), website va Android TypeScript/lint hamda Vite build. Capacitor Android sync ajratilgan `work/stage611-android` nusxasida bajarildi.
- **FAILED** — Java localhost TCP ulanishi ish muhiti ruxsatlari sabab `Permission denied: getsockopt` qaytardi. Gradle main JVM va bevosita JDK 21 javac bilan kompilyatsiya hamda DEX bosqichlari o‘tildi. Yakuniy `validateSigningDebug` ajratilgan Android home ichida vaqtinchalik debug keystore yaratishda yozish xatosini qaytardi. APK olinmadi.
- JDK 21, Gradle Wrapper 8.14.3, Android SDK 36 va AAPT2 mavjudligi tekshirildi. Versiyalar o‘zgartirilmadi. Production imzolash sozlamalariga tegilmadi.
- **NOT TESTED** — debug APK va Android qurilma regressiyalari ochiq. Boshqa oldingi ochiq sinovlar saqlandi. Foydalanuvchi ko‘rsatmasi bilan build sinovlari to‘xtatildi.

## Oson Market 6.1.2.1

- **PASSED** — Maven package, Website va Android TypeScript/lint/Vite build, Git diff tekshiruvi.
- **PASSED** — ajratilgan PostgreSQL’da ADMIN o‘z buyurtmasini topishi va boshqa mijoz topmasligi. 2.2 regressiyasida bir xil summa navbati, turli summa parallelligi va restart fixture’lari o‘tdi.
- **MOCK TESTED** — Java/Spring recovery status GET/OPTIONS, CORS, marker va 503 gate, 300 soniyalik server muddati hamda noaniq holatlarda yangi urinish bloklari.
- **MOCK TESTED** — Chrome’da Website va Android oqimlari. Navbatdan chiqib yangi UUID va idempotency kaliti bilan qaytish, 5 daqiqalik taymer va reload, summa/karta nusxalash, avtomatik WebSocket va polling, REVIEW uchun muvaffaqiyatni ko‘rsatmaslik.
- **NOT TESTED** — haqiqiy Android WebView, Nginx vhost, production va real HamyonAPI. Provider bekori yoki expiry bank darajasida yarashtirilguncha band urinishlar ochilmaydi. Avvalgi ochiq sinovlar saqlandi.

## Lokal to‘lov migratsiyalariga tayyorgarlik

Maven package va izolatsiyalangan PostgreSQL sinovi o‘tdi. Sintetik 11 to‘lov va capture saqlandi, eski tasdiqlangan to‘lov summasini o‘zgartirish bloklandi. Tiklangan haqiqiy lokal bazada migratsiya qo‘llanmadi va servislar ishga tushirilmadi. Avvalgi ochiq sinovlar saqlandi.

## Lokal ADMIN to‘lov sahifasi

Website lint/build va Vite dev/prod API manzillari sinovi o‘tdi. Haqiqiy Chrome ish muhitida `ERR_NETWORK_ACCESS_DENIED`, PostgreSQL esa `10013` qaytardi. Backend 8080 va ish jarayoni loglari mavjud muhitdan aniqlanmadi. API 200, tiklangan bazadagi migratsiyalar, kalit mosligi va sahifa yuklanishi tasdiqlanmadi.

## IntelliJ lokal Run va Debug

Maven package, Website lint/build va Vite 3000 bind o‘tdi. IDE rejimidagi backend to‘g‘ri `postgres` va `osonmarket_local_test` maqsadigacha yetdi, lekin lokal tarmoq ruxsati PostgreSQL uchun 10013 va JVM uchun 08001 bilan bloklandi. Chrome jarayoni so‘raldi, to‘liq localhost sahifasi tasdiqlanmadi. Tiklangan bazadagi migratsiyalar qayta qo‘llanmadi. Ochiq sinovlar saqlandi.

## Mavjud IntelliJ Run konfiguratsiyasi

IDE so‘nggi ochilgan loyiha `integration-stage0/backend` ekani va tanlangan konfiguratsiyada ilgari profil yo‘qligi tekshirildi. Yangi qiymatlar XML’dan qayta o‘qildi. Lokal PostgreSQL TCP ulanishi 10013 sabab bloklandi. Noutbuk ekranidagi Run, Debug va Chrome sinovlari tasdiqlanmadi.

## IntelliJ lokal migratsiya tasdig‘i

Foydalanuvchi logi lokal PostgreSQL ulanishi muvaffaqiyatli bo‘lganini va yettita obyekt yetishmaganini ko‘rsatdi. Maven build va 11 ta sintetik to‘lovli PostgreSQL migratsiya sinovi o‘tdi. Haqiqiy bazaga migratsiya qo‘llanishi tasdiqlanmadi.

## Lokal 42P07 tuzatishi

42P07 bo‘yicha oldindan mavjud jadval va ustunli PostgreSQL fixture’da 11 to‘lov, capture va Hamyon sozlamasi saqlandi. Maven build o‘tdi. Haqiqiy lokal DB natijasi ochiq.

## 2026-12-04 — Qayta qurish holati

PASSED:
- Lokal backend va website ishga tushdi.
- HamyonAPI konfiguratsiyasi saqlandi.
- Haqiqiy create so'rovi rekvizitlarni qaytardi.
- 1000 UZS haqiqiy to'lov providerda paid bo'ldi.
- Status API paid va cancel javoblari olindi.
- Backend, frontend va mobile Git patchlari saqlandi.
- PostgreSQL dump: 197914410 bayt.
- 67 ta Git kuzatmayotgan fayl zaxiralandi.

OPEN:
- paid holati REVIEW bo'lib qolmoqda.
- cancel holati REVIEW bo'lib qolmoqda.
- FIFO navbati cheksiz kutmoqda.
- Qayta to'lash bloklangan.
- Cancel POST kontrakti tasdiqlanmagan.
- Moliyaviy yakunlash ishlamaydi.
- Haqiqiy webhook sinovi yakunlanmagan.
- Android yakuniy sinovi bajarilmagan.

Lokal o'zgarishlar:
- GoogleLoginExchange: localhost callback.
- BrevoMailer: lokal auth email ruxsati.
- ElectronicPaymentSettingsService: lokal aktivatsiya.
- HamyonApiClient: haqiqiy API rejimi.
- HamyonPaymentCreationService: diagnostika.
- hamyonSettings.css: modal dizayni.
- Lokal DB: HAMYON_API aktivatsiya cheklovi yangilandi.

Muhit:
- Backend: localhost:8080
- Website: localhost:3000
- PostgreSQL: osonmarket_local_test

Zaxira: OsonMarket-Hamyon-20261204-225051
Zaxiradan tiklash hali sinalmagan.
Maxfiy sozlamalar zaxiraga kiritilmagan.
Yangi kod hali yozilmagan.

## HamyonAPI qayta qurish — 3.3
- Queue, Status, Creation, Controller, Webhook va AdminPaymentReviewService o'rganildi.
- Vaqtinchalik HAMYON-DIAG diagnostikasi olib tashlandi.
- Mavjud moliyaviy tarix va himoyalar saqlandi.
- Keyingi vazifa: mijoz to'lov holatlarini qayta boshqarish.
- Cancel kontrakti va bank dalili masalasi ochiq.
- Build sinovi hali bajarilmagan.

## HamyonAPI qayta qurish — 3.4
- HamyonOrderPaymentPanel.tsx yangilandi.
- Rekvizitlarni avtomatik olish qo'shildi.
- Action so'rovlariga 20 soniyalik timeout qo'shildi.
- Mijoz interfeysidan HamyonAPI nomi olib tashlandi.
- Doimiy yangilanish animatsiyasi cheklandi.
- Qo'lda rekvizit olish zaxira imkoniyati saqlandi.
- Moliyaviy himoyalar o'zgartirilmadi.
- Android hali yangilanmagan.
- Build va browser sinovlari kutilmoqda.

## HamyonAPI qayta qurish — 3.6
- Frontend Vite build muvaffaqiyatli: 3741 modul, 7.91 soniya.
- 20270105_hamyon_payment_lifecycle.sql yaratildi.
- Provider bekor qilish holatini qayd etish ustuni qo'shildi.
- Migratsiya hali bazaga qo'llanmagan.
- Eski migratsiyalar va moliyaviy himoyalar saqlandi.
- Keyingi vazifa: status servisini yangi mexanizmga ulash.
- Cancel API kontrakti va bank atributsiyasi ochiq.

## HamyonAPI qayta qurish — 3.7
- HamyonPaymentStatusService.java yangilandi.
- Tasdiqlangan cancel holatining kuzatilgan vaqti saqlanadi.
- SQL parametrlari moslashtirildi.
- Moliyaviy himoyalar saqlandi.
- Migratsiya hali bazaga qo'llanmagan.
- Backend kompilyatsiyasi va integratsiya sinovlari kutilmoqda.
- Keyingi qadam: mahalliy migratsiyani qo'llash.

## HamyonAPI qayta qurish — 3.8
- 20270105 migratsiyasi mahalliy osonmarket_local_test bazasiga qo'llandi.
- Mavjud to'lov yozuvlari va moliyaviy himoyalar saqlandi.
- Production bazasiga tegilmadi.
- Keyingi qadam: backend kompilyatsiyasi va status sinovlari.
- Navbatni xavfsiz bo'shatish va avtomatik tasdiqlash hali yakunlanmagan.

## HamyonAPI qayta qurish — 3.9
- IntelliJ IDEA Maven compile: BUILD SUCCESS.
- 269 Java fayli, Java 17, 48.483 soniya.
- Kompyuterda mvn va mvnw mavjud emas.
- Maven amallari IntelliJ IDEA orqali bajariladi.
- Kompilyatsiya muvaffaqiyatli, testlar hali bajarilmagan.
- Keyingi vazifa: backend to'lov lifecycle va navbat mexanizmi.
- Production o'zgartirilmagan.

## HamyonAPI V2 — 1.1
- Eski integratsiyani yamash to'xtatildi.
- Backend, Website, Android va ADMIN qismlari qayta quriladi.
- Eski HamyonAPI fayllari alohida arxivlandi.
- Boshqa to'lov tizimlari va moliyaviy tarix saqlanadi.
- Premium Light Mode, responsive, UZ/RU dizayn.
- Production, push va deploy taqiqlangan.
- Maven amallari IntelliJ IDEA orqali bajariladi.
- Keyingi qadam: eski integratsiya bog'lanishlarini ajratish.

## HamyonAPI V2 — 2.1
- Yangi payment.hamyon paket strukturasi yaratildi.
- client/HamyonClient.java yaratildi.
- POST /payment/create va GET /payment/status.
- HTTP timeout, UTF-8 encoding, redirect himoyasi.
- Maxfiy kalitlar kodga yozilmagan.
- Avtomatik create retry mavjud emas.
- PowerShell fayl manzili xatosi tuzatildi.
- Yangi client hali Spring tizimiga ulanmagan.
- Kompilyatsiya va API sinovlari kutilmoqda.
- Keyingi bosqich: DTO, javob validatsiyasi va webhook xavfsizligi.
- Yangi zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 — 2.2
- HamyonPaymentState yaratildi.
- HamyonProviderState yaratildi.
- HamyonStatusResponse DTO yaratildi.
- HamyonResponseValidator yaratildi.
- Payment ID, order ID, shop ID va summa validatsiyasi.
- pending, paid, cancel statuslari alohida boshqariladi.
- created_at va paid_at tekshiriladi.
- PAID provayder holati, CONFIRMED moliyaviy holat.
- Yangi komponentlar hali tizimga ulanmagan.
- Kompilyatsiya va testlar kutilmoqda.
- Keyingi bosqich: create javobi va webhook xavfsizligi.
- Baza, production va boshqa to'lov tizimlari o'zgartirilmadi.
- Zaxira yaratilmadi.

## HamyonAPI V2 — 2.3
- HamyonSignatureVerifier yaratildi.
- HamyonWebhookRequest DTO yaratildi.
- HamyonAPI MD5 imzo formulasi saqlandi.
- Constant-time signature comparison.
- Takroriy form parametrlari rad etiladi.
- Summa, UUID va status validatsiyasi.
- Maxfiy ma'lumotlar toString orqali chiqarilmaydi.
- Webhook statusi mustaqil API javobi bilan tekshirilishi kerak.
- Yangi komponentlar hali Spring tizimiga ulanmagan.
- Kompilyatsiya va testlar kutilmoqda.
- Keyingi bosqich: create response validatsiyasi.
- Baza va production o'zgartirilmadi.
- Zaxira yaratilmadi.

## HamyonAPI V2 — 2.4
- HamyonCreateResponse DTO yaratildi.
- HamyonCreateValidator yaratildi.
- Payment ID va karta rekvizitlari tekshiriladi.
- Javobda mavjud summa va order ID tekshiriladi.
- To'lov muddati 300 soniyadan oshmaydi.
- Karta raqami toString orqali chiqarilmaydi.
- Provider expiry parsing va status orqali binding hali ulanmagan.
- Kompilyatsiya va integratsiya testlari kutilmoqda.
- Keyingi bosqich: database repository va lifecycle.
- Baza, production va boshqa to'lov tizimlariga tegilmadi.
- Zaxira yaratilmadi.

## HamyonAPI V2 — 2.5
- service/HamyonLifecycle.java yaratildi.
- To'lov holatlari orasidagi o'tish qoidalari yozildi.
- CONFIRMED holati qayta o'zgartirilmaydi.
- Provider PAID va moliyaviy CONFIRMED ajratildi.
- UNKNOWN va EXPIRED avtomatik muvaffaqiyatsiz deb belgilanmaydi.
- CANCELLED mijoz holati, moliyaviy reconciliation alohida.
- Rekvizitlar faqat PENDING holatida va amaldagi muddatda ko'rsatiladi.
- Database repository va tranzaksion himoya hali ulanmagan.
- Kompilyatsiya va testlar kutilmoqda.
- Keyingi bosqich: database schema va repository.
- Production o'zgartirilmadi.
- Zaxira yaratilmadi.

## HamyonAPI V2 — 3.1
- 20270106_hamyon_v2.sql yaratildi.
- Yangi hamyon_v2_payments jadvali.
- Yangi hamyon_v2_events tarix jadvali.
- FIFO queue sequence.
- Idempotency va unique provider payment ID.
- Bir xil summa uchun shop va destination himoyasi.
- Har xil summalarda parallel ishlash imkoniyati.
- Reconciliation holati alohida saqlanadi.
- Eski jadvallar o'zgartirilmadi.
- Migratsiya hali bajarilmadi.
- Moliyaviy ledger integratsiyasi hali yozilmagan.
- Keyingi bosqich: repository va tranzaksion navbat.
- Production, push, deploy va zaxira bajarilmadi.

## HamyonAPI V2 — 3.2
- 20270107_hamyon_v2_queue.sql yaratildi.
- Tranzaksion FIFO navbat funksiyasi yozildi.
- Bir xil shop yoki destination va summa uchun navbat.
- Har xil summalarda parallel ishlash.
- Advisory transaction lock.
- Rezervatsiya muddati 120 soniya.
- Muddati tugagan to'lov EXPIRED holatiga o'tadi.
- Navbat o'zgarishlari event tarixiga yoziladi.
- Noaniq moliyaviy holatlar himoyasi saqlandi.
- Buyurtma va summa validatsiyasi repository qatlamida ulanadi.
- Eski va yangi integratsiya parallel faollashtirilmaydi.
- SQL hali bazaga qo'llanmagan va sinovdan o'tmagan.
- Keyingi bosqich: repository va atomik to'lov yaratish.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 — 3.3
- V2 database migratsiyalari mahalliy bazaga qo'llandi.
- Database: osonmarket_local_test.
- hamyon_v2_payments jadvali yaratildi.
- hamyon_v2_events jadvali yaratildi.
- FIFO navbat funksiyasi yaratildi.
- Migratsiyalar yagona tranzaksiyada bajarildi.
- Eski moliyaviy yozuvlar o'chirilmadi.
- Repository va service integratsiyasi kutilmoqda.
- Production o'zgartirilmadi.
- Zaxira yaratilmadi.
- Keyingi bosqich: Java repository.

## HamyonAPI V2 — 3.4
- HamyonPayment modeli yaratildi.
- HamyonPaymentRepository yaratildi.
- PostgreSQL bilan JdbcTemplate orqali bog'lanish.
- Owner va order ID bo'yicha to'lov qidirish.
- Idempotency key bo'yicha qidirish.
- SELECT FOR UPDATE tranzaksion himoyasi.
- RESERVED -> CREATING atomik o'tishi.
- UNKNOWN va REVIEW uchun himoyalangan transition.
- Holat o'zgarishi va event tarixi yagona tranzaksiyada.
- FIFO SQL funksiyasiga Java bog'lanishi.
- Moliyaviy tasdiqlash uchun alohida metod talab qilinadi.
- Repository hali payment service va controllerga ulanmagan.
- Kompilyatsiya va testlar kutilmoqda.
- Keyingi bosqich: to'lov yaratish va buyurtma validatsiyasi.
- Eski moliyaviy tarix saqlandi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 — 3.5
- HamyonV2OrderGuard.java yaratildi.
- Buyurtma egasi tekshiriladi.
- Buyurtma tranzaksion lock orqali himoyalanadi.
- Reviewer test buyurtmalari chiqarib tashlanadi.
- Faqat UZS valyutasi qabul qilinadi.
- Qolgan summa va pending to'lovlar hisoblanadi.
- Ortiqcha va manfiy summa rad etiladi.
- Mavjud OrderPaymentTerms mexanizmi saqlandi.
- Guard umumiy payment paketida joylashtirildi.
- V1/V2 aktiv to'lovlar nazorati hali ulanmagan.
- Kompilyatsiya va testlar kutilmoqda.
- Keyingi bosqich: konfiguratsiya va to'lov yaratish servisi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 — 3.6
- HamyonV2ConfigurationService yaratildi.
- HamyonV2Config yaratildi.
- Mavjud ADMIN konfiguratsiyasi bilan bog'lanish.
- Shop ID va AES/GCM Shop Key mexanizmi saqlandi.
- Mavjud karta shifrlash mexanizmi saqlandi.
- Karta holati, provider, valyuta va summa limitlari tekshiriladi.
- Maxfiy kalit close() orqali tozalanadi.
- HamyonClient Spring Bean sifatida ro'yxatga olindi.
- V2 default holatda o'chirilgan.
- app.hamyon-v2-enabled flag hali faollashtirilmadi.
- Faqat local-test muhiti uchun ruxsat.
- V1/V2 cutover va faol to'lovlar nazorati kutilmoqda.
- Kompilyatsiya va testlar bajarilmagan.
- Keyingi bosqich: atomik to'lov yaratish servisi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 — 3.7
- HamyonRequestService.java yaratildi.
- Buyurtma, konfiguratsiya va repository birlashtirildi.
- Atomik payment request va FIFO navbat.
- Idempotency himoyasi.
- Bitta buyurtma uchun takroriy faol to'lov taqiqlanadi.
- Eski V1 noaniq to'lovlari bilan to'qnashuv tekshiriladi.
- Payment request event tarixiga yoziladi.
- Shop Key ishlatilgandan keyin tozalanadi.
- Tashqi payment/create hali ulanmagan.
- V1/V2 cutover hali bajarilmagan.
- Kompilyatsiya va integratsiya testlari kutilmoqda.
- Keyingi bosqich: tashqi API orqali to'lov yaratish.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 3.8
- HamyonV2CreationService.java yaratildi.
- Mavjud HamyonApiClient transporti qayta ishlatildi.
- Haqiqiy payment/create integratsiyasi.
- Provider order_id sifatida attempt UUID ishlatiladi.
- API chaqiruvidan oldin CREATING saqlanadi.
- HTTP so'rov database tranzaksiyasidan tashqarida.
- Provider payment ID va expiry atomik saqlanadi.
- Maksimal to'lov muddati 300 soniya.
- Xatolikda UNKNOWN holati va moliyaviy himoya.
- Takroriy POST avtomatik bajarilmaydi.
- Shop Key ishlatilgandan keyin tozalanadi.
- V2 controller va webhook hali ulanmagan.
- PENDING rekvizitlarini qayta tiklash hali yozilmagan.
- V1/V2 cutover majburiy.
- V2 faollashtirilmadi.
- Keyingi bosqich: Maven compile va xatolarni tuzatish.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 3.9 / 4.1
- 3.9 Maven BUILD SUCCESS.
- 286 Java source files, Java 17, 14.313 seconds.
- Unit va integration testlar bajarilmagan.
- HamyonV2WebhookService.java yaratildi.
- Prepare va complete webhook validatsiyasi.
- MD5 signature va constant-time comparison.
- Shop ID, payment ID, attempt UUID va summa tekshiruvi.
- Takroriy webhook eventlardan himoya.
- Webhook qabul qilish va event yagona tranzaksiyada.
- Provider ID hali bog'lanmagan complete uchun HTTP 503.
- Webhook asosida bevosita moliyaviy tasdiqlash bajarilmaydi.
- Controller hali V2 servisiga ulanmagan.
- Prepare provisional ID va UNKNOWN recovery kutilmoqda.
- Keyingi bosqich: provider status verification va webhook routing.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 4.2
- HamyonV2StatusService.java yaratildi.
- Haqiqiy payment/status integratsiyasi.
- Payment ID, order ID, shop ID va summa tekshiruvi.
- Provider vaqt qiymatlari tekshiriladi.
- PAID, CANCELLED, EXPIRED va REVIEW holatlari.
- Kechikkan to'lov REVIEW holatiga o'tadi.
- HTTP 429 va Retry-After hisobga olinadi.
- V1 bilan umumiy provider status so'rov limiti.
- Moliyaviy reconciliation himoyasi saqlandi.
- Ledger tasdiqlash hali ulanmagan.
- Scheduler, retry lease va webhook routing kutilmoqda.
- V2 faollashtirilmadi.
- Kompilyatsiya va funksional testlar kutilmoqda.
- Keyingi bosqich: webhook routing va status retry.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 4.3
- HamyonWebhookController yangilandi.
- HamyonV2Scheduler yaratildi.
- Prepare va complete URL manzillari saqlandi.
- V1 va V2 webhook routing qo'shildi.
- V2 webhook receipt bazaga saqlanadi.
- Provider tekshiruvi scheduler orqali bajariladi.
- Scheduler intervali 5 soniya.
- Status qayta tekshirish oralig'i kamida 30 soniya.
- FIFO navbat avtomatik yangilanadi.
- V2 default holatda o'chirilgan.
- Moliyaviy ledger integratsiyasi hali bajarilmagan.
- Status lease va kengaytirilgan retry himoyasi kutilmoqda.
- V1/V2 cutover hali bajarilmagan.
- Kompilyatsiya va funksional testlar kutilmoqda.
- Keyingi bosqich: moliyaviy tasdiqlash mexanizmi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 4.4.2
- 20270108_hamyon_v2_ledger.sql yaratildi.
- Hamyon attempt va payment o'rtasida unique bog'lanish.
- Hamyon attempt va capture o'rtasida unique bog'lanish.
- ADMIN va HAMYON_API tasdiqlash manbalari ajratildi.
- Soxta ADMIN ID va bank reference ishlatilmaydi.
- Mavjud ADMIN tasdiqlash talablari saqlandi.
- Hamyon capture uchun alohida validation trigger.
- Summa, valyuta, destination va provider status tekshiriladi.
- Reconciliation talab qilinadigan to'lov capture qilinmaydi.
- Mavjud moliyaviy triggerlar saqlandi.
- SQL hali bazaga qo'llanmagan.
- Java entity va settlement service integratsiyasi kutilmoqda.
- Provider paidAt bankning mustaqil tasdig'i emas.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 4.4.3
- Payment.java yangilandi.
- PaymentTransaction.java yangilandi.
- PaymentConfirmationSource.java yaratildi.
- ADMIN va HAMYON_API tasdiqlash manbalari.
- Hamyon attempt ID entitylarga bog'landi.
- ADMIN standart confirmation source sifatida saqlandi.
- SYSTEM tasdiqlash uchun nullable actor mapping.
- SQL darajasida ADMIN actor majburiyligi saqlanadi.
- Moliyaviy tarix immutable holatda saqlandi.
- SQL migratsiyasi hali qo'llanmagan.
- Settlement service va nullable actor compatibility kutilmoqda.
- Kompilyatsiya va testlar bajarilmagan.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 4.4.4
- 20270108_hamyon_v2_ledger.sql mahalliy bazaga qo'llandi.
- Database: osonmarket_local_test.
- ADMIN va HAMYON_API moliyaviy tasdiqlash manbalari ajratildi.
- Hamyon attempt uchun unique moliyaviy bog'lanish yaratildi.
- Capture validation trigger qo'shildi.
- Mavjud moliyaviy yozuvlar o'chirilmadi.
- Avtomatik settlement service hali ulanmagan.
- Kompilyatsiya va funksional testlar kutilmoqda.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 4.4.5
- 20270109_hamyon_v2_card.sql yaratildi va local DB ga qo'llandi.
- Bank card ID uchun foreign key qo'shildi.
- Faol to'lovlarda karta identifikatori majburiy.
- Bog'langan karta ID o'zgarishidan himoya.
- Destination account mosligi tekshiriladi.
- Java request va creation service hali moslashtirilmagan.
- Settlement service hali ulanmagan.
- V2 faollashtirilmadi.
- Kompilyatsiya va testlar kutilmoqda.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 4.4.6
- HamyonRequestService.java yangilandi.
- HamyonPaymentRepository.java yangilandi.
- HamyonV2CreationService.java yangilandi.
- Navbatga kirishda bank_card_id saqlanadi.
- Creation claim vaqtida karta ID mosligi tekshiriladi.
- Karta almashtirilganda eski attempt boshqa kartaga o'tmaydi.
- Mavjud shop va destination tekshiruvlari saqlandi.
- Kompilyatsiya va funksional testlar bajarilmagan.
- Keyingi bosqich: moliyaviy settlement service.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 4.4.7
- HamyonV2SettlementGuard.java yaratildi.
- Provider paid va complete webhook receipt talab qilinadi.
- To'lov va buyurtma transaction ichida lock qilinadi.
- Summa, valyuta, owner, karta va destination tekshiriladi.
- Kechikkan to'lov avtomatik tasdiqlanmaydi.
- Takroriy capture va legacy provider ID tekshiriladi.
- Reviewer buyurtmalari moliyaviy hisobdan ajratiladi.
- Provider tasdig'iga asoslangan avtomatik settlement tanlandi.
- Mustaqil bank tasdig'i mavjud emas.
- Settlement guard hali moliyaviy yozuv yaratmaydi.
- Settlement service, reconciliation va scheduler integratsiyasi qolgan.
- Kompilyatsiya va testlar bajarilmagan.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 4.4.8
- HamyonV2SettlementService.java yaratildi.
- Provider tasdig'idan moliyaviy capture yaratish.
- SYSTEM payment status history.
- HAMYON_API confirmation source.
- To'liq va qisman to'lovlarni hisoblash.
- Buyurtma holatini avtomatik yangilash.
- Mavjud elektron chek servisiga integratsiya.
- Mavjud chat tizim xabarlariga integratsiya.
- Unique attempt ID orqali takroriy capture himoyasi.
- Transaction rollback orqali atomarlik.
- CONFIRMED holatidan keyin FIFO navbatni yangilash.
- Nomuvofiq to'lovlarni REVIEW holatiga o'tkazish.
- Scheduler integratsiyasi hali bajarilmagan.
- Provider paidAt mustaqil bank tasdig'i emas.
- Card snapshot va nullable actor compatibility tekshirilishi kerak.
- Kompilyatsiya va funksional testlar bajarilmagan.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 4.4.9
- HamyonV2Scheduler.java yangilandi.
- Avtomatik settlement service ulandi.
- Scheduler har 5 soniyada ishlaydi.
- Provider status va settlement alohida boshqariladi.
- Bir siklda 10 tagacha PAID attempt tekshiriladi.
- Settlement xatosida 60 soniyalik retry.
- Moliyaviy transaction rollback himoyasi saqlanadi.
- Xatolar maxfiy ma'lumotlarsiz log qilinadi.
- Webhook va provider status tasdig'i talab qilinadi.
- Retry limit va admin reconciliation hali yakunlanmagan.
- Kompilyatsiya va funksional testlar kutilmoqda.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 4.5
- Maven compile: BUILD SUCCESS.
- 292 Java source files.
- Java release 17.
- Duration: 7.618 seconds.
- Compilation errors: 0.
- Date: 2026-12-05 00:03:11 +03:00.
- Funksional va moliyaviy testlar hali bajarilmagan.
- Keyingi bosqich: V2 Customer API.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 5.1
- HamyonV2CustomerService.java yaratildi.
- Customer request, status, leave va cancel boshqaruvi.
- Owner va order ID orqali access control.
- FIFO navbat pozitsiyasi.
- Database server vaqtiga asoslangan countdown.
- Frontend compatibility: PENDING -> OPEN.
- Reconciliation mavjud attempt qayta boshlanmaydi.
- WAITING va RESERVED holatidan xavfsiz chiqish.
- Provider cancellation contract tasdiqlanmagani sababli
  faol provider to'lovi majburan bekor qilinmaydi.
- Taxminiy kutish vaqti uydirilmaydi.
- Controller integratsiyasi va instructions restore qolgan.
- Kompilyatsiya va testlar bajarilmagan.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 5.2 va 5.3
- HamyonV2RestoreService.java yaratildi.
- HamyonCustomerPaymentController.java yangilandi.
- Mavjud customer API URL manzillari saqlandi.
- Owner, order va attempt ID tekshiriladi.
- PENDING attempt qayta tiklanganda yangi provider payment yaratilmaydi.
- Original expires_at saqlanadi.
- Karta attempt bank_card_id orqali olinadi.
- Complete webhook kelgandan keyin karta qayta ko'rsatilmaydi.
- Customer API javoblari no-store.
- V2 attempt routing feature flagdan mustaqil.
- V2 faol bo'lganda controller orqali V1 creation bloklanadi.
- V1 service-level cutover himoyasi hali qolgan.
- Karta rekvizitlarining immutable snapshot himoyasi qolgan.
- Sahifa reload uchun frontend active attempt restore qolgan.
- Webhook recovery va reconciliation yakunlanmagan.
- Kompilyatsiya va funksional testlar kutilmoqda.
- Keyingi bosqich: 5.4 Customer API compile, keyin ADMIN.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 5.4
- Maven compile: BUILD SUCCESS.
- Duration: 9.573 seconds.
- Customer Service, Restore Service va Controller kompilyatsiyadan o'tdi.
- Funksional testlar hali bajarilmagan.
- Keyingi bosqich: 6.1 ADMIN backend integratsiyasi.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 6.1
- AdminHamyonV2Controller.java yaratildi.
- GET /api/admin/hamyon-v2/overview
- GET /api/admin/hamyon-v2/attempts
- GET /api/admin/hamyon-v2/attempts/{attemptId}/events
- Navbat, faol va tasdiqlangan attempt monitoringi.
- Muammoli attemptlarni filterlash.
- Pagination va status filter.
- Webhook kelgan vaqtlarni ko'rsatish.
- Attempt event history.
- Karta raqamining faqat oxirgi 4 raqami.
- Reviewer buyurtmalari chiqarilmaydi.
- API javoblari no-store.
- Overview umumiy attempt monitoringi, sof daromad emas.
- Mavjud moliyaviy statistika va V1 controller saqlandi.
- ADMIN endpoint authorization tekshiruvi qolgan.
- Reconciliation boshqaruvi va umumiy statistika integratsiyasi qolgan.
- Kompilyatsiya va funksional testlar bajarilmagan.
- Keyingi bosqich: 6.2 ADMIN security va statistics.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 6.2
- SecurityConfig tekshirildi.
- /api/admin/** mavjud ADMIN authorization bilan himoyalangan.
- SecurityConfig o'zgartirilmadi.
- payment_ledger_entries va order_ledger_totals tekshirildi.
- Moliyaviy ledger formulalari saqlandi.
- AdminPaymentStatisticsController V1/V2 attempt hisobiga moslashtirildi.
- AdminPaymentTransactionsController V1/V2 tarixiga moslashtirildi.
- PAID, CANCELLED, EXPIRED, FAILED filterlari qo'shildi.
- Provider PENDING holati frontend uchun OPEN sifatida chiqariladi.
- Moliyaviy capture ikki marta hisoblanmasligi uchun ledger saqlandi.
- SQL runtime, ADMIN authorization va frontend filter testlari qolgan.
- V2 migratsiyalari mavjudligi ushbu querylar uchun majburiy.
- Keyingi bosqich: 6.3 ADMIN reconciliation.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 6.3
- AdminHamyonV2ReconciliationController.java yaratildi.
- POST /api/admin/hamyon-v2/attempts/{attemptId}/recheck
- ADMIN qayta tekshiruv so'rovini yuborishi mumkin.
- Mavjud scheduler orqali tekshiruv bajarilishi rejalashtiriladi.
- Provider HTTP global limit saqlanadi.
- STATUS_MISMATCH avtomatik tasdiqlanmaydi.
- Provider ID mavjud bo'lmagan attempt manual review talab qiladi.
- Moliyaviy yozuvlar bevosita o'zgartirilmaydi.
- CONFIRMED holati qayta tasdiqlanmaydi.
- Navbat majburan bo'shatilmaydi.
- Recheck uchun alohida timestamp va ADMIN actor audit qolgan.
- Scheduler eligibility va recheck rate limit yakuniy tuzatishni talab qiladi.
- Manual reconciliation hali to'liq yakunlanmagan.
- Kompilyatsiya va funksional testlar bajarilmagan.
- Keyingi bosqich: 6.4 ADMIN frontend integratsiyasi.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 6.4
- AdminHamyonV2Monitor.tsx yaratildi.
- AdminPaymentTransactionsPage.tsx yangilandi.
- HamyonAPI V2 monitoring tab qo'shildi.
- Overview, status filter, review filter va pagination.
- Har 15 soniyada avtomatik yangilanish.
- Sahifa yashirin bo'lganda davriy so'rov yuborilmaydi.
- Prepare va complete webhook vaqtlari.
- Provider status, attempt ID va hodisalar tarixi.
- ADMIN recheck API integratsiyasi.
- Takroriy tugma bosish himoyasi.
- UZ/RU, responsive Light Mode.
- V1 review tarixi va moliyaviy ledger saqlandi.
- Yangi V2 status tarjimalari qo'shildi.
- Ichki event va failure kodlari hali to'liq tarjima qilinmagan.
- Recheck so'rovi moliyaviy tasdiq hisoblanmaydi.
- Backend compile, frontend build va browser testlari qolgan.
- Keyingi bosqich: 6.5 ADMIN compile/build.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 6.5
- Backend Maven compile: BUILD SUCCESS.
- Java 17, 296 source files.
- Backend compile duration: 19.115 seconds.
- Frontend Vite build: SUCCESS.
- Frontend build duration: 2.37 seconds.
- 3742 modules transformed.
- TypeScript CHECK SUCCESS.
- ADMIN backend va frontend kompilyatsiyadan o'tdi.
- Runtime SQL, browser va moliyaviy testlar qolgan.
- Keyingi bosqich: 7.1 Website customer payment.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 7.2
- OrderPaymentPage.tsx yangilandi.
- HamyonOrderPaymentPanel.tsx yangilandi.
- hamyonOrderPayment.css yangilandi.
- V1 OPEN va V2 PENDING holatlari qo'llab-quvvatlanadi.
- PAID va FAILED holatlari uchun UZ/RU tarjimalari.
- PAID moliyaviy CONFIRMED sifatida ko'rsatilmaydi.
- Provider cancel tugmasi olib tashlandi.
- Karta, summa va valyuta tekshiruvi kuchaytirildi.
- Muddati tugagan rekvizitlarni nusxalash bloklandi.
- Mijoz interfeysida provider nomi yashirildi.
- To'lov summasi oldindan ko'rsatiladi.
- Responsive Light Mode dizayni.
- Screenshot va naqd to'lov kodlari saqlandi.
- Mavjud websocket, polling va idempotency saqlandi.
- Frontend build, TypeScript va browser testlari qolgan.
- API response contract va session recovery amaliy tekshirilishi kerak.
- Keyingi bosqich: 7.3 Website yakuniy tekshiruvi.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 7.3
- Website Vite BUILD SUCCESS.
- TypeScript CHECK SUCCESS.
- Build duration: 2.52 seconds.
- 3742 modules transformed.
- Website customer payment kodlari kompilyatsiyadan o'tdi.
- Vite ogohlantirishlari kritik emas.
- Browser, session recovery va real payment testlari qolgan.
- Keyingi bosqich: 8.1 Android va iOS integratsiyasi.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 8.2
- Mobile OrderPaymentPage.tsx yangilandi.
- Mobile HamyonOrderPaymentPanel.tsx yangilandi.
- Mobile hamyonOrderPayment.css yangilandi.
- V1 OPEN va V2 PENDING qo'llab-quvvatlanadi.
- PAID va FAILED uchun UZ/RU tarjimalari.
- PAID moliyaviy CONFIRMED hisoblanmaydi.
- Avtomatik rekvizit olish va 20 soniyalik timeout.
- Eskirgan rekvizitlarni ko'rsatish va nusxalash bloklandi.
- Karta, summa va valyuta validatsiyasi.
- Tasdiqlanmagan provider cancel tugmasi olib tashlandi.
- Mijoz interfeysida HamyonAPI nomi yashirildi.
- To'lov summasi oldindan ko'rsatiladi.
- Light Mode, 48px touch targets va responsive dizayn.
- Capacitor appStateChange va native back listener saqlandi.
- Offline, foreground, websocket va polling saqlandi.
- Screenshot, cash va native clipboard kodlari saqlandi.
- Mobile build va TypeScript tekshiruvi qolgan.
- Android APK, iOS native va haqiqiy qurilma sinovlari qolgan.
- Keyingi bosqich: 8.3 Mobile compile.
- V2 faollashtirilmadi.
- Zaxira, push va deploy bajarilmadi.

## HamyonAPI V2 - 7.4.1
- Website to'lov xatosi ustuvor vazifa qilindi.
- Mobile ishlari vaqtincha to'xtatildi.
- V1 tranzaksiyasi UNKNOWN/TIMEOUT holatida.
- V2 jadvalida tranzaksiya mavjud emas.
- HamyonApiClient HTTP timeout 10 dan 25 soniyaga oshirildi.
- HTTP status, elapsed time va exception type loglari qo'shildi.
- Shop key, karta raqami va response body loglanmaydi.
- Avtomatik create retry qo'shilmadi.
- Eski UNKNOWN tranzaksiyasi saqlandi.
- Timeout asl sababi hali tasdiqlanmagan.
- V2 faollashtirilmadi.
- Compile va amaliy sinov qolgan.
- Zaxira, push va deploy bajarilmadi.

## Hamyon V2 - 9.1
Legacy imported payments enabled for provider status recheck. Duplicate settlement guard preserved. Compilation and integration tests pending. Next: safe legacy settlement and queue release.

## Hamyon V2 - 9.2
9.1 BUILD SUCCESS: 296 Java sources. Fixed whitespace-sensitive patch failure. Exact audited legacy import matching added to settlement guard. Duplicate protection retained. Compilation and integration tests pending. Next: atomic settlement and queue release.

## Hamyon V2 - 9.3
9.2 BUILD SUCCESS: 296 Java sources. Verified provider cancellations without paid or complete evidence no longer require reconciliation. Ambiguous transactions remain protected. Runtime tests pending. Next: legacy settlement and queue integration.

## Hamyon V2 - 9.4
9.3 BUILD SUCCESS: 296 Java sources. Local V1 queue function updated to exclude exact V2-confirmed legacy payments only when matching approved financial capture exists. Original payment history preserved. Persistent migration and runtime tests pending.

## Hamyon V2 - 9.5
9.4 SQL UPDATE OK. Legacy import retry marker preserved during temporary provider failures. Compilation pending. V2 activation and real settlement verification pending.

## Hamyon V2 - 9.6
9.5 BUILD SUCCESS: 296 Java sources. V2 enabled in local configuration for real provider integration testing. Mock disabled. Runtime settlement and queue verification pending. Production unchanged.

## Hamyon V2 - 9.7
Local backend startup successful. Real provider status HTTP 200 in 993ms. Settlement failed with AuthException. Added safe exception code logging. Financial safeguards unchanged. Exact settlement failure resolution pending.

## Hamyon V2 - 9.8
Settlement failed with payment.proof.crypto. Existing encryption key restored to local configuration without rotation. Runtime verification pending. Production unchanged.

## Hamyon V2 - 9.9
Real 1000 UZS payment confirmed. Financial capture and website fully paid status verified. Corrected whitespace-sensitive patch. Updated V2 request and creation guards. Exact settled legacy payments excluded. Unresolved provider attempts remain protected. Legacy cutover cleanup, compilation and runtime tests pending. Production unchanged.

## Hamyon V2 - 9.10
9.9 BUILD SUCCESS: 296 Java sources. Local legacy waiting and reserved attempts without provider binding or callback evidence retired safely. Financial records preserved. UNKNOWN and REVIEW attempts retained. Next: V2 website payment creation and runtime verification. Production unchanged.


## 10.1 - Hamyon V2 client timeout
- Website and mobile action timeout: 20s -> 45s.
- Backend provider timeout: 25s.
- Existing payment validation and security preserved.
- Active cancellation remains unavailable.
- No database changes, backup, push or deployment.
- Pending: TypeScript checks, builds and device tests.

## 10.3.2 - Cancelled payment retry
Local targeted cancellation reconciliation executed with provider status, callback, expiry and ledger guards. Audit event recorded if eligible. Permanent automatic reconciliation and retry tests pending. No production changes.

## 10.3.3 - Cancelled payment UI
Modern responsive cancellation status styling applied to Website and mobile. Existing retry permissions preserved. Visual and build tests pending. Automatic cancellation reconciliation remains pending. No production changes.

## 10.3.4 - Automatic cancellation reconciliation
Added automatic guarded cancellation reconciliation after verified provider status. Requires callback, expired deadline, no paid timestamp and no financial capture. Audit event retained. Existing cancelled rows and delayed callback handling still require reconciliation. Compilation and runtime tests pending. Production unchanged.

## 10.3.5 - Automatic cancellation recovery
10.3.4 BUILD SUCCESS: 296 Java sources. Scheduler now reconciles eligible cancelled payments automatically, including delayed callbacks. Transactional locking, audit events and financial guards preserved. Queue advances after reconciliation. Compilation and runtime tests pending. No production changes.

## 10.4.1 - Direct PDF download
Previous exact-text patch failed. Replaced with whitespace-tolerant regex. Added responsive receipt cards, direct PDF download and existing preview actions. Authenticated API and native Android saver preserved. Build and runtime tests pending. Backend and production unchanged.

## 10.7.1 - Human verification freeze
User reported CAPTCHA screen freeze on website and Android password recovery. Updated HumanVerificationField.tsx in both clients. Replaced unbounded random loop with bounded option generation and Fisher-Yates shuffle. Stabilized reset effect and cancelled pending timers on reset. Existing verification UI preserved. Root cause not yet confirmed. Runtime and build tests pending. Backend and production unchanged.

## 10.7.2 - Android CAPTCHA synchronization
Website CAPTCHA fix confirmed working by user. Synchronized HumanVerificationField.tsx to mobile. TypeScript, build and Android sync passed. Real-device CAPTCHA test pending. Backend and production unchanged.

## 10.8.1 - Android payment tracking
Fixed completed payment screen using server-reported remaining balance. Clear completed attempt restoration and display existing financial summary and payment history. Hide payment methods and drafts for fully paid orders. Preserve unfinished payment restoration. Backend and production unchanged. Build and device verification pending.

## Advertisement system - 4.1.3
- Local PostgreSQL display settings migration applied.
- Existing advertisements and history preserved.
- Six configurable display placements.
- Home popup close delay controlled by ADMIN.
- Close delay range: 0-60 seconds.
- Universal and localized content modes.
- UZ/RU, Website and Android requirements.
- Java API and ADMIN UI integration pending.
- Runtime tests pending.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.4
- AdvertisementDisplaySettings entity created.
- AdvertisementDisplaySettingsRepository created.
- Six display placements mapped.
- Popup close delay mapped.
- Universal and localized content modes mapped.
- Maven PATH issue resolved using IntelliJ Maven.
- Backend compile PASSED.
- Functional tests NOT TESTED.
- Service, DTO and API integration pending.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.5
- AdvertisementDisplayDto created.
- AdvertisementDisplayService created.
- AdvertisementDisplayController created.
- GET and PUT /api/admin/advertisements/{id}/display.
- Existing ADMIN authorization reused.
- Transactional advertisement locking.
- Archived advertisement update blocked.
- Six display placements supported.
- Popup close delay validated: 0-60 seconds.
- Universal and localized content modes supported.
- Maven compile PASSED.
- Runtime authorization and API tests pending.
- Revision and audit history integration pending.
- Localized media and HTML integration pending.
- Existing payments and notifications unchanged.
- No backup, push or production deployment.

## Advertisement system - 4.1.7
- Local audience database migration applied.
- Audience modes: DISABLED, TEST_ONLY, ALL_USERS.
- Default audience: DISABLED.
- Test account identified by user UUID.
- TEST_ONLY requires a target user.
- Public audience requires explicit ADMIN confirmation.
- Audience update actor and timestamp fields added.
- Test media access must be protected by backend.
- Test advertisements must not trigger global push.
- Test statistics must remain separate.
- Website and Android use the same audience rules.
- Java audience integration pending.
- Delivery enforcement and runtime tests NOT TESTED.
- Existing notification behavior unchanged.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.8
- Java audience model integrated.
- DISABLED, TEST_ONLY and ALL_USERS mapped.
- Test account UUID mapped.
- Audience update actor and timestamp mapped.
- Shared audience eligibility method added.
- Anonymous users cannot match TEST_ONLY.
- Default audience remains DISABLED.
- Maven compile PASSED.
- Email resolution and ADMIN audience API pending.
- Delivery and media authorization integration pending.
- Runtime security tests NOT TESTED.
- Existing payments and notifications unchanged.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.9
- ADMIN audience DTO, service and controller created.
- Account resolution by normalized email.
- Existing UserRepository reused.
- Account UUID returned for ADMIN verification.
- Audience GET and PUT endpoints created.
- Audience changes protected by transaction lock.
- Archived advertisements cannot be modified.
- Audience activation intentionally blocked.
- TEST_ONLY and ALL_USERS activation pending security integration.
- Public confirmation field reserved for activation workflow.
- Maven compile PASSED.
- Runtime API and authorization tests NOT TESTED.
- UZ/RU error translations pending.
- Existing payment and notification logic unchanged.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.10.1
- Previous test compilation FAILED: JUnit unavailable.
- Spring Boot test dependency configured.
- Existing 12 audience eligibility tests executed.
- Tests: 12, failures: 0, errors: 0, skipped: 0.
- Audience eligibility unit tests PASSED.
- API, media, database and Firebase integration NOT TESTED.
- Audience activation remains blocked.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.12
- Existing advertisement media architecture inspected.
- Advertisement creatives database migration applied.
- UNIVERSAL, UZ and RU content slots supported.
- IMAGE, VIDEO and HTML formats supported by schema.
- Different creative formats per language supported.
- Existing media storage reused.
- Composite foreign key protects media ownership.
- HTML storage limited to 256 KiB.
- Existing advertisement records preserved.
- Java creative model and API pending.
- Format validation and language mode enforcement pending.
- HTML execution and sandbox security NOT TESTED.
- Existing notification and payment logic unchanged.
- Audience activation remains blocked.
- Local migration PASSED.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.13
- AdvertisementCreative entity created.
- Composite primary key implemented.
- AdvertisementCreativeRepository created.
- UNIVERSAL, UZ and RU content slots mapped.
- IMAGE, VIDEO and HTML formats mapped.
- Existing media UUID references preserved.
- HTML content mapped as PostgreSQL TEXT.
- Java compilation PASSED.
- Audience regression tests: 12/12 PASSED.
- Hibernate runtime mapping NOT TESTED.
- Creative DTO, service and ADMIN API pending.
- HTML sandbox and media validation pending.
- Audience activation remains blocked.
- Automatic migration runner integration pending.
- Existing payment and notification logic unchanged.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.14
- Creative DTO and transactional service created.
- Universal and localized content slots validated.
- Existing image and video storage reused.
- Stored media content type validated.
- HTML source limited to 256 KiB.
- HTML source stored without execution.
- Creative edits restricted to DRAFT or PAUSED.
- Creative edits require disabled audience.
- Advertisement transaction lock reused.
- Java compilation PASSED.
- Audience regression tests: 12/12 PASSED.
- Creative service runtime tests NOT TESTED.
- Creative ADMIN controller pending.
- Creative revision and audit integration pending.
- HTML sandbox and delivery authorization pending.
- UZ/RU error translations pending.
- Audience activation remains blocked.
- Existing payment and notification logic unchanged.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.15
- ADMIN creative controller created.
- GET endpoint lists advertisement creatives.
- Multipart PUT endpoint accepts image and video uploads.
- JSON PUT endpoint accepts HTML source.
- Existing transactional creative service reused.
- JSON responses use no-store cache policy.
- Existing ADMIN security namespace reused.
- Java compilation PASSED.
- Audience regression tests: 12/12 PASSED.
- Creative API runtime authorization NOT TESTED.
- Real image, video and HTML upload tests pending.
- Creative revision and audit integration pending.
- HTML sandbox and delivery security pending.
- Audience activation remains blocked.
- Existing payments and notifications unchanged.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.16
- Audience unit tests: 12/12 PASSED.
- Creative service mock tests: 18/18 PASSED.
- Universal and localized HTML validation verified.
- HTML byte limit and invalid content checks verified.
- Missing media, settings and advertisement rejected.
- Published and archived editing restrictions verified.
- Active audience editing restriction verified.
- Total: 30/30 tests PASSED.
- Real PostgreSQL and HTTP integration NOT TESTED.
- Real media decoding and upload NOT TESTED.
- HTML sandbox execution NOT TESTED.
- Audience activation remains blocked.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.18
- Standalone ADMIN HTML editor component created.
- Standalone sandboxed HTML preview created.
- Uzbek and Russian interface supported.
- Phone, tablet and desktop preview widths supported.
- Explicit preview start, restart and stop controls.
- HTML source limited to 256 KiB.
- iframe sandbox allows scripts without same-origin permission.
- Restrictive document CSP added.
- No parent message bridge or native bridge added.
- TypeScript check PASSED.
- Frontend build PASSED.
- Components not yet connected to ADMIN advertisement form.
- Browser sandbox security NOT TESTED.
- Unreferenced components may be excluded from production bundle.
- Android HTML execution not enabled.
- Audience activation remains blocked.
- Existing payments and notifications unchanged.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.19
- Real Chrome HTML editor component tests: 15/15 PASSED.
- Explicit execution and stop controls verified.
- Parent DOM and local storage isolation verified.
- External fetch blocked in tested scenario.
- Preview widths: 390, 768 and 1440 pixels verified.
- HTML size limit verified.
- Uzbek and Russian interface verified.
- Full sandbox security certification pending.
- Android WebView security NOT TESTED.
- ADMIN form integration pending.
- Audience activation remains blocked.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.22 / 4.1.22.1
- Initial patch stopped before writing files because of ambiguous constructor matching.
- Constructor matching corrected.
- Legacy push and display advertisement separation guards added.
- Push dispatch blocked when display settings exist.
- Display and audience updates blocked for previously dispatched ads.
- Existing advertisement lock reused.
- Existing push history preserved.
- Java compilation PASSED.
- Audience tests: 12/12 PASSED.
- Creative service mock tests: 18/18 PASSED.
- Total regression tests: 30/30 PASSED.
- Dedicated push separation tests pending.
- Runtime integration NOT TESTED.
- Audience activation remains blocked.
- Existing payment settings unchanged.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.23
- Audience unit tests: 12/12 PASSED.
- Creative service mock tests: 18/18 PASSED.
- Display and audience separation mock tests: 6/6 PASSED.
- Previously dispatched advertisements cannot become display ads.
- Previously dispatched advertisements cannot change audience.
- Advertisement lock invocation order verified with mocks.
- Undispatched advertisement settings verified.
- Total backend tests: 36/36 PASSED.
- Reverse push-send guard still requires a dedicated test.
- Real database concurrency and HTTP integration NOT TESTED.
- No actual push notification sent.
- Audience activation remains blocked.
- Existing payments unchanged.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.24
- Reverse push-send guard mock tests: 4/4 PASSED.
- Display advertisements cannot initiate push dispatch.
- Blocked push does not modify advertisement or history.
- Lock invocation order verified with mocks.
- Legacy advertisement passes display guard.
- Successful legacy push delivery NOT TESTED.
- Total backend tests: 40/40 PASSED.
- Previous Chrome component tests: 15/15 PASSED.
- Real database concurrency NOT TESTED.
- Audience activation remains blocked.
- ADMIN frontend integration next.
- Production unchanged. No push or deployment.

## Advertisement system - 4.1.25
- Added typed ADMIN display advertisement API client.
- Integrated existing session refresh transport.
- Added display settings GET and PUT.
- Added creative list and JSON/multipart save methods.
- Added audience GET and PUT.
- Added test account email resolution.
- Uzbek and Russian error fallbacks.
- TypeScript validation PASSED.
- Frontend build PASSED.
- ADMIN visual integration pending.
- Runtime API integration NOT TESTED.
- Audience activation remains blocked by backend.
- Existing push and payment systems unchanged.
- No production changes, push or deployment.

## Advertisement system - 4.1.27
- Added reusable ADMIN display settings component.
- Six independent advertisement placement switches.
- Universal and localized content modes.
- Popup close delay from 0 to 60 seconds.
- Responsive light-mode layout.
- Uzbek and Russian interface.
- TypeScript validation PASSED.
- Frontend build PASSED.
- Component not yet mounted in ADMIN page.
- Runtime and API integration NOT TESTED.
- Existing push interface unchanged.
- Audience activation remains blocked.
- No production changes, push or deployment.

## Advertisement system - 4.1.28
- Added reusable advertisement creative editor.
- Universal or independent UZ/RU creative slots.
- IMAGE, VIDEO and HTML format selection.
- PNG/JPEG and MP4 file validation.
- Local image and muted video previews.
- Object URL cleanup.
- Existing isolated HTML editor reused.
- Creative save callback and error handling.
- Uzbek and Russian interface.
- TypeScript validation PASSED.
- Frontend build PASSED.
- Component mounting and runtime API tests pending.
- Saved server media playback pending.
- Audience activation remains blocked.
- Existing push and payment systems unchanged.
- No production changes, push or deployment.

## Advertisement system - 4.1.28 verification
- Existing creative editor inspected and preserved.
- TypeScript validation PASSED.
- Frontend build PASSED.
- Universal and localized creative slots present.
- Runtime integration NOT TESTED.

## Advertisement system - 4.1.29
- Added ADMIN audience editor.
- Disabled, test-only and public audience modes.
- Email validation and account resolution callback.
- Account confirmation invalidated when email changes.
- Explicit public audience confirmation.
- Activation intentionally blocked.
- Uzbek and Russian light-mode interface.
- TypeScript validation PASSED.
- Frontend build PASSED.
- Component mounting and HTTP integration pending.
- No actual advertisement delivery.
- Existing push and payment systems unchanged.
- No production changes, push or deployment.

## Advertisement system - 4.1.30
- Combined display settings, creative and audience editors.
- Added three-tab ADMIN advertisement workspace.
- Connected existing ADMIN display API methods.
- Added loading, retry and error states.
- Unsaved settings block creative and audience tabs.
- Active audience blocks settings and creative editing.
- Uzbek and Russian light-mode interface.
- TypeScript validation PASSED.
- Frontend build PASSED.
- Workspace mounting in ADMIN page pending.
- Atomic display campaign creation pending.
- Runtime HTTP integration NOT TESTED.
- Audience activation remains blocked.
- Existing push and payment systems unchanged.
- No production changes, push or deployment.

## Advertisement system - 4.1.31.1
- Added POST /api/admin/advertisements/display.
- Atomic transactional display campaign creation.
- Initial campaign status DRAFT.
- Initial audience DISABLED.
- Independent WEB and APP platform selection.
- Optional validated internal product target.
- Initial display settings persisted in the same transaction.
- Existing creation history retained.
- Existing push send guard retained.
- Legacy update blocked for display campaigns.
- Display publication blocked pending delivery authorization.
- Backend compilation and existing targeted regression tests PASSED.
- New endpoint HTTP and database transaction tests pending.
- Dedicated display metadata update endpoint pending.
- No production changes, push or deployment.

## Advertisement system - 4.1.31.2
- Added 16 display creation mock tests.
- Draft status and platform selection verified.
- Disabled initial audience verified.
- Default placement and timer settings verified.
- Universal content mode verified.
- Optional target and invalid input validation verified.
- Push dispatch isolation verified.
- Initial revision and history verified.
- Parent flush ordering verified.
- 16 new mock tests PASSED.
- Existing targeted regression suite PASSED.
- Real PostgreSQL transaction rollback NOT TESTED.
- HTTP authorization and endpoint integration NOT TESTED.
- Audience activation remains blocked.
- No production changes, push or deployment.

## Advertisement system - 4.1.31.2.3
- Fixed missing productDetail entity field.
- Previous restoration attempts stopped without overwriting.
- Display creation mock tests: 16/16 PASSED.
- Targeted backend tests: 56/56 PASSED.
- PostgreSQL transaction integration NOT TESTED.
- HTTP authorization integration NOT TESTED.
- Audience activation remains blocked.
- Existing payment and push systems unchanged.
- No database changes, production changes or deployment.

## Advertisement system - 4.1.32.1
- Added paginated display advertisement list endpoint.
- Added dedicated display advertisement details update endpoint.
- Display updates require matching revision.
- Display updates require disabled audience and editable status.
- Existing push dispatches cannot use display details update.
- Initialized required audit fields before entity persistence.
- Existing targeted regression test command PASSED.
- New JPQL runtime validation NOT TESTED.
- New endpoint HTTP integration NOT TESTED.
- Real PostgreSQL transaction integration NOT TESTED.
- Audience activation remains blocked.
- No production changes, push or deployment.

## Advertisement system - 4.1.32.2
- Added frontend display advertisement list API.
- Added display advertisement creation API.
- Added display advertisement details update API.
- Pagination and expectedRevision supported.
- Existing session refresh and API error handling reused.
- Frontend lint PASSED.
- Frontend build PASSED.
- Real HTTP integration NOT TESTED.
- ADMIN workspace mounting pending.
- Audience activation remains blocked.
- No production changes, push or deployment.

## Advertisement system - 4.1.32.4
- Separated legacy push and display advertisement repository queries.
- Legacy search excludes display campaigns.
- Existing display search preserved.
- Targeted backend regression tests: 56/56 PASSED.
- Actual PostgreSQL query execution NOT TESTED.
- ADMIN frontend mounting pending.
- Audience activation remains blocked.
- No payment changes, database mutations, push or deployment.

## Advertisement system - 4.1.32.5
- Added ADMIN display advertisement management component.
- Mounted component inside existing authorized ADMIN page.
- Added paginated list, creation and details editing.
- Added UZ/RU titles, descriptions and platform selection.
- Added schedule, target and sort order fields.
- Integrated existing display settings, creative and audience workspace.
- Legacy push interface preserved.
- Frontend lint PASSED.
- Frontend build PASSED.
- Actual HTTP and Chrome integration NOT TESTED.
- Audience activation remains blocked.
- No production changes, push or deployment.

## Advertisement system - 4.1.33.2
- Separate display and push management tabs.
- Responsive wide modal with internal scrolling.
- Two-column HTML editor on large screens.
- Responsive single-column editor on smaller screens.
- Localized accessible file picker.
- Improved display advertisement cards.
- Existing HTML sandbox policy unchanged.
- Audience activation remains blocked.
- Frontend lint and build PASSED.
- Browser visual and functional regression NOT TESTED.
- Statistics and date localization pending.
- No backend, database, payment or production changes.


## 4.1.33.5 - Advertisement editor routes
- Replaced display advertisement modal with dedicated create/edit routes.
- Added five-step editor using existing backend APIs.
- Preserved legacy push advertisements and activation guards.
- Uzbek/Russian UI and responsive light-mode layout.
- Lint and build PASSED.
- Browser, reload, unsaved changes and runtime integration NOT TESTED.


## 4.2.2 - USER advertisement visibility policy

- Central visibility policy for all six placements.
- Website and Android channel restrictions.
- Test account UUID isolation.
- Disabled, draft, paused, archived and expired ads denied.
- Public audience includes anonymous visitors.
- 20 visibility unit tests passed.
- Delivery API and media authorization not integrated yet.
- Audience activation remains blocked.
- Production and payment settings unchanged.


## 4.2.3 - Storefront advertisement delivery
- Added storefront list and protected media endpoints.
- Audience identity derived from authenticated JWT.
- Shared visibility policy applied to list and media.
- Universal and localized creatives supported.
- Six placements and popup close delay supported.
- Responses use no-store caching.
- Legacy push delivery unchanged.
- Existing backend regression tests PASSED.
- New API integration and media authorization tests pending.
- Audience activation remains blocked.
- Query optimization and HTML rendering security pending.
- No deployment or database changes.

## 4.2.5.1.1 - Popup frequency migration

- User approved mixed advertisement design.
- Popup frequency is administrator controlled.
- Added SESSION, DAILY, APP_LAUNCH and INTERVAL modes.
- Default frequency: SESSION.
- Default interval: 60 minutes.
- Database interval constraint: 1-1440 minutes.
- Local migration and inspection commands completed successfully.
- Previous 4.2.4 HTTP checks: 25/25 PASSED.
- Existing advertisement records preserved.
- Java entity, DTO and API integration pending.
- Frequency enforcement and browser tests NOT TESTED.
- Audience activation remains blocked.
- No payment, production, push or deployment changes.

## 4.2.5.1.2 - Popup frequency backend

- Integrated popup frequency into existing JPA entity.
- Added SESSION, DAILY, APP_LAUNCH and INTERVAL modes.
- Added interval validation: 1-1440 minutes.
- Preserved compatibility with previous display DTO constructors.
- Missing frequency fields preserve existing settings.
- Admin display API supports frequency configuration.
- Storefront API includes popup frequency and interval.
- Non-popup placements return null frequency fields.
- Existing Maven test suite PASSED.
- New frequency-specific tests pending.
- Actual HTTP integration NOT TESTED.
- Client-side frequency enforcement pending.
- Admin frontend frequency controls pending.
- Audience activation remains blocked.
- No production, payment, push or deployment changes.

## 4.2.5.1.3 - Popup frequency tests

- Added 10 popup frequency unit and mock tests.
- Verified default frequency and interval.
- Verified all four frequency modes.
- Verified interval boundaries and invalid values.
- Verified backward-compatible DTO constructor.
- Verified mocked service persistence and preservation.
- Maven regression suite PASSED.
- Real PostgreSQL persistence and HTTP integration NOT TESTED.
- Website and Android frequency enforcement pending.
- Audience activation remains blocked.
- No payment, production, push or deployment changes.

## 4.2.5.2.3 - Admin frequency browser verification

- Actual Chrome frequency interface verified.
- Initial persistence test FAILED.
- Database inspection showed SESSION and 60 minutes.
- Backend was restarted to load updated Java code.
- User confirmed frequency persistence now works.
- Browser persistence retest PASSED by user confirmation.
- Incorrect editor browser page title remains open.
- Actual USER popup frequency enforcement NOT TESTED.
- Audience activation remains blocked.
- No production, payment, push or deployment changes.

## 4.2.5.3.2 - Storefront HTML safety guard

- Reviewed storefront delivery and media authorization.
- Temporarily blocked HTML creative delivery to USER clients.
- Existing HTML creative data and ADMIN preview preserved.
- Image and video delivery behavior unchanged.
- Existing Maven regression suite PASSED.
- Dedicated HTML delivery security tests pending.
- Actual authenticated media delivery NOT TESTED.
- Audience activation remains blocked.
- No database, payment, push or production changes.

## 4.2.5.3.3 - Storefront security tests

- Added 12 storefront service security tests.
- Selected account delivery verified with mocks.
- Other account and guest access restrictions verified.
- Disabled audience, channel and placement verified.
- HTML delivery safety guard verified.
- Incorrect media MIME type rejection verified.
- Authorized media no-store and nosniff headers verified.
- Maven regression suite PASSED.
- Tests use mocked repositories and media storage.
- Actual authenticated HTTP and Android tests pending.
- Audience activation remains blocked.
- No database, payment, production or deployment changes.

## 4.2.5.8.4.1 - Display settings syntax fix

- Stage 4.2.5.8.4 failed during compilation.
- Audience service changes were rolled back.
- Removed stray character before productDetail annotation.
- Existing entity fields preserved.
- Maven regression suite PASSED.
- Test audience configuration must be retried.
- No database or payment changes.
- No push or deployment performed.

## 4.2.5.8.4.3 - Test audience compatibility fix

- Previous attempt compiled but failed one regression test.
- Previous audience changes were rolled back.
- Preserved existing DISABLED audience behavior.
- Missing display settings allowed for DISABLED mode.
- TEST_ONLY requires existing display settings.
- TEST_ONLY requires DRAFT or PAUSED status.
- Account validation centralized in resolveAccount.
- Only ACTIVE verified USER accounts accepted.
- Google Play reviewer accounts excluded.
- ALL_USERS remains blocked.
- Existing advertisement lock preserved.
- Existing push separation preserved.
- Existing regression tests unchanged.
- Maven regression suite PASSED.
- Dedicated audience service tests pending.
- Actual authenticated isolation NOT TESTED.
- Display publication remains blocked.
- No database migration or direct database update.
- No payment changes, push or deployment.

## 4.2.5.8.5 - Audience activation tests

- Previous compatibility fix: 98/98 PASSED.
- Added 16 audience activation unit tests.
- Verified eligible account selection with mocks.
- Verified guest and other account rejection.
- Verified ADMIN, inactive, unverified and reviewer rejection.
- Verified missing settings and invalid status rejection.
- Verified public audience remains blocked.
- Verified disabling revokes selected account access.
- Maven regression suite PASSED.
- Actual authenticated HTTP isolation pending.
- Display publication remains blocked.
- No database, payment, push or deployment changes.

## 4.2.5.8.7 - Test advertisement publication

- Previous audience activation tests: 114/114 PASSED.
- Added dedicated ADMIN display publication endpoint.
- Existing legacy publication and push guards preserved.
- Only TEST_ONLY audience publication permitted.
- Selected account eligibility revalidated.
- Platform, placement, schedule and creative checks added.
- Universal or both localized creatives required.
- IMAGE and VIDEO formats supported.
- HTML and public publication remain blocked.
- Existing revision lock and history reused.
- Existing Maven regression suite PASSED.
- Dedicated publication tests pending.
- Actual authenticated HTTP and device tests pending.
- ADMIN publication interface pending.
- No database migration, payment changes or deployment.

## 4.2.5.8.9 - Published advertisement protection

- Previous publication implementation: 114/114 PASSED.
- Display settings editable only in DRAFT or PAUSED status.
- Published and archived display settings protected.
- Published settings remain readable.
- Existing advertisement lock preserved.
- Existing push separation preserved.
- Added seven display protection unit tests.
- Maven regression suite PASSED.
- Dedicated publication tests pending.
- ADMIN publication interface pending.
- Actual authenticated HTTP and Android tests pending.
- HTML and public publication remain blocked.
- No database migration or payment changes.
- No push or deployment.

## 4.2.5.8.10 - Publication security tests

- Previous display protection tests: 121/121 PASSED.
- Added 19 publication unit tests.
- IMAGE and VIDEO publication tested with mocks.
- Disabled and public audience rejection tested.
- Account eligibility and placement checks tested.
- HTML, missing creative and invalid media rejection tested.
- Localized creative completeness tested.
- Expiration and revision protection tested.
- Publication history and push separation tested.
- Maven regression suite PASSED.
- Actual authenticated HTTP isolation pending.
- ADMIN publication interface pending.
- Actual Chrome and Android tests pending.
- HTML and public publication remain blocked.
- No database migration or payment changes.
- No push or deployment.

## 4.3.4.1 - Paused advertisement editing

- Previous attempt failed one obsolete audience restriction test.
- Advertisement lifecycle and selected audience separated.
- DRAFT and PAUSED editing permitted with selected audience.
- Selected test account preserved during creative editing.
- PUBLISHED and ARCHIVED editing remains prohibited.
- Replaced obsolete test with four lifecycle regression tests.
- Existing publication validation preserved.
- Existing storefront visibility policy unchanged.
- HTML and public publication remain blocked.
- Backend regression suite PASSED.
- Website lint and build PASSED.
- Actual browser verification pending.
- No database migration or payment changes.
- No push or production deployment.

## 4.3.5.5.3.2 - Advertisement target policy

- Java environment restored using Android Studio JBR.
- Dedicated display advertisement URL policy implemented.
- Internal route allowlist implemented.
- Own website URLs normalized to internal routes.
- HTTPS external destinations supported by policy.
- Unsafe schemes and restricted internal routes rejected.
- Temporary Cloudflare tunnel destinations rejected.
- Automated target policy tests PASSED.
- Legacy push advertisements unchanged.
- Service integration PENDING.
- Product and category existence validation PENDING.
- Website and Android navigation integration PENDING.
- Real browser and Android tests NOT TESTED.
- External destination trust is not guaranteed by HTTPS.
- No database, payment or production changes.

## 4.3.5.5.4.2 - Display advertisement navigation

- Previous integration attempt: 186/187 tests passed.
- Previous attempt rolled back due to obsolete external URL test.
- Dedicated display URL policy integrated.
- Creation, editing and publication validate URLs.
- External HTTPS links accepted.
- Unsafe schemes and restricted internal routes rejected.
- Product existence validation preserved.
- Category repository injected through constructor.
- Category UUID or slug existence validated.
- Category active status and frontend slug resolution pending.
- Obsolete external URL rejection test replaced with expanded tests.
- Legacy push URL validation unchanged.
- Backend regression tests PASSED.
- Website and Android navigation integration PENDING.
- Actual browser and Android tests NOT TESTED.
- No database migration, payment or production changes.


## 4.3.6.3.4.1 - Advertisement image optimization

- Identified avatar dimension validation in advertisement uploads.
- Added independent advertisement image optimizer.
- PNG/JPEG input limit: 10 MiB.
- Output PNG limit: 2 MiB.
- Maximum output dimension: 2400 pixels.
- Maximum decoded input: 24 million pixels.
- Preserved aspect ratio and transparency.
- Automatic proportional downscaling.
- Existing media MIME contract preserved.
- Updated ADMIN image input limit.
- Avatar and catalog image services unchanged.
- Backend Maven tests PASSED.
- Frontend lint/build PASSED.
- Dedicated optimizer tests and actual upload NOT TESTED.
- No database migration or production deployment.


## 4.3.6.3.6.3.3 - Syntax and Jsoup correction

- Previous compilation FAILED due to a stray character.
- Removed stray c after PopupFrequency enum.
- Existing entity fields and database mappings preserved.
- Added Jsoup 1.21.2 explicitly.
- Dependency resolution PASSED.
- Backend clean compilation and Maven tests PASSED.
- Standard Russian banner issue resolved by ADMIN upload.
- Localized image banners confirmed on Website and Android.
- HTML publication remains blocked.
- HTML sanitization implementation pending.
- Dependency security audit pending.
- HTML browser and Android security tests NOT TESTED.
- No database, payment or production changes.


## 4.3.6.3.6.4 - HTML structural validation

- Added independent Jsoup-based HTML structural policy.
- Added explicit element and attribute allowlists.
- Added 256 KiB and 2000 element limits.
- Added 15 structural validation unit tests.
- Backend Maven tests PASSED.
- CSS security validation remains pending.
- Policy is not yet connected to publication or delivery.
- HTML publication remains blocked.
- Website and Android security tests NOT TESTED.
- No database, payment or production changes.


## 4.3.6.3.6.5.3 - Standard HTML metadata validation

- Added strict UTF-8 charset metadata validation.
- Added standard viewport metadata validation.
- Other meta elements and extra attributes remain rejected.
- Added seven metadata validation unit tests.
- Backend Maven tests PASSED.
- HTML normalization and metadata removal pending.
- CSS security validation pending.
- USER HTML publication remains blocked.
- Browser and Android security tests NOT TESTED.
- No database, payment or production changes.


## 4.3.6.3.6.5.5 - CSS parser dependency

- Existing dependency audit completed.
- Added ph-css 7.0.4 for CSS syntax parsing.
- Existing Jsoup dependency preserved.
- Maven dependency resolution PASSED.
- Backend Maven tests PASSED.
- CSS security policy implementation pending.
- Dependency vulnerability audit pending.
- HTML normalization pending.
- USER HTML publication remains blocked.
- Website and Android security tests NOT TESTED.
- No database, payment or production changes.


## 4.3.6.3.6.5.7 - Initial CSS security policy

- Added independent ph-css based CSS validation.
- Added stylesheet and inline style validation.
- Added function allowlist and expression traversal.
- Added CSS size, declaration and expression limits.
- Added 19 CSS policy unit tests.
- Backend Maven tests PASSED.
- CSS normalization and parser differential testing pending.
- HTML policy integration pending.
- Dependency vulnerability audit pending.
- USER HTML publication remains blocked.
- Website and Android runtime security NOT TESTED.
- No database, payment or production changes.


## 4.3.6.3.6.5.8 - HTML and CSS policy integration

- Integrated stylesheet validation into HTML policy.
- Integrated inline CSS validation into HTML policy.
- Added ten combined HTML/CSS unit tests.
- Existing HTML structure restrictions preserved.
- Backend Maven tests PASSED.
- HTML normalization and canonical serialization pending.
- Parser differential and dependency security audits pending.
- CSS rendering resource limits require further review.
- USER HTML publication remains blocked.
- Website and Android runtime security NOT TESTED.
- No database, payment or production changes.


## 4.3.6.3.6.5.9 - HTML normalization

- Added HTML normalization using Jsoup serialization.
- Added validation before and after normalization.
- Removed allowed meta elements and HTML comments.
- Preserved localized text and validated CSS.
- Added eight normalization unit tests.
- Backend Maven tests PASSED.
- CSS canonical serialization remains pending.
- Browser parser differential testing pending.
- Dependency vulnerability audit pending.
- Creative storage and publication integration pending.
- USER HTML publication remains blocked.
- Website and Android runtime security NOT TESTED.
- No database, payment or production changes.


## 4.3.6.3.6.6.2 - Secure HTML creative storage

- Integrated HTML normalization into creative storage.
- HTML and CSS policies applied before repository save.
- Invalid HTML mapped to existing invalidCreative error.
- Existing HTML tests updated for normalized documents.
- Added eight creative storage integration unit tests.
- Existing IMAGE and VIDEO storage paths unchanged.
- Existing audience and advertisement status guards preserved.
- Backend Maven tests PASSED.
- Existing database HTML records not migrated.
- Existing stored HTML must be revalidated before publication.
- USER HTML publication remains blocked.
- CSS canonical serialization and dependency audit pending.
- Browser and Android runtime security NOT TESTED.
- No database migration, payment or production changes.


## 4.3.6.3.6.7.2 - HTML publication validation policy

- Added reusable HTML publication validation policy.
- Revalidates previously stored HTML and CSS.
- Returns normalized content or rejects invalid content.
- Rejects unexpected media references.
- Does not modify stored creative records.
- Added fourteen unit tests.
- Backend Maven tests PASSED.
- Publication and storefront integration pending.
- USER HTML publication remains blocked.
- Browser and Android runtime security NOT TESTED.
- CSS canonical serialization and dependency audit pending.
- No database, payment or production changes.


## 4.3.6.3.6.7.3 - HTML publication integration

- Integrated HTML validation into display publication.
- Previously stored HTML is revalidated before publication.
- Valid HTML accepted for TEST_ONLY publication.
- Unsafe HTML and unexpected media references rejected.
- Universal and localized HTML publication supported.
- Mixed IMAGE and HTML localized creatives supported.
- Existing IMAGE and VIDEO validation preserved.
- Public audience publication remains blocked.
- Stored creative content remains unchanged.
- Added ten publication unit tests.
- Backend Maven tests PASSED.
- Storefront HTML delivery remains blocked.
- Website and Android rendering NOT TESTED.
- Dependency audit and browser security tests pending.
- No database migration, payment or production changes.


## 4.3.6.3.6.9.1 - Restricted HTML storefront delivery

- Enabled validated HTML delivery for TEST_ONLY audience.
- Explicit authenticated test account UUID check.
- Anonymous and unrelated accounts cannot receive HTML.
- ALL_USERS HTML delivery remains blocked.
- HTML publication policy reapplied before delivery.
- Invalid HTML fails closed.
- Validated HTML returned instead of raw stored HTML.
- Existing IMAGE and VIDEO delivery preserved.
- Binary media endpoint continues rejecting HTML.
- Existing Maven test suite: PASSED.
- Dedicated HTML delivery regression tests: PENDING.
- Real Chrome security tests: NOT TESTED.
- Android WebView security tests: NOT TESTED.
- Production deployment: NOT PERFORMED.
- No database migration or payment changes.


## 4.3.6.3.6.9.3 - HTML storefront security tests

- Added sixteen HTML delivery regression unit tests.
- Selected test account delivery verified with mocks.
- Website and APP channel delivery covered.
- Guest and unrelated account isolation covered.
- Public and disabled audience restrictions covered.
- Missing test account restriction covered.
- Paused, expired and future advertisements covered.
- Channel and placement restrictions covered.
- External CSS and unexpected media references rejected.
- Binary media endpoint rejects HTML.
- Localized UZ/RU creative selection covered.
- Backend Maven unit/mock tests PASSED.
- Real HTTP authentication tests pending.
- Real Chrome and Android security tests NOT TESTED.
- No business logic or database changes.
- No payment or production changes.


## 4.3.6.3.6.10.3 - HTML banner compatibility

- Added aria-hidden attribute support.
- Added equivalent viewport value compatibility.
- Added missing creative error translations.
- Added four regression tests.
- Modern responsive CSS compatibility tested.
- Existing script and external resource restrictions preserved.
- Backend Maven tests PASSED.
- Complete original banner runtime save pending.
- Website and Android runtime verification pending.
- Preview whitespace correction pending.
- No database, payment or production changes.

## 4.3.7.2 - Advertisement package reader

- Added isolated ZIP package reader.
- Required root index.html.
- Allowed nested asset directories.
- Archive limit: 30 MiB.
- Expanded package limit: 50 MiB.
- Individual file limit: 25 MiB.
- Maximum 100 ZIP entries.
- Unsafe paths and duplicate names rejected.
- No extraction to filesystem.
- Added 16 package reader unit tests.
- Backend Maven tests PASSED.
- File content validation pending.
- ZIP central directory consistency validation pending.
- Package storage and upload API pending.
- JavaScript execution remains disabled.
- Website and Android integration pending.
- No database, payment or production changes.


## 4.3.7.3.2 - Package file content validation

- Added package file content validation.
- Strict UTF-8 validation for HTML, CSS and JS.
- HTML limit: 256 KiB.
- CSS limit: 64 KiB.
- JS limit: 256 KiB.
- PNG/JPEG decoding and format matching.
- Image limit: 10 MiB and 24 million pixels.
- MP4 structural validation, maximum 25 MiB.
- WEBP rejected until verified decoder is available.
- Added 15 unit tests.
- Backend Maven tests PASSED.
- JavaScript execution remains disabled.
- HTML/CSS semantic and resource reference validation pending.
- MP4 codec and playback verification pending.
- Image canonical re-encoding pending.
- ZIP central directory verification pending.
- Multipart limits remain unchanged.
- Package upload API and storage pending.
- No database, payment or production changes.


## 4.3.7.3.4 - Package resource reference validation

- Added separate package resource policy.
- Existing standalone HTML policy unchanged.
- Root index.html required.
- Additional HTML pages rejected.
- Local CSS, JS, image and MP4 references validated.
- Missing files and mismatched extensions rejected.
- External URLs and traversal rejected.
- Inline scripts, event handlers and iframes rejected.
- Existing CSS policy reused.
- CSS url() references remain blocked pending safe support.
- JavaScript references validated but execution disabled.
- Added 20 resource policy unit tests.
- Backend Maven tests PASSED.
- Canonical rendering and runtime isolation pending.
- Package storage and upload API pending.
- No database, payment or production changes.


## 4.3.7.3.6 - Package CSS local image references

- Extended CSS policy with explicit local image validation.
- Standalone HTML continues to reject all CSS URLs.
- Package background and background-image accept existing PNG/JPEG assets.
- External URLs, absolute paths and traversal remain blocked.
- Custom property and cursor URLs rejected.
- Stylesheets, style elements and inline styles supported.
- Added 20 package CSS unit tests.
- Backend Maven tests PASSED.
- References are package-root relative.
- Canonical CSS serialization and runtime resource rewriting pending.
- Browser and Android rendering NOT TESTED.
- JavaScript execution remains disabled.
- Package upload API and storage pending.
- No database, payment or production changes.


## 4.3.7.4.2 - Advertisement package storage migration

- Prepared separate advertisement_packages table.
- Existing IMAGE, VIDEO and HTML creatives unchanged.
- Package ownership linked to display settings.
- Universal, Uzbek and Russian locale slots supported.
- Archive size limited to 30 MiB.
- Expanded size limited to 50 MiB.
- Maximum 100 files.
- SHA-256 metadata and size constraints included.
- Migration restricted to osonmarket_local_test.
- Migration file created.
- Database execution NOT TESTED.
- Package persistence service and upload API pending.
- Package publication and delivery remain disabled.
- JavaScript execution remains disabled.
- No payment or production changes.


## 4.3.7.4.3 - Local package database migration

- Applied advertisement_packages migration.
- Database: osonmarket_local_test.
- Connection restricted to 127.0.0.1:5432.
- Table creation PASSED.
- Table structure and constraint inspection PASSED.
- Initial package records: 0.
- Existing tables were not modified by migration.
- Constraint rejection tests pending.
- Entity, repository and persistence service pending.
- Package upload and publication remain disabled.
- JavaScript execution remains disabled.
- No payment settings or production changes.


## 4.3.7.4.4 - Advertisement package persistence model

- Added AdvertisementPackageId composite identifier.
- Added AdvertisementPackage entity.
- Added AdvertisementPackageRepository.
- PostgreSQL BYTEA mapped without LOB/OID.
- Universal, Uzbek and Russian locale slots supported.
- Package metadata and size constraints validated.
- Archive byte arrays defensively copied.
- Metadata query excludes binary archive content.
- Backend Maven tests PASSED.
- Actual JPA persistence and schema validation NOT VERIFIED.
- Dedicated entity and repository tests pending.
- SHA-256 calculation and archive validation pending in service.
- Package upload API and publication remain disabled.
- JavaScript execution remains disabled.
- No payment or production changes.


## 4.3.7.4.5 - Advertisement package storage service

- Added transactional AdvertisementPackageService.
- Existing advertisement lock reused.
- Only DRAFT and PAUSED advertisements are editable.
- Legacy push dispatch advertisements rejected.
- Display settings and locale compatibility checked.
- ZIP filename and archive size validated.
- Archive structure and individual files validated.
- HTML and CSS resource references validated.
- SHA-256 calculated server-side.
- Expanded size and file count calculated server-side.
- Existing package replacement preserves createdAt.
- Metadata response excludes binary archive content.
- Backend Maven tests PASSED.
- Dedicated package service tests pending.
- Actual PostgreSQL persistence NOT VERIFIED.
- Package upload controller pending.
- Existing creative publication unchanged.
- Package delivery and JavaScript execution disabled.
- No payment or production changes.


## 4.3.7.4.6 - Advertisement package service tests

- Added 25 dedicated package service unit tests.
- Valid ZIP storage and SHA-256 verification tested.
- DRAFT and PAUSED editing tested.
- PUBLISHED and ARCHIVED rejection tested.
- Legacy push separation tested.
- Missing advertisement and display settings tested.
- Universal, Uzbek and Russian locale validation tested.
- Empty, oversized and malformed archives rejected.
- Unsafe filenames and archive paths rejected.
- Missing index.html and external resources rejected.
- Package replacement preserves createdAt.
- Invalid requests verified not to write packages.
- Backend Maven tests PASSED.
- Repository interactions MOCK TESTED.
- Actual PostgreSQL persistence NOT VERIFIED.
- Package upload API pending.
- Package publication and JavaScript execution disabled.
- No payment or production changes.


## 4.3.7.4.8 - Advertisement package ADMIN API

- Added AdvertisementPackageController.
- GET /api/admin/advertisements/{id}/packages.
- PUT /api/admin/advertisements/{id}/packages/{locale}.
- Multipart upload uses required file part.
- UNIVERSAL, UZ and RU locale slots supported.
- Existing centralized ADMIN authorization retained.
- Responses use Cache-Control no-store.
- Package metadata returned without archive bytes.
- Local-test multipart file limit increased to 30 MiB.
- Local-test request limit increased to 31 MiB.
- Default production configuration unchanged.
- Existing creative service limits unchanged.
- Backend Maven tests PASSED.
- Actual HTTP authorization NOT TESTED.
- Effective multipart limits NOT VERIFIED.
- Actual PostgreSQL persistence NOT VERIFIED.
- Package publication and JavaScript execution disabled.
- No payment or production changes.


## 4.3.7.4.9 - Live HTTP security verification

- Local backend verified on 127.0.0.1:8080.
- Anonymous package list and uploads: 4/4 PASSED.
- Invalid JWT package list and uploads: 4/4 PASSED.
- Anonymous public package endpoint: 401 PASSED.
- Total live HTTP checks: 9/9 PASSED.
- Backend unit tests: 400/400 previously PASSED.
- Authenticated ADMIN and USER authorization pending.
- Actual PostgreSQL package persistence pending.
- Effective multipart limits pending verification.
- Package publication remains disabled.
- JavaScript execution remains disabled.
- No database writes during HTTP checks.
- No payment or production changes.


## 4.3.7.4.12 - Authenticated HTTP authorization

- Real local ADMIN authentication and OTP: PASSED.
- Real local USER authentication and OTP: PASSED.
- ADMIN package list for unknown advertisement: 404 PASSED.
- ADMIN package uploads for unknown advertisement: 3/3 PASSED.
- USER package list: 403 PASSED.
- USER package uploads: 3/3 returned 403 PASSED.
- Authenticated HTTP authorization: 8/8 PASSED.
- Total live HTTP security checks: 17/17 PASSED.
- Previous backend unit tests: 400/400 PASSED.
- Initial login failures: 401 and 429.
- OTP resend configuration: 60 seconds.
- Authentication succeeded after cooldown.
- Authentication security was not modified.
- No advertisement data writes.
- Actual ZIP upload and PostgreSQL persistence: NOT TESTED.
- Effective multipart limits: NOT TESTED.
- Package publication and JavaScript execution remain disabled.
- Payment systems and production unchanged.


## 4.3.7.4.15 - Real ZIP persistence verification

- Advertisement API and DTO audit: PASSED.
- Real ADMIN authentication and OTP: PASSED.
- Dedicated local DRAFT advertisement created.
- Test advertisement ID:
  2abe2a82-c3a9-4eb9-af21-705cf76c1630
- Initial PowerShell empty-array check produced a false failure.
- PostgreSQL confirmed zero packages before upload.
- Corrected raw JSON empty-array verification: PASSED.
- Existing DRAFT reused without creating another advertisement.
- Real ZIP multipart upload: PASSED.
- ZIP filename: package-test.zip.
- Package files: index.html, style.css, script.js.
- Archive size: 591 bytes.
- Expanded size: 364 bytes.
- File count: 3.
- API metadata verification: PASSED.
- Saved package list: PASSED.
- Invalid ZIP rejection HTTP 400: PASSED.
- Original package preservation after invalid upload: PASSED.
- PostgreSQL database: osonmarket_local_test.
- Actual binary archive length: 591 bytes.
- PostgreSQL binary ZIP signature: PASSED.
- Stored and independently calculated SHA-256: MATCHED.
- SHA-256:
  08d32768ba8b52ac362069858e533e0f25afb5b3571b402db6252990e66b9cb2
- Content mode: UNIVERSAL.
- Audience mode: DISABLED.
- PostgreSQL persistence and binary integrity: PASSED.
- Previous backend unit tests: 400/400 PASSED.
- Previous live HTTP security tests: 17/17 PASSED.
- Package replacement: NOT TESTED.
- Effective maximum multipart size: NOT TESTED.
- ADMIN ZIP/folder upload UI: NOT IMPLEMENTED.
- Package preview and storefront delivery: NOT IMPLEMENTED.
- JavaScript execution remains disabled.
- Test advertisement and package retained in local database.
- Existing advertisements and payment systems unchanged.
- No production deployment or Git push.


## 4.3.7.4.16 - Real package replacement verification

- Existing dedicated local DRAFT advertisement reused.
- Advertisement ID: 2abe2a82-c3a9-4eb9-af21-705cf76c1630.
- Real ADMIN authentication: PASSED.
- Original package verification: PASSED.
- ZIP replacement through multipart API: PASSED.
- New filename: package-test-v2.zip.
- Previous archive size: 591 bytes.
- New archive size: 616 bytes.
- Expanded size: 394 bytes.
- File count: 3.
- New SHA-256:
  48d3f8ccc2c3ed72ea349e4355bec76c00382b5c12795e4c5e8c33791c36e239
- Single package record: PASSED.
- createdAt preserved: PASSED.
- updatedAt advanced: PASSED.
- PostgreSQL binary replacement verification: PASSED.
- Independent PostgreSQL SHA-256 calculation: PASSED.
- Audience isolation: PASSED.
- Advertisement remains DRAFT according to API verification.
- Content mode: UNIVERSAL.
- Audience mode: DISABLED.
- Previous backend unit tests: 400/400 PASSED.
- Previous HTTP security tests: 17/17 PASSED.
- Maximum multipart size: NOT TESTED.
- ADMIN package upload UI: NOT IMPLEMENTED.
- Package preview and storefront delivery: NOT IMPLEMENTED.
- JavaScript execution remains disabled.
- Updated test package retained in local database.
- Existing advertisements and payment systems unchanged.
- No production deployment or Git push.


## 4.3.7.4.17 - ZIP upload size verification

- Package size configuration and validation audit completed.
- Maximum archive size: 30 MiB.
- Maximum expanded size: 50 MiB.
- Maximum file count: 100.
- Maximum video size: 25 MiB.
- Maximum image size: 10 MiB.
- Maximum HTML size: 256 KiB.
- Maximum CSS size: 64 KiB.
- Maximum JavaScript size: 256 KiB.
- AuthErrorHandler updated for package-specific upload errors.
- AdvertisementPackageService returns HTTP 413 for oversized archives.
- Error code: advertisement.packageSize.
- Uzbek and Russian translations added.
- Existing non-package upload error handling preserved in code.
- Backend compilation: PASSED.
- Backend unit tests: 400/400 PASSED.
- Backend restarted successfully.
- Real ADMIN authentication: PASSED.
- Oversized payload: 31457281 bytes.
- Uzbek HTTP 413 response: PASSED.
- Russian HTTP 413 response: PASSED.
- Localized error messages and Content-Language: PASSED.
- Exact-limit invalid payload: 31457280 bytes.
- Invalid archive HTTP 400 response: PASSED.
- Real HTTP size checks: 3/3 PASSED.
- Previous package metadata and timestamps preserved.
- DRAFT and DISABLED audience isolation: PASSED.
- Valid ZIP upload at exactly 30 MiB: NOT TESTED.
- Other upload endpoint regression HTTP tests: NOT TESTED.
- Production multipart configuration unchanged.
- Production ZIP size compatibility remains pending.
- ADMIN ZIP/folder upload UI: NOT IMPLEMENTED.
- Package preview and storefront delivery: NOT IMPLEMENTED.
- JavaScript execution remains disabled.
- Mockito dynamic-agent warnings remain pending.
- Existing advertisements and payment systems unchanged.
- No production deployment or Git push.


## 4.3.7.5.8.2 - Package publication guard

- Existing publication and package upload code audited.
- Package existence query added without loading archive bytes.
- Package publication blocked with HTTP 409.
- Guard executes after the existing advertisement lock.
- All package locales block standard creative publication.
- IMAGE, VIDEO and HTML publication without packages preserved.
- Existing legacy push separation preserved.
- UZ/RU publication error translations added.
- Six additional mock publication tests added.
- Backend Maven tests: PASSED.
- Real HTTP publication guard: NOT TESTED.
- Real database concurrency: NOT TESTED.
- Package preview and delivery: NOT IMPLEMENTED.
- Production unchanged.
- No deployment or Git push.


## 4.3.7.6.2 - Safe package buttons

- Existing ZIP package policies audited.
- Initial PowerShell anchor ambiguity corrected.
- Normal HTML buttons allowed in ZIP packages.
- Explicit type="button" required.
- Disabled attribute supported.
- Submit and reset buttons rejected.
- Inline JavaScript event handlers rejected.
- Form actions and external links rejected.
- Email and password inputs remain blocked.
- Existing standalone HTML policy unchanged.
- Twelve additional unit tests added.
- Maven test suite: PASSED.
- Browser interaction: NOT TESTED.
- JavaScript execution remains disabled.
- Package publication remains blocked.
- Detailed validation diagnostics pending.
- Production unchanged.
- No deployment or Git push.


## 4.3.7.6.3.2 - Package CSS comments

- Existing CSS and package validation policies audited.
- Normal CSS comments supported during package validation.
- Stylesheets, style elements and inline styles supported.
- Comments replaced with whitespace for validation.
- Original ZIP bytes and SHA-256 remain unchanged.
- Quoted strings preserved.
- Unclosed and nested comments rejected.
- Backslash and control character restrictions preserved.
- External resources and imports remain blocked.
- Existing standalone HTML CSS policy unchanged.
- Seventeen additional unit tests added.
- Maven test suite: PASSED.
- Browser CSS rendering: NOT TESTED.
- Runtime canonical CSS rendering pending.
- Detailed localized validation diagnostics pending.
- JavaScript execution remains disabled.
- Package publication remains blocked.
- Production unchanged.
- No deployment or Git push.


## 4.3.7.6.3.3 - Package validation diagnostics

- Previous backend baseline: 435 passing tests.
- ZIP archive validation errors separated.
- Invalid file validation errors separated.
- HTML, CSS and resource validation errors separated.
- Three localized error codes added in UZ and RU.
- HTTP 400 validation status preserved.
- Existing HTTP 413 size protection preserved.
- Existing security policies unchanged.
- Existing Maven regression suite: PASSED.
- Dedicated diagnostic tests: PENDING.
- Exact filename and element diagnostics: PENDING.
- Real HTTP and Chrome diagnostics: NOT TESTED.
- JavaScript execution remains disabled.
- Package publication remains blocked.
- Production unchanged.
- No deployment or Git push.


## 4.3.7.6.3.5 - Detailed package diagnostics

- Existing resource policy and error response audited.
- Optional structured diagnostic fields added to AuthException.
- Existing normal AuthException responses preserved.
- Forbidden HTML tag and attribute diagnostics added.
- Invalid CSS filename diagnostics added.
- Missing local resource diagnostics added.
- Invalid resource type diagnostics added.
- Invalid file filename diagnostics added.
- Diagnostic values sanitized and bounded.
- Raw HTML and JavaScript content not returned.
- Six additional unit and mock tests added.
- Maven regression suite: PASSED.
- Frontend localized diagnostic rendering: PENDING.
- Real HTTP and browser diagnostics: NOT TESTED.
- Some validation branches retain generic errors.
- JavaScript execution remains disabled.
- Package publication remains blocked.
- Production unchanged.
- No deployment or Git push.


## 4.3.7.7.2 - Package preparation foundation

- Added internal read-only package preparation service.
- Stored archive identity and SHA-256 revalidated.
- Archive size, expanded size and file count checked.
- Existing archive, file and resource policies reused.
- HTML entry and typed resource metadata prepared.
- JavaScript presence detected without execution.
- No public or ADMIN preview endpoint added.
- Publication protection retained.
- Existing backend test suite PASSED.
- Dedicated preparation tests pending.
- Browser and Android execution NOT TESTED.
- No database, payment or production changes.


## 4.3.7.7.3 - Package preparation tests

- Added 13 dedicated preparation unit/mock tests.
- Valid HTML and CSS preparation tested.
- JavaScript detection tested without execution.
- Missing package and incorrect identity rejected.
- Incorrect SHA-256, expanded size and file count rejected.
- Missing index.html rejected.
- Forbidden HTML and external resources rejected.
- Missing local resources rejected.
- Read-only repository interaction verified.
- Backend test suite PASSED.
- Browser and Android rendering NOT TESTED.
- Publication protection retained.
- No database, payment or production changes.


## 4.3.7.7.5 - Internal preview resource preparation

- Existing preparation API preserved.
- Internal preview preparation method added.
- Archive integrity and existing validation reused.
- CSS, PNG, JPEG and MP4 resources prepared.
- JavaScript resource bytes excluded from preview.
- Resource byte arrays defensively copied.
- Preview resource map made immutable.
- Existing backend test suite PASSED.
- Dedicated preview resource tests pending.
- HTML reference rewriting pending.
- Preview HTTP endpoint not exposed.
- Browser and Android rendering NOT TESTED.
- Publication protection retained.
- No database, payment or production changes.

## 4.3.7.7.6.3 - MP4 structural fixture

- Corrected the structural MP4 test fixture.
- Non-empty moov and mdat boxes are required.
- Four structural validation tests passed.
- Existing production validation remains unchanged.
- Preview resource integration tests remain pending.
- Actual video playback is NOT TESTED.
- JavaScript execution remains disabled.
- Production unchanged.


## 4.3.7.7.6.4 - Preview resource verification

- Added 10 preview resource unit/mock tests.
- Existing 13 preparation tests preserved.
- Corrected MP4 structural fixture reused.
- CSS, PNG, JPEG and MP4 byte integrity verified.
- JavaScript resource exclusion verified.
- Immutable resource map and defensive copies verified.
- UZ/RU package isolation verified.
- Invalid archive hash rejected.
- Read-only repository interaction verified.
- Backend test suite PASSED.
- Actual MP4 playback NOT TESTED.
- Browser and Android preview NOT TESTED.
- Publication protection retained.
- No payment, database or production changes.


## 4.3.7.7.7 - Internal resource binding foundation

- Added independent package resource binding class.
- PNG, JPEG and MP4 data URI preparation.
- CSS resource retrieval and revalidation.
- Resource path and MIME restrictions.
- External resource paths rejected.
- JavaScript resource binding prohibited.
- Binary resource budget: 30 MiB.
- Encoded resource budget: 41 MiB.
- Repeated resource encoding cached per binding.
- Existing backend test suite PASSED.
- Dedicated binding tests pending.
- CSS URL rewriting pending.
- Final document size and concurrency limits pending.
- HTML document reconstruction pending.
- HTTP endpoint not exposed.
- Browser and Android rendering NOT TESTED.
- Publication protection retained.
- No database, payment or production changes.


## 4.3.7.7.8 - Resource binding tests

- Added 12 dedicated unit tests.
- PNG, JPEG and MP4 data URI encoding verified.
- Binary encoding integrity verified.
- Repeated resource encoding cache verified.
- CSS retrieval and validation verified.
- Missing and mismatched resources rejected.
- External and traversal paths rejected.
- JavaScript resources rejected.
- External CSS image URLs rejected.
- Backend test suite PASSED.
- Synthetic bytes used for binding unit tests.
- Actual media playback NOT TESTED.
- Resource budget boundary tests pending.
- CSS URL rewriting and HTML reconstruction pending.
- Browser and Android rendering NOT TESTED.
- Publication protection retained.
- No database, payment or production changes.


## 4.3.7.7.9.1 - CSS resource binding

- Added parser-based CSS resource binding.
- Existing CSS security validation reused.
- External stylesheet and inline style binding added.
- Local background images converted to data URIs.
- CSS comments normalized before validation.
- Only validated image resources accepted.
- Background and background-image URI properties supported.
- Repeated embedded URI size counted.
- Per-CSS output limit: 16 MiB.
- Existing backend test suite PASSED.
- Dedicated CSS binding tests pending.
- Browser parser compatibility NOT TESTED.
- Final document aggregate size limit pending.
- HTML reconstruction and HTTP endpoint pending.
- JavaScript execution remains disabled.
- Publication protection retained.
- No database, payment or production changes.


## 4.3.7.7.9.2 - CSS resource binding tests

- Added 18 dedicated CSS binding unit tests.
- Resource binding dependencies mocked.
- Local background image binding tested.
- Multiple images and quoted URLs tested.
- Inline styles and stylesheet files tested.
- Media queries and comments tested.
- Ordinary CSS preservation tested.
- External and missing resources rejected.
- CSS imports and unsupported URI properties rejected.
- User-supplied data URIs rejected.
- HTML injection and oversized output rejected.
- Empty and null CSS handling tested.
- Backend test suite PASSED.
- Browser rendering NOT TESTED.
- Actual image decoding in browser NOT TESTED.
- JavaScript execution remains blocked.
- Publication protection retained.
- Production unchanged.


## 4.3.7.7.10 - Preview document reconstruction

- Added internal HTML document reconstruction.
- HTML rebuilt using explicit tag and attribute allowlists.
- Local CSS files embedded using existing CSS binding.
- Inline CSS and style elements processed.
- PNG, JPEG and MP4 resources embedded as data URIs.
- JavaScript elements excluded.
- Restrictive Content Security Policy added.
- Uploaded meta elements not copied.
- Button elements retained without JavaScript execution.
- Autoplay video forced muted.
- Aggregate document limit: 48 MiB.
- Existing backend test suite PASSED.
- Dedicated reconstruction tests pending.
- Memory and concurrency protection pending.
- Sandboxed frontend rendering pending.
- HTTP endpoint not exposed.
- Browser and Android rendering NOT TESTED.
- Publication protection retained.
- No database, payment or production changes.


## 4.3.7.7.11 - Preview document tests

- Added 20 dedicated reconstruction unit tests.
- HTML content and attributes verified.
- Restrictive CSP verified.
- Stylesheet, inline CSS and style elements tested.
- Image, video, poster and source binding tested.
- Script and event handler removal tested.
- Button preservation without JavaScript tested.
- Redirect metadata and base element removal tested.
- External and missing resources rejected.
- Forbidden iframe and form elements rejected.
- Escaped text and comment handling tested.
- Synthetic media bytes used.
- Backend test suite PASSED.
- Aggregate memory and concurrency tests pending.
- Actual browser rendering and media playback NOT TESTED.
- Android rendering NOT TESTED.
- JavaScript execution remains blocked.
- Publication protection retained.
- No database, payment or production changes.


## 4.3.7.7.12 - Preview concurrency guard

- Added singleton preview concurrency guard.
- One concurrent preparation per application instance.
- Additional requests rejected without waiting.
- Permit released after success, exception or error.
- Added seven dedicated unit tests.
- Concurrent execution tested using real threads.
- Backend test suite PASSED.
- Guard not yet connected to preview endpoint.
- HTTP busy response mapping pending.
- Aggregate memory boundary tests pending.
- Response serialization memory protection pending.
- Multi-instance concurrency protection pending.
- Browser and Android rendering NOT TESTED.
- JavaScript execution remains blocked.
- Publication protection retained.
- No database, payment or production changes.


## 4.3.7.7.13.1 - ADMIN package preview API

- Added dedicated ADMIN package preview controller.
- GET /api/admin/advertisements/{id}/packages/{locale}/preview.
- Existing package preparation and reconstruction reused.
- Preview returned as JSON, not executable HTML response.
- No-store, nosniff and restrictive response CSP added.
- JavaScript availability reported separately from execution.
- JavaScript execution remains disabled.
- Concurrent preparation and synchronous JSON writing guarded.
- Busy requests return HTTP 429 with Retry-After.
- Invalid or unavailable packages return HTTP 422.
- Existing backend test suite PASSED.
- Dedicated controller tests pending.
- Actual ADMIN, USER and guest HTTP authorization tests pending.
- Servlet and proxy buffering memory limits NOT VERIFIED.
- Frontend sandbox integration pending.
- Browser and Android rendering NOT TESTED.
- Publication protection retained.
- No database, payment or production changes.


## 4.3.7.7.13.2 - ADMIN preview controller tests

- Added 12 dedicated controller unit tests.
- Mock preparation service used.
- Real preview reconstruction and concurrency guard used.
- Successful JSON response tested.
- Advertisement identity, locale and hash tested.
- UTF-8 and JSON content type tested.
- Cache and security headers tested.
- JavaScript presence and disabled execution tested.
- Invalid package HTTP 422 tested.
- Internal validation details not exposed.
- Busy HTTP 429 and Retry-After tested.
- Recovery after busy and invalid requests tested.
- Fresh preparation on each request tested.
- Backend test suite PASSED.
- Actual HTTP authorization NOT TESTED.
- Browser and Android rendering NOT TESTED.
- Servlet and proxy memory limits NOT VERIFIED.
- Publication protection retained.
- No database, payment or production changes.

## 4.3.7.8.1.2 - ZIP Package Delivery Foundation

- Added AdvertisementPackageDeliveryService.
- Restricted delivery to the selected TEST_ONLY account.
- Rechecks publication, schedule, channel and placement.
- Resolves UNIVERSAL or exact UZ/RU package.
- Revalidates stored ZIP and reconstructs preview HTML.
- Shares existing single-permit preparation guard.
- JavaScript remains disabled.
- Existing backend regression tests passed.
- Dedicated delivery tests pending.
- Storefront API integration pending.
- Response streaming and concurrency protection pending.
- Publication protection retained.
- Payment systems and production unchanged.

## 4.3.7.8.1.3 - ZIP Delivery Security Tests

- Added 20 dedicated negative-path delivery tests.
- Guest and unrelated account access rejected.
- Public and disabled audiences rejected.
- Draft, paused, archived and expired ads rejected.
- Future schedules rejected.
- Disabled channels and placements rejected.
- Missing settings and packages rejected.
- Exact locale selection verified without fallback.
- Unauthorized requests cannot reach package preparation.
- Dedicated security tests: MOCK TESTED.
- Backend regression suite: PASSED.
- Successful delivery and concurrent modification tests pending.
- Real HTTP delivery: NOT TESTED.
- Publication protection retained.
- Production unchanged.

## 4.3.7.8.1.4 - ZIP Delivery Success Tests

- Added 14 delivery success and lifecycle tests.
- Universal WEB/APP UZ/RU delivery verified.
- Exact localized package selection verified.
- Response identity and SHA-256 verified.
- Actual preview document builder exercised.
- JavaScript remains disabled.
- Invalid package rejection verified.
- Pause, audience, channel and placement changes during preparation simulated.
- Busy guard and permit recovery verified.
- Repository and preparation dependencies: MOCK TESTED.
- Real database concurrency: NOT TESTED.
- Real HTTP delivery: NOT TESTED.
- Publication protection retained.
- Production unchanged.

## 4.3.7.8.2.1 - USER ZIP Delivery API

- Added separate storefront package delivery controller.
- GET /api/site/advertisements/{id}/package.
- Explicit channel, placement and language parameters.
- User identity obtained exclusively from authenticated JWT.
- Anonymous and malformed JWT subjects rejected.
- Unauthorized or unavailable package returns 404.
- Response is JSON, never directly executable HTML.
- Cache-Control no-store, private.
- Authorization Vary, nosniff and restrictive CSP headers.
- Existing IMAGE, VIDEO and HTML controllers unchanged.
- Existing publication protection retained.
- Backend regression tests: PASSED.
- Controller-specific tests: NOT TESTED.
- Real HTTP delivery: NOT TESTED.
- Website and Android integration: PENDING.
- JavaScript execution remains disabled.
- Production unchanged.

## 4.3.7.8.2.2 - USER ZIP Controller Security Tests

- Added 12 dedicated controller tests.
- Anonymous and malformed JWT subjects rejected.
- Authenticated identity forwarded to delivery service.
- WEB/APP and UZ/RU parameters verified.
- All six placements verified.
- Successful response returns 200.
- Unavailable package returns 404.
- Successful and rejected responses use no-store/private.
- JSON content type and security headers verified.
- Delivery service dependency: MOCK TESTED.
- Controller tests: PASSED.
- Backend regression tests: PASSED.
- Actual HTTP routing and Spring Security filter chain: NOT TESTED.
- Real database concurrency: NOT TESTED.
- Publication protection retained.
- JavaScript execution remains disabled.
- Production unchanged.

## 4.3.7.8.2.3 - Initial HTTP Security Test

- Initial result: 4 passed, 26 failed.
- Anonymous requests returned HTTP 401 instead of expected 404.
- Incorrect HTTP expectation identified.
- Authentication protection retained.

## 4.3.7.8.2.4 - Corrected HTTP Security Test

- Actual HTTP tests: 30/30 PASSED.
- Anonymous requests: 24/24 rejected with HTTP 401.
- Invalid JWT requests: 4/4 rejected with HTTP 401.
- Anonymous unknown advertisement requests: 2/2 rejected.
- Authentication required for ZIP package delivery.
- Authenticated endpoint routing: NOT VERIFIED.
- Authorized package delivery: NOT TESTED.
- Backend security configuration unchanged.
- Publication protection retained.
- Database and payment systems unchanged.
- Production unchanged.

## 4.3.7.8.2.5 - Authentication Route Audit

- Existing authentication controller inspected.
- ZIP delivery route was missing from SecurityConfig.
- Default denyAll prevented authenticated routing.
- Previous anonymous HTTP 401 tests remain valid.
- Authenticated delivery was not verified.

## 4.3.7.8.2.6 - ZIP Delivery Security Route

- Added explicit authenticated GET matcher.
- Route: /api/site/advertisements/*/package.
- Anonymous access remains prohibited.
- Invalid JWT protection retained.
- Existing JWT validation unchanged.
- Existing ADMIN authorization unchanged.
- TEST_ONLY audience checks retained.
- Existing IMAGE, VIDEO and HTML routes unchanged.
- Payment security rules unchanged.
- Backend regression tests: PASSED.
- Actual authenticated HTTP routing: NOT TESTED.
- Publication protection retained.
- JavaScript execution remains disabled.
- Database unchanged.
- Production unchanged.

## 4.3.7.8.2.7 - Initial USER HTTP Test

- Initial authentication blocked by HTTP 400.
- Advertisement endpoint tests were not executed.

## 4.3.7.8.2.7.2 - Authentication Validation Audit

- AuthRequests.SignIn inspected.
- Mandatory termsAccepted and privacyAcknowledged identified.
- Existing authentication and OTP protection retained.

## 4.3.7.8.2.7.3 - Corrected USER HTTP Tests

- Mandatory login consent fields supplied with user consent.
- Real normal USER authentication verified.
- Reviewer account excluded.
- Unpublished ZIP requests: 24/24 PASSED.
- Unknown package requests: 4/4 PASSED.
- Anonymous requests: 2/2 PASSED.
- Invalid JWT requests: 2/2 PASSED.
- Actual HTTP tests: 32/32 PASSED.
- Authenticated endpoint routing verified.
- Normal authentication session created.
- Credentials and tokens not printed.
- Published ZIP delivery: NOT TESTED.
- Publication protection retained.
- JavaScript remains disabled.
- Source code and payment systems unchanged.
- Production unchanged.


## 4.3.7.8.3.3 - Shared Checked Execution Guard

- Existing delivery and preview tests audited.
- Existing semaphore retained.
- Checked exception support added.
- Existing and checked operations share one permit.
- Permit released after IOException, runtime exception and Error.
- Parallel operation protection tested.
- New targeted tests: 8/8 PASSED.
- Backend regression tests: PASSED.
- USER response streaming integration: PENDING.
- Actual HTTP concurrency: NOT TESTED.
- Existing controllers unchanged.
- Publication protection retained.
- JavaScript execution remains disabled.
- Database and payment systems unchanged.
- Production unchanged.


## 4.3.7.8.3.4 - Protected USER Delivery Operation

- Shared checked guard integrated into a new delivery operation.
- Existing prepare method retained.
- Authentication and TEST_ONLY restrictions retained.
- Channel, placement and locale checks retained.
- Visibility revalidated before content writing.
- Content writer executes while the shared permit is held.
- IOException propagated with automatic permit release.
- Busy exception propagated for future HTTP 429 handling.
- JavaScript execution remains disabled.
- Existing regression tests: PASSED.
- Dedicated protected delivery tests: PENDING.
- Controller integration: PENDING.
- Actual HTTP concurrency: NOT TESTED.
- Publication protection retained.
- Database and payment systems unchanged.
- Production unchanged.


## 4.3.7.8.3.5 - Protected Delivery Tests

- Authorized USER delivery verified with mocked repositories.
- Guest and unrelated USER rejected.
- Public audience and draft delivery rejected.
- Pause during preparation prevents writing.
- Audience change during preparation prevents writing.
- Invalid package rejected.
- Writer IOException releases shared permit.
- Busy guard rejects delivery.
- Localized Russian Android delivery verified.
- JavaScript remains disabled.
- Parallel USER and ADMIN guard operations blocked while writer is active.
- Permit recovery verified.
- Dedicated tests: 12/12 PASSED.
- Backend regression tests: PASSED.
- Actual HTTP response integration: PENDING.
- Actual network concurrency: NOT TESTED.
- Publication protection retained.
- Production source, database and payment systems unchanged.


## 4.3.7.8.3.6.2 - Protected HTTP Controller Integration

- USER controller now uses deliverProtected.
- JSON serialization and servlet buffer flush occur inside the shared guard.
- Existing JSON response fields retained.
- Existing endpoint URL and parameters retained.
- HTTP 404 retained for unavailable packages.
- HTTP 429 with Retry-After 3 added for busy guard.
- Existing security and no-cache headers retained.
- Existing 12 controller test scenarios migrated.
- Two additional controller tests added.
- Controller tests: 14/14 PASSED.
- Backend regression tests: PASSED.
- Controller tests use mocked service and servlet response.
- Actual network concurrency: NOT TESTED.
- Full client receipt is not guaranteed by servlet flush.
- Publication protection retained.
- JavaScript remains disabled.
- Database and payment systems unchanged.
- Production unchanged.


## 4.3.7.8.3.7.1 - Actual HTTP Security Verification

- Backend restarted successfully.
- Actual anonymous HTTP requests: 24/24 PASSED.
- WEB channel: 12/12 PASSED.
- APP channel: 12/12 PASSED.
- Uzbek and Russian languages verified.
- All six advertisement placements verified.
- All anonymous requests returned HTTP 401.
- Controller tests: 14/14 PASSED.
- HTTP 429: MOCK TESTED.
- Actual authorized delivery: NOT TESTED after controller update.
- Actual HTTP concurrency: NOT TESTED.
- ZIP publication protection retained.
- JavaScript remains disabled.
- Website and Android ZIP rendering: PENDING.
- Database and payment systems unchanged.
- Production unchanged.


## 4.3.7.8.4.2 - Storefront PACKAGE Metadata

- PACKAGE format added to storefront delivery.
- packageUrl and packageSha256 fields added.
- Existing IMAGE, VIDEO and HTML fields retained.
- ZIP archive and prepared HTML excluded from listing.
- Metadata projection used without archive loading.
- PACKAGE delivery restricted to TEST_ONLY selected account.
- Exact UNIVERSAL, UZ or RU package selection.
- Missing locale or invalid SHA-256 fails closed.
- Existing creative fallback blocked for package advertisements.
- Legacy binary media endpoint blocked for package advertisements.
- Existing storefront test fixture updated for repository dependency.
- Backend regression: PASSED.
- Dedicated PACKAGE listing tests: PENDING.
- Client hash verification: PENDING.
- Actual HTTP concurrency: NOT TESTED.
- Website and Android PACKAGE rendering: PENDING.
- Publication protection retained.
- JavaScript remains disabled.
- Database and payment systems unchanged.
- Production unchanged.


## 4.3.7.8.4.3.1 - PACKAGE Storefront Security Tests

- Initial 16 tests failed during Mockito setup due to nested stubbing. Changes rolled back.
- Nested stubbing corrected using doReturn before when.
- Selected account receives PACKAGE metadata.
- Listing does not load archive entities.
- Guest and unrelated accounts rejected.
- Public and disabled audiences rejected.
- Exact UZ/RU locale selection verified.
- Missing locale cannot fall back to legacy creative.
- Invalid hash and missing metadata rejected.
- Paused, draft and expired advertisements rejected.
- Disabled channels and placements rejected.
- Legacy binary media endpoint rejects packages.
- Popup frequency and close delay preserved.
- Dedicated PACKAGE tests: 16/16 PASSED.
- Backend regression: PASSED.
- Repository interactions verified using mocks.
- Actual database projection performance: NOT TESTED.
- Actual authorized PACKAGE HTTP delivery: NOT TESTED.
- Actual HTTP concurrency: NOT TESTED.
- Client integration and hash matching: PENDING.
- Publication protection retained.
- JavaScript remains disabled.
- Database and payment systems unchanged.
- Production unchanged.

## 4.3.7.9.1 - ZIP test publication

- ZIP publication enabled for TEST_ONLY audience.
- Required locale packages validated before publication.
- Existing audience, schedule and revision checks retained.
- JavaScript execution remains disabled.
- Backend tests, frontend lint and build passed.
- Actual publication and device rendering pending.
- Database, payment systems and production unchanged.


---
<!-- CONTACT-MANAGEMENT-5.1 -->
Updated: 2026-12-06 15:37:12

## Stage 5.1 - Universal Contact Management Backend

### Source files planned in the backend script

- contact/enums/ContactType.java
- contact/entity/ContactMethod.java
- contact/repository/ContactRepository.java
- contact/dto/request/ContactRequest.java
- contact/dto/request/ContactEnabledRequest.java
- contact/dto/response/ContactResponse.java
- contact/mapper/ContactMapper.java
- contact/service/ContactService.java
- contact/controller/PublicContactController.java
- contact/controller/AdminContactController.java
- contact/config/ContactSchemaConfig.java

### Database

SQL resource:

src/main/resources/db/contact/contact_methods.sql

The proposed schema initializer uses the local-test profile.
Production migration is not implemented.

### Verification status

- Backend script supplied to the user.
- Actual source presence: see local inventory below.
- Compilation: not verified.
- Backend startup: not verified.
- Database table creation: not verified.
- API runtime behavior: not verified.
- ADMIN authorization: not runtime verified.
- Database and build tests skipped by user request.
- User will perform manual localhost acceptance.

### Remaining work

- Verify backend startup and schema availability.
- ADMIN contact management interface.
- Website public contact integration.
- Android public contact integration.
- Remove hardcoded phone and email values.
- Uzbek and Russian API error localization.
- Ultra Premium Contact interface.
- Manual user acceptance.
- Production migration before any future deployment.

Do not mark the stage completed without user confirmation.

### Local source inventory
Java files found: 11
- src\main\java\uz\osonmarket\contact\config\ContactSchemaConfig.java
- src\main\java\uz\osonmarket\contact\controller\AdminContactController.java
- src\main\java\uz\osonmarket\contact\controller\PublicContactController.java
- src\main\java\uz\osonmarket\contact\dto\request\ContactEnabledRequest.java
- src\main\java\uz\osonmarket\contact\dto\request\ContactRequest.java
- src\main\java\uz\osonmarket\contact\dto\response\ContactResponse.java
- src\main\java\uz\osonmarket\contact\entity\ContactMethod.java
- src\main\java\uz\osonmarket\contact\enums\ContactType.java
- src\main\java\uz\osonmarket\contact\mapper\ContactMapper.java
- src\main\java\uz\osonmarket\contact\repository\ContactRepository.java
- src\main\java\uz\osonmarket\contact\service\ContactService.java

SQL resource exists: True



---
<!-- CONTACT-MANAGEMENT-5.3 -->
Updated: 2026-12-06 15:40:33

Stage 5.3 ADMIN Contact Management source changes:
- services/contactApi.ts
- components/AdminContactsPage.tsx
- components/adminContacts.css
- App.tsx
- components/StoreHeader.tsx
- WebsiteMetadata.tsx where present.

Applied to frontend and mobile.
Build, API runtime and manual acceptance remain unverified.
Database schema availability remains unverified.


---
<!-- CONTACT-MANAGEMENT-5.4 -->
Updated: 2026-12-06 15:44:52

Stage 5.4 public contact source implementation:
- services/publicContactApi.ts
- components/PublicContacts.tsx
- components/publicContacts.css
- components/LegalPage.tsx
- components/AuthPortal.tsx

Applied to Website and Android source.
Existing /contact route retained.
Existing profile contact link renamed.
Hardcoded contact block replaced with public API.
Loading, empty, error and retry states added.
Build and runtime acceptance remain unverified.

<!-- CONTACT-MANAGEMENT-5.4.1 -->
## Support Chat Navigation Fix

- Website SUPPORT opens /chat?thread=admin in a new tab.
- target="_blank" and rel="noopener noreferrer".
- Android internal chat navigation remains unchanged.
- Backend and other contact types remain unchanged.
- Manual runtime verification pending.


## AUTH-HEADER-5.4.3
5.4.3: AuthPortal header replaced in frontend and mobile. Authentication forms and handlers preserved. Runtime acceptance pending.


## PUBLIC-HEADER-5.4.4
5.4.4: Contact navigation and three guest sign-in button styles prepared for Website and Android. Runtime verification pending.


## AUTH-CONTACT-5.4.5
5.4.5: Removed duplicate contact button below AUTH forms in Website and Android. Manual verification pending.

## 5.5.1 - Ultra Modern AUTH 2026 [OSON-AUTH-5.5.1]

Date: 2026-12-06
- Website and Android AUTH presentation updated.
- Shared scoped ultraAuth.css added.
- Lavender-peach gradient and glass authentication card.
- Purple buttons, inputs, segmented navigation and steps.
- Responsive layout and reduced-motion support.
- Existing StoreHeader and SiteFooter preserved.
- Authentication logic, OTP, Google OAuth, validation,
  API, backend and payment systems unchanged.
- Source changes prepared with exact-anchor prechecks.
- Runtime, Android device and build verification pending.
- Next: user visual acceptance and AUTH flow verification.

## 5.5.2 - AUTH Purple Color System [OSON-AUTH-5.5.2]

- Added scoped Ant Design theme provider to AUTH main.
- Purple primary, hover, active and focus colors.
- Updated native checkbox, radio, steps and primary buttons.
- Updated browser autofill appearance.
- Header, footer and authentication handlers preserved.
- Backend, database and payment logic unchanged.
- Custom CAPTCHA and legal modal colors require visual verification.
- Website and Android runtime verification pending.

## Ultra Modern AUTH 2026 [OSON-AUTH-2026-FINAL]

Date: 2026-12-06
- Premium AUTH presentation for Website and Android.
- Fingerprint symbol, lavender-peach background,
  centered headings, modern card and segmented controls.
- Purple primary controls, native checkboxes,
  autofill, focus and responsive presentation.
- Existing authentication handlers, OTP, Google,
  consent validation and API logic preserved.
- No backend, database, payment or production changes.
- Custom CAPTCHA and legal modal colors remain
  subject to visual verification.
- Floating labels and custom progress bars pending.
- Runtime and Android device acceptance pending.

## AUTH Purple Cleanup [OSON-AUTH-PURPLE-CLEANUP]

- Removed legacy green palette from AUTH verification,
  consent and OTP component color tokens.
- Updated consent information palette to lavender.
- Added AUTH-specific legal modal primary button styling.
- Existing validation, consent and OTP logic retained.
- Shared AUTH components may also affect guest login.
- Backend, database and production unchanged.
- Visual acceptance and device verification pending.

## AUTH Consent Color Fix [AUTH-VIOLET-TOKEN-FIX]

- Corrected malformed violet Tailwind color tokens.
- Restored valid consent confirmation button background.
- Corrected checkbox, CAPTCHA and OTP color tokens.
- Preserved document scroll requirement and consent handler.
- No authentication, backend or database logic changed.
- Website and Android visual verification pending.

## AUTH OTP Purple Notice [AUTH-OTP-PURPLE-NOTICE]

- Scoped OTP success and information alerts to purple.
- Lavender background and purple border, icon and text.
- Existing error colors preserved.
- No TSX or authentication logic changes.
- Website and Android visual verification pending.

## AUTH Cart Removal [AUTH-CART-REMOVAL]

- Hide floating cart on /auth and all /auth/* routes.
- Applies to Website and Android.
- Sign-in, registration, OTP and password recovery.
- Catalog cart, quantities and checkout preserved.
- ADMIN cart unchanged.
- No backend or database changes.
- Runtime visual verification pending.

## CART-VISIBILITY-ALLOWLIST-20261206

- Website and Android customer floating cart is visible only in Products and Orders sections.
- Existing isCatalogRoute and isCustomerOrdersRoute are reused.
- All other routes hide the floating cart.
- Cart contents, checkout, payment, backend and ADMIN controls are unchanged.
- Source patch prepared; browser and Android runtime verification pending.

## Guest AUTH 2026 Modal [GUEST-AUTH-2026-MODAL]

- Updated guest authentication modal for Website and Android.
- Fixed consent layout in sign-in and sign-up forms.
- Full-width consent rows and vertically arranged actions.
- Centered responsive modal with internal scrolling.
- Purple fingerprint, tabs, inputs, buttons and OTP alerts.
- Existing selected product/cart context preserved.
- Existing sign-in, sign-up, OTP, Google, CAPTCHA,
  consent and authentication callbacks preserved.
- No backend, database or production changes.
- Browser and Android runtime verification pending.

## Ultra Premium Startup Loading 2026 [ULTRA-STARTUP-2026-5.6.1]

- Updated Website and Android startup loading appearance.
- Lavender and peach gradient background.
- Premium white loading card.
- Purple brand fallback and spinner.
- Existing dynamic logo and cached logo logic preserved.
- Existing startup lifecycle and session checks preserved.
- Scoped CSS changes only.
- Profile skeleton and other loading components remain separate tasks.
- Runtime verification pending.
- No backend, database or production changes.

## Ultra Premium Loading 2026 Final [ULTRA-LOADING-2026-5.6.2]

- Approved lavender-peach loading design.
- White rounded card and purple lock icon.
- Animated purple ring and indeterminate progress bar.
- Initial startup updated in Website and Android.
- Profile loader updated where exact source anchors match.
- Existing startup logo cache retained.
- Existing session and startup lifecycle unchanged.
- No artificial loading delay or fake percentage.
- Reduced-motion support retained.
- Initial language follows HTML language.
- Browser and Android runtime verification pending.
- Other profile skeleton variants require separate verification.
- No database, backend or production changes.


## LUXURY-GLASS-AVATAR

- USER profile avatar header redesigned for Website and Android.
- Responsive desktop, tablet and mobile layouts.
- Purple gradient, circular avatar, premium upload controls.
- Existing gallery, file picker, upload, delete and session handlers preserved.
- Existing 25 MB limit and image preparation preserved.
- ADMIN appearance remains unchanged.
- Backend, database and authentication logic unchanged.
- Browser and Android runtime verification pending.
- Continue with manual visual verification before next stage.


## LUXURY-GLASS-PERSONAL-PROFILE

- USER personal information form redesigned.
- Website and Android share responsive purple styling.
- Personal information fields and save/reset icons added.
- Real API-driven loading and success feedback.
- Success shown only after successful profile update.
- Success feedback closes automatically after 2200 ms.
- Duplicate personal save requests guarded.
- Existing validation and API handlers preserved.
- ADMIN styling preserved.
- Backend and database unchanged.
- Browser and Android runtime verification pending.


## LUXURY-GLASS-ACCOUNT-SETTINGS

- USER username and language cards redesigned.
- Purple inputs, icons and save buttons.
- API-driven loading and success feedback.
- Duplicate settings save requests guarded.
- Success feedback closes after 2200 ms.
- Read-only account details redesigned with icons.
- Responsive desktop, tablet and mobile layouts.
- Existing profile data and validation preserved.
- ADMIN styling preserved.
- Backend and database untouched.
- Runtime verification pending.


## LUXURY-PROFILE-LANGUAGE-SELECT-FIX

- USER profile language select uses purple focus.
- Selected and hovered options use lavender colors.
- Popup styling isolated from ADMIN.
- Website and Android source updated.
- Language saving logic unchanged.
- Manual verification pending.


## LUXURY-PROFILE-LANGUAGE-FLAGS

- USER profile language selector displays UZ and RU SVG flags.
- Flags appear in selected values and dropdown options.
- Existing purple Luxury Glass styling preserved.
- ADMIN rendering remains unchanged.
- Language saving and API logic unchanged.
- Website and Android source changes.
- Manual verification pending.


## TELEGRAM-PREMIUM-BLOCKED-PROFILE

- Website and Android blocked profile overlay styling.
- Premium lavender gradient, circular avatar, purple unblock button.
- Responsive profile modal and dark photo viewer.
- Existing block/unblock API and handlers preserved.
- Non-blocked profile appearance preserved.
- Zoom, pan and asynchronous unblock feedback pending.
- Runtime and build verification pending.


## TELEGRAM-PREMIUM-BLOCKED-USERS

- USER profile blocked-users entry redesigned.
- Embedded blocked-users page redesigned.
- Purple search, avatar cards, counter and unblock controls.
- Website and Android source updated together.
- Existing API, pagination, confirmation and profile overlay preserved.
- ADMIN design and backend unchanged.
- Existing loading and success notifications preserved.
- Runtime verification pending.
- No deployment or database changes.


## ROYAL-GOLD-BADGE-6.1

- User approved Royal Gold circular badge.
- Website and Android source updated.
- Gold gradient, double border and star SVG.
- Existing Uzbek and Russian labels preserved.
- Responsive 56px desktop and 46px mobile.
- Subtle shine with reduced-motion support.
- Existing new-product expiry logic preserved.
- Admin settings and backend unchanged.
- No database or production changes.
- Runtime verification pending user acceptance.


## MINIMAL-SPARK-ELECTRIC-PURPLE

- User rejected Royal Gold because it covered product images.
- Selected Minimal Spark with Electric Purple.
- Top-left badge position preserved.
- Transparent background and compact uppercase label.
- Animated purple dot and moving underline.
- Reduced-motion accessibility supported.
- Website and Android CSS updated.
- Existing component, translations and expiry logic preserved.
- Backend, database and ADMIN settings unchanged.
- Runtime acceptance pending.


## RAINBOW-GLASS-ANIMATED-BADGE

- User rejected Minimal Spark and selected Rainbow Glass.
- Previous badge design superseded.
- Compact top-left glass capsule.
- Pink, blue and emerald animated color transitions.
- Five-second color cycle and animated sparkle.
- Responsive desktop and mobile styling.
- Reduced-motion accessibility supported.
- Website and Android CSS updated.
- Existing Uzbek and Russian translations preserved.
- Existing badge expiry logic and ADMIN settings preserved.
- Backend and database unchanged.
- Runtime verification pending user acceptance.


## ROYAL-SECURITY-DESIGN

- USER Website and Android security settings redesigned.
- Royal purple gradient cards, icons, inputs and buttons.
- Email change, OTP, password change, session refresh,
  logout and Google authentication logic preserved.
- ADMIN styling preserved by role-scoped CSS.
- Existing backend and database untouched.
- Manual runtime verification pending.
- Next: verify Website and Android security screens.


## LUXURY-UPDATE-SMART-ROTATION
- Android update modal: Luxury Glass design.
- Purple circular emblem with white rotating arrows.
- Smart Rotation: 180-degree rotation, pause, repeat.
- Localized Uzbek/Russian content preserved.
- Existing version checks, required update rules,
  dismissal and download handlers unchanged.
- Android-only visual change.
- Physical device verification pending.
- Preserve all previous project history.


## MIDNIGHT-PREMIUM-MOBILE-MENU
- USER mobile drawer: Midnight Premium design.
- Dark purple gradient and lavender typography.
- Premium profile card with user icon.
- Purple active navigation and logout styling.
- Existing navigation, notifications, language,
  logout and dynamic SiteLogo preserved.
- ADMIN and guest drawer themes unchanged.
- Website mobile and Android source changes.
- Physical device and browser verification pending.
- No backend or database changes.
- Preserve previous project history.


## MIDNIGHT-PREMIUM-CONTRAST-FIX
- Browser screenshot revealed white drawer background.
- Corrected drawer background and text contrast.
- Website mobile and Android CSS only.
- Runtime verification pending.
- Existing functionality preserved.


## LUXURY-LIGHT-MOBILE-MENU - 2026-12-06 17:45

- USER mobile/tablet menu: Luxury Light design.
- Lavender and peach gradient replaces Midnight appearance.
- Real profile avatar uses existing authenticated avatar API.
- Object URLs are released on cleanup.
- Default icon remains when avatar is unavailable.
- Premium language selector enabled for USER.
- Existing navigation and logout behavior preserved.
- ADMIN menu styling remains unchanged.
- Backend and database untouched.
- Website and Android source changes prepared.
- Runtime acceptance and build tests pending.


## AURORA-GLASS-MOBILE-ABOUT

- Mobile About page redesigned for viewport widths <= 767px.
- Website and Android sources updated.
- Compact glass hero with existing dynamic SiteLogo.
- Lavender and peach gradient, improved text contrast.
- Compact feature and social cards.
- Mobile quick links to /branches and /contact.
- Additional bottom spacing for mobile navigation.
- Desktop appearance and existing API preserved.
- Backend, database and production untouched.
- Status: source changes only; manual visual verification pending.
- Next: verify Website mobile viewport and Android device.


## ROYAL-PURPLE-DOCK - 2026-12-06 17:52

- USER native bottom navigation redesigned.
- Royal Purple gradient and glass active state.
- White and lavender text with improved contrast.
- Animated active navigation indicator.
- Existing navigation routes preserved.
- Dynamic cart/orders switching preserved.
- Cart quantity badge changed to red.
- Existing dock height and safe-area spacing preserved.
- Reduced-motion accessibility supported.
- Website and Android source styles updated.
- Native-only visibility preserved.
- ADMIN, backend and database untouched.
- Profile avatar and chat unread badge not added in this stage.
- Build and device acceptance pending.


## PREMIUM-SHOPPING-UNIVERSAL-DOCK - 2026-12-06 18:01

- Premium Shopping emoji navigation.
- Royal Purple gradient retained.
- White labels, 11px standard, 10px small screens.
- Removed conflicting green text utilities.
- Standalone JSX label safely replaced.
- Cart accessibility label preserved.
- Android checkingProfile guard preserved.
- Android native navigation retained.
- Authenticated USER website navigation below 768px.
- Desktop and ADMIN navigation unchanged.
- Existing routes and cart quantity preserved.
- Existing auth and delete-account exclusions preserved.
- Dock height 72px with safe-area spacing.
- Uzbek and Russian labels preserved.
- Profile avatar and chat unread badge pending.
- Backend, database and production untouched.
- Build and manual acceptance pending.


## LUXURY-COLOR-TILES-CUSTOM - 2026-12-06 18:08

- USER mobile drawer Luxury Color Tiles Custom Edition.
- Catalog: shopping bags.
- Chat: speech balloon.
- Branches: department store.
- About: information emoji.
- Orders: receipt emoji.
- Profile: user emoji.
- Security: shield emoji.
- Notifications: bell emoji.
- Lavender 36px icon tiles.
- Reduced-motion accessibility preserved.
- Website and Android use identical icon mapping.
- Existing avatar loading and profile data preserved.
- Existing navigation, language and logout preserved.
- ADMIN and desktop navigation unchanged.
- Guest navigation unchanged.
- Backend, database and production untouched.
- Build and device acceptance pending.


## TELEGRAM-FULLSCREEN-CHAT-PRIVACY - 2026-12-06 18:19

- Telegram Fullscreen USER chat layout.
- Hide bottom navigation inside Support and System threads.
- Restore bottom navigation when returning to chat list.
- Remove reserved bottom dock spacing inside conversations.
- Preserve desktop two-column chat layout.
- Preserve existing chat messages, attachments and voice functions.
- Android ChatPrivacyPlugin uses FLAG_SECURE.
- Enable protection inside Support and System conversations.
- Disable protection when leaving the conversation.
- Existing native plugins preserved.
- Website screenshot prevention is not supported.
- Native build, keyboard behavior and privacy acceptance pending.
- Backend, database and production untouched.


## TELEGRAM-PREMIUM-CHAT-LIST

- USER chat list redesigned for mobile Website and Android.
- Compact cards and circular purple avatars.
- Support name and verification badge aligned in one row.
- Today displays time; older messages display compact dates.
- Full timestamp retained in title and desktop presentation.
- Unread counters and existing navigation preserved.
- Chat fullscreen and screenshot protection code untouched.
- Backend, database and production untouched.
- Build and physical device verification pending.


## CONTACT-NAVIGATION-AUTHENTICATED-USER

- Added Contact navigation for authenticated non-ADMIN users.
- Shared primaryNavItems supports Desktop Website, Mobile Website and Android.
- Contact opens existing /contact route.
- Positioned after About when available.
- Uzbek and Russian labels supported.
- Existing phone emoji used.
- Desktop overflow navigation preserved.
- Guest navigation and ADMIN remain unchanged.
- Backend, database and Contact API unchanged.
- Runtime verification pending user testing.


## ULTRA-PREMIUM-APP-DOWNLOAD

- Mobile Website download page redesigned.
- Lavender and peach background with premium glass card.
- Android and iPhone interactive device cards.
- Existing platform selection state preserved.
- Existing dynamic SiteLogo preserved.
- Existing Android release API and download URL preserved.
- Existing loading and unavailable states preserved.
- Uzbek and Russian localization retained.
- Desktop layout and native Android source unchanged.
- Chat fallback page unchanged.
- Backend and database unchanged.
- Runtime verification pending.


## HamyonAPI Recovery 1.1 - DNS Preflight

- DNS validation before V2 creation claim.
- Local mock behavior preserved.
- DNS failure does not dispatch payment/create.
- Existing UNKNOWN safety guards preserved.
- Existing ambiguous payments are not modified.
- Compilation and fault-injection tests pending.
- Full automatic recovery is not yet complete.
- No database changes, push or deployment.


## HamyonAPI Recovery 1.2 - Bounded DNS Retry

- DNS preflight timeout: 5 seconds per lookup.
- Maximum 3 attempts for completed lookup failures.
- Retry delays: 1 and 2 seconds.
- Stop immediately on DNS timeout or interruption.
- No automatic payment/create POST retry.
- Existing financial safety guards preserved.
- Native DNS cancellation is not guaranteed.
- Compilation and runtime verification pending.
- Database unchanged.
- No push or deployment.


## HamyonAPI Recovery 1.3 - Shared DNS Protection

- Single shared DNS lookup per client instance.
- Successful lookup cache: 15 seconds.
- Failed lookup cooldown: 5 seconds.
- Caller timeout: 5 seconds.
- No duplicate DNS workers during an active lookup.
- Replaces per-request DNS retry loops.
- No automatic payment/create POST retry.
- Existing financial safety guards preserved.
- Compilation and runtime verification pending.
- No database changes, push or deployment.


## HamyonAPI Recovery 1.4 - Transport Diagnostics

- DNS, connect timeout, read timeout, TLS and connection failure classification.
- Nested exception cause inspection.
- Safe HTTP diagnostic logging without credentials or payloads.
- Existing public error contract preserved.
- No automatic payment/create POST retry.
- No automatic release of ambiguous payments.
- Compilation and fault-injection verification pending.
- Database unchanged.
- No push or deployment.


## HamyonAPI Recovery 1.5.2 - Safe Release Foundation

- Existing PostgreSQL FIFO function reviewed.
- Existing FAILED state supported by database.
- Dedicated failBeforeDispatch repository method added.
- Requires conclusive evidence of non-dispatch.
- Atomic state transition and event recording.
- Existing advisory lock preserved.
- Queue advancement occurs in the same transaction.
- Method is not yet connected to the creation service.
- Existing UNKNOWN records remain unchanged.
- Compilation and integration verification pending.
- No database changes, push or deployment.


## HamyonAPI Recovery 1.5.3 - Automatic Safe Release

- V2 creation service connected to failBeforeDispatch.
- DNS preflight runs after claim and before external create.
- Confirmed pre-dispatch failure releases the reservation.
- Existing FIFO advancement reused.
- Ambiguous post-dispatch failures remain protected.
- No duplicate payment/create POST.
- Existing UNKNOWN records remain unchanged.
- Compilation and integration verification pending.
- No manual database mutation, push or deployment.


## 1.6 - Unified Fast Payment

- HAMYON-UNIFIED-FAST-PAYMENT
- Backend scheduler fixed delay reduced to 1000 ms.
- Eligible fresh Complete events prioritized.
- Existing 30-second retry eligibility retained.
- Provider global 15-second interval retained.
- Provider Retry-After handling retained.
- Website and Android active polling set to 3000 ms.
- Existing settlement validation and FIFO retained.
- No database migration or production deployment.
- Compilation and runtime verification pending.


## 1.6.2 - Real-Time Payment Status

- HAMYON-REALTIME-STATUS
- Existing authenticated order WebSocket retained.
- Existing after-commit OrderChangedEvent retained.
- Active customer status fallback set to 1000 ms.
- Immediate refresh on matching order events retained.
- Request concurrency and network backoff retained.
- Provider verification and financial safeguards unchanged.
- No additional WebSocket endpoint created.
- Two-second end-to-end target remains unverified.
- Compilation and runtime verification pending.


## 1.7.2 - Standard Branded Notification

- Android branded monochrome notification icon.
- Existing launcher logo reused for local large icon.
- Firebase default and account push icon configured.
- Purple notification accent.
- Standard order channel importance for new installations.
- Existing channel IDs and user preferences preserved.
- Existing notification routing and deduplication retained.
- Payment logic and database unchanged.
- Build and device verification pending.


## PAYMENT-CARD-SECURITY-20261207-15.1

- Website and Android Hamyon card display masked.
- Payment amount formatting source updated.
- Existing CSS and layout retained.
- Frontend runtime and TypeScript checks pending.
- Spring Boot 3.5.16 retained.
- Spring Security 6.5.11 retained.
- Incorrect spring-security-webauthn dependency removed.
- WebAuthn4J core 0.29.7.RELEASE added.
- Android Biometric 1.1.0 added.
- Backend Maven compile PASSED: 346 Java files.
- Android compileDebugJavaWithJavac PASSED.
- Biometric authentication NOT IMPLEMENTED.
- Full card number still exposed by existing API.
- Server-side verification and protected reveal pending.
- Existing JWT and Google authentication must remain intact.
- Verification must bind user, session and payment attempt.
- Cancelled verification must never reveal the card.
- PAY-001 scheduler changes: runtime verification pending.
- PAY-002 overdue WAITING cancellation observed locally.
- Fresh 300-second timeout test pending.
- PAY-003 CALLBACK_MISSING observed locally.
- Missing callback reconciliation remains unresolved.
- Requested local transaction deletion: final result unverified.
- No production deployment.
- Next: verification database schema and secure API.



## AD-ZIP-INTERACTIVE-HTML-4.4.7.2 - 2026-12-07

- Added ZIP advertisement support for input, label,
  details and summary HTML elements.
- Input types restricted to checkbox and radio.
- Existing CSP and iframe isolation preserved.
- Website and Android share backend rendering.
- JavaScript and anchor navigation remain pending.
- No database or production changes.
- Build and runtime verification pending.
- No backup created per owner instruction.


## AD-ZIP-ANCHOR-4.4.7.3 - 2026-12-07

- Added ZIP advertisement anchor validation and rendering.
- HTTPS and local fragment links supported.
- External links use target blank and noopener noreferrer.
- Unsafe URL schemes rejected.
- Existing iframe sandbox and CSP preserved.
- External navigation integration remains pending.
- JavaScript execution remains pending.
- No product design, database or production changes.
- Build and runtime verification pending.
- No backup created per owner instruction.


## AD-ZIP-JS-RESOURCE-4.4.7.4 - 2026-12-07

- Added JavaScript resource encoding method.
- Local ZIP JavaScript resource MIME types validated.
- Maximum JavaScript resource size: 1 MiB.
- JavaScript execution remains disabled.
- Resource preparation and iframe integration pending.
- Existing audience restrictions preserved.
- No database or production changes.
- Build and runtime verification pending.
- No backup created.


## AD-ZIP-JS-BINDING-4.4.7.5 - 2026-12-07

- Included local JavaScript in ZIP resource preparation.
- Added JavaScript resource binding support.
- Bound local script src references into advertisement HTML.
- JavaScript resource size limited to 1 MiB per file.
- Inline JavaScript remains unsupported.
- Existing CSP and iframe sandbox remain unchanged.
- JavaScript execution remains disabled.
- Website and Android runtime integration pending.
- Existing audience and visibility restrictions preserved.
- No product design, database or production changes.
- Compilation and runtime verification pending.
- No backup created per owner instruction.


## AD-ZIP-RUNTIME-4.4.7.6 - 2026-12-07

- Prepared CSP for embedded local JavaScript.
- Updated ADMIN preview capability metadata.
- ADMIN API updated in frontend only.
- Mobile ADMIN API file does not exist.
- Website and Android storefront API compatibility updated.
- Website ADMIN ZIP preview permits sandboxed scripts.
- Android and USER script execution remain disabled.
- Same-origin and top-navigation permissions remain blocked.
- External navigation remains pending.
- Previous script stopped before writing any files.
- Product design and payment logic unchanged.
- Database and production unchanged.
- Compilation and runtime verification pending.
- No backup created per owner instruction.


## AD-ZIP-WEBSITE-RUNTIME-4.4.7.7 - 2026-12-07

- Updated protected ZIP advertisement delivery metadata.
- Website USER ZIP iframe permits sandboxed JavaScript.
- Website desktop and mobile browser integration prepared.
- Android accepts JavaScript capability metadata.
- Android iframe script execution remains disabled.
- Native bridge isolation remains pending.
- Existing test audience and visibility restrictions preserved.
- Plain HTML advertisement rendering unchanged.
- Product design and payment logic unchanged.
- External navigation integration remains pending.
- Compilation and runtime verification pending.
- No database or production changes.
- No backup created per owner instruction.


## AD-ZIP-COMPILE-4.4.7.9 - 2026-12-07

- Backend Maven compile: PASSED (347 Java files).
- Frontend TypeScript check: PASSED.
- Mobile TypeScript check: PASSED.
- Website ZIP JavaScript integration compiled.
- Android JavaScript isolation remains pending.
- External anchor navigation remains pending.
- Actual advertisement runtime verification pending.
- Legacy client compatibility requires verification.
- No database or production changes.
- No backup created per owner instruction.


## AD-ZIP-WEB-LINKS-4.4.7.10 - 2026-12-07

- Enabled sandboxed popup navigation in Website ZIP ads.
- Applied to ADMIN preview and USER advertisements.
- Same-origin and top-navigation remain blocked.
- Popup sandbox restrictions remain inherited.
- Android native bridge isolation remains pending.
- External destination runtime verification pending.
- Plain HTML advertisements unchanged.
- Product design and payment logic unchanged.
- No database or production changes.
- No backup created per owner instruction.


## AD-ZIP-LOCAL-IMAGE-LINKS-4.4.7.11 - 2026-12-07

- Added local PNG, JPG and JPEG anchor validation.
- Local image must exist inside the validated ZIP.
- Directory traversal and invalid paths remain blocked.
- Preview binds local image links to validated data URIs.
- External HTTPS and fragment validation preserved.
- Browser data URI navigation compatibility remains pending.
- Backend compilation and runtime verification pending.
- Plain HTML advertisements unchanged.
- No product, payment, database or production changes.
- No backup created per owner instruction.


## AD-ADMIN-NAVIGATION-4.4.7.12 - 2026-12-07

- Restored ADMIN target URL action for product-grid ads.
- Reused existing AdvertisementNavigationLink.
- Added localized Details button for Website and Android.
- Advertisement title and description remain hidden.
- Existing target validation and audience restrictions preserved.
- ZIP content and iframe sandbox unchanged.
- Android ZIP JavaScript remains pending.
- Runtime verification pending.
- No product, payment, database or production changes.

## AD-ANDROID-JS-LOCAL-4.4.7.13 - 2026-12-07

- Enabled iframe JavaScript for local Android testing.
- Native bridge exposure risk remains unresolved.
- Production release is not approved.
- Website and backend source unchanged.
- Runtime verification pending.
- ADMIN target URL navigation preserved.


## AD-CATALOG-DESIGN-4.4.7.14 - 2026-12-07

- Redesigned BETWEEN_PRODUCTS advertisement cards.
- Applied common responsive 4:3 media area.
- IMAGE, VIDEO, HTML and PACKAGE formats preserved.
- Restored advertisement title and description.
- Title and description limited visually to two lines.
- ADMIN navigation button positioned at card bottom.
- Website and Android CSS updated consistently.
- Product card source unchanged.
- Android JavaScript interaction confirmed by user in local testing.
- Existing iframe sandbox unchanged in this stage.
- Native bridge security risk remains open.
- New card design runtime verification pending.
- No backend, payment, database or production changes.


## AD-FULL-TEXT-4.4.7.15 - 2026-12-07

- Removed advertisement title and description truncation.
- Removed two-line clamp and ellipsis.
- Full advertisement text is now intended to be displayed.
- Aligned advertisement text to the left.
- Website and Android updated.
- Previous two-line restriction superseded.
- Product card styles unchanged.
- Advertisement JavaScript unchanged.
- Runtime verification pending.


## AD-VIDEO-PLAYER-4.4.7.16 - 2026-12-07

- Added premium advertisement video player.
- Website and Android use identical player controls.
- Replaced native browser controls.
- Play/Pause and Mute/Unmute only.
- Muted autoplay and loop enabled.
- No seek bar, volume slider or fullscreen button.
- Uzbek and Russian accessible button labels.
- Existing media loading and error callbacks preserved.
- Image and ZIP advertisement rendering unchanged.
- Product, payment and backend source unchanged.
- Runtime verification pending.


## 4.4.8 - Unified Catalog Loading - 2026-12-07

- Added shared catalog startup loading behavior to Website and Android.
- Reused existing ULTRA-LOADING-2026-5.6.2 design.
- Catalog and existing advertisement requests remain concurrent.
- Product advertisement metadata settlement is tracked.
- Mounted advertisement media readiness is observed before initial reveal.
- Advertisement waiting is bounded to eight seconds after catalog loading.
- Popup presentation is deferred until startup loading finishes.
- Existing audience authorization and media delivery remain unchanged.
- Backend, payment system and production deployment remain untouched.
- Independent banner metadata coordination and video streaming remain open.
- Build and runtime verification pending.


## COMMENT-PREMIUM-GLASS-2026 - 2026-12-07

- User selected Premium Glass comment design.
- Website and Android share white and purple visual styling.
- Existing real profile avatar resolution and fallback preserved.
- Existing profile overlay and identity protection preserved.
- Comment composer and comment cards restyled.
- Like, reply, edit, delete, reporting and blocking logic unchanged.
- Desktop dropdown and mobile action drawer preserved.
- Added responsive styling and reduced-motion support.
- Existing Uzbek and Russian translations preserved.
- Backend business logic and production unchanged.
- Runtime visual verification pending.
- Existing menu placement and own-comment action layout preserved.


## COMMENT-PREMIUM-GLASS-LAYOUT-V2 - 2026-12-07

- Corrected layout after user rejected the first styling implementation.
- Moved comment action menu to top-right.
- Own-comment edit/delete moved into the menu.
- Existing reporting and blocking handlers preserved.
- Compact composer with icon-only submit.
- Blocked-user settings moved into header dropdown.
- Timestamp moved below author identity.
- Existing real comment profile images preserved.
- Mobile comment menu changed from drawer to dropdown.
- Composer profile avatar remains pending.
- Build and visual verification pending.
- No backend or production changes.


## COMMENT-REPORT-PREMIUM-SHIELD-2026 - 2026-12-07

- User selected Premium Shield report dialog design.
- Applied to Website and Android.
- Centered purple shield icon, title and localized subtitle.
- Real profile avatar and reported-comment preview preserved.
- Six existing report reasons retained with individual icons.
- Premium selectable reason cards with right-side radio indicators.
- Responsive modal with fixed header/footer and scrollable body.
- Purple submit button and existing sending/loading state preserved.
- Existing 500-character details limit preserved.
- Existing privacy warning retained without new confidentiality claims.
- Comment and author report submission handlers unchanged.
- Existing error handling and duplicate submission protection preserved.
- Uzbek and Russian localization retained.
- Backend, database and production untouched.
- Build and runtime verification pending.


## 2026-12-07 - SECURITY-CARD-BLOCK-DESIGN

- User selected variant 5: Security Card.
- Website and Android block confirmation redesigned.
- Purple shield, existing profile avatar and identity card.
- Separate restriction rows with icons.
- Red confirmation and purple-white cancellation.
- Responsive layout and reduced-motion support.
- Existing block/unblock API, handlers and error handling preserved.
- Blocked users list and unblock dialog unchanged.
- Backend, database, payments and advertisements unchanged.
- Runtime verification pending.
- No production deployment performed.


## 2026-12-07 - OSON-PROFILE-PHOTO-VIEWER-2026

- Added clickable profile photo preview to Website and Android.
- Integrated ProfilePhotoViewer into DashboardWorkspace.
- Reuses existing authenticated avatarObjectUrl.
- No additional avatar API request.
- Uses existing Ant Design Image preview.
- Full-screen preview with zoom and rotation.
- Premium purple styling and dark backdrop.
- Uzbek and Russian preview labels.
- Existing initials fallback preserved.
- Avatar upload, replacement and deletion unchanged.
- Existing object URL lifecycle unchanged.
- Backend, database and production unchanged.
- Build and runtime verification pending.


### ANDROID-AVATAR-CATALOG-CACHE-2026

- Android public catalog uses language-scoped RAM cache.
- Concurrent catalog requests are deduplicated.
- Cached products remain visible during background refresh.
- Catalog startup overlay is retained for initial loading.
- Avatar reload tracks access token, account and language.
- Android avatar rendering uses FileReader data URLs.
- Invalid avatar responses are rejected.
- Backend, website, database and payment logic unchanged.
- Runtime verification pending.


## AD-STORIES-LUXURY-WHITE-2026

- Redesigned HOME_POPUP for Website and Android.
- Telegram Stories inspired responsive presentation.
- Desktop and tablet preserve visible page background.
- Mobile uses full viewport with safe-area spacing.
- Luxury White CTA with animated shine.
- Existing UZ/RU labels and backend navigation preserved.
- Countdown, expiry, frequency and session guards unchanged.
- Native Android back handler unchanged.
- Other advertisement placements unchanged.
- No backend, database or payment changes.
- Build and runtime verification pending.
- No push or production deployment.


## AD-STORY-MEDIA-OVERLAY-V2

- User approved Telegram Stories media overlay.
- HOME_POPUP media occupies the complete story viewport.
- Image background uses a blurred copy of the original image.
- Title and description overlay the media at the bottom.
- Collapsed caption is limited to two lines.
- Caption expands on click without resizing media.
- Expanded caption dims the underlying media.
- Long captions are scrollable.
- Luxury White CTA and backend navigation retained.
- Countdown and existing close handlers retained.
- Website and Android updated.
- Other ad placements and backend unchanged.
- Build and device verification pending.


## AD-STORY-VIDEO-CONTROLS-V3

- HOME_POPUP video supports tap-to-pause and tap-to-resume.
- Centered Play indicator appears when paused.
- Sound toggle moved to the top beside the close timer.
- Existing autoplay, muted default and loop preserved.
- Caption expansion and CTA remain independent.
- Existing countdown behavior unchanged.
- Website and Android updated.
- Other advertisement placements unchanged.
- Backend and database unchanged.
- Build and device verification pending.

### HOME-POPUP-TELEGRAM-STORIES-V1

- Home popup uses all eligible advertisements instead of a single item.
- Added manual story navigation, progress segments and touch gestures.
- Navigation and closing remain locked during the mandatory timer.
- Valid Details links are independent of the close timer.
- Existing media, session and expiry protections retained.
- Website and Android runtime acceptance pending.
- Backend, database and production unchanged.

## OSON-STORIES-FIX-V2

- Isolate popup state by advertisement ID.
- Remove duplicate progress decoration.
- Hide video controls for non-video content.
- Move desktop story navigation outside the panel.
- Preserve audience authorization and frequency rules.
- Multi-ad TEST eligibility remains pending.
- Runtime acceptance remains pending.

## OSON-STORIES-FIX-V3

- Remove redundant outer popup key.
- Preserve popup controller during story navigation.
- Temporarily bypass frequency for two known test ad IDs.
- Backend audience authorization remains unchanged.
- Remove temporary ID exceptions before production.
- Runtime acceptance pending.
- Permanent TEST-mode frequency handling remains pending.

## Android API URL - 2026-12-07
- Temporary Android API: https://criterion-third-specifics-ray.trycloudflare.com
- Website and backend unchanged.

## OSON-STORIES-SESSION-V4

- Maintain one popup for the entire advertisement batch.
- Prepare all advertisement cards before showing the popup.
- Preserve mounted advertisement media during navigation.
- Track completed mandatory timers by advertisement ID.
- Prevent closing until all mandatory timers complete.
- Preserve completed timers when navigating backward.
- Pause inactive videos.
- Preserve existing audience and media authorization.
- Website and Android runtime acceptance pending.
- Temporary V3 test-ID exceptions remain local-only.

## OSON-POPUP-STARTUP-V5

- Delay initial HOME_POPUP request by 15 seconds.
- Prioritize storefront startup over popup advertisements.
- Preserve advertisement batch preloading.
- Preserve mandatory timers and story navigation.
- Apply to Website and Android.
- Startup performance measurement remains pending.
- Production deployment not authorized.


## 2026-12-07 - Favorites Backend V2

- Added manual migration 20270116_product_favorites.sql.
- Added independent FavoriteRepository, FavoriteService and FavoriteController.
- GET /api/favorites returns saved product UUIDs.
- GET /api/favorites/{productId} returns saved state.
- PUT adds and DELETE removes favorites.
- Composite primary key prevents duplicate favorites.
- New table foreign keys cascade on account/product deletion.
- JWT subject determines account ownership.
- Favorite API responses are not cacheable.
- Existing likes, comments, advertisements and payments unchanged.
- Migration prepared but not executed.
- Security routing, USER role restriction, catalog visibility,
  localized errors and runtime verification remain pending.
- No backups, automated tests or deployment performed.
- Next: apply local migration and integrate frontend/mobile.



## 2026-12-07 - Favorites Premium Navigation

- Local favorites SQL migration completed successfully.
- Website and Android bottom navigation redesigned.
- White premium dock with Lucide icons.
- Lavender active state and soft transitions.
- Favorites navigation uses /?favorites=1.
- Orders removed from bottom navigation only.
- Favorites catalog filtering and API integration pending.
- No automated tests, backups or deployment.


## 2026-12-07 - Favorites UI Integration

- Website and Android favorites context and bookmark button added.
- GET, PUT and DELETE /api/favorites integration.
- Favorites data scoped to the authenticated account.
- Favorites catalog accessible through /?favorites=1.
- Comment icon: #7945D5 on #EDE7FF.
- Bookmark icon: #9146D8 on #F3E8FF.
- Soft lavender/pink catalog background.
- Existing likes and comment navigation preserved.
- No backups, automated tests or production deployment.
- Compilation, API security and runtime acceptance pending.


## 2026-12-07 - Purple Glass Design V3 Corrected

- User explicitly selected design variant 3.
- Website and Android Purple Glass navigation.
- Lavender dock #F1E6FC.
- White active navigation item.
- Filled purple comment icon with three white dots.
- Zero comment count completely hidden.
- Large counts displayed using K, M, B and T.
- Favorite bookmark with plus symbol.
- Existing favorites API and likes preserved.
- Corrected CatalogProductCard source anchor.
- No database changes, backups, automated tests or deployment.
- Build and visual acceptance pending.


## 2026-12-07 - Favorites API Security Fix

- Root cause: favorites endpoints were blocked by denyAll.
- Added authenticated GET /api/favorites.
- Added authenticated GET /api/favorites/{productId}.
- Added authenticated PUT /api/favorites/{productId}.
- Added authenticated DELETE /api/favorites/{productId}.
- Existing JWT validation preserved.
- User identity resolved from JWT subject.
- No anonymous access granted.
- Existing session manager preserved.
- Existing Purple Glass V3 design preserved.
- Existing payment and advertisement rules unchanged.
- No database changes or production deployment.
- Runtime acceptance and role-specific audit pending.


## 2026-12-07 - Desktop Favorites Navigation

- Added desktop favorites shortcut to StoreHeader.
- Positioned between notifications and language selector.
- Purple Glass V3 colors preserved.
- Uzbek and Russian labels supported.
- Desktop icon with label on larger screens.
- Active state follows /?favorites=1.
- Catalog navigation is not highlighted on favorites page.
- Shortcut available to authenticated non-admin users with complete profiles.
- Existing favorites functionality preserved.
- Android source unchanged.
- Backend, database, payments and advertisements unchanged.
- Runtime visual acceptance pending.


## 2026-12-07 - Desktop Avatar Premium V1

- Selected Avatar Premium V1 for desktop USER header.
- Real account avatar loaded through existing authenticated avatar API.
- Initials fallback for missing or unavailable avatars.
- Avatar object URL lifecycle and session epoch checks.
- Profile dropdown with Uzbek and Russian labels.
- Profile, orders, favorites, security and notifications accessible.
- Existing logout confirmation preserved.
- Outside click, Escape and responsive close behavior.
- Existing AdaptiveNavRow and all original navigation retained.
- Desktop ADMIN and mobile application unchanged.
- No backend, database, payment or advertisement changes.
- Build and responsive runtime acceptance pending.

## 2026-12-07 23:14 - Unified customer navigation icons

- Website and Android share the existing luxury menu icon style.
- Hamburger and bottom navigation use the same icon component.
- Favorites uses the approved gold Modern Duotone bookmark.
- Favorites added to the completed customer profile drawer.
- Existing routes, permissions and favorites behavior preserved.
- Russian navigation labels normalized with Unicode escapes.
- Backend, database and production configuration unchanged.
- Local build and visual acceptance pending.

## 2026-12-07 23:15 - Unified menu icon syntax correction

- Removed the remaining obsolete LuxuryMenuIcon function body.
- Fixed StoreHeader.tsx syntax in Website and Android.
- Shared navigation icons and gold bookmark preserved.
- Previous build failed due to incomplete function removal.
- Backend and database unchanged.
- New build verification pending.

## 2026-12-07 23:18 - Compact bottom navigation

- Reduced bottom navigation minimum height from 66px to 54px.
- Reduced padding, icon tiles and corner radii.
- Preserved existing colors and gold Favorites icon.
- Applied to Website and Android.
- Hamburger menu remains unchanged.
- Backend and database unchanged.
- Build and visual verification pending.

## 2026-12-07 23:32 - Product Reply backend

- Extended existing mobile_chat_messages with nullable product_id.
- Existing startup schema initialization adds the column.
- Added SEND_PRODUCT_REPLY WebSocket command.
- Product existence and catalog visibility are checked server-side.
- Existing conversation ownership and request idempotency preserved.
- Message DTO now includes productId and PRODUCT_REPLY kind.
- Deleted messages clear product association.
- Website, Android and ADMIN UI integration pending.
- Backup, compilation and automated tests skipped by owner request.
- Runtime acceptance pending.
- No production deployment performed.

## 2026-12-07 23:35 - Product Reply UI integration

- Added customer product support action with question bubble icon.
- Website and Android open the existing Oson Market Support thread.
- Product UUID is attached to SEND_PRODUCT_REPLY.
- Pending product messages preserve context on reconnect.
- Customer and ADMIN messages display a linked product reference.
- Composer supports cancelling the selected product.
- Product context clears after server acknowledgement.
- Corrected source matching to support different line endings.
- Existing text, media and message reply behavior retained.
- Product snapshot name, image and price integration pending.
- Product detail page integration pending.
- Backup and automated tests skipped by owner request.
- Runtime acceptance pending.
- Production unchanged.

## 2026-12-07 23:37 - Product Reply snapshot integration

- Added server-side localized product title snapshots.
- Added product image URL, price and currency snapshots.
- Product data resolved by UUID using existing catalog schema.
- No full catalog download required for chat messages.
- Historical message prices remain independent of later price changes.
- Website and Android customer and ADMIN chat cards updated.
- Product card links to existing product detail route.
- Missing images use a neutral product placeholder.
- Deleted messages clear stored product snapshot fields.
- Composer live product preview and detail page action pending.
- Image URL stored; historical image binary not archived.
- Backup and automated tests skipped by owner request.
- Runtime acceptance pending.
- Production unchanged.

## 2026-12-07 23:40 - Product support final UI integration

- Product support button added to customer product detail page.
- Website and Android use the shared product support component.
- Chat composer loads product preview through existing catalog API.
- Product title, primary image and default variant price displayed.
- Loading state, retry and stale response protection added.
- Existing product reply cancellation and WebSocket flow preserved.
- Persisted message snapshots remain server-authoritative.
- Existing ADMIN chat integration unchanged.
- No new database migration or API endpoint required.
- No production deployment performed.
- Automated tests and runtime acceptance pending.

## 2026-12-07 23:47 - Product support soft animated design

- Updated ProductSupportButton design on Website and Android.
- Replaced blue colors with soft lavender, lilac and pastel pink.
- Added continuous seven-second animated background gradient.
- Updated double chat bubble icon to soft purple.
- Preserved button position, size and navigation behavior.
- Added reduced-motion accessibility support.
- Existing chat, backend, cart and product logic unchanged.
- No production deployment performed.
- Runtime visual acceptance pending.

## 2026-12-07 23:53 - Product views stage 1

- Prepared independent product views backend module.
- Added PostgreSQL visitor and total counter migration.
- Implemented rolling 24-hour deduplication.
- Added authenticated UUID and anonymous visitor UUID support.
- Added guest-to-user identity association.
- Added transactional PostgreSQL row locking.
- Added single and batch product view APIs.
- Public endpoints restricted to visible catalog products.
- Selected UI design: variant 4, category row right side.
- Existing likes, comments, favorites and chat unchanged.
- Anonymous UUID rotation can bypass deduplication.
- Additional anti-abuse rate limiting remains pending.
- Database migration execution remains pending.
- Website, Android and ADMIN integration remain pending.
- No automated tests or production deployment performed.

## 2026-12-07 23:54 - Product views database migration

- Applied product views migration to local PostgreSQL.
- Database: osonmarket_local_test.
- Created product_view_visitors table.
- Created product_view_totals table.
- Production database unchanged.
- Backend runtime verification pending.
- Website, Android and ADMIN integration pending.

## 2026-12-07 23:56 - Product views Website and Android integration

- Added shared product views API client.
- Added persistent anonymous visitor UUID using localStorage.
- Reused existing authenticated session refresh mechanism.
- Added automatic view registration on product detail pages.
- Added batched statistics requests, maximum 100 IDs per request.
- Added shared product view cache and subscriptions.
- Implemented approved variant 4 category-row counter.
- Added soft purple eye icon and localized UZ/RU labels.
- Preserved existing variant selection and product actions.
- Unknown statistics display a dash rather than a fabricated zero.
- Added product detail counter near support controls.
- Product detail support panel visibility requires visual verification.
- ADMIN statistics and additional anti-abuse protection remain pending.
- No production deployment or automated tests performed.

## 2026-12-08 00:04 - Advertisement public audience activation

- Project owner approved enabling ALL_USERS audience.
- Removed intentional public audience restriction.
- Backend requires explicit confirmPublic=true.
- Existing display settings required.
- Public audience changes allowed for DRAFT and PAUSED campaigns.
- Existing archived campaign and dispatch restrictions preserved.
- ADMIN audience editor public option enabled.
- Existing confirmation checkbox connected to backend.
- Save button enabled only after explicit confirmation.
- Obsolete publication-blocked warning replaced.
- Existing TEST_ONLY audience restrictions preserved.
- Existing Website and Android delivery logic unchanged.
- Actual campaign publication and delivery verification pending.
- No automatic publication, database changes or production deployment.

## Advertisement public audience - Wizard fix

- Allow saved ALL_USERS audience in the ADMIN wizard.
- Preserve TEST_ONLY account validation.
- Allow public audience in editor publication workflow.
- Recognize published ALL_USERS advertisements as active.
- Explicit public audience confirmation preserved.
- Backend publication and delivery restrictions remain pending.
- Build and runtime verification pending.
- Production unchanged.

## Advertisement public audience - Backend integration

- Allow ALL_USERS and valid TEST_ONLY publication.
- Preserve explicit public audience confirmation.
- Validate test account only for TEST_ONLY publication.
- Preserve advertisement revision and status guards.
- Preserve schedule, channel and placement restrictions.
- Apply existing visibility policy to HTML and ZIP delivery.
- Preserve HTML and ZIP content validation.
- Preserve package preparation concurrency guard.
- Allow guest package requests to reach audience policy.
- Preserve malformed JWT rejection.
- Preserve existing IMAGE and VIDEO handling.
- Update outdated Uzbek and Russian workspace messages.
- Final editor publication wording remains pending.
- Guest visibility settings and API security require verification.
- Website and Android runtime verification pending.
- Existing security regression tests require review.
- No database migration.
- Payment systems unchanged.
- Production unchanged.

## 2026-12-08 00:19 - Product support page transition

- Approved loading animation variant 3.
- Full-screen soft purple background.
- Two counter-rotating loading rings.
- Immediate URL navigation.
- Transition duration: 1000 milliseconds.
- Overlay survives product component unmount.
- Duplicate transition protection.
- Existing product support URL preserved.
- Existing product UUID preserved.
- Existing animated button design preserved.
- Website and Android implementation.
- Uzbek and Russian accessibility labels.
- Reduced motion support.
- Backend and database unchanged.
- Runtime verification pending.
- Production unchanged.

## 2026-12-08 00:23 - Recommended product favorites fix

- Root cause: product detail recommendations were outside FavoritesProvider.
- FavoriteButton incorrectly requested authentication when context was missing.
- Connected product detail pages to the existing FavoritesProvider.
- Reused authenticated account identity.
- Preserve guest authentication requirements.
- Preserve account isolation.
- Preserve existing favorite API and session refresh.
- Support adding and removing recommended products.
- Reload saved favorites when entering the product detail page.
- Website and Android updated.
- Existing Uzbek and Russian interface preserved.
- Existing product recommendations design preserved.
- Backend and database unchanged.
- Runtime verification pending.
- Production unchanged.

## 2026-12-08 00:25 - Product detail quick actions

- Added favorite button to the main product detail section.
- Added product support button to the main product detail section.
- Actions positioned below product price.
- Reused existing FavoritesProvider and FavoriteButton.
- Reused existing ProductSupportButton.
- Preserve authenticated favorite add/remove behavior.
- Preserve guest authentication modal.
- Preserve product UUID in support chat navigation.
- Preserve existing one-second support transition.
- Preserve existing comments and recommendations.
- Website and Android implementation.
- Uzbek and Russian support.
- Responsive two-column layout.
- Backend and database unchanged.
- Runtime verification pending.
- Production unchanged.

## 2026-12-08 00:33 - Product detail premium action layout

- Follow the user-approved product detail reference.
- Move favorite and support actions below purchase controls.
- Equal-width and equal-height secondary buttons.
- White background and soft purple borders.
- Localized Save and Saved labels.
- Preserve icon-only favorites in catalog cards.
- Preserve existing product variants.
- No artificial color selector.
- Preserve existing product images and prices.
- Preserve favorite authentication and persistence.
- Preserve product support navigation and transition.
- Responsive Website and Android styling.
- Backend and database unchanged.
- Runtime verification pending.
- Production unchanged.

## 2026-12-08 00:34 - Buy now button refinement

- Product detail purchase button renamed.
- Uzbek: Hoziroq xarid qilish.
- Russian: Buy now localized.
- Lightning icon replaces purchase cart icon.
- Desktop and mobile purchase buttons updated.
- Website and Android updated.
- Existing checkout logic preserved.
- Catalog and cart behavior unchanged.
- Backend and database unchanged.
- Runtime verification pending.
- Production unchanged.

## 2026-12-08 00:44 - Dedicated favorites page

- Implemented user-selected minimalist empty-state design.
- Favorites mode has a dedicated product-only layout.
- Hide category navigation and subcategories.
- Hide catalog search, banners and popup advertisements.
- Disable between-product advertisement requests in favorites mode.
- Preserve normal catalog rendering.
- Reuse existing favorite IDs and product cards.
- Update visible products after successful favorite removal.
- Show distinct loading, error and empty states.
- Provide retry and return-to-catalog actions.
- Preserve authentication and account isolation.
- Responsive Website and Android implementation.
- Uzbek and Russian localization.
- Respect reduced-motion preferences.
- Backend and database unchanged.
- Runtime verification pending.
- Production unchanged.


## ADMIN advertisement quick lifecycle actions

- Added publish, pause and resume controls to advertisement cards.
- Existing secure publication and status APIs reused.
- Existing expected revision validation preserved.
- Explicit confirmation required.
- Saved audience settings preserved.
- Uzbek and Russian labels supported.
- Concurrent quick actions prevented.
- Advertisement state updated after server response.
- Existing backend validation remains authoritative.
- Website ADMIN interface only.
- No backend, database, payment or Android changes.
- Build and runtime verification pending.
- No production deployment or push performed.


## 2026-12-08 00:55 - Advertisement creation date sorting

- ADMIN advertisements sorted by createdAt DESC.
- Both search and searchDisplay queries updated.
- Newest advertisements appear first.
- Stable ID descending secondary sorting preserved.
- Sorting applied before database pagination.
- Editing, publishing and pausing no longer change list position.
- Customer advertisement delivery order unchanged.
- Existing audience and security rules unchanged.
- No database migration required.
- Runtime verification pending.
- No production deployment.

## Advertisement statistics - Stage 1

- Added PostgreSQL event migration 20270118.
- Impression and CTA click tracking backend.
- Unique authenticated and anonymous visitor counters.
- Event UUID and impression deduplication.
- Click attribution requires matching impression.
- Existing advertisement visibility policy enforced.
- ADMIN events excluded.
- Test and public statistics separated.
- WEB/APP and UZ/RU dimensions stored.
- CTR and daily statistics endpoints added.
- Daily aggregation uses Asia/Tashkent timezone.
- ADMIN statistics protected by existing security.
- Database migration and client integration pending.
- No backup, build, test or production deployment performed.


## Advertisement statistics - Database migration

- Migration 20270118 applied to osonmarket_local_test.
- Advertisement statistics event table created.
- Event deduplication constraints and indexes installed.
- Website and Android integration pending.
- No backup, build or tests performed.
- Production database unchanged.


## Advertisement statistics - Website and Android

- Shared impression and CTA tracking integrated.
- All existing storefront advertisement card formats supported.
- Impression requires loaded media and 50 percent visibility.
- One second continuous sampled visibility required.
- Hidden and preloaded cards excluded using visibility checks.
- Anonymous visitor UUID persisted locally.
- Authenticated identity resolved by backend.
- Event IDs reused for duplicate protection.
- CTA click linked to qualifying impression.
- Advertisement navigation remains unchanged.
- Existing channel classification preserved.
- Existing audience, timers and cache unchanged.
- Statistics failures do not block advertisement navigation.
- ADMIN statistics UI pending.
- Runtime verification pending.
- No backup, build, tests or production deployment.

## Advertisement statistics - ADMIN interface

- Statistics visible only in Website ADMIN advertisement cards.
- Impression, click and CTR counters integrated.
- Unique viewers and unique clickers displayed in details.
- Public and test statistics selectable separately.
- Website and Android platform breakdown added.
- Last 30 days bar chart added.
- Loading, retry and error states supported.
- Existing authenticated ADMIN API transport reused.
- Existing publish and pause actions preserved.
- Uzbek and Russian localization supported.
- No new Android interface or customer statistics page.
- Custom date range and language filters remain pending.
- Build and runtime verification pending.
- No backup, database change or production deployment.

## 2026-12-08 01:31 - Android Premium Pull To Refresh

- Replaced legacy green refresh colors with Oson Market purple.
- Added soft purple shadow and refined circular indicator.
- Preserved existing refresh gesture and reload logic.
- Preserved offline warning and reduced-motion support.
- Backend, database and website application unchanged.
- Android device verification pending.
- No production deployment performed.

## 2026-12-08 01:35 - Premium Favorite Bookmark Check

- Implemented selected design variant 5.
- Replaced solid purple saved button with soft lavender.
- Added outlined bookmark with animated checkmark.
- Preserved plus icon for unsaved products.
- Applied to Website and Android.
- Preserved authentication, favorites API, loading and error handling.
- Preserved product detail labels and reduced-motion support.
- Backend and database unchanged.
- Runtime verification pending.
- No production deployment performed.

## 2026-12-08 01:38 - Favorite Bookmark Inner Loading

- Implemented selected loading animation variant 4.
- Added rotating indicator inside bookmark icon.
- Added minimum 800ms loading presentation.
- Preserved pending state until API operation finishes.
- Added local duplicate-action protection.
- Preserved saved and unsaved bookmark designs.
- Preserved authentication and existing favorites API.
- Applied to Website and Android.
- Preserved Uzbek and Russian localization.
- Preserved reduced-motion accessibility.
- Backend and database unchanged.
- Runtime verification pending.
- No production deployment performed.

## 2026-12-08 01:40 - Premium Favorite Glass Toast

- Implemented selected notification design variant 2.
- Added success notifications for saving and removing favorites.
- Added Uzbek and Russian translations.
- Notification appears after successful API operation and loading animation.
- Added 2500ms automatic dismissal and manual close button.
- Added animated bookmark and soft lavender glass styling.
- Added mobile safe-area positioning.
- Prevented overlapping favorite notifications.
- Preserved reduced-motion accessibility.
- Applied to Website and Android.
- Backend and database unchanged.
- Runtime verification pending.
- No production deployment performed.

## 2026-12-08 01:47 - Animated Shopping Cart Success Toast

- Implemented selected notification design variant 4.
- Added animated shopping cart success notification.
- Added animated checkmark, pulse ring and sparkle effects.
- Notification appears at the top center of the screen.
- Added automatic dismissal after 2500ms.
- Added manual close button.
- Added Uzbek and Russian translations.
- Applied to Website and Android.
- Notification triggered only when addVariant returns success.
- Preserved existing cart button design and quantity controls.
- Preserved existing cart limits and error handling.
- Added mobile safe-area and reduced-motion support.
- Backend and database unchanged.
- Runtime verification pending.
- No production deployment performed.

## 2026-12-08 02:01 - Royal Gold Floating Cart

- Website and Android floating cart redesigned.
- Premium gold gradient and custom duotone SVG.
- Gold quantity badge replaces the red badge.
- Empty cart trigger is visually hidden and disabled.
- Admin cart trigger is hidden when quantity is zero.
- Smooth appearance and disappearance transitions.
- Quantity change animation and reduced-motion support.
- Existing route restrictions and safe-area positioning preserved.
- Existing cart drawer and cart business logic preserved.
- No backend or database changes.
- Build and device acceptance pending.

## 2026-12-08 02:03 - Lavender and Gold Floating Cart

- Selected color design variant 2.
- Replaced gold background with soft lavender gradient.
- Preserved golden duotone SVG shopping cart.
- Changed quantity badge to brand purple.
- Added soft purple border and shadow.
- Applied to Website and Android.
- Preserved empty cart visibility behavior.
- Preserved existing animations and cart logic.
- Backend and database unchanged.
- Runtime verification pending.

## 2026-12-08 02:08 - Cart Reminder Stage 1

- Prepared isolated PostgreSQL migration.
- Account-level cart state and revision.
- Default reminder interval: 30 minutes.
- Daily limit configurable; zero means unlimited.
- Optional quiet hours.
- Customer reminder preferences.
- Persistent reminder event history.
- Unique scheduled event per customer.
- Planned UZ/RU notifications.
- Planned CART_REMINDER notification type.
- Notification click must open existing cart drawer.
- Website and Android integration required.
- Existing order, chat and advertisement notifications preserved.
- Global reminder delivery disabled until integration is complete.
- Migration prepared but not applied.
- Backend API, scheduler and client integration pending.
- Runtime verification pending.

## 2026-12-08 02:10 - Android Local Cart Reminders

- Revised scope: Android only.
- Existing local cart remains the source of truth.
- Added native LocalNotifications cart reminder integration.
- Requested repeating interval: 30 minutes.
- UZ/RU notification content.
- Dedicated notification ID and channel.
- Empty cart cancels its pending and delivered reminders.
- Notification action opens existing cart drawer.
- Existing checkout mode is disabled when opening from reminder.
- No new backend API or Firebase integration.
- Previous SQL migration is unused and must not be applied.
- Website unchanged.
- Android scheduling interval and cold-start navigation require runtime verification.
- Build and runtime tests pending.

## 2026-12-08 02:11 - Cart Reminder Test
- Temporary Android reminder interval: 1 minute.
- Existing schedule must be replaced.
- Restore 30 minutes after successful testing.
- Runtime verification pending.

## 2026-12-08 02:15 - Native Android Cart Notifications

- Replaced alarm-based cart reminder scheduling.
- Android WorkManager and NotificationManager integration.
- No exact alarm permission required.
- Temporary test interval: 1 minute.
- Chained one-time work for temporary testing.
- Dedicated cart notification channel and ID.
- Persistent native cart reminder state.
- Empty cart cancels reminder work and notification.
- Notification click opens existing cart drawer.
- Cold and warm launch navigation integration.
- Legacy cart alarm cancellation.
- Existing Firebase, chat and order notifications preserved.
- Backend and website implementation unchanged.
- Previous SQL migration remains unused.
- Keep one-minute testing until user explicitly approves 30 minutes.
- Build and real-device verification pending.

## 2026-12-08 02:21 - Progressive Cart Reminder Algorithm

- User confirmed native Android cart notifications work.
- Replaced temporary one-minute test interval.
- Progressive intervals: 5, 10, 15, 30, 60 minutes.
- All subsequent reminders repeat every 60 minutes.
- Persistent reminder stage.
- Existing one-minute schedule replaced on synchronization.
- Empty cart resets the reminder sequence.
- Adding more items does not restart the sequence.
- Opening cart from notification does not restart the sequence.
- WorkManager and NotificationManager preserved.
- No exact alarm permission.
- Backend and website unchanged.
- Progressive algorithm runtime verification pending.

## Global Presence - Stage 2.1

- Added independent backend Presence module.
- Authenticated heartbeat and offline endpoints.
- Planned client heartbeat interval: 15 seconds.
- Online expiration: 45 seconds.
- Multi-device and multi-tab presence supported.
- Revoked and expired sessions excluded from online status.
- Persistent last-seen history.
- User presence lookup restricted to ADMIN and account owner.
- SQL migration prepared, not applied.
- WebSocket broadcasting and client integration pending.
- Compilation and runtime verification pending.
- Existing chat, payment and advertisement logic unchanged.
- No production deployment performed.

## 2026-12-08 02:26 - Global Presence Stage 2.2

- Presence SQL migration applied to local PostgreSQL.
- Database: osonmarket_local_test.
- user_presence_sessions table created.
- user_presence_history table created.
- Multi-device session tracking database ready.
- Persistent last-seen database ready.
- Production database unchanged.
- WebSocket and client integration pending.
- Runtime verification pending.

## 2026-12-08 02:26 - Global Presence Stage 2.3

- Added aggregate ADMIN presence status.
- Any active ADMIN session makes support online.
- Added PRESENCE_SUBSCRIBE WebSocket command.
- Added PRESENCE_UNSUBSCRIBE WebSocket command.
- Added PRESENCE response event.
- ADMIN can subscribe to up to 100 user IDs per connection.
- USER receives aggregate ADMIN presence only.
- Existing JWT and current role validation preserved.
- Presence snapshots evaluated every 5 seconds.
- Unchanged snapshots are not retransmitted.
- Socket subscription cleanup added.
- Existing chat messaging and activity protocol preserved.
- Website and Android heartbeat integration pending.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 02:27 - Global Presence Stage 2.4

- Added global presence hook to Website and Android.
- Authenticated heartbeat every 15 seconds.
- Unique client ID for each application instance.
- WEB and APP channels.
- Existing authenticated session transport reused.
- Presence independent of chat page.
- Hidden document stops active heartbeat.
- Visible document resumes heartbeat.
- Offline endpoint called when possible.
- Server TTL handles unexpected disconnections.
- Existing chat and cart reminder code preserved.
- Chat presence subscriptions and UI pending.
- Android lifecycle and runtime verification pending.
- Production unchanged.

## 2026-12-08 02:30 - Global Presence Stage 2.5

- Added premium ChatPresence component and CSS.
- Website and Android chat presence integrated.
- ADMIN conversation and customer search presence.
- ADMIN selected conversation presence.
- USER aggregate support presence.
- Green online avatar indicators.
- Localized Uzbek and Russian last-seen labels.
- Relative time updates automatically.
- Typing and voice recording activity preserved.
- WebSocket presence subscriptions integrated.
- Presence cleared when connection is unavailable.
- Reduced-motion accessibility supported.
- Subscription limit: 100 users.
- Compilation and end-to-end verification pending.
- Production unchanged.

## 2026-12-08 02:36 - Global Presence Stage 2.7.1 Recovery

- Recovered incomplete presence menu integration.
- Existing SQL migration preserved and applied locally.
- Added 17 allowed menu identifiers.
- Added current menu to active client sessions.
- Added last menu and platform to presence history.
- Active client instances tracked independently.
- Existing heartbeat clients remain compatible.
- ADMIN aggregate presence does not expose ADMIN menus.
- Last menu and platform remain consistent.
- Raw URLs and sensitive inputs are not collected.
- Website and Android menu reporting pending.
- ADMIN menu display pending.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 02:37 - Global Presence Stage 2.7.2

- Website and Android menu reporting integrated.
- Shared allowlisted presence menu resolver.
- React Router navigation changes trigger immediate heartbeat.
- Cart drawer and checkout mode tracked.
- Favorites query navigation supported.
- Stable client ID across menu and language changes.
- Heartbeat interval remains 15 seconds.
- Pending presence updates coalesced.
- Network request timeout added.
- Authentication epoch guard added.
- Raw URLs and search values are not transmitted.
- Unrecognized routes mapped to OTHER.
- ADMIN menu display pending.
- Exact route coverage and Android native lifecycle verification pending.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 02:38 - Global Presence Stage 2.7.3

- Added premium ADMIN live menu indicators.
- Added 17 localized Uzbek and Russian menu labels.
- Added Website and Android platform badges.
- Active client menu and platform combinations displayed.
- Duplicate menu/platform combinations grouped.
- Offline users display last known menu.
- ADMIN chat list and conversation header integrated.
- USER interface does not display ADMIN menu information.
- Existing online and last-seen indicators preserved.
- Reduced-motion accessibility supported.
- Compilation and runtime verification pending.
- Privacy disclosure review pending.
- Production unchanged.

## 2026-12-08 02:49 - Analytics Stage 3.2.1

- Analytics foundation audit reviewed.
- Added analytics database migration 20270122.
- Added subject, consent, session, event catalog, event history and admin access tables.
- Website and Android share one analytics architecture.
- Future iOS channel supported.
- Individual product, category, variant and image history supported.
- Image active viewing duration stored in milliseconds.
- Image selection, repeat views, zoom and swipe events supported.
- Search submission, result count and result position supported.
- Search keywords must be validated catalog terms.
- Refresh, navigation, interface and input lifecycle events supported.
- No raw input values, unsent chat text, passwords, OTP, clipboard content or payment credentials.
- Analytics and personalization disabled until consent is granted.
- Server must enforce consent and validate all event fields.
- Server-authoritative order and payment events required.
- Every new UI feature requires analytics coverage review.
- Existing product views, advertisement statistics and presence preserved.
- Retention, deletion, partition strategy and aggregation pending.
- Analytics API, SDK and ADMIN dashboard pending.
- Database migration application pending.
- Presence runtime verification remains pending.
- Production unchanged.

## 2026-12-08 02:51 - Analytics Stage 3.2.2

- PostgreSQL executable located automatically.
- Analytics foundation migration applied successfully.
- Local database: osonmarket_local_test.
- Six analytics tables created.
- Analytics event catalog initialized.
- Product image history schema ready.
- Search history schema ready.
- Consent foundation initialized.
- Migration executed in a single transaction.
- Backend Analytics API pending.
- Analytics SDK pending.
- Retention and partition implementation pending.
- Runtime verification pending.
- Production unchanged.

## 2026-12-08 02:52 - Analytics Stage 3.3.1

- Backend integration audit reviewed.
- Created modular analytics package architecture.
- Mandatory Package by Feature organization.
- Controllers handle HTTP only.
- Services handle business logic.
- Repositories handle database access.
- DTO requests and responses separated.
- Enums, validation, security and exceptions separated.
- Dedicated catalog/product and catalog/image packages.
- Dedicated identity, consent, session and tracking packages.
- Dedicated admin, aggregation, realtime and recommendation packages.
- Analytics event types loaded from database allowlist.
- Maximum 100 events per batch.
- Duplicate event IDs and sequences rejected within batches.
- Client timestamps and numeric values validated.
- Image analytics require product and image identifiers.
- Image viewing duration supported in milliseconds.
- Search events require correlation identifiers.
- Sensitive raw input values excluded from DTOs.
- Server-authoritative events blocked from client submission.
- Consent policy validation added.
- Search keyword validation and catalog relationship validation pending.
- Screen and element registry validation pending.
- Identity, consent persistence and session ownership pending.
- Database idempotency, retention and rate limiting pending.
- HTTP endpoints not yet exposed.
- Existing business modules unchanged.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 02:53 - Analytics Stage 3.3.2

- Added AnalyticsSubject identity model.
- Added AnalyticsSubjectRepository.
- Added AnalyticsIdentityService.
- Authenticated identity derived from validated JWT.
- Existing UserRepository reused.
- Inactive and unverified accounts rejected.
- ADMIN excluded from customer behavior tracking.
- Unique analytics subject per authenticated user.
- Concurrent subject creation protected by database uniqueness.
- Added AnalyticsSession model.
- Added AnalyticsSessionRepository.
- Added AnalyticsSessionService.
- Independent analytics sessions supported per device and visit.
- Session ownership checked by subject identifier.
- Consent checked before session creation and activity.
- Consent row locked during session authorization.
- Session close is idempotent.
- No raw credentials or private input content collected.
- Anonymous identity and secure guest authorization pending.
- Guest-to-account history linking pending.
- Consent persistence and revocation workflow pending.
- Session inactivity expiration pending.
- Active viewing duration aggregation pending.
- HTTP controllers not yet exposed.
- Compilation and runtime verification pending.
- Existing modules preserved.
- Production unchanged.

## 2026-12-08 02:54 - Analytics Stage 3.3.3

- Added dedicated AnalyticsConsent model.
- Added AnalyticsConsentRepository.
- Added AnalyticsConsentMapper.
- Added AnalyticsConsentService.
- Added AnalyticsConsentController.
- Analytics and personalization disabled by default.
- Separate analytics and personalization permissions.
- Current policy version validation.
- Authenticated subject ownership enforced.
- Consent changes persisted transactionally.
- Analytics revocation closes active sessions.
- Explicit deletion revokes consent and removes analytics session and event history.
- PostgreSQL cascading event deletion reused.
- Consent API protected by existing JWT security.
- GET /api/analytics/consent.
- PUT /api/analytics/consent.
- DELETE /api/analytics/consent.
- Consent responses use no-store cache policy.
- Anonymous guest consent pending.
- Consent change audit history pending.
- Frontend and Android consent interface pending.
- Event ingestion and retention pending.
- Future recommendation profiles must honor revocation and deletion.
- Compilation and runtime verification pending.
- Existing business modules preserved.
- Production unchanged.

## 2026-12-08 02:58 - Analytics Stage 3.3.4

- Added AnalyticsEventRepository.
- Added AnalyticsEventIngestionService.
- PostgreSQL JDBC batch insertion foundation.
- Maximum 100 events per request.
- Transactional event persistence.
- Database event catalog validation.
- Session ownership validation.
- Consent authorization enforced.
- Duplicate event insertion prevented by database constraints.
- Session last activity updated.
- Product and image identifiers supported.
- Image viewing duration supported.
- Search correlation and result position supported.
- Scroll depth and zoom metadata supported.
- Raw private input values excluded.
- No mandatory consent popup planned.
- Detailed tracking remains subject to appropriate authorization.
- Individual recommendation architecture will initially use local scoring.
- Paid Gemini API is not required for the initial recommendation engine.
- Future AI integration must use minimized authorized data.
- Screen and element allowlist registry pending.
- Catalog relationship validation pending.
- Safe search keyword validation pending.
- Rate limiting and conflict classification pending.
- Exact batch result compatibility requires verification.
- Public ingestion endpoint not yet exposed.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 02:59 - Analytics Stage 3.3.5.1

- Catalog domain and customer catalog services reviewed.
- Added AnalyticsCatalogRepository.
- Added AnalyticsProductVisibility.
- Added AnalyticsImageValidator.
- Added AnalyticsCatalogValidator.
- Existing CatalogTreeService visibility policy reused.
- Product identifiers validated.
- Category identifiers validated.
- Product and variant relationships validated.
- Product and image relationships validated.
- Variant and image relationships validated.
- Parent and descendant category relationships supported.
- Repeated catalog validation queries reduced within batches.
- Catalog validation integrated before event persistence.
- Existing catalog domain classes unchanged.
- No private input content collected.
- Historical events referencing removed products may be rejected.
- Image storage availability validation pending.
- Full category ancestor visibility validation pending.
- Search keyword validation pending.
- Event conflict classification pending.
- Rate limiting pending.
- Screen and element registry pending.
- Public ingestion endpoint remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:00 - Analytics Stage 3.3.5.2

- Added AnalyticsInsertResult enum.
- Added AnalyticsConflictException.
- Added AnalyticsEventIntegrityRepository.
- Added AnalyticsDeduplicationService.
- Exact duplicate payload comparison implemented.
- Event ID and session ownership included in duplicate comparison.
- Sequence number integrity enforced.
- Product, image, variant and category metadata compared.
- Duration, zoom and scroll metadata compared.
- Exact retries distinguished from conflicting events.
- Conflicting event batches rolled back transactionally.
- HTTP 409 conflict status prepared.
- Database uniqueness constraints preserved.
- Consent enforcement preserved.
- No private input content collected.
- Existing business modules unchanged.
- Timestamp precision and JDBC batch result verification pending.
- Retry behavior after catalog changes pending.
- Rate limiting pending.
- Screen and element registry pending.
- Safe search keyword validation pending.
- Public ingestion endpoint remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:01 - Analytics Stage 3.3.5.3

- Added configurable AnalyticsLimits.
- Added AnalyticsRateScope enum.
- Added AnalyticsRateLimitException.
- Added AnalyticsRateLimiter.
- Added AnalyticsSessionExpiredException.
- Added AnalyticsSessionPolicy.
- Default event batch limit: 60 per minute per subject.
- Default session creation limit: 10 per minute per subject.
- Default session inactivity limit: 30 minutes.
- HTTP 429 rate limit response prepared.
- HTTP 409 expired session response prepared.
- Thread-safe in-memory fixed-window rate limiting.
- Bounded rate limiter memory.
- Expired rate limiter entries cleanup scheduled.
- Rate limiting integrated into event ingestion.
- Session policy integrated into session service.
- Existing consent and ownership validation preserved.
- Rate limiting currently applies per backend instance.
- Distributed rate limiting pending if backend scales horizontally.
- Database session expiration cleanup pending.
- Offline event recovery after session expiration pending.
- HTTP request body limits and edge rate limiting pending.
- Screen and element registry pending.
- Safe search keyword validation pending.
- Public ingestion endpoint remains disabled.
- Compilation and runtime verification pending.
- Existing business modules unchanged.
- Production unchanged.

## 2026-12-08 03:03 - Analytics Stage 3.3.5.4

### MANDATORY ANALYTICS COVERAGE POLICY

- Analytics is a permanent high-priority project requirement.
- Every new feature must include an analytics coverage review.
- All eligible customer-facing screens must be registered.
- All eligible interactive elements must be registered.
- Website and Android must use consistent analytics identifiers.
- Future iOS must use the same analytics architecture.
- No feature is considered analytics-complete without coverage verification.
- Target 100 percent coverage of eligible and authorized events.
- Track navigation, refresh, scroll, menus and safe interactions.
- Track product views, image exposure duration, zoom and swipe.
- Track search, cart, favorites, orders and payment outcomes.
- Track advertisements and notification interactions.
- Track authorized chat interaction metadata without private content.
- Preserve stable product, variant, image and category identifiers.
- Never collect passwords, OTP, payment credentials or private drafts.
- Never collect raw keystrokes, clipboard data or arbitrary input values.
- Individual behavioral collection must retain applicable authorization.
- No mandatory consent popup is planned.
- Analytics must not compromise core application availability.
- Future AI integrations must use minimized authorized data.

### Implementation

- Added AnalyticsScreen enum.
- Added AnalyticsElementKind enum.
- Added AnalyticsElementDefinition.
- Added AnalyticsScreenRegistry.
- Added AnalyticsElementRegistry.
- Added AnalyticsRegistryValidator.
- Added initial registry of 39 screen codes.
- Added initial customer-facing element definitions.
- Added shared navigation element definitions.
- Unknown screen codes rejected.
- Unknown element codes rejected.
- Screen and element relationships validated.
- Private input content excluded.
- Registry validation integrated into event ingestion.
- Existing consent enforcement preserved.
- Existing catalog validation preserved.
- Existing rate limiting preserved.
- Existing deduplication preserved.
- Registry is an initial foundation, not verified UI coverage.
- Website and Android actual element inventory pending.
- Event-specific element-kind validation pending.
- Modal, drawer and remaining element definitions pending.
- Automated coverage verification pending.
- Safe search keyword validation pending.
- Public ingestion endpoint remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:04 - Analytics Stage 3.3.5.5.1

- Added AnalyticsSearchEvent enum.
- Added AnalyticsSearchEventValidator.
- Added AnalyticsSearchKeywordNormalizer.
- Added AnalyticsSearchKeywordRepository.
- Added AnalyticsSearchKeywordService.
- Eight search event types supported.
- Search correlation identifier required.
- Search screen validation implemented.
- Search result count validation implemented.
- Empty search result validation implemented.
- Search result product validation implemented.
- Search result positions use one-based indexing.
- Unrelated search metadata rejected.
- Uzbek and Russian keyword normalization prepared.
- Approved catalog category and brand keyword resolution prepared.
- Arbitrary search input persistence prohibited.
- Search event validation integrated into ingestion.
- Keyword resolution is not yet connected to event persistence.
- Search correlation ownership and lifecycle validation pending.
- Server-authoritative search result validation pending.
- Search-to-purchase attribution pending.
- Product keyword coverage pending.
- Existing consent enforcement preserved.
- Mandatory analytics coverage policy preserved.
- Existing catalog search service unchanged.
- Public ingestion endpoint remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:07 - Analytics Stage 3.3.5.5.2

- Search correlation database foundation added.
- Added analytics_searches table.
- Added analytics_search_results table.
- Added analytics_product_snapshots table.
- Added product_snapshot_id to analytics_events.
- Search identifiers bound to owning analytics sessions.
- Product snapshots bound to owning analytics sessions.
- Search result positions stored with actual product UUIDs.
- Historical Uzbek and Russian product titles supported.
- Historical product slug supported.
- Historical brand identifiers and names supported.
- Historical category identifiers and names supported.
- Historical product variant identifiers and titles supported.
- Product image and media identifiers supported.
- Historical image position supported.
- Historical regular and sale prices supported.
- Historical currency supported.
- Snapshot capture timestamp supported.
- Historical catalog identifiers remain independent of live catalog deletion.
- Session deletion cascades to search and snapshot records.
- Raw private search text must never be persisted.
- Only approved catalog keywords may be stored.
- Mandatory analytics coverage policy preserved.
- Every eligible product interaction must identify the actual product.
- Product snapshot creation and reuse service pending.
- Server-authoritative search result integration pending.
- Historical image asset preservation pending.
- Search-to-purchase attribution pending.
- Existing catalog controller unchanged.
- Existing consent enforcement preserved.
- Analytics ingestion endpoint remains disabled.
- Local database migration applied.
- Java compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:08 - Analytics Stage 3.3.5.5.3

- Added AnalyticsProductSnapshot record.
- Added AnalyticsProductSnapshotRepository.
- Added AnalyticsProductSnapshotService.
- Server-authoritative catalog snapshot capture implemented.
- Actual product UUID and slug captured.
- Uzbek and Russian product titles captured.
- Brand identifier and name captured.
- Category identifier and translated names captured.
- Variant identifier and translated titles captured.
- Actual product image and media identifiers captured.
- Catalog image position captured using zero-based indexing.
- Historical price selected using event occurrence timestamp.
- Regular price, sale price and currency captured.
- Default variant selected when no explicit variant is supplied.
- Primary image selected when no explicit image is supplied.
- Snapshot attached to the owning analytics event.
- Session and product ownership checked during attachment.
- Snapshots created only for newly accepted events.
- Duplicate events do not create additional snapshots.
- Snapshot and event persistence share one transaction.
- Existing consent enforcement preserved.
- Existing catalog validation preserved.
- Existing rate limiting preserved.
- Mandatory analytics coverage policy preserved.
- Existing catalog module unchanged.
- Product snapshot reuse and storage optimization pending.
- Multiple category snapshot support pending.
- Historical image file preservation pending.
- Historical catalog title and variant versioning pending.
- Exact displayed search price and image integration pending.
- Missing historical price remains null rather than invented.
- Search correlation lifecycle integration pending.
- Public ingestion endpoint remains disabled.
- Compilation and SQL runtime verification pending.
- Production unchanged.

## 2026-12-08 03:08 - Analytics Stage 3.3.5.5.4

- Added AnalyticsSearchStatus enum.
- Added AnalyticsSearch record.
- Added AnalyticsSearchRepository.
- Added AnalyticsSearchCorrelationService.
- Search identifier initialization implemented.
- Search identifiers bound to owning analytics sessions.
- Cross-session search identifier reuse rejected.
- Search language obtained from owning session.
- Search start timestamp persisted.
- Search submission timestamp persisted.
- Search clear and abandonment states supported.
- Search correlation prepared before event insertion.
- Search lifecycle updates applied only to accepted events.
- Search and event persistence share one transaction.
- Duplicate event lifecycle updates prevented.
- Existing product snapshot integration preserved.
- Existing consent enforcement preserved.
- Existing rate limiting preserved.
- Existing catalog and registry validation preserved.
- Mandatory analytics coverage policy preserved.
- Search result counts require server-authoritative integration.
- Search result product positions require server validation.
- Approved catalog keyword persistence pending.
- Out-of-order search lifecycle reconciliation pending.
- Cross-batch offline search recovery pending.
- Search-to-purchase attribution pending.
- Product snapshot storage optimization pending.
- Public ingestion endpoint remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:10 - Analytics Stage 3.3.5.5.5

- Added AnalyticsSearchResultRepository.
- Added AnalyticsServerSearchService.
- Added AnalyticsCatalogSearchBridge.
- Added AnalyticsSearchResultValidator.
- Existing catalog search endpoint integrated with analytics.
- Existing catalog response structure preserved.
- Optional X-Analytics-Session header added.
- Optional X-Analytics-Search header added.
- Authenticated subject resolved server-side.
- Analytics consent and session ownership enforced.
- Actual server-returned product identifiers persisted.
- Absolute one-based search result positions persisted.
- Pagination offsets supported.
- Product snapshots linked to search results.
- Server-returned displayed price captured.
- Server-returned image identifier captured.
- Search result click product and position validation added.
- Approved catalog keyword persistence connected.
- Unapproved raw search text never persisted by analytics.
- Search result count represents persisted returned products.
- Search analytics uses an independent transaction.
- Analytics failures do not fail catalog search responses.
- Existing search service unchanged.
- Mandatory analytics coverage policy preserved.
- Frontend and Android header integration pending.
- Stable search identifier lifecycle required in SDK.
- Pagination size must remain stable for each search identifier.
- Search result ordering changes require reconciliation.
- Client result count events remain unverified.
- Reliable analytics retry and failure monitoring pending.
- Exact displayed price requires dedicated snapshot field.
- CORS custom header compatibility pending.
- Authenticated public catalog request verification pending.
- Snapshot storage optimization pending.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:10 - Analytics Stage 3.3.5.6

- Added AnalyticsSessionController.
- Added AnalyticsEventController.
- Added POST /api/analytics/sessions.
- Added POST /api/analytics/events.
- Added DELETE /api/analytics/sessions/{sessionId}.
- Authentication required for analytics endpoints.
- Customer identity resolved from authenticated JWT.
- Client-supplied user identifiers are not accepted.
- Existing analytics consent enforcement preserved.
- Existing session ownership validation preserved.
- Existing event batch validation preserved.
- Existing catalog validation preserved.
- Existing registry validation preserved.
- Existing search correlation preserved.
- Existing search result validation preserved.
- Existing product snapshot integration preserved.
- Existing event deduplication preserved.
- Existing rate limiting preserved.
- Analytics responses use Cache-Control no-store.
- Existing consent endpoints preserved.
- Unrelated API security rules unchanged.
- Mandatory analytics coverage policy preserved.
- Analytics is a permanent high-priority requirement.
- Every eligible product interaction must identify the actual product.
- Website and Android must share analytics identifiers.
- No raw private input, passwords, OTP or private drafts collected.
- Applicable authorization requirements remain mandatory.
- Analytics HTTP endpoint source implementation completed.
- Request body size protection requires verification.
- Localized analytics error responses pending.
- Custom analytics header CORS verification pending.
- Analytics SDK integration pending.
- Admin analytics endpoints pending.
- Guest analytics integration pending.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:11 - Analytics Stage 3.3.6.1

- Added AnalyticsOverviewResponse.
- Added AnalyticsEventCountResponse.
- Added AnalyticsAdminOverviewRepository.
- Added AnalyticsAdminPeriodValidator.
- Global analytics subject statistics prepared.
- Current consent and personalization statistics prepared.
- WEB, Android and future iOS session statistics prepared.
- Unique active analytics subject statistics prepared.
- Page view and refresh statistics prepared.
- Product and product image statistics prepared.
- Product image exposure duration aggregation prepared.
- Search and empty search statistics prepared.
- Search result click statistics prepared.
- Favorites and cart statistics prepared.
- Checkout, order and payment event statistics prepared.
- Advertisement and chat statistics prepared.
- Every registered event type included in event breakdown.
- Event types without recorded events return zero counts.
- UTC half-open reporting periods used.
- Default maximum reporting period is 90 days.
- Subject totals represent current analytics subjects, not all registered users.
- Session totals represent sessions started within the reporting period.
- Business event totals are not authoritative financial reports.
- Server-side business event producers still pending.
- Admin authorization and access audit integration pending.
- Admin HTTP endpoints not exposed in this step.
- Individual user timeline and product ranking pending.
- Aggregation and retention optimization pending.
- Mandatory analytics coverage policy preserved.
- Compilation and SQL runtime verification pending.
- Production unchanged.

## 2026-12-08 03:12 - Analytics Stage 3.3.6.2

- Added AnalyticsAdminAction enum with 25 audit action codes.
- Added AnalyticsAdminAuthorization.
- Added AnalyticsAdminAuditRepository.
- Added AnalyticsAdminAuditService.
- Added AnalyticsAdminAccessService.
- Added AnalyticsAdminOverviewService.
- ADMIN identity resolved from authenticated JWT.
- Current account role and active status checked server-side.
- Non-admin analytics access rejected.
- Admin access audit persisted before analytics retrieval.
- Audit includes admin UUID, optional subject UUID, action and timestamp.
- Audit uses an independent transaction.
- Analytics access fails if mandatory audit persistence fails.
- Overview and event count services protected.
- Reporting period validation integrated.
- Read-only reporting transaction timeout set to 15 seconds.
- Audit action codes use a fixed enum.
- Individual subject access auditing prepared.
- Audit records represent authorized access attempts, not confirmed response delivery.
- Individual subject authorization and existence validation pending.
- Audit history retrieval and retention policy pending.
- Denied access attempt auditing pending.
- Admin HTTP endpoints not exposed yet.
- Mandatory analytics coverage policy preserved.
- Existing customer analytics authorization preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:13 - Analytics Stage 3.3.6.3

- Added AnalyticsSubjectSummaryResponse.
- Added AnalyticsSubjectPageResponse.
- Added AnalyticsSubjectProfileResponse.
- Added AnalyticsAdminSubjectRepository.
- Added AnalyticsAdminPaginationValidator.
- Added AnalyticsAdminSubjectAccess.
- Added AnalyticsAdminSubjectService.
- Paginated analytics subject listing implemented.
- Individual analytics profile lookup by subject UUID implemented.
- Individual analytics profile lookup by user UUID implemented.
- ADMIN role validation enforced.
- Subject existence validation enforced.
- Individual subject access audit integrated.
- Current consent and personalization status included.
- First session and last activity timestamps included.
- WEB, Android and future iOS session counts included.
- Individual total event counts included.
- All registered event types included in individual breakdown.
- Zero-count event types included.
- Unique product, image and category counts included.
- Product exposure duration aggregation included.
- Image exposure duration aggregation included.
- Individual search and empty search counts included.
- UTC reporting period validation preserved.
- Consistent reporting snapshot using repeatable-read isolation.
- Pagination bounded to 100 records per page.
- Individual profiles include existing authorized analytics history.
- No private input values or message content exposed.
- Mandatory analytics coverage policy preserved.
- Actual registered user identity details integration pending.
- Automatic subject creation for every registered user pending.
- Individual chronological event timeline pending.
- Historical product snapshot timeline integration pending.
- Individual interests and recommendation scoring pending.
- Current online presence integration pending.
- Admin HTTP endpoints not exposed yet.
- Compilation and SQL runtime verification pending.
- Production unchanged.

## 2026-12-08 03:14 - Analytics Stage 3.3.6.4

- Added AnalyticsTimelineProductResponse.
- Added AnalyticsTimelineEventResponse.
- Added AnalyticsTimelineCursor.
- Added AnalyticsTimelinePageResponse.
- Added AnalyticsTimelineRequest.
- Added AnalyticsTimelineValidator.
- Added AnalyticsAdminTimelineRepository.
- Added AnalyticsAdminTimelineService.
- Individual chronological analytics timeline implemented.
- Actual event occurrence timestamp included.
- Server receipt timestamp included.
- Event UUID and sequence number included.
- Session UUID and platform included.
- Session language included.
- Event type and category included.
- Screen and element identifiers included.
- Actual product UUID included.
- Actual category and variant UUIDs included.
- Actual image UUID included.
- Historical product snapshot linked to timeline.
- Historical Uzbek and Russian product titles included.
- Historical brand and category information included.
- Historical variant information included.
- Historical image and media identifiers included.
- Historical price and currency information included.
- Approved catalog search keyword included.
- Search identifier and result position included.
- Event duration included.
- Image position and zoom level included.
- Scroll percentage and quantity included.
- Timeline filtering by session implemented.
- Timeline filtering by platform implemented.
- Timeline filtering by event type and category implemented.
- Timeline filtering by product implemented.
- Timeline filtering by image implemented.
- Timeline filtering by search implemented.
- UTC reporting period validation preserved.
- Cursor-based pagination implemented.
- Stable descending event ordering implemented.
- Maximum 100 events per response.
- Subject isolation enforced in repository.
- ADMIN authorization and mandatory access audit integrated.
- Parameterized SQL used for all filter values.
- No raw keystrokes, private drafts or credentials exposed.
- Mandatory analytics coverage policy preserved.
- Historical image binary preservation pending.
- Late-arriving event reconciliation pending.
- Timeline query performance optimization pending.
- Full localized event descriptions pending.
- Current online presence integration pending.
- ADMIN HTTP endpoint exposure pending.
- Compilation and SQL runtime verification pending.
- Production unchanged.

## 2026-12-08 03:15 - Analytics Stage 3.3.6.5

- Added nine product and image reporting Java types.
- Global product interaction reporting implemented.
- Individual subject product interaction reporting implemented.
- Product UUID retained as the primary reporting identity.
- Historical Uzbek and Russian product titles included.
- Historical product slug and brand included.
- Product impressions, opens and closes aggregated.
- Unique analytics subjects and sessions aggregated.
- Product exposure duration aggregated.
- Product image exposure duration aggregated.
- Product image zoom-in and zoom-out counts aggregated.
- Product image swipe counts aggregated.
- Product variant selections aggregated.
- Product description and price interactions aggregated.
- Product share interactions aggregated.
- Favorite additions and removals aggregated.
- Cart additions and removals aggregated.
- Search result clicks aggregated.
- Individual image UUID reporting implemented.
- Historical image media UUID included.
- Historical image variant and position included.
- Image visibility, opening and closing counts aggregated.
- Image changes and fullscreen interactions aggregated.
- Image duration sample counts included.
- First and last interaction timestamps included.
- Product and image reports support platform filters.
- Product and image reports support subject filters.
- Product and image reports support reporting periods.
- ADMIN authorization and mandatory access auditing enforced.
- Individual subject existence validation enforced.
- Historical snapshot metadata selected from filtered events.
- Product ranking defaults to product open count.
- Image ranking defaults to recorded exposure duration.
- Pagination limited to 100 rows per response.
- Existing catalog and payment modules unchanged.
- Existing consent enforcement preserved.
- Mandatory analytics coverage policy preserved.
- Image exposure duration is not proof of human visual attention.
- Repeated interactions are retained as separate valid events.
- Exact revisit metrics require additional session analysis.
- Historical image binary preservation pending.
- Products without recorded events are not included.
- Reporting aggregation optimization pending.
- Client tracking integration pending.
- ADMIN HTTP endpoint exposure pending.
- Java compilation and SQL runtime verification pending.
- Production unchanged.

## 2026-12-08 03:16 - Analytics Stage 3.3.6.6

- Added nine search reporting Java types.
- Global search statistics implemented.
- Individual subject search statistics implemented.
- Search submission counts implemented.
- Successful and empty search statistics implemented.
- Pending search result counts implemented.
- Unique searching subject counts implemented.
- Search start, clear and abandonment event counts implemented.
- Repeated search event counts implemented.
- Search click-through percentage implemented.
- Empty search percentage calculated from resolved searches.
- Approved catalog keyword ranking implemented.
- Individual chronological search history implemented.
- Search UUID and session UUID included.
- Actual clicked product UUID included.
- Historical Uzbek and Russian product titles included.
- Historical product slug included.
- Search result position included.
- Search result click timestamp included.
- Unique clicked product counts implemented.
- Platform and language information included.
- Individual search history requires subject UUID.
- Individual clicked product history requires subject UUID.
- Subject isolation enforced in search queries.
- ADMIN authorization and mandatory access audit preserved.
- Reporting period and pagination validation preserved.
- Existing catalog search implementation unchanged.
- Existing analytics ingestion unchanged.
- Existing consent protection preserved.
- Raw private search input and unsent drafts not collected.
- Search overview uses submitted search cohorts.
- Search lifecycle event totals use occurrence timestamps.
- Search activity is limited to the report end timestamp.
- Search result counts may reflect later server updates.
- Full displayed search result list reporting pending.
- Search ranking by individual product pending.
- Exact repeated keyword analysis pending.
- Client tracking integration pending.
- ADMIN HTTP endpoint exposure pending.
- Mandatory analytics coverage policy preserved.
- Java compilation and SQL runtime verification pending.
- Production unchanged.

## 2026-12-08 03:17 - Analytics Stage 3.3.6.7

- Added eight commerce analytics Java types.
- Global commerce reporting implemented.
- Individual subject commerce reporting implemented.
- Product-specific commerce reporting implemented.
- Product impression and opening statistics supported.
- Favorite addition and removal statistics implemented.
- Cart opening statistics implemented.
- Cart item addition and removal statistics implemented.
- Cart quantity change statistics implemented.
- Cart abandonment event statistics implemented.
- Checkout start and abandonment statistics implemented.
- Order creation, cancellation and completion event statistics implemented.
- Payment start, success, failure and cancellation event statistics implemented.
- Unique subject counts included for each event type.
- Unique session counts included for each event type.
- Commerce event types without recorded events return zero.
- Actual product UUID retained.
- Historical Uzbek and Russian product titles included.
- Historical product slug included.
- Product ranking by cart addition count implemented.
- Search result click statistics included.
- First and last product interaction timestamps included.
- Platform, subject and product filters implemented.
- Reporting period and pagination validation preserved.
- ADMIN authorization and mandatory access audit enforced.
- Existing consent enforcement preserved.
- Existing catalog, cart, order and payment modules unchanged.
- Commerce statistics currently represent recorded analytics events.
- Event counts must not be interpreted as authoritative financial totals.
- Unique subjects per stage are not a sequential conversion funnel.
- Order and payment server-side event producers remain pending.
- Order, cart and payment correlation identifiers remain pending.
- Exact product purchase attribution remains pending.
- Revenue and refund reconciliation remain pending.
- True sequential conversion funnel remains pending.
- No payment card details or credentials collected.
- Client analytics SDK integration pending.
- ADMIN HTTP endpoint exposure pending.
- Mandatory analytics coverage policy preserved.
- Java compilation and SQL runtime verification pending.
- Production unchanged.

## 2026-12-08 03:18 - Analytics Stage 3.3.6.8

- Added eight platform and session reporting Java types.
- WEB, APP and future IOS platform reporting implemented.
- Individual subject platform reporting implemented.
- Session UUID and subject UUID included.
- Session start, last activity and end timestamps included.
- Observed session duration included.
- Recorded active duration field included.
- Session counts and unique subject counts implemented.
- Ended and unclosed sessions distinguished.
- Unclosed sessions are not treated as online presence.
- Page entry and exit statistics implemented.
- Website page refresh statistics implemented.
- Android pull-to-refresh statistics implemented.
- Back and forward navigation statistics implemented.
- App open, background and resume statistics implemented.
- Network disconnect and reconnect statistics implemented.
- UI and API error statistics implemented.
- Individual session event counts implemented.
- Individual session product and search counts implemented.
- Last recorded screen within reporting period included.
- Distinct screen counts implemented.
- Screen-level interaction reporting implemented.
- Screen-level element exposure duration included.
- Element duration is not equivalent to total screen duration.
- Individual session history requires subject UUID.
- ADMIN authorization and mandatory access audit preserved.
- Reporting period and pagination validation preserved.
- Session selection uses reporting period overlap.
- Event statistics use event occurrence timestamps.
- Session duration fields represent whole-session values.
- Exact active versus idle measurement remains pending.
- Real-time presence integration remains pending.
- Historical as-of session status remains pending.
- Client tracking integration remains pending.
- ADMIN HTTP endpoint exposure remains pending.
- Consent protection and mandatory analytics coverage preserved.
- No private input contents or credentials collected.
- Java compilation and SQL runtime verification pending.
- Production unchanged.

## 2026-12-08 03:20 - Analytics Stage 3.3.6.9

- Added seven dedicated ADMIN analytics REST controllers.
- Exposed seventeen ADMIN analytics endpoints.
- Controllers organized under analytics.controller.admin.
- Constructor dependency injection preserved.
- Controllers contain HTTP responsibilities only.
- Existing service and repository implementations unchanged.
- Existing ADMIN security matcher preserved.
- JWT authentication principal passed to existing services.
- Existing ADMIN authorization and mandatory audit preserved.
- Existing subject access validation preserved.
- Existing reporting validation preserved.
- Cache-Control no-store applied to successful analytics responses.
- Simple reports use GET requests.
- Complex filtered reports use POST requests with typed JSON bodies.
- POST report endpoints do not modify business data.
- ADMIN access auditing remains an intentional side effect.
- Individual user UUID lookup exposed.
- Individual subject UUID lookup exposed.
- Individual timeline endpoint exposed.
- Product and image reporting endpoints exposed.
- Search history, keyword and product click reporting exposed.
- Commerce overview and product reporting exposed.
- Platform, session and screen reporting exposed.
- Existing consent protection preserved.
- No raw private drafts, credentials or payment card data collected.
- Mandatory analytics coverage policy preserved.

### ADMIN Analytics API contract

Base URL: /api/admin/analytics

- GET /overview
- GET /event-counts
- GET /subjects
- GET /subjects/{subjectId}
- GET /users/{userId}
- POST /subjects/{subjectId}/timeline
- POST /products/report
- POST /images/report
- POST /search/overview
- POST /search/history
- POST /search/keywords
- POST /search/{searchId}/clicks
- POST /commerce/overview
- POST /commerce/products
- POST /platforms/report
- POST /sessions/report
- POST /screens/report

### Progress

- Stage 3.3.6.9 source implementation completed.
- Stage 3.3.6 ADMIN Analytics API source implementation completed.
- Stage 3.3 Backend Analytics API source implementation completed.
- Java compilation remains pending.
- SQL runtime verification remains pending.
- ADMIN endpoint authorization testing remains pending.
- ADMIN audit persistence verification remains pending.
- Actual analytics event collection remains pending.
- Server-authoritative order and payment integration remains pending.
- Exact active and idle duration measurement remains pending.
- Retention and derived-data deletion verification remain pending.
- Website and Android Analytics SDK is the next stage.
- Production unchanged.

## 2026-12-08 03:22 - Analytics Stage 3.4.1

- Corrected SQL event registry extraction.
- Event extraction restricted to analytics_event_types INSERT.
- Unrelated SQL constraint values excluded.
- Duplicate event codes explicitly rejected.
- All 112 registered analytics event types preserved.
- Created identical TypeScript analytics foundations for Website and Android.
- Event categories synchronized with backend migration.
- Shared analytics event payload types implemented.
- Product, category, variant and image UUID fields supported.
- Search correlation and result position fields supported.
- Duration, zoom, scroll and quantity fields supported.
- Consent request and response types implemented.
- Session request and response types implemented.
- Batch request and response types implemented.
- Persistent queue data types implemented.
- Queue ownership field introduced for account isolation.
- Central analytics configuration implemented.
- Client and server-only event separation introduced.
- Analytics runtime status types implemented.
- No arbitrary event metadata or private input text fields introduced.
- Existing application components unchanged.
- Existing authentication unchanged.
- Existing consent protection preserved.
- Mandatory analytics coverage policy preserved.
- API client implementation pending.
- Actual persistent storage implementation pending.
- Queue overflow and expiration handling pending.
- Session recovery and retry implementation pending.
- Backend limit synchronization pending.
- Actual event collection pending.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:23 - Analytics Stage 3.4.2

- Created Website and Android analytics API clients.
- Six TypeScript files created.
- Existing session manager reused.
- Existing automatic token refresh mechanism reused.
- Backend session and event endpoint mappings resolved from controllers.
- Consent retrieval, update and history deletion API methods added.
- Analytics session creation and closure API methods added.
- Analytics event batch submission API method added.
- Authentication epoch checked before and after requests.
- Request cancellation and timeout support added.
- Retry-After header parsing implemented.
- Retryable and non-retryable HTTP error classification added.
- Batch size protection added.
- No private input contents or credentials stored by analytics client.
- Existing application authentication unchanged.
- Automatic event collection not activated.
- Automatic retry scheduling remains pending.
- Runtime response schema validation remains pending.
- Account-switch cancellation integration remains pending.
- Consent enforcement remains mandatory.
- Mandatory analytics coverage policy preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:23 - Analytics Stage 3.4.3

- Created eight TypeScript identity and consent files.
- Identical Website and Android implementations.
- Existing authenticated session manager reused.
- Authentication epoch validation implemented.
- Stale consent response protection implemented.
- Previous consent request cancellation implemented.
- Server-authoritative consent retrieval implemented.
- Consent update and history deletion methods implemented.
- Unknown and failed consent states block tracking.
- Current policy version enforcement implemented.
- Personalization permission separated from analytics permission.
- Client and server-only event validation integrated.
- Unknown analytics event types rejected.
- Central analytics tracking guard implemented.
- No mandatory registration consent popup introduced.
- User-facing privacy settings integration remains pending.
- Automatic account-change subscription remains pending.
- Persistent queue ownership and isolation remain pending.
- Local queue deletion after consent revocation remains pending.
- Consent mutation serialization remains pending.
- Server-side account ownership remains authoritative.
- Actual event collection not activated.
- Existing authentication and application components unchanged.
- Mandatory analytics coverage policy preserved.
- Private input contents and credentials excluded.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:24 - Analytics Stage 3.4.4

- Created eight TypeScript session management files.
- Central analytics session manager implemented.
- Server-generated session UUID supported.
- Website WEB channel configured.
- Android APP channel configured.
- Session language preserved.
- Session creation requires current identity and valid consent.
- Concurrent matching session creation requests share one promise.
- Authentication epoch isolation preserved.
- Stale session response protection implemented.
- Session request cancellation implemented.
- Session response UUID and timestamp validation implemented.
- Session lifecycle state subscription implemented.
- Session sequence number generation implemented.
- Sequence overflow protection implemented.
- Sequence restoration foundation implemented.
- Session-specific invalidation implemented.
- Server session closure method implemented.
- Language and channel changes require controlled session rotation.
- Persistent session recovery remains pending.
- Persistent sequence restoration remains pending.
- Queue flushing before session closure remains pending.
- Expired session recovery remains pending.
- Orphaned session cleanup remains pending.
- Automatic account-change lifecycle integration remains pending.
- Consent revocation lifecycle integration remains pending.
- Active and idle duration measurement remains pending.
- Actual analytics collection not activated.
- Existing application authentication unchanged.
- Mandatory analytics coverage policy preserved.
- Private input contents and credentials excluded.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:25 - Analytics Stage 3.4.5

- Created eight TypeScript persistent queue files.
- IndexedDB persistent analytics storage implemented.
- Website and Android share the same storage architecture.
- Queue records isolated by stable owner UUID.
- Authentication epoch must not be used as persistent owner UUID.
- Composite owner and event identifier key implemented.
- Unique owner, session and sequence index implemented.
- Transactional queue insertion implemented.
- Duplicate event detection implemented.
- Conflicting event identifier protection implemented.
- Session-specific batch selection implemented.
- Event sequence ordering implemented.
- Explicit server acknowledgement deletion supported.
- Retry attempt persistence supported.
- Queue statistics supported.
- Owner-specific queue deletion supported.
- Expired event cleanup supported.
- Queue capacity limit enforced transactionally.
- Queue overflow returns FULL instead of silently deleting events.
- Explicit event field projection implemented.
- Arbitrary metadata and private input text excluded.
- Persistent owner identity integration remains pending.
- Automatic consent revocation cleanup remains pending.
- Client screen and element allowlist validation remains pending.
- Additional payload field validation remains pending.
- Offline lifecycle integration remains pending.
- Cross-tab sender coordination remains pending.
- Session recovery and expired session handling remain pending.
- Queue overflow and expiration reporting remain pending.
- Browser storage eviction remains a possible limitation.
- IndexedDB is not a substitute for server-side authorization.
- Actual event collection not activated.
- Existing application components unchanged.
- Mandatory analytics coverage policy preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:26 - Analytics Stage 3.4.6

- Created ten TypeScript offline management files.
- Website and Android share the same offline architecture.
- Browser online and offline monitoring implemented.
- Page visibility and foreground detection implemented.
- Page restoration and focus monitoring implemented.
- Network lifecycle subscriptions implemented.
- Persistent queue integration implemented.
- Queue operations serialized within the runtime.
- Consent and authentication checks before queue operations.
- Stale runtime generation protection implemented.
- Queue capacity rejection counters implemented.
- Storage failure counters implemented.
- Expired event cleanup counters implemented.
- Queue statistics integration implemented.
- Storage quota estimation foundation implemented.
- Optional persistent storage request helper implemented.
- Persistent storage permission is not requested automatically.
- Reconnection flush notification foundation implemented.
- Foreground flush notification foundation implemented.
- Owner-specific queue cleanup method implemented.
- Consent denial cleanup foundation implemented.
- Cleanup retry and cross-tab consent synchronization remain pending.
- Stable authenticated owner UUID binding remains pending.
- Native Android lifecycle integration remains pending.
- Browser online state does not guarantee API availability.
- Automatic batch transmission remains pending.
- Retry scheduling remains pending.
- Expired server session recovery remains pending.
- Cross-tab queue coordination remains pending.
- Durable loss counters and ADMIN reporting remain pending.
- Offline session creation before server session UUID remains pending.
- Queue field validation hardening remains pending.
- Actual analytics collection not activated.
- Existing application components unchanged.
- Mandatory analytics coverage policy preserved.
- Private input contents and credentials excluded.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:27 - Analytics Stage 3.4.7

- Created ten TypeScript transport management files.
- Website and Android share the same transport architecture.
- Central analytics transport manager implemented.
- Session-specific batch transmission implemented.
- Maximum fifty events per batch.
- Outgoing batch integrity validation implemented.
- Duplicate event identifier validation implemented.
- Duplicate sequence validation implemented.
- Backend acknowledgement validation implemented.
- Queue deletion requires complete valid acknowledgement.
- Accepted and duplicate event counts supported.
- Original event UUID and sequence preserved during retry.
- Exponential retry delay implemented.
- Random retry jitter implemented.
- Retry-After header support integrated.
- Retry attempts persisted in IndexedDB.
- Network reconnection flush signal integrated.
- Single-runtime concurrent flush protection implemented.
- Authentication epoch protection preserved.
- Consent protection preserved.
- Request cancellation on transport stop implemented.
- Stale transport generation protection implemented.
- Permanent HTTP failures block the affected queue.
- Failed events are not silently deleted.
- Manual recovery method foundation implemented.
- Transport statistics and failure counters implemented.
- Expired session recovery remains pending.
- Invalid event isolation remains pending.
- Cross-tab transport locking remains pending.
- Stable authenticated owner UUID binding remains pending.
- Consent cleanup race protection remains pending.
- Durable transport statistics remain pending.
- ADMIN analytics delivery health reporting remains pending.
- Actual automatic collection and transport activation remain pending.
- Existing application components unchanged.
- Mandatory analytics coverage policy preserved.
- Private input contents and credentials excluded.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:28 - Analytics Stage 3.4.8

- Created eight TypeScript delivery integrity files.
- Updated four existing queue and transport files.
- Website and Android share the same integrity architecture.
- Cryptographically generated UUID event identifiers implemented.
- Secure random UUID fallback implemented.
- Central analytics event factory implemented.
- Session-specific sequence generation integrated.
- Consent and current identity validation integrated.
- Explicit event payload projection preserved.
- Product, category, variant and image UUID validation implemented.
- Search correlation UUID validation implemented.
- Screen and element code format validation implemented.
- Duration, zoom, scroll and quantity validation implemented.
- Required image identifiers validated.
- Required search identifiers validated.
- Search result position validation implemented.
- Required duration validation implemented.
- Payload validation integrated before persistent queue insertion.
- Web Locks API delivery coordination integrated.
- Owner-specific delivery lock implemented.
- Same-runtime lock fallback implemented.
- Cross-tab coordination depends on Web Locks availability.
- Server-side idempotency remains authoritative.
- Original event identifiers preserved during retries.
- Legitimate repeated user actions remain separate events.
- No time-window suppression of legitimate repeated actions.
- No arbitrary metadata or private input text stored.
- Stable authenticated owner UUID binding remains pending.
- Exact screen and element allowlist synchronization remains pending.
- Expired server session recovery remains pending.
- Invalid queued event isolation remains pending.
- Cross-tab fallback locking remains pending.
- Authentication replay ownership hardening remains pending.
- Consent cleanup race protection remains pending.
- Actual automatic collection remains inactive.
- Existing application components unchanged.
- Mandatory analytics coverage policy preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:29 - Analytics Stage 3.4.9

- Created ten TypeScript central SDK files.
- Website and Android share the same SDK architecture.
- Central analytics.track interface implemented.
- Central analytics initialization implemented.
- SDK lifecycle state management implemented.
- SDK operation serialization implemented.
- Consent manager integrated.
- Identity manager integrated.
- Session manager integrated.
- Persistent queue integrated.
- Offline manager integrated.
- Event factory integrated.
- Transport diagnostics integrated.
- Automatic transport activation intentionally remains gated.
- Authenticated owner UUID binding remains pending.
- Authentication replay ownership protection remains pending.
- Central analytics diagnostics implemented.
- Consent update orchestration implemented.
- History deletion orchestration implemented.
- Active duration measurement utility implemented.
- Pause and resume duration measurement supported.
- Monotonic performance timer used.
- Central event coverage registry implemented.
- All 112 event types available in coverage registry.
- Client and server event coverage separated.
- Event registration does not constitute runtime verification.
- Future application features must register analytics coverage.
- No application event handlers integrated yet.
- No automatic tracking activated.
- Queue cleanup race protection remains pending.
- Expired session recovery remains pending.
- Session closure orchestration remains pending.
- Native Android lifecycle integration remains pending.
- Exact screen and element allowlist remains pending.
- Existing application authentication unchanged.
- Private input contents and credentials excluded.
- Mandatory analytics coverage policy preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:30 - Analytics Stage 3.4.10.1

- Created two analytics safe transport files.
- Updated four existing analytics implementation files.
- Corrected sessionManager object method imports.
- Existing application authentication implementation unchanged.
- Analytics-specific guarded request transport implemented.
- Authentication epoch checked before token acquisition and request dispatch.
- JWT subject consistency checked before initial dispatch and retry.
- JWT decoding used only for client-side consistency checks.
- Backend JWT verification remains authoritative.
- Automatic unguarded request replay disabled for analytics.
- Explicit guarded single retry after HTTP 401 implemented.
- Existing token refresh mechanism reused.
- Request cancellation checks preserved.
- No additional token persistence introduced.
- Stable authenticated queue owner binding remains pending.
- Cross-tab account and consent synchronization remain pending.
- Automatic analytics activation remains disabled.
- Mandatory analytics coverage policy preserved.
- Private input contents and credentials excluded.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:31 - Analytics Stage 3.4.10.2

- Created six TypeScript account lifecycle files.
- Updated both central analytics SDK implementations.
- Updated both analytics export files.
- Authenticated JWT subject UUID resolution implemented.
- Persistent queue owner bound to authenticated user UUID.
- Authentication epoch bound to SDK owner.
- SDK collection permission includes current account ownership.
- Authentication session subscription integrated.
- Account change detection implemented.
- Logout lifecycle handling implemented.
- Same-account token refresh does not restart analytics.
- Stale initialization generation protection introduced.
- Serialized authentication bridge operations implemented.
- Cross-tab authentication storage changes suspend analytics.
- Cross-tab suspension is conservative and may require reload.
- No additional access token persistence introduced.
- JWT verification remains authoritative on backend.
- Application root integration remains pending.
- Transport activation remains disabled.
- Cross-tab consent synchronization remains pending.
- Consent cleanup and in-flight initialization races require final verification.
- Session language synchronization remains pending.
- Session closure and expired session recovery remain pending.
- Private input contents and credentials excluded.
- Mandatory analytics coverage policy preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:33 - Analytics Stage 3.4.10.3

- Created two React analytics runtime hooks.
- Updated Website and Android App.tsx.
- Updated both analytics export files.
- Previous integration anchor mismatch corrected.
- Current presence hook parameters preserved.
- Analytics runtime hook inserted before existing presence hook.
- Existing presence menu tracking preserved.
- Central authentication bridge connected.
- React lifecycle cleanup foundation implemented.
- Application language passed to analytics runtime.
- Runtime activation explicitly disabled.
- Automatic event collection remains disabled.
- Automatic event transmission remains disabled.
- Existing authentication implementation unchanged.
- Existing application routes preserved.
- Consent controls remain pending.
- Cross-tab consent synchronization remains pending.
- Native Android lifecycle integration remains pending.
- Session closure and expired session recovery remain pending.
- Queue cleanup race protection remains pending.
- Authentication safety requires runtime verification.
- Actual event instrumentation remains pending.
- Mandatory analytics coverage policy preserved.
- Private input contents and credentials excluded.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:34 - Analytics Stage 3.5.1

- Created eight TypeScript navigation foundation files.
- Updated both analytics export files.
- Generated screen registry from backend AnalyticsScreen enum.
- Synchronized 39 backend screen identifiers.
- Website and Android share the same screen registry.
- Strict screen identifier validation implemented.
- Unknown screen identifiers rejected by screen validator.
- Product UUID context supported.
- Category UUID context supported.
- Variant UUID context supported.
- Image UUID context supported.
- Screen context UUID validation implemented.
- Screen context comparison implemented.
- Different products on the same screen remain distinguishable.
- Navigation state types implemented.
- Initial, push, replace, pop and reload actions supported.
- Pull-to-refresh action type introduced.
- Raw URLs and private query parameters excluded.
- Actual application route mapping remains pending.
- Actual navigation event collection remains pending.
- Back and forward direction detection remains pending.
- Runtime activation remains disabled.
- Consent and authentication safeguards preserved.
- Session recovery and queue cleanup safety remain pending.
- Mandatory analytics coverage policy preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:34 - Analytics Stage 3.5.2

- Created six TypeScript page tracking files.
- Updated both analytics export files.
- Central PAGE_ENTERED event producer implemented.
- Central PAGE_EXITED event producer implemented.
- Product, category, variant and image context preserved.
- Page transition operations serialized.
- Duplicate identical screen transitions suppressed.
- Forced legitimate screen reentry supported.
- Different products on the same screen remain distinguishable.
- Monotonic visible page duration measurement integrated.
- Browser visibility pause and resume foundation implemented.
- Page hide and page show listeners implemented.
- Authenticated account UUID ownership checked.
- Authentication epoch ownership checked.
- Stale page operation generation protection introduced.
- SDK readiness required before page tracking.
- SDK consent safeguards preserved.
- Page lifecycle cleanup implemented.
- Raw URLs and private input contents excluded.
- Actual route mapping remains pending.
- Actual route instrumentation remains pending.
- Reload and browser history direction detection remain pending.
- Page exit delivery during browser termination is not guaranteed.
- Visible duration is not equivalent to active attention.
- Native Android lifecycle integration remains pending.
- Failed page event recovery remains pending.
- Runtime activation remains disabled.
- Mandatory analytics coverage policy preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:35 - Analytics Stage 3.5.3

- Created six TypeScript refresh tracking files.
- Updated both analytics export files.
- Performance Navigation Timing API integrated.
- Actual document reload detection implemented.
- Normal navigation and reload distinguished.
- Back-forward document navigation type supported.
- PAGE_REFRESHED event producer implemented.
- PAGE_LOAD_DURATION event producer implemented.
- Initial screen context preserved.
- Product, category, variant and image UUID context preserved.
- Document-level duplicate refresh protection introduced.
- Duplicate load duration protection introduced.
- Concurrent capture protection implemented.
- Account UUID and authentication epoch checks preserved.
- Stale asynchronous operation generation protection introduced.
- Existing document navigation cannot be reassigned after tracker stop.
- Browser load completion listener implemented.
- Page load duration measured using browser performance timing.
- Refresh detection does not capture raw keyboard input.
- Exact refresh trigger cannot be distinguished reliably.
- Raw URLs and private query parameters excluded.
- Initial screen mapping and activation remain pending.
- Pre-consent navigation must not be retrospectively collected.
- Failed event retry integration remains pending.
- SPA route loading duration remains pending.
- Android native refresh integration remains pending.
- Pull-to-refresh integration remains pending.
- Browser termination delivery remains best effort.
- Automatic collection remains disabled.
- Mandatory analytics coverage policy preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:36 - Analytics Stage 3.5.4

- Created eight TypeScript history tracking files.
- Updated both analytics export files.
- Browser history direction resolver implemented.
- NAVIGATION_BACK event producer implemented.
- NAVIGATION_FORWARD event producer implemented.
- Router history index reading implemented.
- PUSH, REPLACE and POP actions distinguished.
- Unknown history direction is not guessed.
- Product UUID navigation context preserved.
- Category UUID navigation context preserved.
- Variant UUID navigation context preserved.
- Image UUID navigation context preserved.
- Central page tracker integrated.
- Legitimate repeated navigation supported.
- Navigation operations serialized.
- Back and forward event counters implemented.
- Unknown direction counter implemented.
- Rejected event counter implemented.
- Account UUID ownership checks preserved.
- Authentication epoch checks preserved.
- Stale operation generation protection implemented.
- SDK readiness required.
- SDK consent safeguards preserved.
- Browser history is not modified.
- Raw URLs and private query parameters excluded.
- Actual router integration remains pending.
- Router history index compatibility requires verification.
- Android native back button integration remains pending.
- Cross-document navigation direction may be unavailable.
- Automatic analytics collection remains disabled.
- Mandatory analytics coverage policy preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:37 - Analytics Stage 3.5.5

- Created eight TypeScript activity tracking files.
- Updated both analytics export files.
- Dedicated activity package introduced.
- Active duration measurement implemented.
- Idle duration measurement implemented.
- Hidden duration measurement implemented.
- Total duration measurement implemented.
- Configurable 30-second idle threshold introduced.
- Monotonic performance clock used.
- Idle threshold crossing duration calculated separately.
- Trusted interaction signals supported.
- Interaction signal throttling implemented.
- Pointer, touch, scroll and keyboard activity signals supported.
- No raw keyboard values collected.
- No input contents collected.
- No pointer coordinates collected.
- No individual activity signals persisted.
- Browser focus and visibility handling implemented.
- Background duration separated from active duration.
- Foreground return alone does not prove active interaction.
- Account UUID and authentication epoch checks preserved.
- SDK readiness required.
- SDK consent safeguards preserved.
- Activity monitor lifecycle cleanup implemented.
- Activity counters reset when SDK becomes unavailable.
- Activity duration is an estimate, not proof of attention.
- Native Android lifecycle integration remains pending.
- Per-screen active duration integration remains pending.
- Per-product and per-image duration integration remains pending.
- Backend active duration persistence remains pending.
- Session activity aggregation remains pending.
- Browser suspension may affect duration accuracy.
- Automatic analytics collection remains disabled.
- Mandatory analytics coverage policy preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:39 - Analytics Stage 3.5.6

- Created nine TypeScript application lifecycle files.
- Updated both analytics export files.
- Dedicated application lifecycle package introduced.
- Foreground and background states implemented.
- Foreground duration clock implemented.
- Background duration clock implemented.
- Foreground and background transition counters implemented.
- Duplicate state transitions suppressed.
- APP_OPENED event producer available.
- APP_BACKGROUNDED event producer implemented.
- APP_RESUMED event producer implemented.
- Browser visibility lifecycle supported.
- Capacitor App native lifecycle adapter implemented.
- Existing Capacitor App dependency reused.
- Native appStateChange listener supported.
- Native initial application state supported.
- Native listener cleanup implemented.
- Native mode avoids duplicate browser lifecycle events.
- Product and category screen context preserved.
- Page duration pause and resume foundation integrated.
- Authenticated account ownership checks preserved.
- SDK readiness required.
- Consent safeguards preserved.
- Other application activity is not collected.
- User-facing Uzbek background label: Fon rejimida.
- User-facing Russian background label: V fonovom rezhime.
- Application open event orchestration remains pending.
- Native and browser activity clock synchronization remains pending.
- Transition-time context capture requires final integration.
- Backend duration persistence remains pending.
- Native process termination delivery is not guaranteed.
- Runtime activation remains disabled.
- Mandatory analytics coverage policy preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:40 - Analytics Stage 3.5.7

- Created eight TypeScript session duration files.
- Updated both analytics export files.
- Session duration state implemented.
- Monotonic session duration clock implemented.
- Active duration classification implemented.
- Idle duration classification implemented.
- Background duration classification implemented.
- Unclassified duration preserved separately.
- Session observation start and finish timestamps supported.
- Session UUID format validation implemented.
- Page transition counting integrated.
- Activity monitor subscription integrated.
- Application lifecycle subscription integrated.
- Page tracker subscription integrated.
- Session duration summary builder implemented.
- Activity percentage calculations implemented.
- Account UUID ownership checks preserved.
- Authentication epoch checks preserved.
- SDK readiness required.
- Consent safeguards preserved.
- Session monitor cleanup implemented.
- Unknown activity is not classified as active.
- Other application activity is not collected.
- Raw input contents are not collected.
- Session duration is currently an in-memory estimate.
- Client observation timestamps are not authoritative server timestamps.
- Actual server session ownership binding remains pending.
- Session rotation synchronization remains pending.
- Idle threshold precision requires final integration.
- Durable session checkpoints remain pending.
- Backend session duration persistence remains pending.
- Session termination delivery remains best effort.
- Automatic collection remains disabled.
- Mandatory analytics coverage policy preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:41 - Analytics Stage 3.5.8

- Created eight TypeScript connectivity tracking files.
- Updated both analytics export files.
- Dedicated network analytics package introduced.
- Existing analytics network monitor reused.
- Online and offline connectivity states implemented.
- Unknown connectivity state supported.
- Online duration measurement implemented.
- Offline duration measurement implemented.
- Disconnection counter implemented.
- Reconnection counter implemented.
- NETWORK_OFFLINE event producer implemented.
- NETWORK_ONLINE event producer implemented.
- Observed offline duration included in reconnection event.
- Duplicate connectivity transitions suppressed.
- Screen context captured at transition time.
- Product, category, variant and image UUID context preserved.
- Connectivity event operations serialized.
- Rejected event counter implemented.
- Account UUID ownership checks preserved.
- Authentication epoch checks preserved.
- Stale operation generation protection implemented.
- SDK readiness required.
- Existing consent safeguards preserved.
- Existing persistent event queue reused through central SDK.
- Existing transport and retry architecture unchanged.
- Connectivity tracker lifecycle cleanup implemented.
- IP addresses and Wi-Fi network names are not collected.
- No additional network probing introduced.
- Browser connectivity does not prove backend reachability.
- Native Android connectivity verification remains pending.
- Offline event acceptance requires SDK and session availability.
- Durable connectivity duration checkpoints remain pending.
- Backend connectivity duration aggregation remains pending.
- Automatic collection remains disabled.
- Mandatory analytics coverage policy preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:42 - Analytics Stage 3.5.9

- Created six TypeScript pull-to-refresh tracking files.
- Updated both analytics export files.
- Existing PULL_TO_REFRESH event registration required.
- Central pull-to-refresh event producer implemented.
- Pull-to-refresh operation tracker implemented.
- Actual refresh callback wrapper implemented.
- Refresh operation identifiers implemented.
- Concurrent analytics operation protection implemented.
- Legitimate repeated refresh operations supported.
- Product UUID context preserved.
- Category UUID context preserved.
- Variant UUID context preserved.
- Image UUID context preserved.
- Screen context captured when refresh begins.
- Refresh duration measurement implemented.
- Started operation counter implemented.
- Successful operation counter implemented.
- Failed operation counter implemented.
- Rejected analytics event counter implemented.
- Original refresh result preserved.
- Original refresh errors preserved.
- Account UUID ownership checks preserved.
- Authentication epoch checks preserved.
- Stale operation generation protection implemented.
- SDK readiness required.
- Consent safeguards preserved.
- No raw gesture coordinates collected.
- No global touch interception introduced.
- No existing refresh behavior modified.
- Actual Android refresh callback integration remains pending.
- Actual Website refresh callback integration remains pending.
- Refresh duration and outcome counters currently remain in memory.
- Backend refresh outcome persistence remains pending.
- Automatic collection remains disabled.
- Mandatory analytics coverage policy preserved.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:44 - Analytics Stage 3.5.10 Part 1

- Central React Router navigation adapter created.
- Four TypeScript files created.
- Both analytics export files updated.
- Both App.tsx files integrated with navigation hook.
- Explicit route allowlist implemented.
- Product UUID route context supported.
- Product slug resolution remains pending.
- Category context integration remains pending.
- Initial navigation tracking integrated.
- PUSH, REPLACE and POP tracking integrated.
- Verified history index direction detection implemented.
- Unknown history direction is not guessed.
- Page lifecycle integration implemented.
- Duplicate location key protection implemented.
- Account ownership protection preserved.
- Authentication epoch protection preserved.
- SDK readiness required.
- Consent safeguards preserved.
- Raw URLs and query parameters are not transmitted.
- Admin and authentication routes excluded.
- Unmapped routes require explicit future integration.
- Rendered screen and redirect accuracy verification pending.
- Remaining lifecycle, refresh and session integration pending.
- Automatic tracking remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 03:45 - Analytics Stage 3.5.10 Part 2

- Central lifecycle coordinator implemented.
- Four TypeScript files created.
- Both analytics export files updated.
- Both App.tsx lifecycle hooks integrated.
- Existing SDK readiness required.
- Existing consent manager authorization required.
- Existing backend session UUID reused.
- No independent client session UUID generated.
- Account UUID and authentication epoch binding implemented.
- Session identity change detection implemented.
- Session rotation triggers monitor reset.
- Activity monitor integrated.
- Browser application lifecycle integrated.
- Android native lifecycle adapter integrated.
- Browser lifecycle fallback implemented.
- Session duration monitor integrated.
- Connectivity tracker integrated.
- Pull-to-refresh tracker lifecycle integrated.
- Serialized lifecycle reconciliation implemented.
- Stale generation protection implemented.
- Logout and consent change cleanup integrated.
- No raw input content collected.
- No existing business functionality intentionally modified.
- Actual pull-to-refresh callback wiring remains pending.
- Document reload attribution remains pending.
- Product slug to UUID binding remains pending.
- Category and modal context binding remains pending.
- Session duration persistence remains pending.
- Native asynchronous cleanup requires runtime verification.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

### Analytics 3.5.10 Part 3 - Catalog context foundation

- Dedicated catalog context package added to Website and Android.
- Product UUID obtained from the resolved catalog product.
- Primary category UUID obtained from the resolved catalog entry.
- Active category UUID obtained from the existing catalog state.
- Route-key scoped context publication added.
- UUID validation excludes synthetic category identifiers.
- Account ownership and authentication epoch guards added.
- Context publication requires SDK READY.
- Component cleanup and stale publisher protection added.
- No additional catalog API requests introduced.
- Central navigation context consumption remains pending.
- Consent requirements remain unchanged.
- Automatic tracking remains disabled.
- Compilation and runtime verification remain pending.
- Production unchanged.

## 2026-12-08 04:00 - Analytics 3.5.10 Part 3 Context Consumption

- Central navigation now consumes resolved catalog context.
- Product detail tracking waits for actual product UUID.
- Product primary category context connected.
- Active catalog category context connected.
- Route-key scoped context consumption implemented.
- Same-entry context change detection implemented.
- Product loading interval excluded from resolved product dwell.
- No additional backend catalog requests introduced.
- Existing account ownership and authentication epoch checks retained.
- Existing consent requirements retained.
- Delayed product resolution history direction remains pending.
- Category transition semantics require verification.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification remain pending.
- Production unchanged.

## 2026-12-08 04:01 - Analytics 3.5.10 Part 4A

- Existing AndroidPullToRefresh component integrated.
- Website mobile refresh integration implemented.
- Android refresh integration implemented.
- Dedicated reload analytics adapter created.
- PULL_TO_REFRESH event submitted before document reload.
- Current screen and product/category UUID context included.
- Account ownership and authentication epoch checked.
- Active backend analytics session required.
- Analytics consent required.
- SDK READY required.
- Duplicate reload protection implemented.
- Analytics wait limited to 300 milliseconds.
- Existing refresh animation and gesture behavior retained.
- Refresh proceeds even if analytics fails.
- No private input contents collected.
- JWT token refresh excluded from page refresh analytics.
- Reload completion is not inferred from reload initiation.
- Durable event delivery before reload is not guaranteed.
- Document reload and page load timing integration pending.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:03 - Analytics 3.5.10 Part 4B

- Authorized document reload integration added.
- Existing navigation timing and refresh tracker reused.
- Temporary session-scoped reload marker implemented.
- Reload marker expires after 120 seconds.
- Previous and current analytics authorization required.
- Account UUID matching required.
- Screen and catalog UUID matching required.
- Reload marker consumed only once.
- Raw URLs and private input values excluded.
- Navigation timing type compatibility corrected.
- Navigation lifecycle cleanup integrated.
- Pull-to-refresh initiation and document reload are distinct events.
- Unmarked F5 and Ctrl+R attribution remains pending.
- Consent continuity and reload marker lifecycle require verification.
- Page load timing race and delivery reliability require verification.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:04 - Analytics 3.5.10 Part 4C

- Browser document reload marker publication integrated.
- F5 and Ctrl+R reload detection foundation connected.
- Browser refresh button detection foundation connected.
- Existing pagehide lifecycle reused.
- BFCache pagehide excluded.
- Consent updatedAt continuity comparison added.
- Account lifecycle changes invalidate reload markers.
- Non-allowed consent states invalidate reload markers.
- Lifecycle stop clears reload markers.
- Existing 120-second expiration retained.
- Navigation time-origin tolerance limited to 1000 milliseconds.
- Reload detection still requires browser RELOAD navigation timing.
- No keyboard contents or raw keystrokes collected.
- No additional backend requests introduced.
- Refresh initiation method is not inferred.
- Browser lifecycle delivery and consent continuity require runtime verification.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:06 - Analytics 3.5.10.5A

- Final navigation compatibility corrections implemented.
- Pending BACK and FORWARD direction retained during product resolution.
- Original navigation action retained during delayed context resolution.
- Same-route category context updates no longer intentionally create page transitions.
- Serialized page context update method added.
- Existing page duration preserved during context enrichment.
- Concurrent refresh capture requests retained.
- Pending refresh capture cleared during tracker shutdown.
- Stale Android native lifecycle cleanup added.
- Existing account ownership and authentication epoch checks retained.
- Existing consent protections retained.
- No private input contents collected.
- No additional API requests introduced.
- Session duration persistence remains pending.
- Reload marker lifecycle and consent revocation require final verification.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:07 - Analytics 3.5.10.5B

- Serialized analytics owner queue cleanup implemented.
- Local queue cleanup waits for earlier offline operations.
- Explicit consent revocation stops collection before cleanup.
- Local owner queue cleanup precedes consent revocation request.
- Server consent response checked against requested values.
- Consent policy version validation strengthened.
- Successful consent revocation returns true.
- Consent mutation result separated from SDK readiness.
- Analytics history deletion uses serialized queue cleanup.
- Authentication identity checked before deletion request.
- Account ownership checked after history deletion.
- Owner authentication epoch restored after history deletion.
- Website and Android implementations updated.
- Cross-tab revocation and storage failure recovery remain pending.
- Reload marker lifecycle verification remains pending.
- Session duration persistence remains pending.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:09 - Analytics 3.5.10.5C.1

- Active session duration persistence implemented.
- PUT /api/analytics/sessions/{sessionId}/duration added.
- Dedicated backend duration request DTO added.
- Existing PostgreSQL active_duration_ms column reused.
- No database migration required for active duration.
- Session ownership enforced through authenticated subject.
- Existing session policy and consent lock reused.
- Negative and missing duration values rejected.
- Duration bounded by server-observed session age.
- PostgreSQL GREATEST prevents duplicate cumulative additions.
- Concurrent and out-of-order snapshots cannot reduce stored duration.
- Website and Android persistence modules added.
- Active duration checkpoint interval set to 30 seconds.
- Concurrent client requests prevented.
- Failed requests retried on subsequent intervals.
- Network recovery triggers another checkpoint.
- Account and authentication epoch checked.
- Consent revocation stops duration persistence.
- In-flight client requests aborted during cleanup.
- Lifecycle coordinator integration completed.
- Checkpoints do not extend server session inactivity timeout.
- Idle, background and unclassified persistence pending.
- Endpoint rate limiting and security configuration verification pending.
- Final checkpoint and durable offline recovery pending.
- Cross-tab consent revocation verification pending.
- Automatic analytics runtime remains disabled.
- Compilation and runtime tests pending.
- Production unchanged.

## 2026-12-08 04:11 - Analytics 3.5.10.5C.2

- Complete session duration checkpoint source implemented.
- Active duration persistence retained.
- Idle duration persistence added.
- Background duration persistence added.
- Unclassified duration persistence added.
- Existing frontend unclassifiedDurationMs mapped to unknownDurationMs.
- PostgreSQL migration file prepared.
- Migration has NOT been executed.
- Three additional non-negative BIGINT columns prepared.
- Existing duration endpoint expanded to four counters.
- All duration values required and validated.
- Java integer overflow protection added.
- Atomic cumulative snapshot update implemented.
- Duplicate snapshots do not increase stored values.
- Regressive and conflicting snapshots rejected.
- Total classified duration bounded by server session age.
- Existing session ownership and consent checks retained.
- Website and Android persistence updated.
- Existing 30-second checkpoint interval retained.
- Idle-only and background-only progress can trigger checkpoints.
- Previous active-only request contract replaced.
- Backend and both clients must be released together.
- Existing session monitor remains the source of duration counters.
- Database migration required before endpoint use.
- Final checkpoint and offline recovery remain pending.
- Same-session monitor restart recovery remains pending.
- Admin report expansion remains pending.
- Rate limiting and security verification remain pending.
- Automatic analytics runtime remains disabled.
- Compilation and runtime tests pending.
- Production unchanged.

## 2026-12-08 04:12 - Analytics 3.5.10.5C.3A

- Session duration lifecycle checkpoints implemented.
- Browser visibilitychange checkpoint added.
- Pagehide checkpoint added.
- Pageshow checkpoint added.
- Existing online recovery checkpoint retained.
- Existing 30-second checkpoint interval retained.
- Pending checkpoint request coalescing implemented.
- Concurrent duration requests remain prohibited.
- Pending checkpoint retried after current request completes.
- Account ownership validation retained.
- Authentication epoch validation retained.
- Consent validation retained.
- Generation protection retained.
- Lifecycle listeners removed during cleanup.
- Pending checkpoint state cleared during cleanup.
- Website and Android WebView integration updated.
- Native Android lifecycle checkpoint integration remains pending.
- Browser shutdown delivery remains best effort.
- Logout final checkpoint integration remains pending.
- Same-session duration counter recovery remains pending.
- Durable offline duration recovery remains pending.
- SQL migration remains unapplied.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:15 - Analytics 3.5.10.5C.3B

- Previous patch stopped before writing files due to whitespace anchor mismatch.
- Whitespace-tolerant source patching used.
- Duration clock restoration implemented.
- Same-session in-memory recovery implemented.
- Active, idle, background and unclassified counters preserved.
- Existing page count preserved during recovery.
- Monitored session UUID explicitly bound to duration monitor.
- Account UUID and authentication epoch validation retained.
- Current analytics session UUID validation enforced.
- Current consent validation enforced.
- Invalid recovery discarded during cleanup.
- Unobserved time between monitor restarts excluded.
- Native Android lifecycle checkpoint subscription added.
- Browser lifecycle checkpoint subscription added.
- Foreground and background transitions trigger checkpoints.
- Repeated lifecycle status notifications ignored.
- Existing pending checkpoint coalescing retained.
- Existing 30-second checkpoint interval retained.
- No additional Android plugins required.
- No new API endpoints required.
- In-memory recovery does not survive process termination.
- Durable offline recovery remains pending.
- Logout final checkpoint remains pending.
- Cross-tab consent revocation verification remains pending.
- Admin report expansion remains pending.
- SQL migration remains unapplied.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:17 - Analytics 3.5.10.5C.3C.1

- Authentication logout architecture reviewed.
- SessionController and SessionTokens reviewed.
- Existing logout revokes the matching refresh token.
- Existing authentication behavior preserved.
- Analytics authentication-session binding migration prepared.
- Nullable auth_session_id UUID column prepared.
- Partial index for open authentication-bound analytics sessions prepared.
- Existing historical sessions remain compatible.
- Existing historical session ownership will not be guessed.
- Authentication session UUID must be obtained from verified JWT claims.
- Client-supplied authentication session identifiers must not be trusted.
- Raw access tokens and refresh secrets must never enter analytics storage.
- Logout must affect only the matching authentication session.
- Other devices and authentication sessions must remain unaffected.
- Backend session creation binding remains pending.
- Backend logout integration remains pending.
- Final duration checkpoint remains pending.
- Durable offline recovery remains pending.
- SQL migration has NOT been executed.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:18 - Analytics 3.5.10.5C.3C.2

- Backend analytics session creation binding implemented.
- Authentication session UUID extracted from authenticated JWT sid.
- Missing authentication session claim rejected.
- Malformed authentication session UUID rejected.
- Canonical UUID representation validated.
- Authentication session UUID required by session service.
- Authentication session UUID passed to repository.
- New analytics sessions store auth_session_id.
- Existing subject ownership validation retained.
- Existing consent validation retained.
- Existing session start rate limiting retained.
- Client request DTO remains unchanged.
- Website and Android request contracts remain unchanged.
- Raw JWT and refresh token secrets are not stored.
- Existing authentication logout remains unchanged.
- Historical unbound sessions remain unchanged.
- Authentication session binding for existing event ingestion pending.
- Authentication session binding for duration and close endpoints pending.
- Concurrent session creation and logout protection pending.
- Authentication logout integration pending.
- Final duration checkpoint pending.
- Durable offline recovery pending.
- SQL migrations remain unapplied.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:20 - Analytics 3.5.10.5C.3C.3

- Previous patch stopped before writing due to anchor mismatch.
- Whitespace-independent regex patching implemented.
- Central authentication session resolver created.
- Authenticated Spring Security JWT context required.
- JWT sid claim validated.
- Canonical UUID representation required.
- Triple UUID session ownership validation implemented.
- Analytics session UUID checked.
- Analytics subject UUID checked.
- Authentication session UUID checked.
- PostgreSQL ownership row locking implemented.
- Central requireActive ownership validation added.
- Central close ownership validation added.
- Event ingestion ownership protection extended.
- Duration persistence ownership protection extended.
- Session touch ownership protection extended.
- Session close ownership protection extended.
- Existing consent validation retained.
- Existing session expiration validation retained.
- Historical unbound sessions rejected by protected operations.
- Ownership mismatch returns HTTP 404.
- Invalid authentication session identity returns HTTP 401.
- Existing client API contracts unchanged.
- Existing authentication logout unchanged.
- No raw access tokens or refresh secrets stored.
- Concurrent authentication revocation protection pending.
- Internal service caller compatibility audit pending.
- Backend logout integration pending.
- Final duration checkpoint pending.
- Durable offline recovery pending.
- SQL migrations remain unapplied.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:20 - Analytics 3.5.10.5C.3C.4

- Concurrent authentication revocation protection source added.
- Existing refresh_tokens table reused.
- Authentication session row locked using FOR UPDATE OF r.
- Refresh token UUID matched against analytics subject owner.
- Revoked authentication sessions rejected.
- Expired authentication sessions rejected.
- Database clock used for expiration validation.
- Verified JWT sid compared against requested authentication session.
- New analytics session creation protected.
- Existing active analytics session operations protected.
- Explicit analytics session close protected.
- Authentication lock acquired before consent and analytics session locks.
- Existing consent validation retained.
- Existing triple UUID ownership validation retained.
- Existing authentication logout implementation unchanged.
- No raw access tokens or refresh secrets stored.
- No additional database tables created.
- No client API changes required.
- Backend logout analytics closure remains pending.
- Transaction lock ordering across all callers requires final audit.
- Concurrent logout behavior requires integration testing.
- Internal service caller compatibility audit pending.
- Final duration checkpoint remains pending.
- Durable offline recovery remains pending.
- SQL migrations remain unapplied.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:21 - Analytics 3.5.10.5C.3C.5

- Previous concurrent authentication revocation guard source completed.
- PostgreSQL authentication revocation trigger migration prepared.
- Existing refresh_tokens table reused.
- Analytics session closure triggered on authentication revocation.
- Authentication session UUID matching enforced.
- Analytics subject owner matching enforced.
- Only open analytics sessions affected.
- Already closed sessions remain unchanged.
- Other authentication sessions remain unaffected.
- Other devices remain unaffected unless explicitly revoked.
- Previously saved duration counters preserved.
- Previously saved analytics events preserved.
- Logout timestamp used for session closure.
- Session timestamp consistency retained.
- Repeated revocation does not repeat session closure.
- Ordinary analytics closure SQL errors isolated.
- SQLSTATE-only warning added for failed analytics closure.
- Raw access tokens and refresh secrets are not logged.
- Existing SessionTokens Java source unchanged.
- Existing SessionController Java source unchanged.
- Existing authentication API contract unchanged.
- Existing authentication cookie behavior unchanged.
- Credential-wide revocation also covered.
- Failed closure reconciliation remains pending.
- Expired and deleted authentication session reconciliation pending.
- Database lock timeout and deadlock behavior requires verification.
- Final client duration checkpoint remains pending.
- Durable offline recovery remains pending.
- SQL migration has NOT been executed.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:22 - Analytics 3.5.10.5C.3C.6

- Analytics session reconciliation migration prepared.
- Failed logout closure recovery function prepared.
- Revoked authentication session reconciliation prepared.
- Expired authentication session reconciliation prepared.
- Missing authentication session reconciliation prepared.
- Authentication session owner matching enforced.
- Only open authentication-bound analytics sessions affected.
- Historical unbound sessions remain unchanged.
- Existing closed sessions remain unchanged.
- Valid authentication sessions remain unaffected.
- Existing duration counters preserved.
- Existing analytics events preserved.
- Revocation and expiration timestamps used where available.
- Missing authentication session closure uses last known activity.
- Missing session logout time is not fabricated.
- Default reconciliation batch size is 500.
- Maximum reconciliation batch size is 5000.
- Batch size validation added.
- PostgreSQL SKIP LOCKED concurrency support prepared.
- Partial reconciliation index prepared.
- Repeated reconciliation is idempotent.
- Public function execution permission revoked.
- Runtime database role permissions require verification.
- Backend scheduled reconciliation integration pending.
- Final client checkpoint pending.
- Durable offline recovery pending.
- SQL migration has NOT been executed.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:23 - Analytics 3.5.10.5C.3C.7

- Dedicated analytics maintenance package created.
- Conditional scheduling configuration created.
- Backend session reconciliation scheduler created.
- Existing PostgreSQL reconciliation function reused.
- Scheduler disabled by default.
- Explicit activation property: app.analytics.reconciliation.enabled=true.
- Default initial delay is 30000 milliseconds.
- Default fixed delay is 60000 milliseconds.
- Maximum 500 sessions processed per scheduled execution.
- Fixed delay prevents overlapping scheduled executions.
- AtomicBoolean protects against concurrent local invocations.
- PostgreSQL SKIP LOCKED protection retained.
- Multi-instance database concurrency protection retained.
- Failed logout closure recovery supported.
- Revoked authentication session recovery supported.
- Expired authentication session recovery supported.
- Missing authentication session recovery supported.
- Existing duration counters preserved.
- Existing analytics history preserved.
- Scheduler exceptions isolated from authentication requests.
- Subsequent scheduled execution can retry failed reconciliation.
- Successful closure count logged without personal identifiers.
- Exception class logged without raw token or user information.
- Existing authentication source unchanged.
- Existing frontend source unchanged.
- Existing Android source unchanged.
- Existing application configuration files unchanged.
- Database function execution permissions require verification.
- Existing global scheduling configuration requires compatibility review.
- Database statement timeout and lock behavior require verification.
- SQL migrations remain unapplied.
- Scheduler has NOT been activated.
- Automatic analytics runtime remains disabled.
- Final client checkpoint remains pending.
- Durable offline recovery remains pending.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:23 - Analytics 3.5.10.5C.3C.8A

- Backend reconciliation scheduler source completed.
- Website logout checkpoint capture module created.
- Android logout checkpoint capture module created.
- Synchronous checkpoint snapshot capture implemented.
- Active duration snapshot supported.
- Idle duration snapshot supported.
- Background duration snapshot supported.
- Unknown duration snapshot supported.
- Current analytics session UUID validation added.
- Current account ownership validation added.
- Authentication epoch validation added.
- Current analytics consent validation added.
- Active analytics session validation added.
- Invalid and negative duration rejection added.
- Safe integer and total duration validation added.
- Empty checkpoint rejection added.
- Immutable checkpoint payload prepared.
- No raw access tokens or refresh secrets included.
- No additional network requests introduced.
- No additional persistent storage introduced.
- Checkpoint capture failures return null.
- Existing logout behavior remains unchanged.
- Existing authentication source remains unchanged.
- Checkpoint transport through logout request remains pending.
- Backend optional logout payload validation remains pending.
- Backend atomic checkpoint persistence remains pending.
- Final checkpoint delivery is not yet implemented.
- Durable offline recovery remains pending.
- SQL migrations remain unapplied.
- Reconciliation scheduler remains disabled.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:24 - Analytics 3.5.10.5C.3C.8B

- Website and Android checkpoint capture modules completed previously.
- Atomic logout checkpoint SQL function prepared.
- Internal Java logout checkpoint service created.
- Active duration persistence supported.
- Idle duration persistence supported.
- Background duration persistence supported.
- Unknown duration persistence supported.
- Authentication session UUID validation added.
- User UUID ownership validation added.
- Analytics subject UUID resolution added.
- Analytics session UUID ownership validation added.
- Revoked authentication sessions rejected.
- Expired authentication sessions rejected.
- Closed analytics sessions rejected.
- Current analytics consent required.
- Consent policy version validation retained.
- Authentication row locked before consent and analytics session rows.
- Negative duration rejection added.
- Null duration rejection added.
- Integer overflow protection added.
- Empty checkpoint rejection added.
- Cumulative duration regression protection added.
- Duplicate duration addition prevented.
- Server elapsed time validation added.
- Atomic four-counter snapshot update prepared.
- Public SQL function execution restricted.
- Existing transaction required by internal Java service.
- No new public endpoint introduced.
- No raw token storage introduced.
- Existing authentication source unchanged.
- Existing logout behavior unchanged.
- Verified refresh-cookie owner resolution integration pending.
- Optional logout payload parsing pending.
- Transaction savepoint and failure isolation pending.
- Client logout request integration pending.
- Session policy compatibility verification pending.
- Runtime database role permissions require verification.
- Durable offline recovery remains pending.
- SQL migrations remain unapplied.
- Reconciliation scheduler remains disabled.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:26 - Analytics 3.5.10.5C.3C.8C

- Backend logout checkpoint adapter created.
- Existing SessionController integration added.
- Existing SessionTokens source remains unchanged.
- Optional analyticsCheckpoint JSON payload supported.
- Existing logout requests without checkpoint remain compatible.
- Existing origin validation retained.
- Existing refresh cookie authentication retained.
- Refresh secret format validation added.
- Refresh secret SHA-256 hashing retained.
- Authentication session owner resolved from database.
- Client-supplied user and authentication UUIDs are not trusted.
- Analytics session UUID validation added.
- Four duration counters validated.
- Negative and invalid duration values rejected.
- Existing atomic checkpoint SQL function reused.
- Existing consent validation retained.
- Separate REQUIRES_NEW transaction added.
- Transaction timeout configured to 2 seconds.
- Database lock timeout configured to 300 milliseconds.
- Database statement timeout configured to 1000 milliseconds.
- Optional request payload limited to 4096 bytes.
- Unknown content-length requests skip optional checkpoint.
- Invalid optional checkpoint payload does not prevent normal logout.
- Checkpoint exceptions isolated from normal logout transaction.
- Existing refresh token revocation retained.
- Existing logout cookie clearing retained.
- Existing HTTP 204 response retained.
- No new public API endpoint introduced.
- No raw token logging introduced.
- No additional persistent token storage introduced.
- Checkpoint and logout use separate transactions.
- Final checkpoint delivery remains best effort.
- Network and database failures may prevent final checkpoint delivery.
- Session inactivity policy compatibility requires verification.
- Request body transport compatibility requires verification.
- Controller constructor test compatibility requires verification.
- Client logout transport integration remains pending.
- Durable offline recovery remains pending.
- SQL migrations remain unapplied.
- Reconciliation scheduler remains disabled.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:26 - Analytics 3.5.10.5C.3C.8D

- Backend logout checkpoint integration completed previously.
- Independent logout analytics bridge created for Website.
- Independent logout analytics bridge created for Android.
- Authentication-to-analytics direct circular import avoided.
- Optional synchronous checkpoint provider implemented.
- Checkpoint provider registered conditionally.
- Analytics runtime remains disabled.
- Logout checkpoint captured before authentication epoch changes.
- Logout checkpoint captured before local session clearing.
- Existing authentication epoch increment retained.
- Existing timer cleanup retained.
- Existing refresh invalidation retained.
- Existing local token cleanup retained.
- Existing session listener notification retained.
- Existing push unregistration retained.
- Existing logout endpoint retained.
- Existing credentials include configuration retained.
- Existing language header retained.
- Existing JSON content type retained.
- Optional analyticsCheckpoint JSON payload connected.
- Empty JSON fallback retained.
- Checkpoint serialization failure isolated.
- Payload size limited to 4096 characters.
- Current checkpoint payload contains ASCII UUID and numeric fields.
- No additional network requests introduced.
- No additional asynchronous waiting introduced before local logout.
- No additional persistent token storage introduced.
- No raw access tokens included in analytics payload.
- Existing backend owner and consent validation retained.
- Final checkpoint delivery remains best effort.
- Offline logout checkpoint delivery is not guaranteed.
- Existing logout network failure behavior retained.
- Durable offline recovery remains pending.
- SQL migrations remain unapplied.
- Reconciliation scheduler remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:28 - Analytics 3.5.10.5C.3C.9A

- Website and Android logout checkpoint transport completed previously.
- Dedicated durable duration storage module created.
- Separate IndexedDB database prepared.
- Existing analytics event database unchanged.
- Active duration storage supported.
- Idle duration storage supported.
- Background duration storage supported.
- Unknown duration storage supported.
- Owner UUID included in composite storage key.
- Authentication session UUID included in composite storage key.
- Analytics session UUID included in composite storage key.
- UUID normalization implemented.
- Safe integer validation implemented.
- Negative duration rejection implemented.
- Total duration overflow protection implemented.
- Future timestamp rejection implemented.
- Expired checkpoint rejection implemented.
- 24 hour checkpoint retention policy prepared.
- Maximum 100 retained checkpoints configured.
- Expired record cleanup implemented.
- Owner-specific deletion implemented.
- Serialized local storage operations implemented.
- IndexedDB read-write transaction protection implemented.
- Cumulative snapshot regression protection implemented.
- Duplicate addition prevention implemented.
- Authorization callback required for reading and writing.
- Authorization rechecked during asynchronous operations.
- Explicit checkpoint field allowlist implemented.
- Storage failure isolation implemented.
- No raw JWT or refresh token storage.
- No chat content or private input content stored.
- No additional network requests introduced.
- No existing source files modified.
- Storage module not yet connected to runtime.
- Authentication session UUID extraction integration pending.
- Consent revocation and history deletion integration pending.
- Offline checkpoint writer integration pending.
- Server session recovery integration pending.
- Cross-tab coordination verification pending.
- Automatic expiry cleanup scheduling pending.
- Browser storage availability and transaction compatibility verification pending.
- SQL migrations remain unapplied.
- Reconciliation scheduler remains disabled.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:29 - Analytics 3.5.10.5C.3C.9B

- Dedicated IndexedDB duration storage completed previously.
- Website analytics account identity extended.
- Android analytics account identity extended.
- JWT sid claim extraction implemented.
- Authentication session UUID validation implemented.
- Authentication session UUID normalization implemented.
- Existing user UUID validation retained.
- Existing ownerKey format retained.
- Existing authentication epoch protection retained.
- Current account comparison extended with authentication session UUID.
- Missing or invalid sid disables analytics account resolution.
- Client JWT decoding is used only for local identity binding.
- Server authentication and ownership validation remain authoritative.
- Durable checkpoint ownership binding module created for Website.
- Durable checkpoint ownership binding module created for Android.
- User UUID binding implemented.
- Authentication session UUID binding implemented.
- Analytics session UUID binding implemented.
- Current authentication epoch binding implemented.
- Current analytics consent required.
- Active analytics session required.
- Current account ownership rechecked.
- Existing logout checkpoint capture reused.
- Immutable durable checkpoint payload prepared.
- Four cumulative duration counters retained.
- Local checkpoint timestamp included.
- No raw JWT or refresh token persisted.
- No additional API requests introduced.
- No IndexedDB schema changes introduced.
- Existing logout transport unchanged.
- Existing authentication service unchanged.
- Durable storage writer integration remains pending.
- Consent revocation and history deletion cleanup remain pending.
- Server session recovery remains pending.
- AnalyticsAccount interface consumer compatibility requires verification.
- Cross-tab lifecycle sid comparison requires verification.
- SQL migrations remain unapplied.
- Reconciliation scheduler remains disabled.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:30 - Analytics 3.5.10.5C.3C.9C

- Durable checkpoint ownership binding completed previously.
- Website durable checkpoint writer created.
- Android durable checkpoint writer created.
- 15 second periodic checkpoint interval configured.
- Online event checkpoint support added.
- Offline event checkpoint support added.
- Pagehide checkpoint support added.
- Pageshow checkpoint support added.
- Visibility change checkpoint support added.
- Application lifecycle checkpoint support added.
- Analytics SDK state subscription added.
- Analytics consent state subscription added.
- Analytics session state subscription added.
- Existing triple UUID ownership binding reused.
- Existing authentication epoch protection retained.
- Current consent required before checkpoint capture.
- Current ownership rechecked during storage operations.
- Concurrent checkpoint execution protection added.
- Pending checkpoint coalescing added.
- Duplicate snapshot write suppression added.
- Generation-based asynchronous operation invalidation added.
- Expired checkpoint cleanup on writer startup added.
- Timer cleanup implemented.
- Browser event listener cleanup implemented.
- Analytics subscription cleanup implemented.
- IndexedDB storage errors isolated.
- No additional API requests introduced.
- No raw JWT or refresh token persisted.
- No private input content collected.
- Existing authentication source unchanged.
- Existing logout transport unchanged.
- Existing source files unchanged.
- Writer runtime activation remains pending.
- Consent revocation and history deletion cleanup remain pending.
- Server session recovery remains pending.
- Cross-tab coordination verification pending.
- Pagehide checkpoint completion is best effort.
- Android background execution is not guaranteed.
- SQL migrations remain unapplied.
- Reconciliation scheduler remains disabled.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:31 - Analytics 3.5.10.5C.3C.9D

- Durable checkpoint writer completed previously.
- Website and Android SDK cleanup integration added.
- Durable checkpoint cleanup on consent revocation added.
- Durable checkpoint cleanup on history deletion added.
- Existing event queue cleanup retained.
- Existing SDK stop-before-cleanup ordering retained.
- Account lifecycle authentication session comparison extended.
- JWT sid comparison added to account lifecycle reconciliation.
- Previous account checkpoint cleanup on logout added.
- Previous account checkpoint cleanup on account switching added.
- Previous account checkpoint cleanup on authentication session replacement added.
- Existing account lifecycle publication retained.
- Active lifecycle account required for durable checkpoint binding.
- User UUID comparison retained.
- Authentication session UUID comparison retained.
- Authentication epoch comparison retained.
- Suspended account lifecycle blocks durable checkpoint authorization.
- Existing storage authorization callbacks retained.
- Existing serialized storage operations retained.
- Ordinary network connectivity events do not directly delete checkpoints.
- Existing authentication source unchanged.
- Existing logout transport unchanged.
- No additional API requests introduced.
- No additional persistent token storage introduced.
- Local cleanup remains best effort.
- IndexedDB deletion failure must be handled in final privacy audit.
- Cross-tab consent revocation and history deletion coordination pending.
- Startup cleanup of records from previous authentication sessions pending.
- Writer runtime activation remains pending.
- Server session recovery remains pending.
- SQL migrations remain unapplied.
- Reconciliation scheduler remains disabled.
- Automatic analytics runtime remains disabled.
- Compilation and runtime verification pending.
- Production unchanged.

## 2026-12-08 04:32 - Analytics 3.5.10.5C.3C.9E

- Existing duration endpoint selected for durable checkpoint recovery.
- No additional public recovery endpoint required.
- Successful duration persistence now updates last_activity_at.
- Existing authentication session ownership validation retained.
- Existing active refresh token validation retained.
- Existing analytics subject ownership validation retained.
- Existing consent validation retained.
- Existing inactivity expiration policy retained.
- Existing cumulative duration validation retained.
- Existing server elapsed time validation retained.
- Existing database transaction boundaries retained.
- Revoked authentication sessions remain ineligible.
- Expired analytics sessions remain ineligible.
- Closed analytics sessions remain ineligible.
- Historical checkpoint recovery must target its original session.
- Historical durations must never be transferred to a new session.
- Historical session event sequence must not be reset and reused.
- Client historical checkpoint replay remains pending.
- Full historical session reactivation is not implemented.
- Writer runtime activation remains pending.
- Cross-tab coordination audit remains pending.
- Compilation and runtime verification pending.
- Database migrations remain unapplied.
- Automatic tracking remains disabled.
- Production unchanged.

## 2026-12-08 04:34 - Analytics 3.5.10.5C.3C.9E.2

- Backend recovery foundation completed previously.
- Website and Android durable storage extended.
- Authentication-session-specific checkpoint listing implemented.
- Current owner authorization required.
- Current authentication session UUID required.
- Stored checkpoint key integrity validated.
- Expired checkpoints excluded.
- Immutable checkpoint list returned.
- Oldest checkpoint replay ordering implemented.
- Atomic compare-and-delete operation implemented.
- Newer checkpoint overwrite protection retained.
- All four cumulative duration counters compared before deletion.
- Website and Android historical checkpoint replay modules created.
- Current analytics session excluded from historical replay.
- Historical checkpoint retains original analytics session UUID.
- No historical session reactivation.
- No duration transfer to another session.
- Existing event sequence counters unchanged.
- Replay interval configured to 30 seconds.
- Maximum replay batch configured to 10 checkpoints.
- Online and pageshow replay triggers prepared.
- Visibility change replay trigger prepared.
- Concurrent replay protection implemented.
- Generation-based invalidation implemented.
- AbortSignal support prepared.
- Temporary failures retain local checkpoints.
- Successful replay permits conditional checkpoint deletion.
- Definitive permanent rejection permits conditional deletion.
- HTTP response classification must be implemented by the API adapter.
- Existing 24-hour retention policy retained.
- Existing 100-record storage limit retained.
- Existing IndexedDB schema unchanged.
- No raw access or refresh tokens stored.
- No new public endpoint introduced.
- API sender adapter remains pending.
- Replay runtime activation remains pending.
- Writer runtime activation remains pending.
- Cross-tab coordination remains pending.
- Compilation and runtime verification pending.
- Database migrations remain unapplied.
- Reconciliation scheduler remains disabled.
- Automatic analytics tracking remains disabled.
- Production unchanged.

## 2026-12-08 04:37 - Analytics 3.5.10.5C.3C.9E.3

- Previous integration attempt stopped before writing files due to whitespace anchor mismatch.
- Current Website and Android lifecycle coordinator sources reviewed.
- Whitespace-tolerant coordinator startup anchor implemented.
- Website durable checkpoint API sender created.
- Android durable checkpoint API sender created.
- Existing duration API selected for historical checkpoint replay.
- Existing authenticated analytics transport retained.
- Original historical analytics session UUID retained.
- Current analytics session excluded from historical replay.
- Current user UUID validation retained.
- Current authentication session UUID validation retained.
- Current authentication epoch validation retained.
- Current analytics consent validation retained.
- Four cumulative duration counters validated.
- Safe integer and total duration overflow validation retained.
- AbortSignal forwarded through existing analytics API.
- Ownership rechecked before and after API request.
- Successful response permits conditional checkpoint deletion.
- Unknown API failures retain local checkpoints.
- Failed historical checkpoint does not immediately block subsequent batch entries.
- Existing 10 checkpoint batch limit retained.
- Existing 30 second replay interval retained.
- Existing 15 second writer interval retained.
- Existing 24 hour retention policy retained.
- Existing 100 record storage limit retained.
- Website lifecycle coordinator updated.
- Android lifecycle coordinator updated.
- Authentication session UUID included in lifecycle key.
- Durable writer starts after core analytics modules.
- Durable replay starts after successful writer startup.
- Generation validation retained before durable replay startup.
- Durable replay stopped before core duration cleanup.
- Durable writer stopped before core duration cleanup.
- Optional durable storage startup failure isolated.
- Existing Android native lifecycle retained.
- Existing authentication source unchanged.
- No new public endpoint introduced.
- No historical session reactivation introduced.
- No historical duration transfer to another session.
- No raw token persistence introduced.
- Global analytics activation remains disabled.
- Permanent HTTP error classification remains pending.
- Historical recovery remains best effort.
- API method signature compatibility requires final verification.
- Cross-tab coordination requires final verification.
- Local deletion failure handling requires final verification.
- Compilation and runtime verification pending.
- Database migrations remain unapplied.
- Reconciliation scheduler remains disabled.
- Production unchanged.

## 2026-12-08 04:38:56 - Analytics 3.5.10.5C.3C.9F

- Updated Website and Android durable duration replay.
- Added explicit AnalyticsApiError classification.
- HTTP 410 checkpoints are treated as expired.
- Ambiguous API failures retain local checkpoints.
- Added rotating replay batch selection.
- Preserved maximum replay batch size of 10.
- Preserved owner, auth session and auth epoch protection.
- Added durable checkpoint cleanup during denied consent initialization.
- Consent revocation and history deletion now report local duration cleanup failures.
- Server consent operations remain attempted when duration cleanup returns false.
- Existing authentication and logout transport unchanged.
- Existing API endpoints unchanged.
- Cross-tab consent coordination remains pending.
- Persistent cleanup retry remains pending.
- Backend expiry response semantics require runtime verification.
- No historical session reactivation.
- No raw token storage.
- No new database migrations executed.
- No scheduler activation.
- No automatic analytics activation.
- Compilation and runtime verification not performed.
- Production unchanged.

## 2026-12-08 04:41:15 - Analytics 3.5.10.5C.3C.9F.1

- Added Website and Android privacy coordinator.
- Added owner-scoped persistent privacy markers.
- Added BroadcastChannel and storage event coordination.
- Added 30-second durable checkpoint cleanup retry.
- Added online, pageshow and visibility cleanup triggers.
- Added privacy marker generation protection.
- Added SDK and consent tracking guards.
- Consent revocation and history deletion create privacy markers.
- Explicit server-confirmed consent enablement is required before marker release.
- Marker release requires successful durable checkpoint cleanup.
- Ambiguous storage failures fail closed.
- Cross-tab messages cannot grant analytics consent.
- Existing authentication and API endpoints unchanged.
- Existing logout transport unchanged.
- Durable cleanup retry covers duration checkpoints.
- Persistent event queue cleanup and account-switch cleanup require further verification.
- Cross-tab concurrency and storage failure recovery require runtime verification.
- No raw token storage.
- No database migrations executed.
- Scheduler not activated.
- Automatic tracking not activated.
- Compilation and runtime verification not performed.
- Production unchanged.

## 2026-12-08 04:43:54 - Analytics 3.6.1

- Universal UI analytics foundation prepared.
- Website and Android UI analytics modules created.
- Initial 44 stable UI element identifiers registered.
- Existing 11 UI event types reused.
- Explicit UI element allowlist implemented.
- Explicit UI event allowlist implemented.
- Existing screen context validation reused.
- Existing product and category context supported.
- Existing variant and image context supported.
- Existing analytics SDK reused.
- Existing account ownership protection retained.
- Existing authentication epoch protection retained.
- Existing consent and privacy guards retained.
- Existing active analytics session validation retained.
- Duration validation implemented.
- Scroll percentage validation implemented.
- Explicit payload construction implemented.
- Arbitrary DOM text collection prohibited.
- Raw input values and keystroke collection prohibited.
- Password, OTP and payment credential collection prohibited.
- Private chat draft collection prohibited.
- UI analytics failures isolated from application actions.
- Initial client element registry requires backend registry alignment.
- Actual UI component coverage remains pending.
- Automatic event listeners not activated.
- Existing runtime activation remains disabled.
- Compilation and runtime verification pending.
- Database migrations not executed.
- Production unchanged.

## 2026-12-08 04:47:15 - Analytics 3.6.2

### Mandatory USER and ADMIN architecture

- Analytics operates as a background application service.
- No dedicated USER analytics pages.
- No dedicated USER analytics dashboards.
- No additional USER analytics menus or modals.
- Existing Website and Android visual design retained.
- Analytics must not interrupt normal shopping operations.
- Detailed analytics reports restricted to authorized ADMIN users.
- Analytics history intended for authorized future reporting, recommendations and marketing.
- Existing consent, transparency and privacy requirements retained.
- No covert collection of private or sensitive information.
- No passwords, OTP codes, payment credentials or private chat drafts collected.
- No raw input values or raw keystrokes collected.

### Implementation

- Website and Android centralized UI action modules created.
- Button interaction tracking prepared.
- Link interaction tracking prepared.
- Icon interaction tracking prepared.
- Menu opening and closing tracking prepared.
- Modal opening and closing tracking prepared.
- Dropdown opening and closing tracking prepared.
- Dropdown lifecycle mapped to existing menu event types.
- Option selection tracking prepared without raw option values.
- Existing UI event registry reused.
- Existing UI element allowlist reused.
- Existing screen and product context reused.
- Duplicate surface opening protection implemented.
- Duplicate surface closing protection implemented.
- Surface state limited to 100 entries.
- Account UUID protection retained.
- Authentication session UUID protection retained.
- Authentication epoch protection retained.
- Analytics session UUID protection retained.
- Consent and privacy protection retained.
- Surface state reset on ownership or consent changes.
- Explicit subscription cleanup available.
- UI analytics failures isolated from application actions.
- No automatic DOM scraping.
- No arbitrary DOM text collection.
- No new public API endpoint.
- No new USER interface.
- Actual component integration remains pending.
- Backend element registry alignment remains pending.
- Lifecycle cleanup integration remains pending.
- Compilation and runtime verification pending.
- Automatic tracking remains disabled.
- Database migrations not executed.
- Production unchanged.

## 2026-12-08 04:48:42 - Analytics 3.6.3

- Shared UI analytics ownership binding created.
- Website and Android scroll tracker created.
- Website and Android visibility tracker created.
- Scroll thresholds: 25, 50, 75 and 100 percent.
- Duplicate scroll threshold protection per observer.
- Passive scroll listener.
- Animation frame measurement throttling.
- Document and element scroll containers supported.
- Non-scrollable containers ignored.
- IntersectionObserver visibility measurement.
- Minimum visible intersection ratio: 50 percent.
- Minimum recorded visibility duration: 1000 milliseconds.
- Maximum duration per event: 86400000 milliseconds.
- Monotonic visibility duration measurement.
- Duplicate ELEMENT_VISIBLE protection per observer.
- Document visibility pause and resume support.
- Pagehide and pageshow lifecycle support.
- Explicit native foreground state adapter prepared.
- Native Android lifecycle adapter integration pending.
- Account UUID protection retained.
- Authentication session UUID protection retained.
- Authentication epoch protection retained.
- Analytics session UUID protection retained.
- Consent and privacy guards retained.
- Observer cleanup on invalid ownership.
- Explicit observer and listener cleanup.
- No arbitrary DOM text collection.
- No raw input values or keystrokes collected.
- No private chat draft collection.
- No eye tracking or gaze inference.
- No new USER page, menu, modal or dashboard.
- Existing USER visual design unchanged.
- Authorized ADMIN-only detailed reporting retained.
- Existing 112 analytics event types reused.
- Actual UI component integration pending.
- Backend element registry alignment pending.
- Programmatic scrolling may affect scroll depth measurements.
- Visibility measures viewport intersection, not attention.
- Runtime and compilation verification pending.
- Automatic tracking remains disabled.
- Database migrations not executed.
- Production unchanged.

## 2026-12-08 04:51:47 - Analytics 3.6.4 and 3.6.5 Foundation

- Website and Android semantic input analytics prepared.
- INPUT_FOCUSED supported.
- INPUT_STARTED supported.
- INPUT_CHANGED supported.
- INPUT_CLEARED supported.
- INPUT_BLURRED supported.
- INPUT_ABANDONED supported.
- INPUT_SUBMITTED supported.
- Explicit non-sensitive input element allowlist.
- Initial allowlist limited to catalog search, filters and sorting.
- Input change events throttled to 1500 milliseconds.
- Duplicate focus and start protection.
- No input values accepted by tracking API.
- No raw text, character counts or keystrokes collected.
- No password, OTP, payment or private chat input tracking.
- Existing account, session, consent and privacy guards retained.
- Ownership change invalidates input handles.
- React input lifecycle adapter created.
- React scroll lifecycle adapter created.
- React visibility lifecycle adapter created.
- React menu, modal and dropdown lifecycle adapter created.
- Shared React ownership binding hook created.
- Central UI analytics exports created.
- Observer cleanup on React lifecycle changes.
- Explicit foreground state required for visibility hook.
- Input abandonment requires explicit semantic action.
- No global input or keyboard listeners.
- No automatic DOM scraping.
- No new USER page, menu, modal or dashboard.
- Existing USER design unchanged.
- Detailed analytics reporting restricted to authorized ADMIN.
- Existing transparency and consent requirements retained.
- Actual component instrumentation remains pending.
- Backend element registry alignment remains pending.
- Native foreground integration remains pending.
- React lifecycle deduplication verification pending.
- Compilation and runtime verification pending.
- Analytics runtime remains disabled.
- Database migrations not executed.
- Production unchanged.

## 2026-12-08 04:53:48 - Analytics 3.6.5 Header Integration

- Website and Android StoreHeader instrumented.
- Shared header analytics React hook created.
- Header logo click instrumentation.
- Header cart click instrumentation.
- Notification button instrumentation.
- Favorites button and navigation instrumentation.
- Profile button and navigation instrumentation.
- Language selector interaction instrumentation.
- Catalog navigation instrumentation.
- Contact navigation instrumentation.
- Mobile side menu open and close instrumentation.
- Desktop profile dropdown instrumentation where available.
- Existing screen route resolver reused.
- Existing UI element allowlist reused.
- Existing analytics SDK and event registry reused.
- Account and analytics session binding verified.
- Surface cleanup protected against account changes.
- ADMIN and guest header tracking excluded.
- Consent and privacy protections retained.
- No raw input, private text or arbitrary URL collection.
- Existing navigation and UI behavior retained.
- No new USER pages or windows.
- Detailed reports remain restricted to authorized ADMIN.
- No new API endpoint or database migration.
- Button and option events may describe the same interaction.
- Backend registry alignment pending.
- Remaining UI components pending.
- Native lifecycle integration pending.
- Compilation and runtime verification pending.
- Analytics runtime remains disabled.
- Production unchanged.

## 2026-12-08 04:54:51 - Analytics Registry Alignment

- Backend element registry extended with explicit UI codes.
- Existing registry definitions preserved.
- Existing duplicate registration protection preserved.
- Header and bottom navigation codes registered.
- Product, catalog, cart and profile element codes registered.
- Advertisement and notification element codes registered.
- Screen-specific registry validation retained.
- Existing backend private input restrictions retained.
- Semantic input tracking restricted to CATALOG_SEARCH_INPUT.
- Input screen allowlist restricted to CATALOG and SEARCH.
- Filters and sorting use selection events rather than input events.
- PAGE_SCROLL added to client UI registry.
- Website and Android element registries aligned.
- Surface tracker cleanup integrated into lifecycle coordinator.
- Account, auth session, consent and privacy protections retained.
- No raw input values or keystrokes collected.
- No new USER interface.
- No new public endpoint.
- No database migration required by this change.
- Remaining component instrumentation pending.
- Native visibility integration pending.
- Compilation and runtime verification pending.
- Analytics runtime remains disabled.
- Production unchanged.

## 2026-12-08 04:56:45 - Page Scroll Integration

- Website and Android document scroll analytics connected.
- Existing StoreHeader lifecycle hook reused.
- PAGE_SCROLL registered element reused.
- Existing scroll tracker reused.
- Scroll thresholds: 25, 50, 75 and 100 percent.
- Duplicate thresholds suppressed per observer.
- Observer recreated when pathname or screen context changes.
- Observer removed on component cleanup.
- Account and analytics session binding retained.
- Consent and privacy protection retained.
- Guest and ADMIN tracking excluded by header eligibility.
- No raw coordinates transmitted.
- No arbitrary DOM text collected.
- No new USER interface.
- Existing design unchanged.
- No new API endpoint.
- No new database migration.
- Nested scroll containers require explicit integration.
- Native foreground handling requires further integration.
- Remaining UI instrumentation pending.
- Runtime and compilation verification pending.
- Analytics runtime remains disabled.
- Production unchanged.

## 2026-12-08 04:57:42 - Analytics 3.7 Product Visit

- Website and Android product visit hook created.
- Existing catalog context hook connected.
- PRODUCT_OPENED instrumentation added.
- PRODUCT_CLOSED instrumentation added.
- PRODUCT_VIEW_DURATION instrumentation added.
- Product and category UUID validation retained.
- Product visit scoped to route and analytics ownership.
- Monotonic foreground duration measurement.
- Native application lifecycle subscription connected.
- Browser document visibility support.
- Pagehide and pageshow support.
- Background duration excluded.
- Minimum duration event threshold: 1000 milliseconds.
- Maximum duration event threshold: 86400000 milliseconds.
- Account and session protection retained.
- Consent and privacy protection retained.
- No raw user input collected.
- Existing product view counters unchanged.
- No new USER interface.
- No new API endpoint.
- No new database migration.
- Product impression and individual image instrumentation pending.
- Product interaction and search instrumentation pending.
- Existing UI integration coverage remains incomplete.
- StrictMode duplicate visit verification pending.
- Product visit context call-site verification pending.
- Abrupt process termination may lose unfinished visit duration.
- Compilation and runtime verification pending.
- Analytics runtime remains disabled.
- Production unchanged.

## 2026-12-08 04:59:15 - Analytics 3.7 Image Visibility

- Website and Android product image analytics connected.
- Product UUID, variant UUID and image UUID context retained.
- PRODUCT_IMAGE_VISIBLE instrumentation added.
- PRODUCT_IMAGE_CHANGED instrumentation added.
- PRODUCT_IMAGE_VIEW_DURATION instrumentation added.
- Individual selected image duration measured.
- Gallery viewport intersection threshold: 50 percent.
- Minimum duration event: 1000 milliseconds.
- Maximum duration event: 86400000 milliseconds.
- Monotonic duration measurement.
- Browser visibility and native foreground checks.
- Background duration excluded.
- Fullscreen viewer excluded from normal gallery measurement.
- Account and analytics session protection retained.
- Consent and privacy protection retained.
- No image URLs or private text transmitted.
- No new USER page, menu or dashboard.
- Existing gallery component retained.
- Gallery wrapper layout verification pending.
- Fullscreen image duration integration pending.
- Zoom and swipe-specific instrumentation pending.
- Product description duration integration pending.
- Product impression instrumentation pending.
- Abrupt process termination may lose unfinished duration.
- Compilation and runtime verification pending.
- Analytics runtime remains disabled.
- Production unchanged.

## 2026-12-08 05:00:43 - Product Description and Fullscreen Analytics

- Website and Android product description analytics connected.
- PRODUCT_DESCRIPTION_VIEWED instrumentation added.
- ELEMENT_VIEW_DURATION for PRODUCT_DESCRIPTION added.
- Description viewport exposure measured.
- Description visibility threshold uses up to 120 visible pixels.
- Minimum duration event threshold: 1000 milliseconds.
- Hidden description sections excluded.
- Background application duration excluded.
- Description measurement disabled while fullscreen viewer is open.
- PRODUCT_IMAGE_OPENED instrumentation added.
- PRODUCT_IMAGE_FULLSCREEN instrumentation added.
- PRODUCT_IMAGE_CLOSED instrumentation added.
- Fullscreen entry image UUID retained.
- Existing gallery and description layout retained.
- Existing account and analytics session protection retained.
- Consent and privacy protection retained.
- No description text transmitted.
- No raw gesture coordinates transmitted.
- No new USER interface.
- No new public API endpoint.
- No new database migration.
- Fullscreen internal image changes pending.
- Fullscreen individual image duration pending.
- Zoom and swipe instrumentation pending.
- Fullscreen close event currently refers to entry image.
- Description intersection accuracy requires runtime verification.
- React StrictMode duplicate event verification pending.
- Compilation and runtime verification pending.
- Analytics runtime remains disabled.
- Production unchanged.


### Stage 3.7 - Gallery interaction analytics
- Fullscreen individual image visibility and duration connected.
- Image loading success required before duration measurement.
- Fullscreen image selection and successful swipe instrumented.
- Zoom in/out events throttled to 350 ms.
- Normal product detail gallery swipe instrumented.
- Automatic carousel rotation is not classified as swipe.
- Background duration excluded from fullscreen measurement.
- Account/session binding and consent checks retained.
- No raw coordinates, pointer paths or private input collected.
- Website and Android design unchanged.
- Product card impressions and remaining catalog actions pending.
- Compilation, runtime validation and activation pending.
- Production unchanged.

### Stage 3.7-3.8 - Product impressions and search input integration
- Existing product card reference reused.
- PRODUCT_IMPRESSION instrumentation connected.
- Minimum 50 percent card visibility.
- Minimum continuous exposure of 1000 milliseconds.
- Foreground and document visibility checks retained.
- Product UUID and analytics ownership validation retained.
- One impression per mounted card and binding.
- Search input focus, change, clear, blur and submit connected.
- Existing input analytics throttling retained.
- No raw input values transmitted to analytics.
- Existing search behavior preserved.
- No new USER interface or HTML wrapper.
- Website and Android integration prepared.
- Search keyword, result correlation and filter analytics pending.
- Search abandonment instrumentation pending.
- Compilation and runtime verification pending.
- Analytics runtime remains disabled.
- Production unchanged.
## Stage 3.8.1 - Search correlation integration

Date: 2026-12-08 11:10:51

Status: SOURCE IMPLEMENTED - VERIFICATION PENDING

- Added useAnalyticsSearchCorrelation to frontend and mobile.
- Integrated correlation headers into SmartCatalogSearch.
- Reuses search UUID for the same query, language and analytics binding.
- Resets correlation when the query is cleared.
- Checks current authenticated analytics binding before attaching headers.
- Uses the existing backend catalog search bridge.
- No raw query text is added to analytics event payloads or analytics queue.
- Query comparison remains in transient component memory.
- Existing search UI, debounce, pagination and abort behavior preserved.
- Analytics runtime remains disabled.
- Backend source and database migrations unchanged.
- Compilation, CORS, authentication and runtime verification pending.
- Search event lifecycle, result count, click position, abandonment,
  filter and sorting analytics remain pending.
- Production unchanged. No deployment or push performed.

## Stage 3.8.1.1 - TypeScript verification

Date: 2026-12-08 11:11:39

- frontend : PASSED
- mobile : PASSED
- No application source changes.
- No dependencies installed.
- No database changes.
- Runtime, CORS and authentication verification remain pending.
- Analytics runtime unchanged.
- Production unchanged.
- No deployment or Git push.
- Mandatory documentation rule: every change, including
  the smallest source change, decision, error, test result
  and pending task, must be recorded in all 15 core
  Markdown documents across backend, frontend and mobile.

## Stage 3.8.2 - Search results architecture inspection

Date: 2026-12-08 11:13:30

Status: INSPECTION COMPLETED - IMPLEMENTATION PENDING

- Stage 3.8.1 TypeScript verification passed
  for frontend and mobile.
- Existing server search bridge reviewed.
- Existing server search service reviewed.
- Server-side search correlation already exists.
- Server-side keyword resolution already exists.
- Server-side product position and snapshot
  persistence already exists.
- Server-side pagination offset calculation exists.
- Server-side duplicate result protection exists.
- Recorded result count is not necessarily the
  total number of available catalog matches.
- Client events must not duplicate authoritative
  server-side result statistics.
- Client search lifecycle integration remains pending.
- Repository and event contract inspection requested.
- Runtime, CORS and authentication tests remain pending.
- No application source changes.
- No database changes.
- Analytics runtime unchanged.
- Production unchanged.
- No deployment or Git push.
- Mandatory documentation rule preserved:
  every change and decision must be recorded
  in all 15 core Markdown documents.

## Stage 3.8.2 - Search result event integration

Date: 2026-12-08 11:16:48

Status: SOURCE IMPLEMENTED - TYPECHECK PASSED

- Website and Android search result events integrated.
- SEARCH_RESULTS and SEARCH_NO_RESULTS connected.
- Existing server search correlation reused.
- First successful page response only.
- Client count represents first response product count,
  not total catalog matches or cumulative server count.
- Server search result repository remains authoritative.
- Pagination does not generate duplicate result events.
- Aborted responses are ignored.
- Search UUID captured from the actual request headers.
- Stale account and session bindings rejected.
- Consent and SDK readiness guards preserved.
- Correlation state cleared when binding becomes invalid.
- No raw search text added to analytics event payloads.
- Existing search UI and pagination preserved.
- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- Runtime and backend event acceptance remain pending.
- Event delivery failure and retry behavior need testing.
- SEARCH_STARTED, SEARCH_SUBMITTED, result clicks,
  clearing, abandonment, repeated search, filters
  and sorting remain pending.
- Backend source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- Production unchanged.
- No deployment or Git push.
- All 15 core Markdown documents updated.

## Stage 3.8.3 - Search lifecycle and result clicks

Date: 2026-12-08 11:17:33

Status: SOURCE IMPLEMENTED - TYPECHECK PASSED

- Stage 3.8.2 frontend and mobile TypeScript passed.
- SEARCH_STARTED integrated.
- SEARCH_SUBMITTED integrated.
- SEARCH_RESULT_CLICKED integrated.
- SEARCH_CLEARED integrated.
- Started and submitted events emitted once per search UUID
  after a successful correlated API response.
- These lifecycle events do not yet measure failed requests
  or the exact time of explicit user submission.
- Result click uses original server response position.
- Pagination offset uses existing page size of 20.
- Category filtering does not recalculate server positions.
- Search result UUID captured from actual request headers.
- Mixed-correlation pagination disables click attribution.
- Invalid consent/account/session bindings rejected.
- Tracking state cleared when binding becomes invalid.
- No raw search text added to analytics event payload.
- Existing product navigation and search UI preserved.
- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- Runtime, backend acceptance, event ordering,
  duplicate handling and queue delivery remain unverified.
- Search retry/reordering consistency remains unverified.
- SEARCH_ABANDONED, SEARCH_REPEATED,
  filter and sorting analytics remain pending.
- Backend source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- Production unchanged.
- No deployment or Git push.
- All 15 core Markdown documents updated.

## Stage 3.8.4 - Search abandonment and repeated searches

Date: 2026-12-08 11:18:09

Status: SOURCE IMPLEMENTED - TYPECHECK PASSED

- Stage 3.8.3 frontend and mobile TypeScript passed.
- SEARCH_ABANDONED integrated.
- SEARCH_REPEATED integrated.
- Abandonment detected when a completed search
  is replaced or the component unmounts without
  a recorded result click.
- Explicit clearing remains a separate event.
- Repeated searches detected within the same
  mounted component and analytics binding.
- Maximum 100 recent normalized search keys.
- Search keys retained in volatile memory only.
- No new persistent search history storage.
- No raw search text in analytics event payload.
- Recent search state cleared on invalid binding.
- Account/session ownership guards preserved.
- Existing search UI unchanged.
- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- Runtime and backend event acceptance pending.
- React StrictMode cleanup behavior requires testing.
- Search abandonment timing requires verification.
- Repeat detection across remounts is not implemented.
- Filter and sorting analytics remain pending.
- Backend source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- Production unchanged.
- No deployment or Git push.
- All 15 core Markdown documents updated.

## Stage 3.8.5 - Catalog filter analytics

Date: 2026-12-08 11:19:05

Status: PARTIAL SOURCE IMPLEMENTATION - TYPECHECK PASSED

- Stage 3.8.4 frontend and mobile TypeScript passed.
- Existing FILTER_APPLIED, FILTER_CLEARED and
  SORT_CHANGED event registry entries confirmed.
- FILTER_CLEARED integrated into the existing
  catalog clear-filter handler on website and Android.
- Event emitted only when an active filter exists.
- Analytics binding and consent guards preserved.
- No raw search text added to analytics payload.
- Existing catalog behavior preserved.
- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- FILTER_APPLIED integration remains pending.
- Actual sorting controls were not confirmed.
- SORT_CHANGED must not be emitted for nonexistent
  controls or internal image sorting.
- Backend acceptance and runtime tests remain pending.
- Backend source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- Production unchanged.
- No deployment or Git push.
- All 15 core Markdown documents updated.

## Stage 3.8.6 - Category and search filter analytics

Date: 2026-12-08 11:19:52

Status: SOURCE IMPLEMENTED - TYPECHECK PASSED

- Stage 3.8.5 frontend and mobile TypeScript passed.
- Shared catalog filter analytics helper introduced.
- FILTER_APPLIED connected to category selection.
- FILTER_APPLIED connected to uncategorized selection.
- FILTER_CLEARED connected to all-category selection.
- Search result category filter application integrated.
- Search result category filter clearing integrated.
- Repeated selection of the same filter ignored.
- Only explicit user filter actions tracked.
- Automatic filter resets do not emit user actions.
- Scroll-driven category changes do not emit filter events.
- Valid category UUID included where available.
- Synthetic category identifiers not transmitted.
- No raw search text transmitted.
- Existing consent and session binding guards preserved.
- Existing category navigation and search behavior preserved.
- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- Backend acceptance of filter payloads remains unverified.
- Runtime verification remains pending.
- SORT_CHANGED registry exists, but actual sorting
  controls have not been confirmed.
- No synthetic sorting events introduced.
- Search lifecycle timing, event delivery, retry,
  abandonment and correlation require runtime tests.
- Backend source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- Production unchanged.
- No deployment or Git push.
- All 15 core Markdown documents updated.

## Stage 3.9.1 - Product and favorites analytics

Date: 2026-12-08 11:21:26

Status: SOURCE IMPLEMENTED - TYPECHECK PASSED

- Stage 3.8.6 frontend and mobile TypeScript passed.
- Shared commerce analytics helper introduced.
- PRODUCT_SHARED connected to successful clipboard copy.
- Failed clipboard operations do not emit success.
- Manual share fallback remains untracked.
- PRODUCT_VARIANT_SELECTED connected to explicit selection.
- Repeated selection of the active variant ignored.
- Invalid variant identifiers ignored.
- Automatic default and OAuth-restored selections excluded.
- FAVORITE_ADDED connected to successful PUT response.
- FAVORITE_REMOVED connected to successful DELETE response.
- Failed favorite requests do not emit success events.
- Favorites instrumentation centralized in FavoritesContext.
- No duplicate FavoriteButton instrumentation introduced.
- Async operations retain their original analytics binding.
- Changed account or session prevents stale event collection.
- Consent and SDK collection guards preserved.
- No private text, clipboard content or credentials collected.
- Existing product and favorites behavior preserved.
- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- Product price and review visibility remain pending.
- Cart state-transition analytics remain pending.
- Runtime and backend acceptance remain unverified.
- Analytics runtime unchanged.
- Backend source unchanged.
- Database unchanged.
- Production unchanged.
- No deployment or Git push.
- All 15 core Markdown documents updated.
- Every future code change, test, error and decision must
  continue to be recorded in all 15 core documents.

## Stage 3.9.2 - Cart drawer analytics

Date: 2026-12-08 11:22:13

Status: SOURCE IMPLEMENTED - TYPECHECK PASSED

- Stage 3.9.1 frontend and mobile TypeScript passed.
- CART_OPENED integrated into CartContext.
- CART_CLOSED integrated into CartContext.
- Events emitted after committed drawer state changes.
- Repeated calls without state changes do not emit events.
- Initial closed state does not emit a close event.
- Original analytics binding captured at action time.
- Invalid or changed account/session binding rejected.
- Analytics failures do not interrupt cart operations.
- No analytics side effects inside React state updaters.
- Existing Android cart reminders preserved.
- Existing cart storage and synchronization preserved.
- No cart contents or checkout draft details transmitted.
- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- Runtime and backend acceptance remain pending.
- Rapid batched drawer transitions require runtime tests.
- CART_ITEM_ADDED remains pending.
- CART_ITEM_REMOVED remains pending.
- CART_QUANTITY_CHANGED remains pending.
- CART_ABANDONED remains pending.
- Product price and review visibility remain pending.
- Automatic catalog synchronization must not be
  counted as explicit customer cart actions.
- Checkout-driven removals must not be counted as
  manual customer removals.
- Backend source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- Production unchanged.
- No deployment or Git push.
- All 15 core Markdown documents updated.
- Every code change, decision, error and test result
  must continue to be documented in all 15 files.

## Stage 3.9.3 - Cart item analytics

Date: 2026-12-08 11:23:02

Status: SOURCE IMPLEMENTED - TYPECHECK PASSED

- Stage 3.9.2 frontend and mobile TypeScript passed.
- CART_ITEM_ADDED integrated.
- CART_ITEM_REMOVED integrated.
- CART_QUANTITY_CHANGED integrated.
- Explicit cart mutation intents captured by variant.
- Events emitted after committed React state changes.
- No analytics side effects inside state updaters.
- Unchanged quantities do not emit events.
- Maximum quantity no-op excluded.
- Missing item removal no-op excluded.
- Decrement to zero classified as item removal.
- Added quantity represents positive quantity delta.
- Removed quantity represents previous item quantity.
- Quantity change represents resulting quantity.
- Quantity semantics require backend report verification.
- Original account/session binding retained.
- Invalid or changed analytics binding rejected.
- Storage synchronization clears pending intents.
- Catalog synchronization clears pending intents.
- Bulk removal and clearCart excluded from manual
  removal statistics pending caller classification.
- Existing cart behavior and limits preserved.
- Existing Android cart reminders preserved.
- No private checkout draft information collected.
- Batched mutations are coalesced by variant.
- Intermediate actions within a single React commit
  may not be individually represented.
- Mixed automatic and manual updates may suppress events.
- Stale no-op intents and concurrent transitions
  require additional runtime verification.
- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- Backend acceptance remains pending.
- React StrictMode and rapid mutation tests pending.
- CART_ABANDONED remains pending.
- Product price and review visibility remain pending.
- Backend source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- Production unchanged.
- No deployment or Git push.
- All 15 core Markdown documents updated.
- Every code change, error, test and decision must
  continue to be documented in all 15 files.

## Stage 3.9.4 - Product price and review analytics FIX V3

Date: 2026-12-08 11:25:52

Status: SOURCE IMPLEMENTED - TYPECHECK PASSED

### Previous stage

- Stage 3.9.3 frontend TypeScript passed.
- Stage 3.9.3 mobile TypeScript passed.
- Cart item added, removed and quantity changed
  source integrations completed.
- Cart batching and runtime verification remain open.

### Previous errors

- First Stage 3.9.4 preflight failed.
- Error: Comments visibility target missing: frontend.
- Comments section was incorrectly searched inside
  CatalogProductDetailPage.tsx.
- Actual comments section is rendered by
  ProductSocialSection.tsx.

- Second Stage 3.9.4 preflight failed.
- Error: Invalid price target count: frontend (3).
- Previous implementation expected one price component.
- Multiple desktop and mobile price components exist.
- Both failures occurred before application writes.

### FIX V3 implementation

- PRODUCT_PRICE_VIEWED source integration added.
- PRODUCT_REVIEW_VIEWED source integration added.
- Shared product visibility hook introduced.
- Website and Android integrations implemented.
- All existing VariantPriceDisplay targets supported.
- No fixed price component count required.
- Main product price supported.
- Mobile purchase panel prices supported.
- Multiple price targets observed simultaneously.
- Shared event deduplication implemented.
- Existing comments header used as visibility target.
- Large comments section height no longer determines
  the visibility threshold.
- Only valid variant prices eligible.
- Visibility threshold: 50 percent.
- Visibility duration target: 1000 milliseconds.
- Hidden documents excluded.
- Fullscreen photo mode excluded.
- ADMIN and unauthenticated users excluded.
- Analytics consent and binding validation preserved.
- Changed account or session rejects stale events.
- Repeated SDK notifications do not restart an
  already valid visibility timer.
- Dynamic DOM target replacement supported.
- IntersectionObserver cleanup implemented.
- MutationObserver cleanup implemented.
- Timer cleanup implemented.
- Analytics binding subscription cleanup implemented.
- Document visibility listener cleanup implemented.
- No raw price values transmitted.
- No review content transmitted.
- No private text or credentials collected.
- Existing comments component unchanged.
- Existing commerce business logic unchanged.

### Verification

- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- Runtime verification: PENDING.
- Backend event acceptance: PENDING.
- Offline queue delivery: PENDING.
- Native Android foreground verification: PENDING.
- React StrictMode verification: PENDING.
- Responsive price wrapper layout: PENDING.
- Continuous visibility across multiple price
  targets requires runtime verification.
- Review event measures comments header exposure,
  not proof that individual reviews were read.
- Queue insertion failure and deduplication retry
  behavior require runtime verification.

### Remaining work

- CART_ABANDONED remains pending.
- Cart abandonment must distinguish temporary
  closing, checkout and successful purchase.
- Previous cart batching limitations remain open.
- Manual product sharing fallback remains open.
- Search lifecycle and sorting verification remain open.
- Stage 3.9 has 11 of 12 planned event types
  integrated at source level after this change.
- Source integration does not represent complete
  runtime or production acceptance.

### Safety and documentation

- Backend source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- Production unchanged.
- No deployment.
- No Git push.
- No dependency installation.
- All 15 core Markdown documents updated.
- Both previous preflight errors documented.
- Every future code change, including the smallest
  modification, error, decision and test result,
  must be recorded in all 15 core documents.
- Existing application functionality must be preserved.

## Stage 3.9.5 - Cart abandonment analytics

Date: 2026-12-08 11:26:42

Status: PROVISIONAL SOURCE IMPLEMENTATION - TYPECHECK PASSED

### Previous stage

- Stage 3.9.4 FIX V3 completed.
- Frontend and mobile TypeScript passed.
- Three price targets confirmed on each platform.
- Both previous preflight errors documented.
- Product price and review visibility integrated.
- Runtime and responsive verification remain pending.

### Implementation

- CART_ABANDONED provisional integration introduced.
- Shared useAnalyticsCartAbandonment hook created.
- Website and Android CartContext integrated.
- Cart closing alone does not emit abandonment.
- Nonempty cart required.
- Valid analytics binding required.
- Original account and session binding retained.
- Provisional abandonment delay: 15 minutes.
- Reopening the cart cancels the pending timer.
- Emptying the cart cancels pending abandonment.
- Cart content changes cancel pending abandonment.
- Observed checkout mode excludes the cart visit.
- Account or analytics session changes cancel tracking.
- Consent and SDK binding guards preserved.
- Hidden documents excluded at timer completion.
- Timer and subscription cleanup implemented.
- No analytics side effects inside state updaters.
- No cart prices, product titles, private checkout
  drafts, addresses or phone numbers transmitted.
- Existing cart functionality preserved.
- Existing Android cart reminders preserved.
- No persistent abandonment storage introduced.

### Limitations

- The 15-minute threshold is provisional and must
  be reviewed before production activation.
- CART_ABANDONED currently represents inferred
  abandonment, not confirmed purchase abandonment.
- Backend order correlation remains mandatory.
- Checkout and successful purchase reconciliation
  remain mandatory.
- Batched checkout transitions require verification.
- Cross-device purchase reconciliation pending.
- Cross-tab duplicate prevention pending.
- Browser termination and native app termination
  can prevent the timer from completing.
- Hidden documents can suppress abandonment events.
- Persistent server-side abandonment detection
  remains pending.
- Queue insertion failure and retry behavior pending.
- Previous cart mutation batching limitations remain.
- Existing manual share fallback remains open.
- FAVORITES_OPENED and category coverage remain open.

### Verification

- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- Runtime verification: PENDING.
- Backend acceptance: PENDING.
- React StrictMode verification: PENDING.
- Consent transition verification: PENDING.
- Android lifecycle verification: PENDING.

### Stage 3.9 status

- All 12 selected event types have initial source
  integrations after this change.
- This is not full functional or runtime acceptance.
- Stage 3.9 must not be marked fully closed.
- Remaining coverage gaps and known limitations
  must be resolved before analytics activation.

### Safety

- Backend source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- Production unchanged.
- No deployment.
- No Git push.
- No dependency installation.
- All 15 core Markdown documents updated.
- Every future code change, error, decision and
  test result must be recorded in all 15 documents.

## Stage 3.10.1 - Checkout and delivery analytics

Date: 2026-12-08 11:28:14

Status: PARTIAL SOURCE IMPLEMENTATION - TYPECHECK PASSED

### Previous stage

- Stage 3.9.5 source integration completed.
- All 12 selected Stage 3.9 events integrated.
- Frontend and mobile TypeScript passed.
- All 15 core documents updated.
- Cart abandonment remains provisional.
- Backend order reconciliation remains pending.
- Runtime verification remains pending.

### Source inspection

- STAGE-3.10.txt report inspected.
- Existing CartDrawer components reused.
- Existing analytics SDK reused.
- Existing checkout business logic preserved.
- Existing payment business logic preserved.

### Implementation

- Shared analyticsCheckout helper introduced.
- Website and Android integrations implemented.
- CHECKOUT_STARTED integrated into both existing
  checkout entry handlers.
- Existing checkout validation remains unchanged.
- Checkout entry after authentication is covered
  when a valid analytics binding is available.
- DELIVERY_METHOD_SELECTED integrated into the
  existing fulfillment selection handler.
- Repeated selection of the current method ignored.
- Only existing PICKUP and DELIVERY choices accepted.
- Automatic draft restoration does not emit
  delivery selection events.
- Existing consent and session binding guards reused.
- Analytics failures do not interrupt checkout.
- No phone numbers collected.
- No Telegram addresses collected.
- No delivery addresses or coordinates collected.
- No checkout notes collected.
- No payment credentials collected.

### Limitations

- Delivery selection currently records the event,
  not the selected method value.
- Method-level breakdown requires an approved
  analytics payload contract.
- Checkout entry through other components must
  be inspected for complete coverage.
- Post-authentication SDK readiness may prevent
  immediate checkout event collection.
- Repeated checkout entry and batching behavior
  require runtime verification.
- Checkout abandonment remains pending.
- Backend event acceptance remains pending.
- Offline queue delivery remains pending.
- Android runtime verification remains pending.

### Remaining Stage 3.10 work

- CHECKOUT_ABANDONED.
- ORDER_CREATED.
- ORDER_CANCELLED.
- ORDER_VIEWED.
- ORDER_COMPLETED.
- PAYMENT_METHOD_SELECTED.
- PAYMENT_STARTED.
- PAYMENT_SUCCEEDED.
- PAYMENT_FAILED.
- PAYMENT_CANCELLED.
- Delivery method value contract.
- Checkout and cart abandonment reconciliation.
- Authoritative backend order and payment events.
- Idempotency and transaction verification.

### Verification

- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- Runtime verification: PENDING.
- Stage 3.10 is not closed.

### Safety

- Backend source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- HamyonAPI integration unchanged.
- Production unchanged.
- No deployment.
- No Git push.
- No dependency installation.
- All 15 core Markdown documents updated.
- Every code change, error, decision and test
  result must be recorded in all 15 documents.

## Stage 3.10.2 - Payment method selection analytics

Date: 2026-12-08 11:28:55

Status: PARTIAL SOURCE IMPLEMENTATION - TYPECHECK PASSED

### Previous stage

- Stage 3.10.1 completed at source level.
- CHECKOUT_STARTED integrated.
- DELIVERY_METHOD_SELECTED integrated.
- Frontend and mobile TypeScript passed.
- All 15 core documents updated.
- Delivery method value remains pending.
- Runtime verification remains pending.

### Implementation

- PAYMENT_METHOD_SELECTED integrated.
- Website and Android payment components updated.
- Shared analyticsPayment helper introduced.
- Existing payment selection handler reused.
- Repeated selection of the current method ignored.
- Automatic initial method selection not tracked.
- Automatic payment method restoration not tracked.
- Existing analytics consent and session guards reused.
- Analytics errors isolated from payment logic.
- Existing payment method selection preserved.
- Existing bank card selection preserved.
- No card numbers collected.
- No bank credentials collected.
- No payment screenshots collected.
- No payment amount transmitted.
- No provider credentials collected.
- No private customer information transmitted.

### Limitations

- Payment method selection event currently records
  the action without the selected method value.
- Payment method breakdown requires payload contract.
- PAYMENT_STARTED remains pending.
- PAYMENT_CANCELLED remains pending.
- PAYMENT_SUCCEEDED and PAYMENT_FAILED must be
  integrated using authoritative backend transitions.
- Provider paid status alone must not be treated
  as confirmed payment success.
- Runtime and backend event acceptance pending.
- Rapid repeated clicks require runtime verification.
- Order and payment correlation remains pending.
- Checkout and cart abandonment reconciliation pending.

### Verification

- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- Stage 3.10 initial event integrations: 3 of 12.
- Runtime verification: PENDING.
- Stage 3.10 is not closed.

### Safety

- Backend source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- HamyonAPI business logic unchanged.
- Payment API requests unchanged.
- Production unchanged.
- No deployment.
- No Git push.
- No dependency installation.
- All 15 core Markdown documents updated.
- Every code change, error, decision and test
  result must be recorded in all 15 documents.

## Stage 3.10.3 - Payment started analytics

Date: 2026-12-08 11:30:00

Status: SOURCE IMPLEMENTED - TYPECHECK PASSED

### Previous stage

- Stage 3.10.2 source integration passed.
- PAYMENT_METHOD_SELECTED integrated.
- Frontend and mobile TypeScript passed.
- All 15 core documents updated.
- Runtime verification remains pending.

### Implementation

- PAYMENT_STARTED integrated for Website and Android.
- Existing analyticsPayment helper extended.
- OrderPaymentPage updated on both platforms.
- HamyonAPI start tracked after existing availability
  and pending-request guards.
- Screenshot payment start tracked after existing
  amount and card validation.
- Automatic screenshot draft restoration is not tracked.
- Cash payment start tracked when valid cash
  confirmation is opened.
- Cash confirmation opening is not payment success.
- Existing payment business logic preserved.
- Existing consent and session binding reused.
- Analytics failures isolated from payment logic.
- No card numbers, amounts, screenshots, credentials,
  provider keys or private customer data transmitted.

### Decisions and limitations

- PAYMENT_STARTED represents a valid initiation action,
  not a successful or settled payment.
- Explicit retries may produce additional start events.
- Unique payment-attempt deduplication remains pending.
- Cash confirmation reopening may produce another event.
- Payment method value remains pending.
- Order/payment identifier correlation remains pending.
- PAYMENT_CANCELLED remains pending.
- PAYMENT_SUCCEEDED and PAYMENT_FAILED require
  authoritative backend state transitions.
- Closing a payment screen is not proof of cancellation.
- Checkout/cart abandonment reconciliation pending.
- Runtime and backend acceptance remain pending.

### Verification

- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- Source files updated: 4.
- Documentation files updated: 15.
- Stage 3.10 initial event integrations: 4 of 12.
- Stage 3.10 is not closed.

### Safety

- Backend source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- HamyonAPI business logic unchanged.
- Payment API requests unchanged.
- Payment validation unchanged.
- Production unchanged.
- No deployment.
- No Git push.
- No dependency installation.
- All 15 core Markdown documents updated.
- Every code change, decision, error and test
  result must be documented.

## Stage 3.10.4 - Order viewed analytics

Date: 2026-12-08 11:30:46

Status: SOURCE IMPLEMENTED - TYPECHECK PASSED

### Previous stage

- Stage 3.10.3 source integration completed.
- PAYMENT_STARTED integrated.
- HamyonAPI, screenshot and cash initiation covered.
- Frontend and mobile TypeScript passed.
- All 15 core documents updated.
- Payment attempt deduplication remains pending.
- Runtime verification remains pending.

### Implementation

- ORDER_VIEWED integrated.
- Shared useAnalyticsOrderViewed hook created.
- Website and Android OrderDetailPage integrated.
- Successfully loaded order required.
- Route order ID must match loaded order ID.
- Loading, not-found and error states excluded.
- Authenticated customer required.
- ADMIN excluded.
- Existing analytics consent and session guards reused.
- Hidden documents excluded.
- Visibility changes observed.
- Analytics binding readiness changes observed.
- Duplicate events suppressed for the current
  order and analytics binding.
- WebSocket and polling updates do not independently
  create additional events for the same binding.
- Navigating to another order resets local tracking.
- Subscription and visibility listener cleanup added.
- Existing order detail business logic preserved.
- Existing cancellation and rating logic preserved.
- No order number, order contents, addresses,
  phone numbers or cancellation reasons transmitted.
- Order ID used only for in-memory deduplication.
- No additional persistent storage introduced.

### Decisions and limitations

- ORDER_VIEWED represents a loaded order detail
  in a visible document.
- Exact order-specific reporting requires an
  approved order identifier payload contract.
- Actual viewport and Android native foreground
  verification remain pending.
- React StrictMode deduplication remains pending.
- Account switching and stale order response
  scenarios require runtime verification.
- Queue insertion failure and retry remain pending.
- Backend event acceptance remains pending.
- Payment method and delivery method values pending.
- Checkout and cart abandonment reconciliation pending.
- ORDER_CREATED, ORDER_CANCELLED and ORDER_COMPLETED
  require authoritative backend integration.
- PAYMENT_SUCCEEDED and PAYMENT_FAILED require
  authoritative backend integration.
- PAYMENT_CANCELLED must not be inferred from
  ordinary payment page navigation.

### Verification

- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- Source files updated: 4.
- Documentation files updated: 15.
- Stage 3.10 initial event integrations: 5 of 12.
- Runtime verification: PENDING.
- Stage 3.10 is not closed.

### Safety

- Backend source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- HamyonAPI unchanged.
- Order API requests unchanged.
- Payment business logic unchanged.
- Production unchanged.
- No deployment.
- No Git push.
- No dependency installation.
- All 15 core Markdown documents updated.
- Every code change, decision, error and test
  result must be documented.

## Stage 3.10.5 - Checkout abandonment analytics

Date: 2026-12-08 11:31:44

Status: PROVISIONAL SOURCE IMPLEMENTATION - TYPECHECK PASSED

### Previous stage

- Stage 3.10.4 source integration completed.
- ORDER_VIEWED integrated.
- Frontend TypeScript passed.
- Mobile TypeScript passed.
- All 15 core documents updated.
- Order identifier payload remains pending.
- Runtime verification remains pending.

### Source inspection

- Existing STAGE-3.10.txt report reused.
- CartDrawer checkout entry handlers inspected.
- Existing handleCloseDrawer inspected.
- Existing order creation success branch inspected.
- HTTP 201 new order and HTTP 200 idempotent replay
  success handling preserved.
- Existing order request idempotency preserved.

### Implementation

- CHECKOUT_ABANDONED provisional integration added.
- Shared useAnalyticsCheckoutAbandonment hook created.
- Website and Android CartDrawer integrated.
- Existing explicit drawer close handler reused.
- Checkout must have been active.
- Nonempty cart required.
- Authenticated non-admin customer required.
- Existing analytics binding required.
- Closing checkout does not immediately emit abandonment.
- Provisional delay: 15 minutes.
- Reopening checkout cancels pending abandonment.
- Starting order submission cancels pending abandonment.
- Successful order creation cancels abandonment.
- Successful idempotent order replay cancels abandonment.
- Empty cart cancels abandonment.
- Account or session changes cancel stale tracking.
- Hidden document excluded at timer completion.
- Timer cleanup implemented.
- Analytics binding subscription cleanup implemented.
- Existing checkout form unchanged.
- Existing order request unchanged.
- Existing payment business logic unchanged.
- No checkout draft data collected.
- No phone numbers collected.
- No Telegram addresses collected.
- No delivery addresses or coordinates collected.
- No order request payload transmitted to analytics.

### Decisions and limitations

- Fifteen-minute threshold is provisional.
- Explicit drawer closing is covered.
- Other checkout exit paths require coverage inspection.
- Checkout back-button behavior requires verification.
- Browser and Android app termination can prevent
  the timer from completing.
- Hidden document can suppress the event.
- Delayed SDK readiness can prevent tracking.
- Failed order submission recovery requires verification.
- Cart and checkout abandonment overlap requires testing.
- Cross-tab and cross-device reconciliation pending.
- Backend authoritative order correlation pending.
- Persistent server-side abandonment detection pending.
- React StrictMode verification pending.
- Offline queue delivery and retry verification pending.
- Checkout abandonment must not be considered confirmed
  solely from this client-side heuristic.
- Payment and delivery method values remain pending.
- Order identifier payload remains pending.

### Verification

- Frontend TypeScript: PASSED.
- Mobile TypeScript: PASSED.
- Source files updated: 4.
- Documentation files updated: 15.
- Stage 3.10 initial event integrations: 6 of 12.
- Runtime verification: PENDING.
- Backend event acceptance: PENDING.
- Stage 3.10 is not closed.

### Remaining Stage 3.10 events

- ORDER_CREATED.
- ORDER_CANCELLED.
- ORDER_COMPLETED.
- PAYMENT_SUCCEEDED.
- PAYMENT_FAILED.
- PAYMENT_CANCELLED.

### Safety

- Backend source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- HamyonAPI unchanged.
- Order API unchanged.
- Payment API unchanged.
- Production unchanged.
- No deployment.
- No Git push.
- No dependency installation.
- All 15 core Markdown documents updated.
- Every code change, decision, error and test
  result must be recorded in all 15 documents.


## Stage 3.10.6 - Server analytics architecture review

Status: ARCHITECTURE REVIEWED - IMPLEMENTATION PENDING

- Existing analytics events are associated with analytics sessions.
- Order cancellation and completion may occur without an active customer session.
- Never create artificial customer sessions.
- Never attribute an administrator action to an unrelated customer session.
- Proposed architecture: independent server-side business events.
- Server events must respect analytics consent and deletion.
- Business event identifiers must provide idempotency.
- Reviewer test orders must be excluded.
- Failed or rolled-back business transactions must not generate successful events.
- Analytics failures must not interrupt orders or payments.
- Existing client analytics must remain compatible.
- ORDER_CREATED, ORDER_CANCELLED and ORDER_COMPLETED remain pending.
- Database migration and report integration remain pending.
- No application source changes.
- No database changes.
- No analytics runtime activation.
- No production deployment or Git push.



## Stage 3.10.6.1 - Server analytics database foundation

Date: 2026-12-08 11:33:34

Status: MIGRATION PREPARED - NOT APPLIED

### Previous stage

- Stage 3.10.6 architecture reviewed.
- All 15 core documents updated.
- Existing analytics events require client sessions.
- Independent server event storage selected.

### Source inspection

- Existing manual analytics migrations inspected.
- Existing analytics event registry inspected.
- Existing analytics subject relationship inspected.
- OrderOperationsService inspected.
- OrderStatus inspected.
- Backend Maven pom.xml confirmed.

### Implementation

- Added manual migration:
  20270128_analytics_server_events.sql.
- Independent analytics_server_events table proposed.
- No client session required.
- Subject ownership required.
- Event type foreign key required.
- Subject deletion cascades to server events.
- Business entity UUID supports correlation.
- Unique business event constraint added.
- Subject, event type and timestamp indexes added.
- SQL transaction boundaries included.
- No raw payment or order payload stored.
- No addresses, phone numbers, card numbers,
  cancellation reasons or credentials stored.

### Order event mapping

- New committed order: ORDER_CREATED.
- CANCELLED: ORDER_CANCELLED.
- PICKED_UP: ORDER_COMPLETED.
- DELIVERED: ORDER_COMPLETED.
- No COMPLETED order status exists.
- Existing order status enum remains unchanged.

### Decisions and limitations

- Independent storage selected instead of artificial
  customer analytics sessions.
- Initial allowlist limited to order and payment events.
- Other server-only events require future extension.
- Unique entity and event type assumes one occurrence
  per business entity and event type.
- Payment retry semantics require further verification.
- Repeated failures on the same payment entity may
  require an attempt-specific identifier.
- Consent enforcement must be implemented in backend.
- Consent locking and concurrent revocation require tests.
- Existing revokeAndDelete behavior must be extended
  to delete independent server events.
- Account deletion and retention integration pending.
- Reviewer test account exclusion pending.
- Authoritative after-commit integration pending.
- Reliable retry and reconciliation pending.
- Admin report integration pending.
- SQL execution and PostgreSQL verification pending.
- No historical backfill authorized.
- No event marked implemented by migration alone.

### Verification

- Existing migration path verified.
- Required foundation identifiers verified.
- New migration file prepared.
- SQL runtime validation: PENDING.
- Database migration application: PENDING.
- Stage 3.10 event integrations remain 6 of 12.
- Stage 3.10 is not closed.

### Safety

- Existing migration files unchanged.
- Java application source unchanged.
- Frontend source unchanged.
- Mobile source unchanged.
- Database unchanged.
- Analytics runtime unchanged.
- HamyonAPI unchanged.
- Production unchanged.
- No deployment.
- No Git push.
- All 15 core Markdown documents updated.


## Stage 3.10.6.2 - Server event repository

Date: 2026-12-08 11:35:07
Status: SOURCE IMPLEMENTED - COMPILE PENDING

- AnalyticsServerEventRepository created.
- JdbcTemplate and constructor injection reused.
- Six order/payment event types supported.
- Mandatory transaction propagation.
- Disabled event types excluded.
- Business event deduplication implemented.
- Subject-scoped deletion prepared.
- Previous attempt stopped before writing source:
  Maven not found in PATH.
- Repeated compilation skipped by user request.
- Consent and business integration pending.
- Database migration not applied.
- Analytics runtime unchanged.
- Production unchanged.
- No deployment or Git push.

### Updated development policy

- Accelerate implementation.
- Combine related implementation stages.
- Avoid unnecessary backups and repeated tests.
- Perform essential verification at major milestones.
- Continue updating all 15 core documents.
- Preserve existing business functionality.
- Never report unverified functionality as tested.


## Stage 3.10.6.3 - Server event service and privacy

Date: 2026-12-08 11:35:41
Status: SOURCE IMPLEMENTED - VERIFICATION DEFERRED

- AnalyticsServerEventService created.
- Existing subject ownership relationship reused.
- No artificial analytics sessions created.
- Analytics consent required.
- Current consent policy required.
- Consent row locked during event insertion.
- Events older than the latest consent update excluded.
- Future event timestamps excluded.
- Reviewer test flag supported.
- Independent REQUIRES_NEW transaction introduced.
- Existing repository deduplication reused.
- Privacy history deletion extended to server events.
- Deletion remains compatible with unapplied migration.
- Server event collection disabled by default:
  app.analytics.server-events.enabled=false.
- No business service integration yet.
- Reviewer flag must originate from trusted backend data.
- Business entity ownership must be verified by callers.
- After-commit integration and exception isolation pending.
- Conservative consent timestamp rule may omit valid events.
- Compile and integration tests deferred to major milestone.
- No unnecessary backups or repeated tests.
- Database, payment logic and production unchanged.
- Migration not applied.
- Stage 3.10 event coverage remains 6 of 12.
- All 15 core documents updated.


## Stage 3.10.6.4 - Backend order analytics

Date: 2026-12-08 11:36:27
Status: SOURCE IMPLEMENTED - VERIFICATION DEFERRED

- AnalyticsOrderEvents component created.
- OrderService integrated with ORDER_CREATED.
- Idempotent order replay excluded.
- OrderOperationsService central recordStatus integrated.
- CANCELLED mapped to ORDER_CANCELLED.
- PICKED_UP and DELIVERED mapped to ORDER_COMPLETED.
- Unchanged status excluded.
- Customer ownership used instead of administrator identity.
- Reviewer test orders excluded.
- Actual business transaction required.
- Analytics callback executes after successful commit.
- Rolled-back transactions do not emit events.
- Independent analytics transaction reused.
- Analytics exceptions isolated from committed orders.
- Existing consent and policy checks reused.
- Database event deduplication reused.
- No cancellation reasons or private order contents collected.
- Existing order status and payment logic preserved.
- Existing service constructors preserved using field injection.
- Field injection is a temporary integration decision.
- After-commit callbacks are not durable across process crashes.
- Reliable retry and reconciliation remain pending.
- Other order mutation paths require final coverage verification.
- Account deletion and retention verification pending.
- Server analytics remains disabled by default.
- Compilation and runtime verification deferred.
- Migration not applied.
- No unnecessary backup or repeated test.
- Stage 3.10 initial event integrations: 9 of 12.
- PAYMENT_SUCCEEDED, PAYMENT_FAILED and PAYMENT_CANCELLED pending.
- Admin report integration pending.
- Database and production unchanged.
- No deployment or Git push.
- All 15 core documents updated.


## Stage 3.10.6.5.1 - Backend payment analytics

Date: 2026-12-08 11:41:32
Status: SOURCE IMPLEMENTED - VERIFICATION DEFERRED

### Previous execution error

- Previous script stopped with Maven not found.
- Maven executable was unavailable in terminal PATH.
- Failure occurred before any source or documentation writes.
- Previous execution did not modify Java files.
- Previous execution did not modify the database.
- Mandatory Maven preflight removed.
- Compilation deferred to final backend verification.
- No unnecessary backups or repeated tests performed.

### Created source file

- backend/src/main/java/uz/osonmarket/analytics/consent/AnalyticsPaymentEvents.java
- Derived from existing AnalyticsOrderEvents adapter.
- Dedicated payment business event adapter.
- Spring Component registration.
- Existing AnalyticsServerEventService reused.
- Existing app.analytics.server-events.enabled configuration reused.
- Default configuration remains false.
- Only PAYMENT_SUCCEEDED, PAYMENT_FAILED and PAYMENT_CANCELLED accepted.
- Other business event types rejected.
- Null user UUID rejected.
- Null payment UUID rejected.
- Null event type rejected.
- Null event timestamp rejected.
- Reviewer test events excluded.
- Actual active transaction required.
- Transaction synchronization required.
- TransactionSynchronization.afterCommit callback used.
- Rolled-back transactions do not emit payment analytics.
- Independent REQUIRES_NEW analytics transaction reused.
- Runtime analytics exceptions caught and isolated.
- Logs contain exception class only.
- Payment business transaction is not rolled back by analytics callback failures.

### Updated AdminPaymentReviewService.java

- Added AnalyticsPaymentEvents import.
- Added server EventType import.
- Added Autowired import.
- Added analyticsPaymentEvents dependency.
- Existing constructor preserved.
- Field injection used as temporary integration decision.
- Integrated existing transition method.
- Existing OrderChangedEvent publication preserved.
- Existing payment status history preserved.
- Existing entity flush preserved.
- Existing customer owner UUID reused.
- Administrator UUID is not used as analytics subject.
- Null customer owner excluded.
- Unchanged payment status excluded.
- APPROVED mapped to PAYMENT_SUCCEEDED.
- REJECTED mapped to PAYMENT_FAILED.
- Other status transitions ignored.
- Existing order query excludes reviewer test orders.
- Existing payment UUID used as analytics entity identifier.
- Existing transition timestamp reused.
- Idempotent approval replay does not create another event.
- Idempotent rejection replay does not create another event.
- Manual cash payment approval included.
- Manual bank payment approval included.
- Partial successful payment capture included.
- Full successful payment capture included.
- Existing approval, rejection and verification logic preserved.

### Updated HamyonV2SettlementService.java

- Added AnalyticsPaymentEvents import.
- Added server EventType import.
- Added Autowired import.
- Added analyticsPaymentEvents dependency.
- Existing constructor preserved.
- Integrated successful settle method return path.
- Existing verified customer UUID reused.
- Persisted Payment UUID used as analytics entity identifier.
- Existing settlement timestamp reused.
- Existing reviewer test order flag reused.
- Existing financial capture transaction preserved.
- Existing payment receipt generation preserved.
- Existing order payment balance logic preserved.
- Existing partial and full payment logic preserved.
- Existing provider verification and settlement guards preserved.
- Existing CONFIRMED state update preserved.
- Analytics registration occurs on successful settlement path.
- Actual analytics persistence occurs after transaction commit.
- Provider PAID alone does not count as payment success.
- UNKNOWN does not count as payment failure.
- REVIEW does not count as payment failure.
- EXPIRED does not count as payment failure.
- SETTLEMENT_RETRY does not count as payment failure.
- Failed or rolled-back settlement does not emit success.

### Privacy and deduplication

- Existing analytics consent checks reused.
- Existing policy version validation reused.
- Existing consent timestamp guard reused.
- Existing analytics subject lookup reused.
- Existing PostgreSQL unique business event constraint reused.
- Payment amount not collected.
- Bank card number not collected.
- Bank reference not collected.
- Payment proof image not collected.
- Rejection reason not collected.
- Verification note not collected.
- Provider credentials not collected.
- No new public analytics endpoint.
- No frontend or mobile business logic changes.

### Limitations and remaining work

- Compilation has not been performed.
- Runtime behavior has not been verified.
- After-commit callbacks are not durable across process crashes.
- Reliable retry and reconciliation remain pending.
- PAYMENT_SUCCEEDED initial integration completed.
- PAYMENT_FAILED initial integration completed.
- PAYMENT_CANCELLED adapter supports the type but has no business integration yet.
- Cash cancellation SQL integration pending.
- Hamyon V2 cancellation integration pending.
- Legacy Hamyon cancellation and settlement coverage pending.
- PAYMENT_CANCELLED SERVER_ONLY validator restriction pending.
- Client registry consistency verification pending.
- Account deletion and retention verification pending.
- Admin commerce and subject report integration pending.
- Final backend compilation pending.
- Database migration not applied.
- Server analytics remains disabled by default.
- No deployment or Git push.
- Production unchanged.
- Stage 3.10 initial event integrations: 11 of 12.
- This count does not represent verified runtime coverage.

### Next stage

- Stage 3.10.6.5.2: authoritative payment cancellation integration.
- Stage 3.10.6.6: admin analytics report integration.
- Stage 3.10.6.7: consolidated verification.
- All 15 core documentation files updated.


## Stage 3.10.6.5.2 - Cash payment cancellation analytics

Date: 2026-12-08 11:42:21
Status: INITIAL SOURCE INTEGRATION - VERIFICATION DEFERRED

### Previous stage confirmation

- Stage 3.10.6.5.1 PowerShell execution succeeded.
- AnalyticsPaymentEvents adapter created.
- AdminPaymentReviewService updated.
- HamyonV2SettlementService updated.
- All 15 documentation files updated.
- Maven PATH error documented.
- Backend compilation remains deferred.

### OrderOperationsService.java

- Added AnalyticsPaymentEvents import.
- Added analyticsPaymentEvents dependency.
- Existing constructor preserved.
- Temporary field injection approach reused.
- Updated recordStatus cancellation call.
- cancelPendingCash now receives CustomerOrder.
- Existing actor UUID and timestamp preserved.
- Added collectAnalytics boolean parameter.
- Account deletion cancellation explicitly excluded.
- Existing payments table existence check preserved.
- Existing CASH payment method filter preserved.
- Existing SUBMITTED and UNDER_REVIEW filters preserved.
- Existing payment CANCELLED transition preserved.
- Existing payment status history insertion preserved.
- Existing actor role resolution preserved.
- Existing ORDER_CANCELLED reason code preserved.
- Existing transaction boundary preserved.
- Added recorded CTE returning payment_id.
- Final SELECT returns only recorded cancellation UUIDs.
- Native query now uses getResultList instead of executeUpdate.
- No second independent cancellation query.
- One analytics registration per returned payment UUID.
- Actual customer UUID used instead of administrator UUID.
- Null customer excluded.
- Reviewer test orders excluded.
- Non-UUID result values ignored.
- PAYMENT_CANCELLED registered through existing afterCommit adapter.
- Analytics persistence occurs after successful transaction commit.
- Rolled-back cancellation must not emit analytics.
- Existing consent and deduplication protection reused.
- Account deletion ORDER_CANCELLED analytics also excluded.

### AnalyticsEventValidator.java

- Added PAYMENT_CANCELLED to SERVER_ONLY event set.
- Client-submitted PAYMENT_CANCELLED now rejected.
- Existing SERVER_ONLY_EVENT validation error reused.
- Existing client validation logic preserved.
- No new public endpoint.
- No frontend or mobile changes in this substage.
- Client registry synchronization remains pending.

### Privacy

- Payment UUID used as business entity identifier.
- No amount, card data, bank reference or payment proof collected.
- No cancellation reason sent to analytics.
- Account deletion reason used only as internal exclusion condition.
- Existing analytics consent policy remains mandatory.
- Server analytics configuration remains disabled by default.

### Limitations

- Native PostgreSQL data-modifying CTE result handling requires runtime verification.
- Hibernate UUID result mapping requires verification.
- Existing cash cancellation transaction must be tested before activation.
- Account deletion reason comparison depends on existing literal.
- Explicit account deletion context would be more robust than reason matching.
- Hamyon V2 WAIT_TIMEOUT cancellation integration pending.
- Hamyon V2 CANCEL_RECONCILED integration pending.
- Direct Hamyon V2 cancellation paths pending.
- Legacy Hamyon cancellation coverage pending.
- Legacy and V2 attempt deduplication requires verification.
- After-commit crash recovery remains pending.
- Admin report integration pending.
- Backend compilation deferred.
- No runtime tests performed.
- No database migration applied.
- No backup created.
- No deployment or Git push.
- Production unchanged.

### Progress

- Stage 3.10 has initial source hooks for all 12 selected event types.
- PAYMENT_CANCELLED currently covers cash cancellation only.
- Full payment cancellation coverage is NOT complete.
- 12/12 event types does not mean 100 percent runtime coverage.
- Next: complete authoritative Hamyon cancellation coverage.
- Then integrate server events into admin analytics reports.
- Then perform consolidated backend and runtime verification.
- All 15 core documentation files updated.


## Stage 3.10.6.5.3 - Hamyon V2 scheduler cancellation analytics

Date: 2026-12-08 11:43:14
Status: SOURCE IMPLEMENTED - VERIFICATION DEFERRED

### Previous stage confirmation

- Stage 3.10.6.5.2 terminal execution succeeded.
- Cash PAYMENT_CANCELLED source integration completed.
- Client PAYMENT_CANCELLED restricted to server-only.
- Account deletion order and cash analytics excluded.
- Two Java files updated.
- All 15 core documentation files updated.
- Initial event type coverage reached 12/12.
- Full runtime and business path coverage remains pending.

### Modified source

- backend/src/main/java/uz/osonmarket/payment/HamyonV2Scheduler.java
- Added java.time.Instant import.
- Added java.util.List import.
- Added Autowired import.
- Added AnalyticsPaymentEvents import.
- Added server EventType import.
- Added analyticsPaymentEvents dependency.
- Existing scheduler constructor preserved.
- Existing temporary field injection approach reused.
- Added CancelledAttempt private record.
- Record contains attempt UUID, customer UUID, reviewer flag and timestamp.
- Added trackCancelledAttempts helper.
- Existing AnalyticsPaymentEvents afterCommit adapter reused.

### WAIT_TIMEOUT integration

- Modified cancelExpiredWaitingPayments method.
- Existing 300-second waiting timeout preserved.
- Existing PostgreSQL advisory lock preserved.
- Existing WAITING state requirement preserved.
- Existing provider payment ID absence requirement preserved.
- Existing provider paid timestamp absence requirement preserved.
- Existing complete callback absence requirement preserved.
- Existing reconciliation false requirement preserved.
- Existing payment and capture absence guards preserved.
- Existing WAIT_TIMEOUT failure code preserved.
- Existing CANCELLED state update preserved.
- Existing hamyon_v2_events history insertion preserved.
- Added recorded CTE with RETURNING payment_id.
- Changed jdbc.update to jdbc.query.
- Returned cancelled attempt identifiers and order ownership.
- Returned reviewer test order flag.
- Registered PAYMENT_CANCELLED after commit.
- Existing scheduler log retained with returned list size.

### CANCEL_RECONCILED integration

- Modified reconcileCancelled method.
- Existing advisory lock preserved.
- Existing CANCELLED state requirement preserved.
- Existing provider cancel status requirement preserved.
- Existing provider payment ID requirement preserved.
- Existing provider paid timestamp absence requirement preserved.
- Existing complete callback requirement preserved.
- Existing expiry comparison preserved.
- Existing reconciliation-required condition preserved.
- Existing payment and transaction absence guards preserved.
- Existing reconciliation flag clearing preserved.
- Existing failure code clearing preserved.
- Existing CANCEL_RECONCILED history event preserved.
- Added recorded CTE with RETURNING payment_id.
- Changed jdbc.update to jdbc.query.
- Returned reconciled attempt identifiers and order ownership.
- Registered PAYMENT_CANCELLED after commit.

### Analytics semantics and privacy

- Hamyon attempt UUID used for cancellation event identity.
- No synthetic client session created.
- Actual order customer UUID used.
- Reviewer test flag passed to existing analytics adapter.
- Existing consent policy and timestamp checks reused.
- Existing server business event deduplication reused.
- Provider PAID is not cancellation.
- EXPIRED alone is not cancellation.
- UNKNOWN is not cancellation.
- REVIEW is not cancellation.
- Unresolved reconciliation is not cancellation.
- No payment amount, bank details or credentials collected.
- Existing scheduler frequency unchanged.
- Existing queue advancement calls unchanged.

### Limitations and verification requirements

- SQL joins assume existing hamyon_v2_payments.order_id.
- SQL joins assume existing orders.reviewer_test_order.
- Both schema assumptions require verification before runtime.
- Data-modifying CTE result mapping requires PostgreSQL verification.
- Missing joined order may suppress analytics and reduce logged count.
- Cancellation timestamp represents final processing time.
- Direct customer cancellation paths remain pending.
- Database queue-function cancellation paths remain pending.
- Legacy Hamyon cancellation coverage remains pending.
- Cross-path attempt identity consistency requires verification.
- After-commit crash recovery remains pending.
- Admin commerce and subject reports remain pending.
- Compilation deferred.
- Runtime tests not performed.
- No database migration applied.
- No backup created.
- No production deployment.
- No Git push.
- Server analytics remains disabled by default.
- All 15 core documentation files updated.

## Analytics Stage 3.10.6.5.4 - 2026-12-08 11:44:57

### Implementation

- Created backend/src/main/java/uz/osonmarket/analytics/consent/AnalyticsHamyonEvents.java.
- Added afterCommit(UUID attemptId, EventType type).
- Added private record(UUID attemptId, EventType type, Instant occurredAt).
- Feature flag app.analytics.server-events.enabled defaults to false.
- Adapter accepts PAYMENT_CANCELLED and PAYMENT_FAILED only.
- Registers transaction synchronization only inside an active synchronized transaction.
- Analytics owner lookup runs after business transaction commit.
- Analytics failures are isolated from the committed payment operation.
- Owner resolved from hamyon_v2_payments.user_id.
- Joined orders using hamyon_v2_payments.order_id.
- Requires attempt owner and order owner to match.
- Excludes reviewer_test_order.
- Excludes unresolved reconciliation.
- Excludes provider-paid and confirmed attempts.
- PAYMENT_CANCELLED requires LEFT or CANCELLED state.
- PAYMENT_FAILED requires FAILED state.
- Uses Hamyon attempt UUID as analytics business entity ID.
- Existing AnalyticsServerEventService performs consent checks and deduplication.
- No payment amount, card number, provider reference or payment proof collected.

### Modified files and exact integration points

1. payment/HamyonV2CustomerService.java
   - Added AnalyticsHamyonEvents field and imports.
   - leave() registers PAYMENT_CANCELLED after repository.advanceQueue().
   - Existing ownership, advisory lock and changed-row checks preserved.
   - CUSTOMER_LEFT counts as cancellation of a payment attempt, not a refund.
   - Read-only cancel() remains unchanged.

2. payment/hamyon/repository/HamyonPaymentRepository.java
   - Added AnalyticsHamyonEvents field and imports.
   - failBeforeDispatch() registers PAYMENT_FAILED after advanceQueue().
   - Existing REQUEST_NOT_DISPATCHED event preserved.
   - Existing MANDATORY transaction propagation preserved.
   - Failed update does not register analytics.

3. payment/HamyonV2StatusService.java
   - Added AnalyticsHamyonEvents field and imports.
   - apply() registers cancellation after reconcileCancelled(target.id()).
   - After-commit state check excludes unresolved cancellations.
   - Existing scheduler reconciliation path remains in place.
   - Duplicate cancellation events use the same attempt UUID.
   - UNKNOWN, REVIEW and EXPIRED are not automatically classified as failures.

### Decisions and limitations

- Legacy HamyonPaymentStatusService.cancel() remains unchanged because provider cancellation contract is unavailable.
- No changes to provider HTTP requests, queue ordering, amounts, settlement or financial ledger.
- No historical analytics backfill.
- Database-function-driven queue transitions still require coverage verification.
- After-commit callbacks are not durable across process crashes.
- State changes between commit and analytics lookup can suppress an event.
- Runtime, concurrency, privacy and reconciliation verification pending.
- Backend compilation deferred; Maven PATH issue remains documented.
- No backup, repeated compilation or unnecessary tests performed.
- All 12 Stage 3.10 event types have initial source integration.
- Full coverage and runtime correctness are not yet certified.
- Server analytics remains disabled.
- Database migration not applied.
- Production unchanged.
- No deployment or Git push.

### Next steps

- Stage 3.10.6.6: integrate server business events into ADMIN analytics reports.
- Verify database-function-driven payment transitions before activation.
- Stage 3.10.6.7: consolidated compilation and essential verification.
- Keep all 15 project documentation files synchronized.

## Analytics Stage 3.10.6.6.1 - 2026-12-08 11:46:43

Status: SOURCE IMPLEMENTED - VERIFICATION DEFERRED

### Previous execution error

- Previous Stage 3.10.6.6.1 script failed.
- Error: Anchor mismatch (0).
- Exact multiline source anchor did not match.
- Source formatting differences were not tolerated.
- Previous execution stopped before source writes.
- No Java or documentation files were modified.
- Replaced exact multiline matching with whitespace-tolerant regex.
- Replace-RegexOnce requires exactly one matching anchor.
- Replacement uses string index and length.
- All source anchors validated before writing.

### Previous stage confirmation

- Stage 3.10.6.5.4 completed source integration.
- AnalyticsHamyonEvents created.
- CUSTOMER_LEFT integrated.
- REQUEST_NOT_DISPATCHED integrated.
- Verified cancellation integrated.
- All 12 Stage 3.10 event types have initial source hooks.
- Full business-path and runtime coverage remains pending.

### Modified source

- backend/src/main/java/uz/osonmarket/analytics/repository/AnalyticsAdminCommerceRepository.java
- Modified stages(AnalyticsCommerceReportRequest request).
- Existing filtered(request) method preserved.
- Existing products(request) method preserved.
- Existing Query record preserved.
- Existing JDBC constructor preserved.
- Existing UTC timestamp helpers preserved.
- Added commerce_events CTE before counts CTE.
- Existing client events selected from filtered CTE.
- Six authoritative event types excluded from client source:
  ORDER_CREATED, ORDER_CANCELLED, ORDER_COMPLETED,
  PAYMENT_SUCCEEDED, PAYMENT_FAILED, PAYMENT_CANCELLED.
- These six types now use analytics_server_events.
- Added PostgreSQL to_regclass table existence check.
- Missing server table does not cause a missing-table query.
- Added UNION ALL for server event records.
- Server records use NULL::uuid AS session_id.
- No synthetic client sessions created.
- Server event date range uses occurred_at.
- Inclusive from and exclusive to boundaries preserved.
- Existing utc(request.from()) conversion reused.
- Existing utc(request.to()) conversion reused.
- Optional subjectId filter applied.
- SQL arguments appended in placeholder order.
- counts CTE now reads commerce_events.
- Existing event_type grouping preserved.
- Existing COUNT(*) preserved.
- Existing COUNT(DISTINCT subject_id) preserved.
- Existing COUNT(DISTINCT session_id) preserved.
- NULL session identifiers excluded from distinct session counts.
- Existing event registry LEFT JOIN preserved.
- Existing response DTO preserved.
- Existing controller and service contracts preserved.
- Existing admin authorization and audit paths unchanged.

### Filter semantics

- Server events included only without productId filter.
- Server events included only without channel filter.
- Subject filter supported.
- Date filter supported.
- No guessed product attribution.
- No guessed WEB or ANDROID attribution.
- No guessed session attribution.
- Product reports remain based on client interactions.
- Channel-filtered reports exclude unattributed server events.
- Product-filtered reports exclude unattributed server events.
- Server event session count remains zero.
- Unique subject count remains available.
- Commerce overview consumes merged stage counts.

### Privacy and business semantics

- No additional personal data collected.
- No payment amount or bank information collected.
- No raw order or payment payload collected.
- No new public endpoint.
- Payment event counts are not revenue totals.
- Partial successful payment captures can count separately.
- Payment cancellation is not a refund.
- Existing server consent and deduplication remain unchanged.

### Decisions and limitations

- UNION ALL used after excluding authoritative client event types.
- Historical client records for six business types excluded.
- No historical backfill performed.
- Before server migration these six counts may be zero.
- Zero counts before activation do not prove absence of business activity.
- Existing server records may be reported with collection disabled.
- Product and channel attribution require verified relationships.
- Subject summary and profile integration pending.
- Global overview and timeline integration pending.
- Database-function-driven payment coverage pending.
- Client registry consistency verification pending.
- After-commit crash recovery pending.
- Backend compilation deferred.
- SQL runtime verification pending.
- Maven PATH issue remains documented.
- No unnecessary backups or repeated tests.
- No database migration applied.
- Server event collection remains disabled.
- Production unchanged.
- No deployment or Git push.

### Next steps

- Stage 3.10.6.6.2: subject summary and profile integration.
- Stage 3.10.6.6.3: global overview and timeline integration.
- Stage 3.10.6.7: consolidated essential verification.
- Continue detailed updates to all 15 documentation files.

## Analytics Stage 3.10.6.6.2 - 2026-12-08 11:47:29

Status: SOURCE IMPLEMENTED - VERIFICATION DEFERRED

### Previous stage confirmation

- Stage 3.10.6.6.1 terminal execution succeeded.
- Commerce server event integration completed.
- Previous anchor mismatch corrected.
- All 15 core documentation files updated.
- No database migration applied.
- Server collection remains disabled.

### Modified source file

- backend/src/main/java/uz/osonmarket/analytics/repository/AnalyticsAdminSubjectRepository.java
- Added private String subjectEventSource().
- Existing JdbcTemplate dependency reused.
- Existing constructor preserved.
- Existing exists() method preserved.
- Existing findSubjectId() method preserved.
- Existing subject ownership resolution preserved.
- Client event source joins analytics_events and analytics_sessions.
- Client subject UUID obtained from analytics_sessions.
- Client occurred_at preserved.
- Client product_id preserved.
- Client image_id preserved.
- Client category_id preserved.
- Six authoritative business event types excluded from client source.
- ORDER_CREATED excluded.
- ORDER_CANCELLED excluded.
- ORDER_COMPLETED excluded.
- PAYMENT_SUCCEEDED excluded.
- PAYMENT_FAILED excluded.
- PAYMENT_CANCELLED excluded.
- Added PostgreSQL to_regclass table existence check.
- Missing server event table falls back to filtered client source.
- Existing server table included using UNION ALL.
- Server event_type preserved.
- Server subject_id preserved.
- Server occurred_at preserved.
- Server product_id represented by NULL::uuid.
- Server image_id represented by NULL::uuid.
- Server category_id represented by NULL::uuid.
- No synthetic session created.
- No guessed catalog attribution.

### findSubjects() integration

- Replaced existing lateral event-count source.
- Existing selected subject pagination preserved.
- Existing subject ordering preserved.
- Existing analytics consent fields preserved.
- Existing personalization consent fields preserved.
- Existing total_sessions calculation preserved.
- Existing last_activity_at calculation preserved.
- Existing lifetime total_events now includes server events.
- Subject filter uses merged source subject_id.
- Existing size plus one pagination behavior preserved.
- Existing response DTO preserved.
- Existing JDBC parameter count unchanged.

### profile() integration

- Updated eventCounts query.
- Existing analytics_event_types registry preserved.
- Existing LEFT JOIN and zero-count behavior preserved.
- Existing event_type grouping preserved.
- Existing subject UUID filter preserved.
- Existing inclusive from timestamp preserved.
- Existing exclusive to timestamp preserved.
- Existing UTC conversion preserved.
- Event counts now include authoritative server records.
- Existing LinkedHashMap retained.
- Existing event registry ordering preserved.
- Profile total_events mapping now sums eventCounts values.
- Uses mapToLong(Long::longValue).sum().
- Subject list total_events mapping remains unchanged.
- Existing session_stats CTE preserved.
- Existing lifetime CTE preserved.
- Existing event_stats CTE preserved.
- Existing product, image and category metrics preserved.
- Existing WEB, APP and IOS session metrics preserved.
- Existing profile DTO preserved.
- No additional endpoint created.
- Existing ADMIN authorization and audit logic unchanged.

### Privacy and semantics

- Existing analytics subject identifiers reused.
- No customer bank data collected.
- No payment amount collected.
- No payment proof collected.
- No new private information exposed.
- No synthetic platform attribution.
- No synthetic session attribution.
- Payment success count is not revenue.
- Payment cancellation count is not refund count.
- Partial payment captures may count separately.
- Session activity timestamp remains session-based.
- Server events do not modify session duration.

### Decisions and limitations

- Historical client records for six authoritative types excluded.
- No historical backfill performed.
- Profile total_events now depends on registered event type counts.
- Registry and stored event consistency requires final verification.
- Existing event_stats CTE remains for other metrics.
- Query performance requires verification with realistic data volume.
- Missing server migration results in zero authoritative event counts.
- Zero counts before activation do not prove no business activity.
- Database-function-driven payment coverage remains pending.
- After-commit crash recovery remains pending.
- Global overview integration pending.
- Timeline integration pending.
- Backend compilation deferred.
- SQL execution not verified.
- No unnecessary backups.
- No repeated tests.
- No database migration applied.
- Server analytics remains disabled.
- No deployment.
- No Git push.
- Production unchanged.

### Next steps

- Stage 3.10.6.6.3: global overview and timeline integration.
- Stage 3.10.6.7: consolidated compilation and essential verification.
- Continue detailed documentation in all 15 core MD files.

## Analytics Stage 3.10.6.6.3 - 2026-12-08 11:49:06

Status: SOURCE IMPLEMENTED - VERIFICATION DEFERRED

### Previous stage confirmation

- Stage 3.10.6.6.2 terminal execution succeeded.
- Subject list analytics integration completed.
- Subject profile analytics integration completed.
- Client and authoritative server event counts merged.
- All 15 core documentation files updated.
- No database migration applied.
- Production unchanged.
- Server analytics collection remains disabled.

### Created source

- analytics/repository/AnalyticsAdminEventSource.java
- Package-private final utility class.
- Private constructor prevents instantiation.
- Added static String sql(JdbcTemplate jdbc).
- Existing JdbcTemplate reused.
- Client source joins analytics_events with analytics_sessions.
- Client event UUID preserved.
- Client session UUID preserved.
- Client sequence number preserved.
- Client event type preserved.
- Client occurred_at and received_at preserved.
- Client screen and element codes preserved.
- Client product, category, variant and image IDs preserved.
- Client search correlation preserved.
- Client result count and position preserved.
- Client duration, image position and zoom preserved.
- Client scroll percentage and quantity preserved.
- Client product snapshot ID preserved.
- Client subject, channel and language preserved.

### Authoritative event handling

- ORDER_CREATED excluded from client source.
- ORDER_CANCELLED excluded from client source.
- ORDER_COMPLETED excluded from client source.
- PAYMENT_SUCCEEDED excluded from client source.
- PAYMENT_FAILED excluded from client source.
- PAYMENT_CANCELLED excluded from client source.
- PostgreSQL to_regclass checks server table existence.
- Missing server table uses filtered client source.
- Existing server table merged through UNION ALL.
- Server event UUID preserved.
- Server event type preserved.
- Server subject UUID preserved.
- Server occurred_at preserved.
- Server received_at preserved.
- Server session UUID is NULL.
- Server sequence number is NULL.
- Server channel is NULL.
- Server language is NULL.
- Server catalog metadata is NULL.
- Server search metadata is NULL.
- Server duration and interaction metadata are NULL.
- No artificial session created.
- No artificial platform attribution.
- No guessed product attribution.
- Business entity UUID is not exposed in timeline.

### Global overview repository

- Modified AnalyticsAdminOverviewRepository.java.
- Modified overview(Instant from, Instant to).
- Modified eventCounts(Instant from, Instant to).
- Both queries use AnalyticsAdminEventSource.sql(jdbc).
- Existing client-only event joins replaced.
- COUNT(DISTINCT e.subject_id) replaces session-based subject reference.
- Active subject count includes server event subjects.
- Total event count includes authoritative server records.
- Completed order count uses server events.
- Successful payment count uses server events.
- Existing page view statistics preserved.
- Existing page refresh statistics preserved.
- Existing product view statistics preserved.
- Existing image duration statistics preserved.
- Existing favorite and cart statistics preserved.
- Existing checkout statistics preserved.
- Existing advertisement statistics preserved.
- Existing chat statistics preserved.
- Existing registered subject statistics preserved.
- Existing consent statistics preserved.
- Existing session statistics preserved.
- Existing WEB, APP and IOS session counts preserved.
- Existing search_stats CTE preserved.
- Existing response DTO preserved.
- Existing date range parameters preserved.
- Existing inclusive from and exclusive to boundaries preserved.
- Existing event registry LEFT JOIN preserved.
- Existing unique subject calculation preserved.
- Existing zero-count event behavior preserved.

### Timeline repository

- Modified AnalyticsAdminTimelineRepository.java.
- Modified find(UUID subjectId, AnalyticsTimelineRequest request).
- Existing event and session source replaced with merged source.
- Existing event registry join preserved.
- Existing search snapshot LEFT JOIN preserved.
- Existing product snapshot LEFT JOIN preserved.
- Subject ownership filter now uses e.subject_id.
- Channel projection now uses e.channel.
- Language projection now uses e.language.
- Channel filter now uses e.channel.
- Existing event type filter preserved.
- Existing event category filter preserved.
- Existing session filter preserved.
- Existing product filter preserved.
- Existing image filter preserved.
- Existing search filter preserved.
- Server events excluded naturally by client-specific filters.
- Existing date range preserved.
- Existing keyset cursor preserved.
- Existing occurred_at and event_id descending order preserved.
- Existing size plus one pagination preserved.
- Existing hasMore and nextCursor service behavior preserved.
- Existing product snapshot mapping preserved.
- Server events have no product snapshot.
- Sequence number mapped with getObject(Long.class).

### Timeline DTO

- Modified AnalyticsTimelineEventResponse.java.
- Changed primitive long sequenceNo to nullable Long.
- Client sequence values remain unchanged.
- Server sequence values represented as null.
- Existing DTO field names preserved.
- Existing eventId and sessionId fields preserved.
- Existing channel and language fields preserved.
- No new public endpoint.
- Future ADMIN UI must support nullable sessionId.
- Future ADMIN UI must support nullable sequenceNo.
- Future ADMIN UI must support nullable channel and language.
- Server events must not be displayed as WEB or Android events.

### Security and privacy

- Existing ADMIN access services unchanged.
- Existing subject access checks unchanged.
- Existing period validators unchanged.
- Existing timeline validator unchanged.
- Existing audit actions unchanged.
- Existing no-store response cache policy unchanged.
- No payment amounts or bank details exposed.
- No private chat content exposed.
- No raw order payload exposed.
- No new personal data collected.

### Decisions and limitations

- Shared SQL source selected for overview and timeline consistency.
- Commerce and subject repositories retain their existing merged queries.
- Server events without session attribution use null metadata.
- Historical client records for six authoritative types excluded.
- No historical backfill performed.
- Missing server migration may produce zero business event counts.
- Active subject now means a subject with any included event.
- Payment success count is not revenue.
- Payment cancellation is not refund.
- Timeline server business entity drill-down not implemented.
- Dedicated SERVER timeline filter not implemented.
- Existing channel filter remains WEB, APP or IOS.
- Nullable DTO compatibility requires consolidated compilation.
- SQL UNION column type compatibility requires runtime verification.
- SQL query performance requires verification.
- Database-function-driven payment coverage remains pending.
- After-commit crash recovery remains pending.
- Backend compilation deferred.
- Maven PATH issue remains documented.
- No unnecessary backups or repeated tests.
- No database migration applied.
- Server event collection remains disabled.
- No production deployment.
- No Git push.

### Next steps

- Stage 3.10.6.7 consolidated essential verification.
- Locate available Maven executable or Maven Wrapper.
- Verify Java compilation.
- Verify nullable timeline DTO compatibility.
- Verify server event SQL column compatibility.
- Verify payment scheduler changes.
- Verify authoritative payment state transitions.
- Verify consent revocation and analytics deletion.
- Keep analytics disabled until explicit activation approval.
- Continue detailed updates to all 15 core documentation files.

## Analytics Stage 3.10.6.7.1 - 2026-12-08

Status: BACKEND COMPILATION PASSED

### Compilation evidence

- Maven executable located successfully.
- Maven path:
  C:\Program Files\JetBrains\IntelliJ IDEA 2026.1.2\plugins\maven\lib\maven3\bin\mvn.cmd
- Previous Maven PATH blocker resolved using bundled Maven.
- Command: mvn.cmd -DskipTests compile.
- Project: uz.osonmarket:oson-market-backend.
- Project version: 1.0.0.
- Maven resources plugin: 3.3.1.
- Maven compiler plugin: 3.14.1.
- Java release: 17.
- Compiled 499 Java source files.
- Compilation output: target/classes.
- BUILD SUCCESS.
- Compilation duration: 11.446 seconds.
- Finished: 2026-12-08T11:49:49+03:00.
- No compilation errors reported.
- All Stage 3.10 Java source integrations compile successfully.
- Nullable timeline sequence DTO compiles successfully.
- Server analytics repositories compile successfully.
- Order and payment analytics adapters compile successfully.
- Admin commerce, subject, overview and timeline repositories compile successfully.

### Verification boundaries

- Java compilation does not verify SQL execution.
- Java compilation does not verify financial transaction behavior.
- Runtime analytics event delivery remains unverified.
- Consent revocation runtime behavior remains unverified.
- Database-driven payment transitions require coverage review.
- After-commit durability remains an open limitation.
- Automated tests skipped intentionally.
- No unnecessary backup created.
- No Java source changes during compilation.
- Build output generated under target/classes.
- Database unchanged.
- Production unchanged.
- No deployment.
- No Git push.
- Server analytics remains disabled.

## Analytics Stage 3.10.6.7.2 - Audit preparation

- Created local source inspection report:
  .local-reports/analytics/STAGE-3.10-FINAL-AUDIT.txt
- Report includes current server analytics repositories.
- Report includes consent services and transaction adapters.
- Report includes admin analytics report repositories.
- Report includes Hamyon scheduler and status transitions.
- Report includes payment settlement and review services.
- Report includes order status operations.
- Report includes analytics SQL migrations.
- Report includes relevant Hamyon V2 queue SQL.
- No database connection opened.
- No migration executed.
- No application started.
- No additional compilation performed.
- Audit conclusions remain pending report review.
- Local audit report must not be included in production deployment.
- All 15 core documentation files updated.

### Next steps

- Review final SQL compatibility.
- Review consent locking and revocation.
- Review payment ownership and state transitions.
- Review analytics isolation from financial operations.
- Review duplicate event prevention.
- Resolve critical findings before activation.
- Finalize Stage 3.10 documentation.
- Continue remaining analytics modules.

## Analytics Stage 3.10.6.7.3 - 2026-12-08 11:52:33

Status: SOURCE IMPLEMENTED - RUNTIME VERIFICATION PENDING

### Audit findings

- Previous backend compilation succeeded for 499 Java files.
- Final audit identified scheduler ownership validation gap.
- Analytics-specific scheduler SQL was executed even when analytics was disabled.
- Automatic reservation expiry analytics remains incomplete.
- After-commit event durability remains incomplete.
- Payment entity identity consistency remains incomplete.
- PostgreSQL runtime verification remains pending.

### Modified source

- backend/src/main/java/uz/osonmarket/payment/HamyonV2Scheduler.java
- Added Spring Value import.
- Added serverAnalyticsEnabled field.
- Reused app.analytics.server-events.enabled property.
- Default remains false.
- Existing scheduler constructor preserved.
- Existing scheduled tick interval preserved.
- Existing configuration.enabled() guard preserved.
- Existing transaction template preserved.

### cancelExpiredWaitingPayments()

- Added disabled-analytics execution branch.
- Reconstructed original UPDATE CTE and history INSERT.
- Uses jdbc.update when analytics is disabled.
- No analytics ownership join in disabled branch.
- No analytics callback registration in disabled branch.
- Existing affected-row logging preserved.
- Existing advisory lock preserved.
- Existing 300-second FIFO waiting limit preserved.
- Existing WAITING state requirement preserved.
- Existing provider payment absence checks preserved.
- Existing payment transaction absence checks preserved.
- Existing WAIT_TIMEOUT history insertion preserved.
- Existing CANCELLED state transition preserved.

### reconcileCancelled()

- Added disabled-analytics execution branch.
- Reconstructed original UPDATE CTE and history INSERT.
- Uses jdbc.update when analytics is disabled.
- Existing cancellation reconciliation conditions preserved.
- Existing provider status checks preserved.
- Existing expiry and callback conditions preserved.
- Existing payment and transaction absence checks preserved.
- Existing reconciliation flag update preserved.
- Existing CANCEL_RECONCILED history insertion preserved.
- Existing affected-row logging preserved.

### Ownership validation

- Enabled analytics SQL compares hamyon_v2_payments.user_id with orders.user_id.
- Matching owner UUID returned as user_id.
- Mismatching or missing owner returns NULL.
- Financial update is not filtered by analytics ownership.
- trackCancelledAttempts skips missing owner UUID.
- trackCancelledAttempts skips reviewer test orders.
- Existing consent service remains responsible for analytics consent.
- Existing deduplication constraint remains unchanged.
- No artificial customer identity created.

### Limitations and decisions

- Disabled branch intended to preserve original business SQL.
- Enabled branch still contains analytics-specific SQL projections.
- Complete separation of analytics from financial transactions remains pending.
- Automatic RESERVATION_EXPIRED integration remains pending.
- Durable recovery after process crash remains pending.
- Payment identifier normalization remains pending.
- Source changes have not yet been compiled.
- PostgreSQL execution has not been verified.
- No unnecessary backup created.
- No repeated compilation performed.
- No database migration applied.
- Server analytics remains disabled.
- Production unchanged.
- No deployment or Git push.

### Next steps

- Stage 3.10.6.7.4: automatic payment state coverage.
- Stage 3.10.6.7.5: durable event recovery and payment identity.
- Stage 3.10.6.7.6: consolidated essential verification.
- Continue detailed documentation in all 15 core MD files.

## Analytics Stage 3.10.6.7.4 - 2026-12-08 11:53:20

Status: SOURCE IMPLEMENTED - RUNTIME VERIFICATION PENDING

### Previous stage confirmation

- Stage 3.10.6.7.3 terminal execution succeeded.
- Scheduler disabled-analytics branch restored in source.
- Hamyon attempt owner validation added.
- Reviewer analytics excluded.
- All 15 core documentation files updated.
- Compilation deferred.
- Database and production unchanged.

### Created source

- backend/src/main/java/uz/osonmarket/analytics/consent/AnalyticsHamyonReservationReconciliation.java
- Added independent Spring Component.
- Added JdbcTemplate dependency.
- Added AnalyticsServerEventService dependency.
- Constructor injection used.
- Added enabled configuration field.
- Existing app.analytics.server-events.enabled property reused.
- Default remains false.
- Added private Candidate record.
- Candidate contains attempt UUID, user UUID and occurredAt.
- Added public reconcile() method.
- Scheduled fixed delay: 60000 milliseconds.
- Initial delay: 60000 milliseconds.
- Disabled component returns before database access.

### Automatic reservation expiry integration

- Existing advance_hamyon_v2_queue() SQL function preserved.
- Existing Hamyon migrations preserved.
- Existing FIFO queue rules preserved.
- Existing reservation duration preserved.
- Existing financial transaction logic preserved.
- Existing Hamyon scheduler preserved.
- Reads committed hamyon_v2_events history.
- RESERVATION_EXPIRED event required.
- Previous state RESERVED required.
- New state LEFT required.
- Current payment attempt state LEFT required.
- Current failure_code RESERVATION_EXPIRED required.
- Existing event creation timestamp used.
- MIN(created_at) prevents repeated source rows.
- No synthetic event timestamp generated.
- No changes to financial tables.

### Ownership and privacy

- Joins Hamyon payment attempt with order.
- Requires non-null attempt user UUID.
- Requires attempt user UUID equal to order user UUID.
- Excludes reviewer test orders.
- Requires existing analytics subject.
- Requires analytics consent.
- Requires consent policy version 1.
- Requires consent updated_at not later than event timestamp.
- Existing service repeats consent validation.
- Existing service retains transactional consent locking.
- No new subject automatically created.
- No bank card details collected.
- No payment amount collected.
- No provider credentials collected.

### Financial safety

- Reconciliation required must be false.
- Provider payment ID must be null.
- Provider paid timestamp must be null.
- Confirmed timestamp must be null.
- Existing payment record must not exist for attempt.
- Existing financial transaction must not exist for attempt.
- PENDING to EXPIRED transition is not treated as cancellation.
- UNKNOWN and REVIEW states are not treated as terminal failure.
- Late payment is not treated as cancellation.
- No refund event generated.
- No financial state modified.
- No queue state modified.
- No payment confirmation generated.

### Deduplication and recovery

- Existing analytics_server_events table checked.
- Existing hamyon_v2_events table checked.
- Missing tables cause safe early return.
- Existing PAYMENT_CANCELLED event checked by attempt UUID.
- Existing database unique constraint remains final deduplication guard.
- Uses EventType.PAYMENT_CANCELLED.
- Uses Hamyon attempt UUID as entity identifier.
- Uses original committed history timestamp.
- Maximum 200 candidates per execution.
- Seven-day recovery window selected.
- Candidates ordered by original event timestamp and attempt UUID.
- Individual candidate failures isolated.
- Outer reconciliation failures isolated.
- Logs exception class only.
- No private customer data written to logs.

### Decisions and limitations

- Independent reconciliation chosen instead of modifying payment SQL function.
- Analytics scheduler does not participate in financial transactions.
- Reservation expiry represents a cancelled payment attempt, not a refund.
- Recovery is limited to seven days.
- Recovery may include recent historical events after activation.
- Explicit activation boundary remains pending.
- Consent policy version literal must remain aligned with current policy.
- Full event durability for other order and payment paths remains pending.
- Payment identity normalization remains pending.
- Concurrent state changes and deletion require runtime verification.
- SQL performance requires verification before activation.
- Source has not yet been compiled.
- PostgreSQL runtime execution not verified.
- No unnecessary backup created.
- No repeated compilation performed.
- No migration applied.
- Server analytics remains disabled.
- Database unchanged.
- Production unchanged.
- No deployment.
- No Git push.

### Next steps

- Stage 3.10.6.7.5: durable recovery and payment identity consistency.
- Review explicit analytics activation boundary.
- Stage 3.10.6.7.6: consolidated essential verification.
- Continue detailed updates to all 15 core documentation files.

## Analytics Stage 3.10.6.7.5.1 - 2026-12-08 11:55:58

Status: SOURCE IMPLEMENTED - VERIFICATION PENDING

### Previous stage confirmation

- Stage 3.10.6.7.4 terminal execution succeeded.
- Independent reservation expiry reconciliation created.
- Seven-day recovery window implemented.
- Payment SQL unchanged.
- All 15 core documentation files updated.
- Compilation deferred.
- Server analytics remains disabled.
- Database and production unchanged.

### Modified files

- backend/src/main/java/uz/osonmarket/analytics/consent/AnalyticsServerEventService.java
- backend/src/main/java/uz/osonmarket/payment/HamyonV2SettlementService.java

### Activation boundary

- Added activationAt configuration field.
- Property: app.analytics.server-events.activation-at.
- Default property value is empty.
- Existing enabled flag preserved.
- Missing activation timestamp rejects server analytics events.
- Blank activation timestamp rejects server analytics events.
- Invalid ISO-8601 timestamp rejects server analytics events.
- Timestamp parsed using Instant.parse().
- Events before activation boundary rejected.
- Events exactly at activation boundary remain eligible.
- Existing future event timestamp rejection preserved.
- Existing reviewer exclusion preserved.
- Existing null argument validation preserved.
- Existing consent policy validation preserved.
- Existing consent timestamp validation preserved.
- Existing consent row locking preserved.
- Existing REQUIRES_NEW transaction preserved.
- Existing repository deduplication preserved.
- Applies to direct callbacks and reconciliation candidates.
- No configuration value activated.
- No environment variables changed.

### Hamyon payment identity

- Modified HamyonV2SettlementService.settle().
- Existing PAYMENT_SUCCEEDED afterCommit call preserved.
- Replaced payment.id argument with attemptId.
- Hamyon success now uses Hamyon attempt UUID.
- Hamyon failure already uses Hamyon attempt UUID.
- Hamyon cancellation already uses Hamyon attempt UUID.
- Reservation expiry uses Hamyon attempt UUID.
- Manual and cash payments retain their payment UUID.
- Existing order owner validation preserved.
- Existing reviewer flag preserved.
- Existing event timestamp preserved.
- Existing payment entity creation preserved.
- Existing financial capture preserved.
- Existing receipt creation preserved.
- Existing order payment confirmation preserved.
- Existing provider confirmation preserved.
- Existing FIFO queue advancement preserved.
- No financial identifiers modified.
- Only analytics entity identifier changed.

### Decisions and limitations

- Explicit activation boundary chosen to prevent unintended historical collection.
- Missing activation timestamp intentionally fails closed.
- Activation timestamp must remain stable across application restarts.
- Activation timestamp must be configured only after explicit approval.
- Existing historical server records are not rewritten.
- If historical Hamyon success records exist under payment UUID, migration or deduplication review is required before activation.
- Hamyon attempt UUID and manual payment UUID share the existing PAYMENT entity namespace.
- Durable recovery for all authoritative business events remains pending.
- Reconciliation candidate selection should also respect activation boundary to avoid repeatedly selecting ineligible historical records.
- After-commit crash gap is not yet fully resolved.
- Source compilation remains pending.
- PostgreSQL runtime verification remains pending.
- No unnecessary backups.
- No repeated compilation.
- No migration applied.
- No application restart.
- No deployment.
- No Git push.
- Database unchanged.
- Production unchanged.
- Server analytics remains disabled.

### Next steps

- Stage 3.10.6.7.5.2: committed business history recovery.
- Ensure reconciliation uses original business timestamps.
- Ensure recovery cannot restore revoked analytics history.
- Ensure recovery respects activation boundary.
- Stage 3.10.6.7.6: consolidated verification.
- Continue detailed documentation in all 15 core MD files.

## Analytics Stage 3.10.6.7.5.2 - 2026-12-08 11:57:05

Status: HAMYON RECOVERY SOURCE IMPLEMENTED

### Previous stage confirmation

- Stage 3.10.6.7.5.1 terminal execution succeeded.
- Explicit server analytics activation boundary implemented.
- Hamyon analytics identity normalized to attempt UUID.
- Two Java files updated.
- All 15 core documentation files updated.
- Compilation deferred.
- Database and production unchanged.

### Modified source

- backend/src/main/java/uz/osonmarket/analytics/consent/AnalyticsHamyonReservationReconciliation.java
- Existing reservation reconciliation component expanded.
- Existing class name retained.
- Existing Spring Component retained.
- Existing constructor retained.
- Added OffsetDateTime and ZoneOffset imports.
- Added AnalyticsConsentValidator import.
- Added activationAt configuration field.
- Candidate record now includes EventType.
- Existing 60-second scheduler interval preserved.
- Existing 60-second initial delay preserved.
- Existing seven-day recovery window preserved.
- Existing maximum 200 candidates preserved.

### Recovered business events

- PAYMENT_SUCCEEDED from FINANCIAL_CAPTURE history.
- Previous state PAID required for successful capture.
- New state CONFIRMED required.
- Current state CONFIRMED required.
- Provider paid timestamp required.
- Confirmed timestamp required.
- Existing PAYMENT_CAPTURE transaction required.
- PAYMENT_FAILED from REQUEST_NOT_DISPATCHED history.
- Current FAILED state required.
- Provider payment ID must be absent.
- PAYMENT_CANCELLED from RESERVATION_EXPIRED.
- PAYMENT_CANCELLED from CUSTOMER_LEFT.
- PAYMENT_CANCELLED from WAIT_TIMEOUT.
- PAYMENT_CANCELLED from CANCEL_RECONCILED.
- Cancellation requires current LEFT or CANCELLED state.
- All recovery events use Hamyon attempt UUID.
- Original committed history timestamp used.
- No synthetic financial success generated.

### Financial and ownership safeguards

- Attempt owner must equal order owner.
- Missing customer identity excluded.
- Reviewer test orders excluded.
- Unresolved reconciliation excluded.
- Failed and cancelled attempts must not have provider paid timestamp.
- Failed and cancelled attempts must not have confirmed timestamp.
- Failed and cancelled attempts must not have existing payment record.
- Failed and cancelled attempts must not have financial transaction.
- PENDING and EXPIRED not treated as terminal failures.
- UNKNOWN and REVIEW not treated as terminal failures.
- Existing payment and queue SQL functions unchanged.
- No financial table writes.
- No order status changes.
- No payment status changes.

### Activation and privacy

- Existing enabled property preserved.
- Missing activation timestamp returns before database access.
- Invalid activation timestamp handled by outer exception guard.
- Candidate SQL now filters by activation boundary.
- Candidate SQL excludes future timestamps.
- Current consent policy constant used instead of literal version.
- Existing consent required.
- Consent update timestamp must precede or equal event timestamp.
- Existing AnalyticsServerEventService repeats consent validation.
- Existing transactional consent locking preserved.
- Revoked and deleted history must not be recreated.
- No new analytics subject created.
- No bank data collected.
- No payment amount collected.
- No private data logged.

### Recovery and deduplication

- Existing analytics server table checked.
- Existing Hamyon history table checked.
- Enabled event registry required.
- Existing server event excluded by entity type, UUID and event type.
- Existing unique constraint remains final deduplication guard.
- Candidate rows grouped by attempt, owner and event type.
- Earliest qualifying source timestamp selected.
- Candidate failures isolated.
- Outer query failures isolated.
- Recovery does not depend on original Java afterCommit callback.
- Committed business history survives application restart.

### Remaining limitations

- Recovery limited to seven days.
- Maximum 200 candidates per execution.
- Extended outages may cause permanent analytics gaps.
- Repeated failing candidates may delay later candidates.
- Full order history recovery remains pending.
- Manual and cash payment recovery remains pending.
- Provider cancellation paths without matching history remain pending.
- After-commit Hamyon lookup transaction isolation remains pending.
- Account deletion lifecycle requires final verification.
- Concurrent state changes require final verification.
- PostgreSQL SQL execution and performance not verified.
- Source compilation deferred.
- No unnecessary backup created.
- No migration applied.
- No application restart.
- No deployment.
- No Git push.
- Server analytics remains disabled.
- Database unchanged.
- Production unchanged.

### Next steps

- Complete order and manual payment recovery.
- Fix Hamyon afterCommit lookup transaction isolation.
- Perform consolidated essential verification.
- Continue detailed updates in all 15 core documentation files.

## Analytics Stage 3.10.6.7.5.3 - 2026-12-08 11:58:14

Status: COMMERCE RECOVERY SOURCE IMPLEMENTED

### Previous stage confirmation

- Stage 3.10.6.7.5.2 terminal execution succeeded.
- Hamyon success recovery integrated.
- Hamyon failure recovery integrated.
- Hamyon cancellation recovery integrated.
- Activation boundary enforced in source.
- All 15 documentation files updated.
- Compilation deferred.
- Database and production unchanged.

### Created source

- backend/src/main/java/uz/osonmarket/analytics/consent/AnalyticsCommerceReconciliation.java
- Independent Spring Component created.
- Constructor injection used.
- JdbcTemplate dependency added.
- AnalyticsServerEventService dependency added.
- Existing server analytics enabled property reused.
- Existing activation-at property reused.
- Default enabled state remains false.
- Candidate record contains entity UUID, user UUID, event type and timestamp.
- Scheduler fixed delay 60000 milliseconds.
- Initial delay 90000 milliseconds.
- Added reconcile(), tableExists(), recoverOrders(), recoverPayments() and recover() methods.

### Order recovery

- ORDER_CREATED recovered from orders.placed_at.
- ORDER_CANCELLED recovered from committed order_status_history.
- ORDER_COMPLETED recovered from PICKED_UP or DELIVERED history.
- Existing order UUID used as analytics entity identifier.
- Existing order owner used.
- Original business timestamps preserved.
- Reviewer test orders excluded.
- Missing order owner excluded.
- Repeated unchanged status excluded.
- Account deletion cancellation excluded.
- No order status modified.

### Manual and cash payment recovery

- PAYMENT_SUCCEEDED recovered from APPROVED history.
- Existing PAYMENT_CAPTURE transaction required for success.
- PAYMENT_FAILED recovered from REJECTED history.
- PAYMENT_CANCELLED recovered from CASH cancellation history.
- ORDER_CANCELLED reason code required for cash cancellation.
- Account deletion cancellation excluded.
- Existing payment UUID used as analytics entity identifier.
- Hamyon-linked payments excluded.
- Existing Hamyon reconciliation remains responsible for Hamyon attempts.
- Reviewer test orders excluded.
- Missing order owner excluded.
- No payment status modified.
- No capture or refund generated.
- No financial transaction modified.

### Privacy and activation

- Disabled scheduler returns before database access.
- Missing activation timestamp returns before database access.
- Invalid activation timestamp handled safely.
- Explicit activation boundary applied.
- Seven-day recovery window applied.
- Future timestamps excluded.
- Existing analytics subject required.
- Current analytics consent required.
- Current consent policy constant used.
- Consent timestamp must precede or equal business event timestamp.
- AnalyticsServerEventService repeats consent validation.
- Existing consent locking preserved.
- No analytics subject created automatically.
- No bank information collected.
- No payment amount collected.
- No private information logged.

### Recovery and deduplication

- Table availability checked before recovery.
- Order and payment recovery failures isolated.
- Individual candidate failures isolated.
- Enabled event registry required.
- Existing server events excluded.
- Database unique constraint remains final deduplication protection.
- Candidates grouped by entity UUID, owner UUID and event type.
- Earliest eligible timestamp selected.
- Maximum 200 order candidates per execution.
- Maximum 200 payment candidates per execution.
- Existing committed business history is recovery source.
- Existing Hamyon recovery component unchanged.

### Limitations and decisions

- Seven-day bounded recovery chosen for consistency with Hamyon recovery.
- Recovery beyond seven days is not guaranteed.
- Repeated failing candidates can delay later candidates.
- Historical order ownership is inferred from current order ownership.
- Exact SQL column mappings require final verification.
- PostgreSQL runtime execution has not been verified.
- Recovery query performance has not been verified.
- Account deletion lifecycle requires final verification.
- After-commit Hamyon lookup transaction isolation remains pending.
- Existing cash cancellation SQL isolation remains pending.
- Source compilation deferred.
- No unnecessary backup created.
- No migration applied.
- No database changes.
- No application restart.
- No deployment.
- No Git push.
- Server analytics remains disabled.
- Production unchanged.

### Next steps

- Fix remaining Hamyon afterCommit transaction isolation.
- Restore original cash cancellation SQL when analytics is disabled.
- Consolidated essential compilation.
- Document remaining activation blockers.
- Continue detailed documentation in all 15 core MD files.

## Analytics Stage 3.10.6.7.5.4 - 2026-12-08 11:59:53

Status: SOURCE IMPLEMENTED - CONSOLIDATED VERIFICATION PENDING

### Previous stage confirmation

- Stage 3.10.6.7.5.3 terminal execution succeeded.
- Order recovery integrated.
- Manual payment recovery integrated.
- Cash payment recovery integrated.
- Hamyon recovery preserved.
- All 15 documentation files updated.
- Compilation deferred.
- Server analytics disabled.
- Database and production unchanged.

### Modified source

- backend/src/main/java/uz/osonmarket/analytics/consent/AnalyticsHamyonEvents.java
- backend/src/main/java/uz/osonmarket/order/OrderOperationsService.java

### Hamyon transaction isolation

- Added PlatformTransactionManager dependency.
- Added TransactionTemplate dependency.
- Added lookupTransaction final field.
- Constructor initializes independent transaction template.
- Transaction propagation configured as REQUIRES_NEW.
- Lookup transaction configured as read-only.
- Existing afterCommit callback preserved.
- Existing private record() method preserved.
- Ownership query executes inside independent transaction.
- Lookup transaction completes before AnalyticsServerEventService.record().
- Existing server event write transaction remains REQUIRES_NEW.
- Existing consent locking preserved.
- Existing activation boundary preserved.
- Existing owner matching preserved.
- Existing reviewer exclusion preserved.
- Existing reconciliation-required exclusion preserved.
- Existing provider paid timestamp exclusion preserved.
- Existing confirmed timestamp exclusion preserved.
- Added payment record absence requirement.
- Added financial transaction absence requirement.
- Added null-safe lookup result handling.
- Existing exception isolation preserved.
- No payment state changed.
- No provider request changed.

### Cash cancellation SQL isolation

- Added serverAnalyticsEnabled field to OrderOperationsService.
- Existing app.analytics.server-events.enabled property reused.
- Default remains false.
- Existing constructor preserved.
- Existing cancelPendingCash method preserved.
- Added original business SQL execution branch.
- Original branch used when server analytics is disabled.
- Original branch used for account deletion cancellation.
- Original branch used when analytics adapter is unavailable.
- Original branch used when order owner is missing.
- Original branch used for reviewer test orders.
- Existing payments table availability guard preserved.
- Existing CASH payment filter preserved.
- Existing SUBMITTED and UNDER_REVIEW filters preserved.
- Existing CANCELLED status transition preserved.
- Existing payment_status_history insertion preserved.
- Existing actor UUID handling preserved.
- Existing actor role handling preserved.
- Existing ORDER_CANCELLED reason code preserved.
- Existing business timestamp preserved.
- Disabled branch uses executeUpdate().
- Disabled branch does not retrieve analytics identifiers.
- Disabled branch does not register analytics callbacks.
- Enabled eligible branch retains returned payment UUIDs.
- Existing PAYMENT_CANCELLED callback preserved.
- Existing order status history preserved.
- Existing chat and notification behavior preserved.

### Decisions and limitations

- Independent read-only transaction chosen for Hamyon ownership lookup.
- Existing server event write transaction retained separately.
- State changes between lookup and event write remain possible.
- Final consent validation remains mandatory.
- Seven-day committed history recovery remains available.
- Recovery does not guarantee zero event loss.
- Existing financial SQL restored in disabled cash branch.
- Enabled cash branch still uses analytics-specific result projection.
- PostgreSQL runtime SQL verification remains pending.
- Account deletion lifecycle verification remains pending.
- Recovery performance verification remains pending.
- Source compilation pending.
- No unnecessary backups.
- No repeated compilation.
- No database migration applied.
- No application restart.
- No deployment.
- No Git push.
- Server analytics remains disabled.
- Database unchanged.
- Production unchanged.

### Next step

- Stage 3.10.6.7.6 consolidated backend compilation.
- Record actual compilation evidence.
- Document unresolved runtime and activation blockers.
- Close source implementation milestone only after successful compilation.
- Continue with Stage 3.11.
- Preserve all 15 core documentation files.

# Analytics Stage 3.10 - SOURCE IMPLEMENTATION CLOSED

Date: 2026-12-08 12:01:45

## Final compilation evidence

- Stage 3.10.6.7.6 successfully completed.
- Maven artifact: uz.osonmarket:oson-market-backend.
- Project version: 1.0.0.
- Maven compiler plugin: 3.14.1.
- Java release: 17.
- Compiled source files: 501.
- Result: BUILD SUCCESS.
- Total compilation time: 9.548 seconds.
- Finished at: 2026-12-08T12:01:04+03:00.
- Tests intentionally not executed.
- Compilation evidence supplied by user terminal output.
- No database migration applied.
- No production deployment performed.
- Server analytics not activated.

## Stage 3.10 event coverage

Website and Android source integration:

- CHECKOUT_STARTED.
- CHECKOUT_ABANDONED.
- DELIVERY_METHOD_SELECTED.
- ORDER_VIEWED.
- PAYMENT_METHOD_SELECTED.
- PAYMENT_STARTED.

Authoritative backend source integration:

- ORDER_CREATED.
- ORDER_CANCELLED.
- ORDER_COMPLETED.
- PAYMENT_SUCCEEDED.
- PAYMENT_FAILED.
- PAYMENT_CANCELLED.

All 12 selected event types have source integration.
Runtime coverage is not yet certified.

## Architecture and implementation history

- Stage 3.10.1: checkout and delivery selection.
- Stage 3.10.2: payment method selection.
- Stage 3.10.3: payment start.
- Stage 3.10.4: order detail viewing.
- Stage 3.10.5: provisional checkout abandonment.
- Stage 3.10.6.1: server event migration prepared.
- Stage 3.10.6.2: server event repository.
- Stage 3.10.6.3: consent-aware server event service.
- Stage 3.10.6.4: authoritative order callbacks.
- Stage 3.10.6.5.1: manual and Hamyon payment callbacks.
- Stage 3.10.6.5.2: cash cancellation integration.
- Stage 3.10.6.5.3: Hamyon scheduler cancellation integration.
- Stage 3.10.6.5.4: additional Hamyon terminal paths.
- Stage 3.10.6.6.1: ADMIN commerce API integration.
- Stage 3.10.6.6.2: ADMIN subject API integration.
- Stage 3.10.6.6.3: ADMIN overview and timeline integration.
- Stage 3.10.6.7.1: initial successful backend compilation.
- Stage 3.10.6.7.2: final source audit.
- Stage 3.10.6.7.3: scheduler safety corrections.
- Stage 3.10.6.7.4: automatic reservation expiry recovery.
- Stage 3.10.6.7.5.1: activation boundary and identity.
- Stage 3.10.6.7.5.2: Hamyon committed history recovery.
- Stage 3.10.6.7.5.3: commerce committed history recovery.
- Stage 3.10.6.7.5.4: transaction isolation and cash SQL.
- Stage 3.10.6.7.6: final compilation of 501 Java files.
- Stage 3.10.7: final documentation.

## Important source files

- analytics/repository/AnalyticsServerEventRepository.java
- analytics/repository/AnalyticsConsentRepository.java
- analytics/consent/AnalyticsServerEventService.java
- analytics/consent/AnalyticsOrderEvents.java
- analytics/consent/AnalyticsPaymentEvents.java
- analytics/consent/AnalyticsHamyonEvents.java
- analytics/consent/AnalyticsHamyonReservationReconciliation.java
- analytics/consent/AnalyticsCommerceReconciliation.java
- analytics/repository/AnalyticsAdminEventSource.java
- analytics/repository/AnalyticsAdminCommerceRepository.java
- analytics/repository/AnalyticsAdminSubjectRepository.java
- analytics/repository/AnalyticsAdminOverviewRepository.java
- analytics/repository/AnalyticsAdminTimelineRepository.java
- order/OrderService.java
- order/OrderOperationsService.java
- payment/AdminPaymentReviewService.java
- payment/HamyonV2SettlementService.java
- payment/HamyonV2Scheduler.java
- payment/HamyonV2StatusService.java
- payment/HamyonV2CustomerService.java
- payment/hamyon/repository/HamyonPaymentRepository.java
- db/manual/20270128_analytics_server_events.sql

## Preserved architecture decisions

- Server events do not require artificial client sessions.
- Financial events are authoritative backend events.
- Server-only events cannot be submitted by ordinary clients.
- Order analytics uses order UUID.
- Hamyon analytics uses attempt UUID.
- Manual payment analytics uses payment UUID.
- Database unique constraint provides event deduplication.
- Analytics consent is mandatory.
- Consent revocation deletes server analytics history.
- Explicit activation timestamp is mandatory.
- Reviewer test orders are excluded.
- Account deletion cancellation is excluded.
- Server events default to disabled.
- Missing or invalid activation timestamp rejects collection.
- Existing financial transactions remain authoritative.
- Analytics callback failures are isolated.
- Hamyon ownership lookup uses REQUIRES_NEW.
- Disabled scheduler and cash cancellation branches use original business SQL.
- ADMIN reports merge eligible client and server events.
- Server events do not receive fabricated channel or session attribution.

## Recovery configuration

- Hamyon recovery interval: 60 seconds.
- Commerce recovery interval: 60 seconds.
- Recovery window: seven days.
- Hamyon candidate limit: 200.
- Order candidate limit: 200.
- Manual payment candidate limit: 200.
- Existing committed business history used for recovery.
- Existing consent and activation checks repeated before insertion.

## Mandatory unresolved activation blockers

- PostgreSQL runtime execution of new SQL is not verified.
- Pending analytics migrations require explicit approval.
- Spring application startup and dependency wiring not verified.
- Full Website and Android runtime acceptance remains pending.
- Financial regression verification remains pending.
- Account deletion and consent concurrency verification remain pending.
- Recovery query performance remains pending.
- Seven-day recovery cannot guarantee zero event loss.
- Repeated failing candidates may delay other recovery candidates.
- Provider cancellation recovery coverage requires final review.
- Enabled financial SQL branches require runtime verification.
- Checkout abandonment remains provisional.
- Cross-device checkout reconciliation remains pending.
- ADMIN analytics visual interface remains pending.
- Retention and aggregation remain pending.
- No production activation permitted at this stage.

## Current project status

- Stage 3.10 SOURCE IMPLEMENTATION: CLOSED.
- Stage 3.10 BACKEND COMPILATION: PASSED.
- Stage 3.10 RUNTIME ACCEPTANCE: OPEN.
- Stage 3.10 PRODUCTION ACTIVATION: BLOCKED.
- Database unchanged.
- Production unchanged.
- No unnecessary backups created.
- No repeated compilation performed during final documentation.

## Next stage

Stage 3.11 - Category Analytics.

Before implementation:
- Inspect existing analytics event registry.
- Inspect existing category components.
- Inspect Website and Android category navigation.
- Inspect existing category analytics instrumentation.
- Reuse existing analytics SDK and consent binding.
- Do not duplicate already implemented events.
- Do not fabricate missing events.
- Preserve existing business functionality.
- Continue detailed updates in all 15 core documentation files.
- Keep analytics disabled until explicit activation approval.

## Analytics Stage 3.11.1-3.11.3

Date: 2026-12-08 12:03:09
Status: SOURCE IMPLEMENTED

### Inspection findings

- CATEGORY_OPENED already registered.
- CATEGORY_VIEW_DURATION already registered.
- Client and backend duration validation exists.
- Existing category filter integration preserved.
- CatalogPage already publishes activeCategory.id.
- Existing category context includes product visits.
- No dedicated category event emitter found.
- Dedicated ADMIN category reports remain pending.

### Files created

Frontend and mobile:
- src/analytics/integration/useAnalyticsCategoryVisit.ts

### Files modified

Frontend and mobile:
- src/analytics/integration/useAnalyticsCatalogContext.ts

### Exact integration

- Imported useAnalyticsCategoryVisit.
- Inserted hook before useAnalyticsProductVisit.
- Passed categoryId and enabled && !productId.
- Product detail visits do not count as category visits.
- Existing product analytics remains unchanged.
- Existing catalog context publishing remains unchanged.
- Existing category navigation remains unchanged.

### Category event implementation

- CATEGORY_OPENED emitted for eligible visible category.
- CATEGORY_VIEW_DURATION emitted in milliseconds.
- Valid UUID required.
- Synthetic category identifiers excluded.
- Existing analytics SDK reused.
- Existing analytics UI binding reused.
- Current account and session binding required.
- Consent and runtime readiness required.
- Binding change resets local measurement.
- Document visibility controls timing.
- performance.now used for monotonic measurement.
- Duration checkpoint interval: 15000 milliseconds.
- Synchronization interval: 15000 milliseconds.
- Category change and cleanup flush duration.
- pagehide attempts duration flush.
- Tracking promise rejection handled.
- Event listeners and intervals cleaned up.
- No raw search text or private data collected.

### Remaining limitations

- CATEGORY_OPENED represents visible category entry,
  not exclusively an explicit category click.
- Scroll-driven category changes can produce visits.
- Existing activeCategory fallback may count a category
  before its section is fully visible.
- StrictMode duplicate opening prevention pending.
- Queue acceptance is not confirmed by the local opened flag.
- Visibility timing does not yet exclude user inactivity.
- Native Android background lifecycle verification pending.
- Separate checkpoint and synchronization timers
  require final lifecycle review.
- Browser termination can lose pending duration.
- Backend category-specific payload validation pending.
- Product attribution and category reports pending.
- TypeScript compilation deferred.
- Runtime acceptance pending.
- No backups created.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.

### Next stage

3.11.4 - Category and product attribution,
category payload validation and lifecycle refinement.

## Analytics Stage 3.11.4.1 - 2026-12-08 12:03:47

Status: CATEGORY CHECKPOINT REFINED

### Previous stage

- Stage 3.11.2-3.11.3 terminal execution succeeded.
- CATEGORY_OPENED integrated in Website and Android.
- CATEGORY_VIEW_DURATION integrated in Website and Android.
- Two source files created.
- Two source files modified.
- All 15 documentation files updated.
- TypeScript compilation deferred.

### Modified files

- frontend/src/analytics/integration/useAnalyticsCategoryVisit.ts
- mobile/src/analytics/integration/useAnalyticsCategoryVisit.ts

### Exact changes

- Removed independent resumeInterval.
- Replaced two timers with one 15000ms checkpoint.
- Checkpoint executes flush() followed by synchronize().
- Removed obsolete resumeInterval cleanup.
- Added pageshow listener to synchronize category tracking.
- Added corresponding pageshow listener cleanup.
- Existing pagehide flush preserved.
- Existing visibilitychange handling preserved.
- Existing UUID validation preserved.
- Existing consent and account binding preserved.
- Existing category navigation unchanged.
- Existing product analytics unchanged.

### Remaining limitations

- Idle time exclusion pending.
- StrictMode deduplication pending.
- Queue acceptance confirmation pending.
- Native Android lifecycle verification pending.
- Category viewport accuracy pending.
- Product source attribution pending.
- Category-specific backend validation pending.
- ADMIN category reports pending.
- TypeScript compilation deferred.
- Runtime acceptance pending.
- Database unchanged.
- Production unchanged.
- No backups created.
- Analytics not activated.

### Next step

Inspect exact product visit and impression implementations,
catalog context store, product detail context and backend
category validation before implementing attribution.

## Analytics Stage 3.11.4.2 - 2026-12-08 12:04:30

Status: PRODUCT IMPRESSION CATEGORY SUPPORT IMPLEMENTED

### Previous stage

- Stage 3.11.4.1 completed successfully.
- Category checkpoint unified.
- Page restore synchronization integrated.
- Existing category and product implementations inspected.
- All 15 documentation files updated.

### Audit findings

- Product visit currently receives primaryCategory.id.
- Primary category is not necessarily the navigation source.
- Product impression previously transmitted productId only.
- Catalog page renders products in two separate card groups.
- Backend AnalyticsCatalogRepository already provides
  productBelongsToCategory(productId, categoryId).
- Recursive category hierarchy validation already exists.
- Existing repository validation must be reused.

### Modified files

- frontend/src/analytics/integration/useAnalyticsProductImpression.ts
- mobile/src/analytics/integration/useAnalyticsProductImpression.ts

### Exact implementation

- Added optional categoryId?: string | null parameter.
- PRODUCT_IMPRESSION payload includes categoryId only
  when it passes the existing UUID validation.
- Invalid or absent categoryId is omitted.
- Added categoryId to React effect dependencies.
- Existing callers remain backward compatible.
- Existing product UUID validation preserved.
- Existing 50 percent viewport threshold preserved.
- Existing 1000ms visibility threshold preserved.
- Existing lifecycle and account binding preserved.
- Existing observer and timer cleanup preserved.
- No additional analytics event types introduced.
- No changes to product cards or navigation yet.

### Remaining work

- Connect real category context to product card callers.
- Distinguish grouped products from filtered products.
- Exclude synthetic categories from attribution.
- Preserve actual category source during product navigation.
- Do not substitute primary category for navigation source.
- Complete category-specific backend event validation.
- Implement ADMIN category analytics API.
- Consolidated TypeScript and Java compilation pending.
- Runtime acceptance pending.

### Safety

- Existing business logic unchanged.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No backups created.
- No redundant tests executed.

## Analytics Stage 3.11.4.3-3.11.4.4 - 2026-12-08 12:05:15

Status: CATEGORY PRODUCT ATTRIBUTION SOURCE IMPLEMENTED

### Previous stage

- Stage 3.11.4.2 completed successfully.
- Product impression hook accepts optional categoryId.
- Website and Android updated.
- All 15 documentation files updated.

### Modified files

- frontend/src/components/CatalogPage.tsx
- mobile/src/components/CatalogPage.tsx
- frontend/src/components/CatalogProductDetailPage.tsx
- mobile/src/components/CatalogProductDetailPage.tsx

### Product card implementation

- CatalogProductCardProps extended with optional
  analyticsCategoryId.
- CatalogProductCard validates category UUID.
- Valid source category passed as third argument to
  useAnalyticsProductImpression.
- Existing callers remain backward compatible.
- Grouped catalog cards receive actual section ID
  only when it exists in index.categoryById.
- Favorites cards remain without category attribution.
- Synthetic categories excluded through catalog lookup
  and UUID validation.
- Multi-category products use actual rendered section.
- Product primary category is not substituted for
  the source category.

### Navigation attribution

- analyticsNavigationState contains analyticsCategoryId
  and analyticsProductId only.
- Existing product image navigate call receives state.
- Existing product title Link receives state.
- Product URLs remain unchanged.
- Product detail reads React Router location.state.
- Source product ID must match loaded product ID.
- Source category must be a valid UUID.
- useAnalyticsCatalogContext receives actual source
  category instead of foundEntry.primaryCategory.id.
- Direct navigation without source state has no
  category attribution.
- No localStorage or persistent attribution added.
- No personal information included in navigation state.

### Limitations and remaining work

- Client UUID validation does not prove membership.
- Backend must validate product-category relationship
  using existing AnalyticsCatalogRepository.
- Other product navigation entry points remain
  unattributed unless explicitly integrated.
- New-tab navigation may lose router state.
- Category-specific impression deduplication review
  remains pending.
- Existing product analytics must continue working
  when categoryId is absent.
- ADMIN category analytics API remains pending.
- Consolidated TypeScript and Java compilation pending.
- Runtime acceptance pending.

### Safety

- No business functionality intentionally changed.
- No new event types.
- No database changes.
- No production deployment.
- Analytics activation unchanged.
- No backups.
- No redundant tests.

## Analytics Stage 3.11.4.5 - 2026-12-08 12:05:53

Status: CATEGORY BACKEND VALIDATION IMPLEMENTED

### Previous stage

- Stage 3.11.4.3 and 3.11.4.4 succeeded.
- Four Website and Android source files updated.
- Category product impression attribution integrated.
- Product navigation attribution integrated.
- Synthetic categories excluded from card attribution.
- All 15 documentation files updated.
- TypeScript compilation deferred.

### Existing backend audit

- AnalyticsCatalogRepository.categoryExists(UUID)
  already validates active category existence.
- AnalyticsCatalogRepository.productBelongsToCategory
  already validates product-category membership.
- Recursive category hierarchy validation exists.
- Existing catalog validation requires categoryId
  for CATEGORY_ events.
- Existing catalog validation requires productId
  for PRODUCT_ events.
- Existing general duration validation remains active.
- Existing relationship validation was not duplicated.

### Modified file

backend/src/main/java/uz/osonmarket/analytics/validation/
AnalyticsEventValidator.java

### Exact implementation

- Inserted category-specific validation before
  Instant now = Instant.now() in validateClientEvent.
- CATEGORY_OPENED and CATEGORY_VIEW_DURATION require
  a non-null categoryId.
- Both event types require CATALOG screenCode.
- Both event types reject unrelated productId,
  variantId, imageId and searchId.
- CATEGORY_VIEW_DURATION requires positive durationMs.
- CATEGORY_OPENED rejects unexpected durationMs.
- Existing maximum duration validation preserved.
- Existing event timestamp validation preserved.
- Existing server-only event protection preserved.
- Existing product-category relationship checks preserved.
- Product events without categoryId remain supported.

### Validation error codes

- CATEGORY_ID_REQUIRED
- INVALID_CATEGORY_SCREEN
- INVALID_CATEGORY_CONTEXT
- INVALID_CATEGORY_DURATION
- UNEXPECTED_CATEGORY_DURATION

### Remaining limitations

- Client category attribution is not proof of actual
  navigation; server validates catalog membership.
- Existing catalog membership is checked at ingestion.
- Catalog changes may invalidate previously queued events.
- StrictMode category deduplication remains pending.
- Category idle-time exclusion remains pending.
- Native Android lifecycle acceptance remains pending.
- Category viewport accuracy remains pending.
- Impression deduplication by category remains pending.
- Category report API remains pending.
- Category-to-purchase attribution is not yet established.
- Java and TypeScript compilation deferred.
- Runtime acceptance pending.
- No database changes.
- No production changes.
- Analytics activation unchanged.
- No backups created.
- No redundant tests executed.

### Next stage

3.11.5 - ADMIN Category Analytics API.

Reuse existing ADMIN authorization, period validation,
pagination, audit logging and no-store response policy.
Do not fabricate category revenue or conversion attribution.

## Analytics Stage 3.11.5 - 2026-12-08 12:06:47

Status: ADMIN CATEGORY REPORT API SOURCE IMPLEMENTED

### Previous stage

- Stage 3.11.4.5 completed successfully.
- Category payload validation integrated.
- Existing category existence validation preserved.
- Existing product-category membership preserved.
- Recursive hierarchy validation preserved.
- All 15 documentation files updated.

### Created Java files

Base package: uz.osonmarket.analytics

- dto/request/AnalyticsCategoryReportRequest.java
- dto/response/AnalyticsCategoryStatisticsResponse.java
- dto/response/AnalyticsCategoryReportPage.java
- repository/AnalyticsAdminCategoryRepository.java
- admin/AnalyticsAdminCategoryService.java
- controller/admin/AnalyticsAdminCategoryController.java

### API contract

POST /api/admin/analytics/categories/report

Request fields:
- from: Instant, inclusive.
- to: Instant, exclusive.
- subjectId: optional analytics subject UUID.
- categoryId: optional category UUID.
- channel: optional WEB, APP or IOS.
- page: zero-based pagination.
- size: 1-100.

Response:
- categories
- page
- size
- hasMore

Category statistics:
- categoryId
- totalEvents
- uniqueSubjects
- uniqueSessions
- opens
- durationMs
- productImpressions
- productOpens
- uniqueProducts
- firstInteractionAt
- lastInteractionAt

### Repository implementation

- Reads analytics_events joined to analytics_sessions.
- Requires non-null category_id.
- Includes only CATEGORY_OPENED,
  CATEGORY_VIEW_DURATION, PRODUCT_IMPRESSION
  and PRODUCT_OPENED.
- Uses parameterized SQL.
- Filters by date, subject, category and channel.
- Groups by recorded category UUID.
- Counts distinct subjects, sessions and products.
- Sums CATEGORY_VIEW_DURATION checkpoints only.
- Orders by opens, product opens, total events and UUID.
- Uses size plus one pagination.
- Uses long offset calculation.
- No server business event attribution invented.
- No database migration required by this source change.

### Authorization and validation

- Existing AnalyticsAdminAccessService reused.
- Existing AnalyticsAdminSubjectAccess reused.
- Existing ADMIN authorization preserved.
- Subject access checks preserved.
- Existing period validator reused.
- Maximum report period: 90 days.
- Existing pagination validator reused.
- Existing channel values preserved.
- Read-only transaction with 15-second timeout.
- CacheControl.noStore applied.

### Audit decision

- Existing PRODUCT_STATISTICS_VIEWED action reused
  for aggregate category reports.
- Existing SUBJECT_PRODUCT_HISTORY_VIEWED action
  reused for individual category reports.
- Dedicated category audit action codes remain pending.
- No audit database schema modified.

### Limitations

- Reports currently return category UUIDs only.
- Localized category labels and hierarchy metadata
  require subsequent integration.
- Categories without recorded events are not returned.
- Parent-category totals are not recursively aggregated.
- Unique subjects are distinct within each category,
  not additive across categories.
- totalEvents counts only the four selected event types.
- Duration currently represents measured visible time,
  not verified active user engagement.
- Historical product category semantics may differ.
- Category navigation attribution is client-reported.
- No category revenue or purchase conversion fabricated.
- Category transition and trend reports remain pending.
- Category-specific impression deduplication pending.
- StrictMode and idle lifecycle refinement pending.
- SQL execution not verified.
- Java and TypeScript compilation pending.
- Runtime acceptance pending.
- ADMIN visual dashboard pending.

### Safety

- Six Java files created.
- Existing Java files unchanged.
- Website source unchanged.
- Android source unchanged.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No backups created.
- No redundant tests executed.
- All 15 project documentation files updated.

### Next stage

3.11.6 - Consolidated category lifecycle refinement,
category report metadata and compilation.

## Analytics Stage 3.11.6.1 - 2026-12-08 12:07:40

Status: COMPILATION PASSED

### Previous stage

- Stage 3.11.5 completed successfully.
- ADMIN Category Analytics API created.
- Six Java files created.
- Category statistics repository integrated.
- Subject, channel and date filters integrated.
- Pagination integrated.
- Existing ADMIN authorization reused.
- Existing audit actions reused.
- All 15 documentation files updated.

### Consolidated compilation

- Backend: SUCCESS
- Frontend: SUCCESS
- Mobile: SUCCESS

### Commands

- Backend: Maven -DskipTests compile.
- Frontend: local tsc --noEmit.
- Mobile: local tsc --noEmit.
- IntelliJ bundled Maven executable reused.
- No dependency installation performed.
- No unit or integration tests executed.
- No production builds generated.
- No source code modified by this script.

### Implemented category analytics

- CATEGORY_OPENED.
- CATEGORY_VIEW_DURATION.
- Category context for PRODUCT_IMPRESSION.
- Category source attribution for PRODUCT_OPENED.
- Category UUID validation.
- Existing recursive category membership validation.
- Dedicated category event payload validation.
- ADMIN category report endpoint.
- Date, channel, subject and category filters.
- Distinct subjects, sessions and products.
- Category duration aggregation.
- Category report pagination.
- ADMIN authorization and no-store response.

### Remaining limitations

- Category idle-time exclusion pending.
- StrictMode opening deduplication pending.
- Category-specific impression deduplication pending.
- Native Android lifecycle acceptance pending.
- Category viewport accuracy pending.
- Localized category names and hierarchy metadata pending.
- Dedicated category audit action codes pending.
- Category trends and transition reports pending.
- Historical attribution semantics require review.
- Category purchase attribution not implemented.
- ADMIN visual dashboard pending.
- SQL runtime execution not verified.
- End-to-end runtime acceptance pending.

### Safety

- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No backups created.
- No redundant tests executed.
- All 15 documentation files updated.
- Stage 3.11 not yet fully closed.

### Next step

Resolve any compilation errors.
Complete remaining category source refinements.
Then close Stage 3.11 source implementation
and proceed to Stage 3.12 Chat Analytics.

## Analytics Stage 3.11.6.3 - 2026-12-08 12:09:11

Status: CATEGORY METADATA AND LIFECYCLE REFINEMENT IMPLEMENTED

### Previous verification

- Backend compilation succeeded.
- 507 Java source files compiled using Java 17.
- Website TypeScript compilation succeeded.
- Mobile TypeScript compilation succeeded.
- No unit or integration tests executed.
- Stage 3.11.6.2 targeted source inspection completed.

### Modified files

Backend:
- analytics/dto/response/AnalyticsCategoryStatisticsResponse.java
- analytics/repository/AnalyticsAdminCategoryRepository.java
- analytics/admin/AnalyticsAdminCategoryService.java

Website and Android:
- src/analytics/integration/useAnalyticsCategoryVisit.ts

### Category response metadata

Added:
- parentId
- slug
- nameUz
- nameRu
- categoryActive

Existing statistics fields preserved.

### SQL implementation

- Reuses public.categories.
- Reuses public.category_translations.
- Uses LEFT JOIN to preserve historical category rows.
- Reads Uzbek and Russian category translations.
- Missing translations remain null.
- Missing category metadata remains null.
- Includes current parent category identifier.
- Includes current category activation state.
- Groups by category UUID and metadata.
- Preserves existing report pagination and ordering.
- Removes redundant subject_id projection from filtered CTE.
- Uses event subject identifier for distinct subject count.
- No recursive parent total aggregation introduced.
- No database migration introduced.

### Audit implementation

- Aggregate category reports now use existing
  CATEGORY_STATISTICS_VIEWED action.
- No new audit enum values introduced.
- Individual subject category reports continue using
  SUBJECT_PRODUCT_HISTORY_VIEWED.
- Dedicated subject category audit action remains pending.

### Category lifecycle implementation

- Reuses existing analyticsAppLifecycle singleton.
- Requires FOREGROUND lifecycle status.
- Requires visible document.
- Adds pageActive state.
- pagehide pauses and flushes category duration.
- pageshow resumes eligible category measurement.
- Lifecycle transitions trigger synchronization.
- Lifecycle subscription removed during cleanup.
- Existing account binding checks preserved.
- Existing 15-second checkpoint preserved.
- Existing category UUID validation preserved.

### Remaining limitations

- Category idle-time exclusion remains pending.
- Existing idle configuration is 30000ms.
- Existing activity check interval is 1000ms.
- Existing activity throttle is 500ms.
- Full activity clock public API must be inspected
  before integrating active duration accounting.
- StrictMode opening deduplication remains pending.
- Category impression deduplication remains pending.
- Category viewport accuracy remains pending.
- Category trends and transition reports remain pending.
- Category purchase attribution remains unavailable.
- Current category metadata is not a historical snapshot.
- SQL runtime verification remains pending.
- Final compilation after these changes remains pending.
- Android native runtime acceptance remains pending.
- ADMIN visual dashboard remains pending.

### Safety

- Five source files modified.
- All 15 documentation files updated.
- Database unchanged.
- Production unchanged.
- Analytics runtime activation unchanged.
- No backups created.
- No redundant tests executed.

## Analytics Stage 3.11.6.4 - 2026-12-08 12:09:39

Status: CATEGORY ACTIVE DURATION ACCOUNTING IMPLEMENTED

### Previous stage

- Stage 3.11.6.3 source implementation succeeded.
- Five source files updated.
- Category Uzbek and Russian names integrated.
- Category parent, slug and active status integrated.
- Category-specific aggregate audit action integrated.
- Website and Android lifecycle integration completed.
- All 15 documentation files updated.

### Modified files

- frontend/src/analytics/integration/useAnalyticsCategoryVisit.ts
- mobile/src/analytics/integration/useAnalyticsCategoryVisit.ts

### Implementation details

- Reuses existing analyticsActivityMonitor singleton.
- Imports monitor from activity/analyticsActivityMonitor.
- Uses activeDurationMs instead of raw elapsed wall time.
- Captures cumulative active duration at measurement start.
- Calculates active duration difference when pausing.
- Prevents negative duration through existing Math.max guard.
- Does not start duration measurement while monitor is STOPPED.
- Preserves existing 15-second checkpoint.
- Preserves existing category UUID validation.
- Preserves account, consent and session binding checks.
- Preserves foreground and document visibility requirements.
- No new activity listeners introduced.
- No new activity timers introduced.
- No keyboard values, text or coordinates collected.

### Existing activity configuration

- Idle timeout: 30000 milliseconds.
- Check interval: 1000 milliseconds.
- Activity throttle: 500 milliseconds.
- Existing configuration remains unchanged.

### Remaining limitations

- Activity monitor reset during a category visit may cause
  conservative duration loss.
- Activity monitor lifecycle ordering requires runtime acceptance.
- StrictMode and component remount deduplication remain pending.
- Product impression remount deduplication remains pending.
- Category viewport accuracy remains pending.
- Category trends and transitions remain pending.
- Category purchase attribution remains unavailable.
- SQL runtime acceptance remains pending.
- Android native runtime acceptance remains pending.
- ADMIN visual dashboard remains pending.
- Compilation after stages 3.11.6.3 and 3.11.6.4 is pending.

### Safety

- Two source files updated.
- All 15 documentation files updated.
- No database changes.
- No production changes.
- No analytics activation.
- No backups created.
- No redundant tests executed.

## Analytics Stage 3.11.6.6 - 2026-12-08 12:11:05

Status: DEDUPLICATION REFINEMENT IMPLEMENTED
Compilation: COMPILATION PASSED

### Previous stages

- Stage 3.11.6.3 implemented category metadata.
- Uzbek and Russian category names integrated.
- Parent category, slug and active status integrated.
- Aggregate category audit action updated.
- Foreground/background lifecycle integrated.
- Stage 3.11.6.4 implemented active duration accounting.
- Existing activity monitor reused.
- Existing 30000ms idle threshold preserved.
- Stage 3.11.6.5 inspected current Website and Android
  category, impression and UI binding implementations.
- AnalyticsTrackResult contract inspected.

### Modified files

- frontend/src/analytics/integration/useAnalyticsCategoryVisit.ts
- mobile/src/analytics/integration/useAnalyticsCategoryVisit.ts
- frontend/src/analytics/integration/useAnalyticsProductImpression.ts
- mobile/src/analytics/integration/useAnalyticsProductImpression.ts

### Category opening implementation

- Added React useRef opening state.
- Stores categoryId, bindingKey and attempt status.
- Attempt statuses: PENDING, RECORDED and FAILED.
- Pending attempts prevent concurrent duplicate submissions.
- INSERTED and DUPLICATE are treated as queue acceptance.
- Other SDK results are treated as failed attempts.
- Promise rejection marks the current attempt failed.
- Stale asynchronous results cannot overwrite newer attempts.
- Category change resets previous opening state.
- Disabled category tracking resets opening state.
- Binding changes produce a new opening attempt.
- Existing foreground and visibility guards preserved.
- Existing category UUID validation preserved.
- Existing 15-second checkpoint preserved.
- Failed openings can retry during subsequent synchronization.
- Duration measurement waits for recorded opening state.

### Product impression implementation

- Added React useRef impression state.
- Deduplication key includes binding, product and category.
- Invalid category UUID is normalized to null.
- Pending and recorded attempts block duplicate submissions.
- Failed attempts may retry on subsequent observer or
  lifecycle synchronization.
- Promise result is applied only to its original attempt.
- Existing IntersectionObserver preserved.
- Existing 50 percent visibility threshold preserved.
- Existing 1000ms visibility requirement preserved.
- Existing foreground and consent guards preserved.
- Existing observer, timer and subscription cleanup preserved.

### Compilation results

- Backend: SUCCESS
- Frontend: SUCCESS
- Mobile: SUCCESS

### Verification commands

- Maven -DskipTests compile.
- Frontend local tsc --noEmit.
- Mobile local tsc --noEmit.
- No dependency installation.
- No unit or integration tests executed.

### Remaining limitations

- React refs survive effect replay but not complete unmount.
- Full component remount may generate another impression.
- Cross-tab and cross-device deduplication not guaranteed.
- Queue acceptance does not prove server ingestion.
- Failed duration checkpoint delivery is not recovered here.
- Category opening acceptance is recognized on the next
  synchronization; initial active duration may be undercounted.
- Activity monitor resets may cause duration loss.
- Category viewport accuracy remains pending.
- Category trends and transition reports remain pending.
- Category purchase attribution remains unavailable.
- Historical category metadata is not snapshotted.
- SQL runtime verification remains pending.
- Native Android runtime acceptance remains pending.
- ADMIN visual dashboard remains pending.
- Stage 3.11 source closure requires review of results.

### Safety

- Four source files modified.
- All 15 project documentation files updated.
- Database unchanged.
- Production unchanged.
- Analytics runtime activation unchanged.
- No backups created.
- No redundant tests executed.

### Next stage

If all compilation checks succeed, review remaining
limitations and record Stage 3.11 source closure.

Then proceed to Stage 3.12 Chat and Support Analytics.

## Analytics Stage 3.11.7 - 2026-12-08 12:11:44

Status: CORE CATEGORY SOURCE IMPLEMENTATION CLOSED
Runtime acceptance: PENDING
Production activation: BLOCKED

### Final compilation evidence

- Stage 3.11.6.6 compilation passed.
- Backend BUILD SUCCESS.
- Java 17.
- 507 Java source files compiled.
- Maven compilation duration: 8.480 seconds.
- Compilation completed: 2026-12-08T12:11:00+03:00.
- Website TypeScript: SUCCESS.
- Android TypeScript: SUCCESS.
- Four source files updated in Stage 3.11.6.6.
- All 15 documentation files updated.
- Unit and integration tests not executed.

### Completed category implementation

- CATEGORY_OPENED.
- CATEGORY_VIEW_DURATION.
- Product impression category context.
- Product navigation category attribution.
- Synthetic category exclusion from card attribution.
- Category UUID validation.
- Existing category existence validation.
- Existing recursive product-category membership validation.
- Dedicated category event payload validation.
- Foreground/background lifecycle handling.
- Document visibility handling.
- Pagehide and pageshow handling.
- Active duration accounting.
- Existing 30000ms idle threshold.
- Existing 15000ms duration checkpoint.
- React effect replay deduplication.
- SDK queue result handling.
- Pending attempt protection.
- Stale asynchronous result protection.

### ADMIN category report

POST /api/admin/analytics/categories/report

- Date filter.
- Subject filter.
- Category filter.
- Channel filter.
- Pagination.
- Category opening count.
- Unique subjects.
- Unique sessions.
- Total measured active duration.
- Product impressions.
- Product openings.
- Unique products.
- First and last interaction timestamps.
- Uzbek and Russian category names.
- Parent category identifier.
- Category slug.
- Current category active status.
- Existing ADMIN authorization.
- Existing subject access protection.
- CATEGORY_STATISTICS_VIEWED aggregate audit action.
- No-store response policy.

### Remaining mandatory acceptance and refinements

- SQL execution against actual PostgreSQL schema.
- Category viewport accuracy.
- Full component remount deduplication.
- Cross-tab and cross-device deduplication.
- Failed duration checkpoint recovery.
- Initial active duration undercount.
- Activity monitor reset handling.
- Android native lifecycle acceptance.
- Category trends and transition reports.
- Recursive parent category aggregation.
- Historical category metadata semantics.
- Dedicated subject category audit action.
- ADMIN visual dashboard integration.
- Category purchase attribution requires authoritative
  commerce relationship design.
- End-to-end consent and privacy acceptance.
- Runtime event ingestion acceptance.

These items remain open and must not be marked complete
solely because compilation succeeded.

### Safety

- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- Existing business features preserved by design.
- No backups created.
- No additional compilation executed.
- No redundant tests executed.
- All 15 documentation files updated.

### Next stage

3.12 - Chat and Support Analytics.

Required privacy boundaries:

- Never collect message text.
- Never collect private conversation content.
- Never collect draft text or keyboard values.
- Never collect voice recordings.
- Never collect attachment contents.
- Never collect attachment URLs or filenames.
- Never collect authentication secrets.
- Successful message events must originate from
  authoritative committed backend operations.
- Failed or rolled-back operations must not generate
  successful message events.
- Existing chat and support functionality must remain intact.
- Existing consent and account isolation must be preserved.

## Analytics Stage 3.12.3.1 - 2026-12-08 12:16:18

Status: CHAT SERVER EVENT MIGRATION PREPARED
Database migration execution: PENDING

### Previous inspection

- Stage 3.12.2 targeted inspection completed.
- ChatService, ChatController, ChatMedia and ChatSocket inspected.
- Website and Android chat components extracted.
- Existing server event migration inspected.
- Chat messages use bigint identity identifiers.
- Analytics server events use UUID entity identifiers.
- Chat sendInternal uses owner, sender and request UUID
  uniqueness to prevent duplicate message insertion.
- Duplicate requests return existing messages.
- Newly inserted messages are distinguished from duplicates.
- Message deletion uses sender ownership and deleted_at guard.
- Reaction operations increment message revision.
- Current reaction update can increment revision even
  when the same emoji is submitted again.
- Existing attachments support IMAGE and VOICE.

### Created file

backend/src/main/resources/db/manual/
20270129_analytics_chat_events.sql

### Migration details

- Requires 20270128_analytics_server_events.sql.
- Replaces chk_analytics_server_event_kind constraint.
- Preserves all existing ORDER event combinations.
- Preserves all existing PAYMENT event combinations.
- Adds CHAT_MESSAGE entity type.
- Allows CHAT_MESSAGE_SENT.
- Allows CHAT_MESSAGE_DELETED.
- Allows CHAT_VOICE_SENT.
- Allows CHAT_ATTACHMENT_SENT.
- Adds CHAT_REACTION entity type.
- Allows CHAT_REACTION_ADDED.
- Preserves existing UUID entity_id column.
- Preserves existing unique business event constraint.
- Preserves existing foreign keys and indexes.
- Does not introduce private message payload columns.

### Planned backend integration

- Reuse existing server analytics infrastructure.
- Use deterministic UUID correlation for bigint messages.
- Use separate namespace for reaction operations.
- Count only genuine non-null reaction changes.
- Exclude ADMIN actions from customer behavioral analytics.
- Exclude reviewer accounts.
- Require existing analytics consent.
- Record only committed successful operations.
- Preserve existing activation boundary.
- Do not collect message text, drafts, emoji values,
  filenames, attachment URLs, audio or image contents.
- Do not modify existing chat API contracts.

### Remaining work

- Server repository and service allowlist extension.
- Deterministic identifier implementation.
- Transactional chat analytics adapter.
- ChatService integration.
- Reaction transition concurrency protection.
- Product support attribution.
- Server event recovery strategy.
- Website and Android chat lifecycle events.
- ADMIN chat statistics API.
- Compilation and runtime acceptance.

### Safety

- One SQL migration file created.
- All 15 documentation files updated.
- Migration not executed.
- Java source unchanged.
- Website source unchanged.
- Android source unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No backups created.
- No tests or compilation executed.

## Analytics Stage 3.12.3.2 - 2026-12-08 12:17:31

Status: CHAT SERVER EVENT ADAPTER SOURCE IMPLEMENTED

### Previous stage

- Stage 3.12.3.1 successfully completed.
- Manual migration 20270129_analytics_chat_events.sql created.
- Migration execution remains pending.
- Existing ORDER and PAYMENT constraints preserved.
- All 15 documentation files previously updated.

### Updated file

backend/src/main/java/uz/osonmarket/analytics/
repository/AnalyticsServerEventRepository.java

- Extended EventType enum after PAYMENT_CANCELLED.
- CHAT_MESSAGE_SENT maps to CHAT_MESSAGE.
- CHAT_MESSAGE_DELETED maps to CHAT_MESSAGE.
- CHAT_VOICE_SENT maps to CHAT_MESSAGE.
- CHAT_ATTACHMENT_SENT maps to CHAT_MESSAGE.
- CHAT_REACTION_ADDED maps to CHAT_REACTION.
- Existing insertion SQL unchanged.
- Existing registry enabled guard unchanged.
- Existing ON CONFLICT deduplication unchanged.
- Existing subject deletion behavior unchanged.

### Created file

backend/src/main/java/uz/osonmarket/analytics/
consent/AnalyticsChatEvents.java

### Adapter implementation

- Spring Component with constructor injection.
- Dependencies: AnalyticsServerEventService, UserRepository.
- Existing server-events.enabled property reused.
- Default activation remains false.
- Public isEnabled method added.
- Public afterCommit method accepts user UUID,
  bigint message ID, revision, EventType,
  occurrence Instant and admin flag.
- Rejects disabled analytics, ADMIN actions,
  invalid IDs, negative revisions and null values.
- Explicit five-event allowlist.
- Requires active transaction and synchronization.
- Requires existing ACTIVE USER account.
- Excludes reviewer test accounts using
  isReviewerTestAccount.
- Deterministic UUID.nameUUIDFromBytes with UTF-8.
- Message namespace:
  osonmarket:analytics:chat:message:v1:
- Message correlation uses user UUID and message ID.
- Reaction namespace:
  osonmarket:analytics:chat:reaction:v1:
- Reaction correlation additionally uses revision.
- Existing unique entity_type/entity_id/event_type
  constraint provides event deduplication.
- Registers TransactionSynchronization.afterCommit.
- Reuses AnalyticsServerEventService.record.
- Existing REQUIRES_NEW transaction, activation
  boundary and consent validation remain unchanged.
- Runtime exceptions logged by exception class only.
- No message content, filename, emoji value,
  attachment bytes or private draft stored.

### Limitations and remaining work

- Adapter is not yet connected to ChatService.
- Reaction revision alone does not establish
  a genuine reaction transition.
- Same-emoji submissions must not be counted.
- Reaction transition concurrency protection pending.
- User lookup currently occurs inside business
  transaction; failure isolation requires review.
- Post-commit account eligibility race requires review.
- Deterministic UUID is pseudonymous correlation,
  not anonymous data.
- Server event recovery strategy remains pending.
- Product support attribution remains pending.
- SQL runtime verification remains pending.
- Backend compilation deferred until integration.

### Safety

- Java files created: 1.
- Java files updated: 1.
- All 15 documentation files updated.
- ChatService unchanged.
- Existing chat API and WebSocket unchanged.
- Website and Android unchanged.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No backups created.
- No tests executed.
- No compilation executed.

## Analytics Stage 3.12.4.1 - 2026-12-08 12:18:20

Status: CHAT MESSAGE SERVER EVENTS SOURCE IMPLEMENTED

### Previous stage

- Stage 3.12.3.2 successfully completed.
- AnalyticsChatEvents adapter created.
- Five server event enum values added.
- Deterministic UUID correlation implemented.
- All 15 documentation files updated.
- Compilation deferred.
- Database migration not executed.

### Modified files

- backend/src/main/java/uz/osonmarket/chat/ChatService.java
- backend/src/main/java/uz/osonmarket/analytics/consent/AnalyticsChatEvents.java

### ChatService dependency integration

- Added AnalyticsChatEvents import.
- Added AnalyticsServerEventRepository.EventType import.
- Added final analyticsChatEvents field.
- Extended existing constructor injection.
- Existing JdbcTemplate, UserRepository, event publisher,
  EntityManager and CatalogTreeService preserved.

### sendInternal integration

- Integration placed immediately after saved.get(0).
- Existing duplicate request return branch preserved.
- Only newly inserted messages register analytics.
- ADMIN actions excluded.
- Disabled analytics performs no adapter registration.
- CHAT_MESSAGE_SENT registered for new customer messages.
- CHAT_VOICE_SENT registered for VOICE media.
- CHAT_ATTACHMENT_SENT registered for IMAGE media.
- Media comparisons are case-insensitive.
- Voice and image events are subsets of total messages.
- Shared occurrence Instant used for related events.
- Message revision zero used for non-reaction events.
- Existing product reply path automatically participates
  in general message counting through sendInternal.
- Product-specific attribution remains pending.
- Existing WebSocket and push event publishing preserved.
- Existing response and duplicate request behavior preserved.

### delete integration

- Existing changed method result assigned to local Message.
- Existing UPDATE SQL unchanged.
- Existing owner and sender authorization unchanged.
- Existing deleted_at IS NULL guard unchanged.
- CHAT_MESSAGE_DELETED registered only after successful update.
- Failed or repeated deletion does not register success.
- Original Message return contract preserved.
- Existing MESSAGE_UPDATED publishing preserved.

### Adapter transaction isolation refinement

- Removed account eligibility query from registration phase.
- Moved account eligibility query into afterCommit callback.
- ACTIVE USER role remains required.
- Reviewer accounts remain excluded.
- Account eligibility exceptions handled after business commit.
- Existing AnalyticsServerEventService.record reused.
- Existing REQUIRES_NEW analytics transaction preserved.
- Existing activation boundary and consent checks preserved.
- No private message payload passed to analytics.

### Remaining limitations

- Post-commit user lookup transaction context requires review.
- Account eligibility race remains possible.
- Chat reaction integration remains pending.
- Genuine reaction transition detection remains pending.
- Media type runtime mapping requires acceptance.
- Server event recovery remains pending.
- Product-specific support attribution remains pending.
- Existing message and media counts must not be summed
  as independent total message counts.
- SQL migration execution remains pending.
- Backend compilation remains pending.
- Runtime acceptance remains pending.

### Safety

- Two Java source files updated.
- All 15 documentation files updated.
- No existing chat SQL changed.
- No message text, draft, emoji value, media bytes,
  filename or attachment URL collected by analytics.
- Database unchanged.
- Production unchanged.
- Website and Android unchanged.
- Analytics activation unchanged.
- No backups created.
- No compilation or tests executed.

## Analytics Stage 3.12.4.2 - 2026-12-08 12:18:58

Status: CHAT REACTION SOURCE IMPLEMENTED

### Previous stage

- Stage 3.12.4.1 successfully completed.
- CHAT_MESSAGE_SENT integrated.
- CHAT_MESSAGE_DELETED integrated.
- CHAT_VOICE_SENT integrated.
- CHAT_ATTACHMENT_SENT integrated.
- Duplicate message request guard preserved.
- Account eligibility lookup moved after commit.
- Two Java files updated.
- All 15 documentation files updated.
- Compilation deferred.

### Modified file

backend/src/main/java/uz/osonmarket/chat/ChatService.java

### Modified method

react(Actor actor, UUID requested, long messageId, String emoji)

### Exact implementation

- Preserved existing owner authorization.
- Preserved existing supported reaction validation.
- Preserved existing dynamic reaction column selection.
- Added trackReaction boolean.
- Requires non-ADMIN actor.
- Requires non-null emoji.
- Requires enabled server analytics.
- Reads previous user_reaction only when tracking is enabled.
- Uses SELECT FOR UPDATE inside existing transaction.
- Locks the existing non-deleted message row.
- Uses owner_id and message ID as query restrictions.
- Compares previous reaction with requested reaction
  using java.util.Objects.equals.
- Same reaction submission is not counted.
- Reaction removal is not counted as addition.
- Changing one reaction to another is counted.
- Removing and subsequently adding a reaction is counted.
- Preserves original UPDATE statement.
- Preserves original revision increment behavior.
- Preserves existing changed method.
- Preserves MESSAGE_UPDATED WebSocket publishing.
- Preserves existing Message response.
- Registers CHAT_REACTION_ADDED only after successful update.
- Uses committed message revision for deterministic
  reaction event correlation.
- Uses existing AnalyticsChatEvents.afterCommit adapter.
- Existing consent and reviewer exclusion remain required.
- Rolled-back transactions do not produce success events.

### Privacy

- Emoji value is used only for local business comparison.
- Emoji value is not passed to analytics.
- Message content is not passed to analytics.
- Attachment contents are not passed to analytics.
- No new private payload fields introduced.

### Disabled analytics behavior

- No additional reaction lookup when analytics is disabled.
- No additional row lock when analytics is disabled.
- Existing reaction update and response remain unchanged.

### Server event coverage

Source integration: 5 of 5 registered chat server events.

- CHAT_MESSAGE_SENT
- CHAT_MESSAGE_DELETED
- CHAT_VOICE_SENT
- CHAT_ATTACHMENT_SENT
- CHAT_REACTION_ADDED

### Remaining limitations

- Backend compilation remains pending.
- Message revision accessor requires compilation verification.
- PostgreSQL concurrency behavior requires runtime acceptance.
- Additional reaction query failure can affect the
  business transaction when analytics is enabled.
- Post-commit eligibility lookup isolation remains pending.
- Server event recovery remains pending.
- Chat analytics migration execution remains pending.
- Product support attribution remains pending.
- Website and Android chat events remain pending.
- ADMIN chat statistics report remains pending.
- Production activation remains blocked.

### Safety

- One Java source file updated.
- All 15 documentation files updated.
- Existing chat API contract preserved by design.
- Existing reaction UPDATE SQL preserved.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No backups created.
- No tests or compilation executed.

## Analytics Stage 3.12.4.3 - 2026-12-08 12:19:29

Status: CHAT ELIGIBILITY TRANSACTION ISOLATION IMPLEMENTED

### Previous stage

- Stage 3.12.4.2 successfully completed.
- All five chat server events integrated at source level.
- Same reaction submissions excluded.
- Reaction removals excluded.
- Genuine non-null reaction changes included.
- SELECT FOR UPDATE concurrency guard implemented.
- Original reaction UPDATE and revision behavior preserved.
- All 15 documentation files updated.
- Compilation remains deferred.

### Created file

backend/src/main/java/uz/osonmarket/analytics/
consent/AnalyticsChatEligibility.java

- Spring Service with constructor injection.
- UserRepository dependency.
- Public isEligible(UUID userId) method.
- REQUIRES_NEW transaction propagation.
- Read-only transaction.
- Five-second transaction timeout.
- Null user ID rejected.
- Requires USER role.
- Requires ACTIVE status.
- Reviewer test accounts excluded.
- Does not collect or return private profile information.

### Updated file

backend/src/main/java/uz/osonmarket/analytics/
consent/AnalyticsChatEvents.java

- Removed direct UserRepository dependency.
- Added AnalyticsChatEligibility dependency.
- Updated constructor and final field.
- Replaced direct user lookup in afterCommit callback.
- Calls eligibility.isEligible(userId).
- Eligibility lookup now uses independent transaction.
- Existing exception isolation preserved.
- Existing server event recording transaction preserved.
- Existing activation and consent guards preserved.
- Deterministic message and reaction UUIDs unchanged.
- No changes to event types or event payloads.

### Remaining limitations

- Eligibility and event insertion remain separate transactions.
- Account status changes between these transactions
  remain a possible race.
- Reaction SELECT FOR UPDATE remains inside
  the original business transaction.
- Reaction lookup failure isolation remains pending.
- Durable server event recovery remains pending.
- SQL migration execution remains pending.
- Compilation and runtime acceptance remain pending.
- Website and Android chat event integration pending.
- Product support attribution pending.
- ADMIN chat analytics report pending.

### Safety

- Java files created: 1.
- Java files updated: 1.
- All 15 documentation files updated.
- ChatService unchanged in this step.
- Chat API and WebSocket unchanged.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No backups created.
- No compilation or tests executed.

## Analytics Stage 3.12.5.2 - 2026-12-08 12:22:06

Status: CHAT VISIT CLIENT SOURCE IMPLEMENTED

### Previous stages

- Stage 3.12.4.3 completed.
- Chat eligibility lookup uses REQUIRES_NEW.
- Five backend chat server events integrated.
- Stage 3.12.5.1 inspection completed.
- Website and Android SupportChat inspected.
- Six registered client chat event types identified.

### Previous failed attempt

- Initial Stage 3.12.5.2 script stopped during preflight.
- Error: SupportChat anchor mismatch: frontend.
- The original const t = copy[language] anchor
  occurred in multiple components.
- No source files were written during the failed attempt.
- No documentation files were written.
- Database and production remained unchanged.
- Corrected anchor uses the complete SupportChat
  function declaration.
- Website and Android declarations were confirmed
  from the previous inspection report.
- Hook invocation is inserted immediately after
  the SupportChat function opening brace.
- Other components using the same translation
  constant remain unchanged.

### Created files

- frontend/src/analytics/integration/useAnalyticsChatVisit.ts
- mobile/src/analytics/integration/useAnalyticsChatVisit.ts

### Updated files

- frontend/src/components/SupportChat.tsx
- mobile/src/components/SupportChat.tsx

### Implementation

- Added useAnalyticsChatVisit hook.
- Uses existing analytics SDK.
- Uses existing analytics UI binding.
- Uses existing application lifecycle service.
- Lifecycle module directory resolved from source tree.
- Requires enabled customer SupportChat.
- Requires non-ADMIN actor.
- Requires visible chat and authenticated actor/token.
- Hook invocation:
  useAnalyticsChatVisit(!admin && visible && Boolean(actorId && token))
- Requires valid analytics binding.
- Requires visible document and FOREGROUND lifecycle.
- Emits CHAT_OPENED with CHAT screen code.
- Uses ref to prevent repeated opens during one effect.
- Invalidates stale account/session binding.
- Subscribes to analytics binding changes.
- Subscribes to application lifecycle changes.
- Subscribes to document visibility changes.
- Emits CHAT_CLOSED during effect cleanup only
  when previous analytics binding remains current.
- Removes subscriptions during cleanup.
- Background transition alone is not treated as
  an explicit chat close.
- Existing chat business behavior unchanged.
- Both platform source changes prepared before writing.
- All documentation paths checked before writing.

### Privacy

- No message content collected.
- No draft content collected.
- No keyboard values collected.
- No actor ID or token included in event payload.
- Existing SDK consent requirements preserved.
- ADMIN chat analytics excluded.

### Event integration coverage

Backend server events:

- CHAT_MESSAGE_SENT
- CHAT_MESSAGE_DELETED
- CHAT_VOICE_SENT
- CHAT_ATTACHMENT_SENT
- CHAT_REACTION_ADDED

Client events integrated at source level:

- CHAT_OPENED
- CHAT_CLOSED

Total source event coverage: 7 of 11.

### Remaining limitations

- Compilation remains pending.
- Queue insertion results not yet handled.
- React StrictMode effect replay may duplicate visits.
- Abrupt application termination can lose close events.
- Account/session changes may prevent close recording.
- Native lifecycle acceptance remains pending.
- CHAT_TYPING_STARTED pending.
- CHAT_TYPING_STOPPED pending.
- CHAT_DRAFT_CLEARED pending.
- CHAT_DRAFT_ABANDONED pending.
- Product support attribution pending.
- ADMIN chat statistics pending.
- Backend reaction transaction protection pending.
- Account eligibility race condition pending.
- Server event recovery pending.
- SQL migration execution pending.
- Production activation remains blocked.

### Safety

- TypeScript files created: 2.
- TSX files updated: 2.
- All 15 documentation files updated.
- Existing chat UI unchanged.
- Existing chat API unchanged.
- Existing WebSocket unchanged.
- Backend unchanged.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No backups created.
- No tests or compilation executed.

### Next stage

Stage 3.12.5.3:

- Chat typing started and stopped events.
- Draft cleared and abandoned events.
- Website and Android integration.
- Privacy-safe behavioral metadata only.
- Preserve existing chat functionality.

## Analytics Stage 3.12.5.3 - 2026-12-08 12:22:51

Status: CHAT TYPING AND DRAFT SOURCE IMPLEMENTED

### Previous stage

- Stage 3.12.5.2 successfully completed.
- Previous SupportChat anchor error corrected.
- Website and Android preflight passed.
- CHAT_OPENED and CHAT_CLOSED integrated.
- Two TypeScript hooks created across both platforms.
- Two SupportChat components updated.
- All 15 documentation files updated.
- Previous source event coverage: 7 of 11.

### Created files

- frontend/src/analytics/integration/useAnalyticsChatDraft.ts
- mobile/src/analytics/integration/useAnalyticsChatDraft.ts

### Updated files

- frontend/src/components/SupportChat.tsx
- mobile/src/components/SupportChat.tsx

### Exact integration anchors

- Added useAnalyticsChatDraft import.
- Added hook invocation after sending state declaration.
- Added analyticsDraft.change invocation at the
  beginning of changeDraft(value: string).
- Existing setDraft(value) remains unchanged.
- Existing WebSocket ACTIVITY frames remain unchanged.
- Existing typing timeout remains unchanged.
- Existing message submission behavior remains unchanged.

### Hook contract

useAnalyticsChatDraft(enabled, hasDraft, sending)

- Receives only boolean draft presence and sending state.
- Enabled only for visible authenticated customer chat.
- ADMIN excluded.
- Existing analytics UI binding required.
- Current account/session binding verified.
- Foreground lifecycle required for new typing activity.
- Visible document required for new typing activity.
- Existing analytics SDK and consent rules reused.

### CHAT_TYPING_STARTED

- Triggered by user draft change with non-empty content.
- Uses boolean draft presence only.
- One event per typing activity interval.
- Subsequent typing resets inactivity timer.
- No individual keyboard event tracking.

### CHAT_TYPING_STOPPED

- Triggered after 2000 milliseconds of inactivity.
- Matches existing chat presence timeout.
- Also triggered when draft becomes empty.
- Also triggered when sending starts.
- Also triggered on background or document hidden.
- Also triggered during chat cleanup.
- Existing typing flag prevents repeated stop events.

### CHAT_DRAFT_CLEARED

- Triggered by explicit changeDraft operation.
- Requires previous non-empty draft.
- Requires next empty draft.
- Requires previously observed customer draft editing.
- Programmatic setDraft clearing is not counted.
- Successful message send is not intentionally
  classified as draft clearing.

### CHAT_DRAFT_ABANDONED

- Provisional event recorded during chat cleanup.
- Requires previously observed draft editing.
- Requires non-empty draft.
- Suppressed while sending.
- Requires current account/session binding.
- Represents leaving chat with unsent draft.
- Does not prove permanent abandonment.
- Returning to the draft later remains possible.

### Privacy

- No raw message or draft text passed to analytics hook.
- No keyboard values collected.
- No text length collected.
- No emoji values collected.
- No clipboard contents collected.
- No media contents collected.
- No filenames or attachment URLs collected.
- No private draft persistence added.
- Only event type and CHAT screen code transmitted.
- Account/session invalidation clears local analytics state.

### Source coverage

Backend server events: 5 of 5.

Client events: 6 of 6.

Total chat event source integration: 11 of 11.

### Remaining limitations

- Source coverage does not establish runtime correctness.
- Backend and client compilation remain pending.
- Queue insertion result handling remains pending.
- StrictMode lifecycle replay requires acceptance.
- Abrupt process termination can lose final events.
- Draft abandonment is provisional.
- Sending and cleanup timing can suppress valid events.
- Programmatic draft restoration and emoji insertion
  coverage require review.
- Alternate chat entry points require verification.
- Product support attribution remains pending.
- ADMIN chat statistics API remains pending.
- Backend reaction SQL failure isolation remains pending.
- Account eligibility race remains pending.
- Server event recovery remains pending.
- SQL migration execution remains pending.
- Production activation remains blocked.

### Safety

- TypeScript files created: 2.
- TSX files updated: 2.
- All 15 documentation files updated.
- Existing chat design unchanged.
- Existing WebSocket protocol unchanged.
- Existing chat API unchanged.
- Backend unchanged.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No backups created.
- No tests or compilation executed.

### Next stage

Stage 3.12.6 - Product Support Analytics attribution.

## Analytics Stage 3.12.6.2 - 2026-12-08 12:24:01

Status: PRODUCT SUPPORT SQL MIGRATION PREPARED

### Inspection findings

- Stage 3.12.6.1 completed.
- Website and Android ProductSupportButton inspected.
- Existing product support navigation uses:
  /chat?thread=admin&product=<product UUID>
- SupportChat uses SEND_PRODUCT_REPLY.
- Existing duplicate request handling must remain unchanged.
- Existing AnalyticsChatEvents adapter uses afterCommit.
- Existing server event repository does not store product_id.
- Existing server event service does not accept product_id.

### Created migration

backend/src/main/resources/db/manual/20270130_analytics_chat_product_attribution.sql

### Schema decisions

- Added nullable UUID product_id to analytics_server_events.
- Product attribution permitted only for CHAT_MESSAGE_SENT
  with entity_type CHAT_MESSAGE.
- Existing ORDER and PAYMENT events remain unaffected.
- Existing ordinary chat events retain null product_id.
- Existing event deduplication constraint remains unchanged.
- Added partial index for product support reporting.
- No historical product attribution backfill.
- No product foreign key introduced.
- Historical analytics may retain product UUID after
  catalog product removal.
- Product validity must be established by backend
  authoritative product reply handling.
- Migration must run after existing server event
  and chat entity type migrations.

### Privacy

- Only catalog product UUID may be attributed.
- No private message text.
- No draft content.
- No attachment contents.
- No product snapshot contents.
- Existing consent and reviewer exclusion must remain.
- No analytics data collected by this migration preparation.

### Remaining work

- Extend AnalyticsServerEventRepository.
- Extend AnalyticsServerEventService.
- Extend AnalyticsChatEvents afterCommit adapter.
- Integrate authoritative product reply attribution
  into ChatService.
- Integrate product support button interaction separately.
- Expose product attribution through ADMIN reports.
- Verify migration ordering and SQL compatibility.
- Complete final compilation.
- Runtime acceptance remains pending.
- Production activation remains blocked.

### Safety

- SQL migration files created: 1.
- Java files changed: 0.
- TypeScript files changed: 0.
- Documentation files updated: 15.
- Migration not executed.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No backups created.
- No tests or compilation executed.

## Analytics Stage 3.12.6.3 - 2026-12-08 12:25:05

Status: BACKEND PRODUCT SUPPORT ATTRIBUTION SOURCE IMPLEMENTED

### Previous stage

- Stage 3.12.6.2 completed successfully.
- Migration 20270130_analytics_chat_product_attribution.sql
  prepared but not executed.
- Nullable product_id UUID column prepared.
- Product attribution constraint and partial index prepared.
- All 15 documentation files updated.

### Updated Java files

- analytics/repository/AnalyticsServerEventRepository.java
- analytics/consent/AnalyticsServerEventService.java
- analytics/consent/AnalyticsChatEvents.java
- chat/ChatService.java

### Repository changes

- Existing four-argument insert method preserved.
- Added five-argument insert overload with UUID productId.
- Existing method delegates with null productId.
- MANDATORY transaction requirement preserved.
- Non-null productId accepted only for CHAT_MESSAGE_SENT.
- Added product_id to INSERT column list.
- Added matching SQL placeholder and JDBC argument.
- Existing event registry enabled check preserved.
- Existing unique business event deduplication preserved.
- Existing deleteBySubject unchanged.

### Service changes

- Existing five-argument record method preserved.
- Added six-argument record overload with UUID productId.
- Existing method delegates with null productId.
- REQUIRES_NEW transaction annotations preserved.
- Product attribution restricted to CHAT_MESSAGE_SENT.
- Existing activation boundary preserved.
- Existing future timestamp rejection preserved.
- Existing reviewer exclusion preserved.
- Existing consent policy validation preserved.
- Existing consent row locking preserved.
- Product UUID passed to repository.

### Chat adapter changes

- Existing six-argument afterCommit method preserved.
- Added seven-argument overload with UUID productId.
- Existing method delegates with null productId.
- Existing enabled flag preserved.
- Existing ADMIN exclusion preserved.
- Existing event type allowlist preserved.
- Existing transaction synchronization preserved.
- Existing deterministic entity UUID preserved.
- Existing separate eligibility service preserved.
- Existing exception isolation preserved.
- Product UUID passed to server event service.

### ChatService changes

- Existing CHAT_MESSAGE_SENT registration extended
  with message.productId().
- Product UUID obtained from persisted message object.
- No new event type introduced.
- No additional event generated for the same message.
- Existing duplicate request return path unchanged.
- Existing message insertion unchanged.
- Existing WebSocket protocol unchanged.
- Existing product reply handling unchanged.
- Existing deletion and reaction analytics unchanged.

### Media classification correction

- Checked previous media classification expressions.
- ChatMedia.type represents MIME type, not message kind.
- Replaced old VOICE comparison with message.kind
  when old expression was present.
- Replaced old IMAGE comparison with message.kind
  when old expression was present.
- Media expressions corrected: 2.
- No changes to actual media upload or storage behavior.

### Compatibility

- Existing ORDER and PAYMENT Java callers preserved
  through original method signatures.
- Ordinary chat messages use null product attribution.
- SQL INSERT now requires the new product_id column.
- Migration must be applied before server analytics activation.
- Source compatibility does not establish runtime compatibility.
- No historical backfill introduced.

### Privacy

- Only catalog product UUID added to analytics context.
- No message text collected.
- No draft content collected.
- No attachment contents collected.
- No product snapshot contents collected.
- Existing consent deletion behavior preserved.
- Existing reviewer exclusion preserved.

### Remaining work

- Product Support button click analytics.
- ADMIN chat statistics API.
- ADMIN product attribution report.
- Admin event source product_id projection.
- Backend reaction SQL failure isolation.
- Account eligibility race condition review.
- Server event recovery strategy.
- Chat lifecycle and queue result handling.
- Final Java and TypeScript compilation.
- SQL migration compatibility and runtime acceptance.
- Production activation remains blocked.

### Safety

- Java files updated: 4.
- Documentation files updated: 15.
- All source modifications prepared before writing.
- All documentation paths checked before writing.
- Website unchanged.
- Android unchanged.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No backups created.
- No tests or compilation executed.

### Next stage

Stage 3.12.6.4 - Website and Android Product Support click analytics.

## Analytics Stage 3.12.6.4 - 2026-12-08 12:30:40

Status: PRODUCT SUPPORT CLICK SOURCE IMPLEMENTED

### Previous stage

- Stage 3.12.6.3 completed.
- Authoritative product support attribution implemented.
- Four backend Java files updated.
- Incorrect voice and image classification fixed.
- Product attribution migration remains unapplied.

### Previous failed attempts

- First attempt used incorrect event names:
  ELEMENT_CLICKED and ELEMENT_CLICK.
- Second attempt used incorrect element CHAT_OPEN.
- Third attempt searched the complete analytics
  directory but CHAT_OPEN was still absent.
- All three attempts stopped before source writing.
- No business code or database changes occurred.
- No documentation changes occurred during failures.

### Actual registry inspection

- frontend/src/analytics/registry/eventTypes.ts
  line 15: BUTTON_CLICKED belongs to INTERFACE.
- mobile/src/analytics/registry/eventTypes.ts
  line 15: BUTTON_CLICKED belongs to INTERFACE.
- frontend/src/analytics/ui/analyticsUiElementRegistry.ts
  line 31: PRODUCT_SUPPORT.
- mobile/src/analytics/ui/analyticsUiElementRegistry.ts
  line 31: PRODUCT_SUPPORT.
- Both analyticsScreenRegistry.ts files:
  PRODUCT_DETAIL.
- Backend AnalyticsElementRegistry.java:
  lines 324-326 map PRODUCT_SUPPORT to
  PRODUCT_DETAIL and AnalyticsElementKind.BUTTON.
- Backend CHAT_OPEN belongs to CHAT screen,
  not PRODUCT_DETAIL.
- AnalyticsRegistryValidator requires an element
  for BUTTON_CLICKED.
- Foundation SQL already registers BUTTON_CLICKED.
- No new registry or SQL changes required.

### Correct event contract

- Event type: BUTTON_CLICKED.
- Event family: INTERFACE.
- Screen: PRODUCT_DETAIL.
- Element: PRODUCT_SUPPORT.
- Element kind: BUTTON.
- Product context: product UUID.
- Registry mapping verified before source writing.

### Created files

- frontend/src/analytics/integration/analyticsProductSupport.ts
- mobile/src/analytics/integration/analyticsProductSupport.ts

### Updated files

- frontend/src/components/ProductSupportButton.tsx
- mobile/src/components/ProductSupportButton.tsx

### Exact implementation

- Added trackAnalyticsProductSupport(productId).
- Validate product UUID format.
- Resolve current analytics UI binding.
- Verify current account/session binding.
- Use existing analytics SDK.
- Track BUTTON_CLICKED with PRODUCT_DETAIL,
  PRODUCT_SUPPORT and productId.
- Catch synchronous and asynchronous analytics errors.
- Do not await analytics before navigation.
- Added helper import to ProductSupportButton.
- Converted onClick expression to block callback.
- Invoke helper before showSupportPageTransition.
- Preserve existing navigation route:
  /chat?thread=admin&product=<product UUID>
- Preserve encodeURIComponent(productId).
- Preserve existing transition behavior.
- Preserve button CSS, SVG and translations.
- Existing backend business behavior unchanged.

### Analytics semantics

- Product support button click is a client interaction.
- Does not prove successful chat opening.
- CHAT_OPENED remains a separate event.
- CHAT_MESSAGE_SENT remains server-authoritative.
- Product-attributed CHAT_MESSAGE_SENT represents
  successfully persisted product support messages.
- Repeated explicit clicks may be separate events.
- Click totals are not unique customer totals.
- Conversion requires subject-level correlation
  and explicit time-window rules.

### Privacy

- Only registered event codes and product UUID sent.
- No message text collected.
- No draft content collected.
- No attachment contents collected.
- No filenames or private URLs collected.
- No token or actor ID included in event payload.
- Existing analytics consent rules preserved.
- Existing account/session binding preserved.

### Remaining limitations

- Runtime ingestion acceptance pending.
- Backend catalog context validation at runtime pending.
- Queue insertion result does not block navigation.
- Repeated explicit clicks are not deduplicated.
- ADMIN exclusion depends on existing SDK eligibility.
- Product attribution migration not executed.
- ADMIN event source product projection pending.
- ADMIN chat statistics API pending.
- Backend reaction SQL failure isolation pending.
- Account eligibility race review pending.
- Server event recovery pending.
- Chat lifecycle refinements pending.
- Java and TypeScript compilation deferred
  to the final chat integration milestone.
- Runtime acceptance pending.
- Production activation remains blocked.

### Safety

- TypeScript files created: 2.
- TSX files updated: 2.
- Documentation files updated: 15.
- All source changes prepared before writing.
- Existing registry files unchanged.
- Existing support button design unchanged.
- Existing chat navigation unchanged.
- Backend unchanged.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No backup files created.
- No automated tests executed.
- No compilation executed.

### Next stage

Stage 3.12.7 - ADMIN Chat Analytics API
and Product Support reporting.

## Analytics Stage 3.12.7.2 - 2026-12-08 12:32:28

Status: ADMIN CHAT REPORT SOURCE IMPLEMENTED

### Previous completed stages

- Stage 3.12.6.4 successfully completed.
- Backend, Website and Android registry verified.
- BUTTON_CLICKED / PRODUCT_DETAIL / PRODUCT_SUPPORT.
- Product UUID included.
- Two TypeScript helpers created.
- Two TSX components updated.
- All 15 documentation files updated.
- Compilation deferred.
- Stage 3.12.7.1 targeted inspection completed.
- Existing event source, category report architecture,
  authorization, audit and server event contracts reviewed.

### Updated Java files

- repository/AnalyticsAdminEventSource.java
- enums/AnalyticsAdminAction.java

### Created Java files

- dto/request/AnalyticsChatReportRequest.java
- dto/response/AnalyticsChatStatisticsResponse.java
- dto/response/AnalyticsChatReportPage.java
- repository/AnalyticsAdminChatRepository.java
- admin/AnalyticsAdminChatService.java
- controller/admin/AnalyticsAdminChatController.java

### Unified event source

- Exclude five server-authoritative chat event types
  from client event source.
- Preserve existing six server-authoritative
  commerce event exclusions.
- Preserve UNION ALL column order.
- Detect analytics_server_events table existence.
- Detect server product_id column existence.
- Project actual server product_id when available.
- Fall back to NULL::uuid before migration.
- Preserve NULL server session, sequence, channel,
  language and other unavailable context.
- No artificial session or platform attribution.
- Existing consumers of unified event source can now
  receive product context from server chat events.

### Audit

- Added CHAT_STATISTICS_VIEWED.
- Reused SUBJECT_CHAT_STATISTICS_VIEWED.
- Existing ADMIN authorization preserved.
- Existing subject existence validation preserved.
- Existing ADMIN audit mechanism preserved.
- Audit database constraint compatibility remains
  subject to final verification.

### API

POST /api/admin/analytics/chat/report

Request fields:

- from: Instant.
- to: Instant.
- subjectId: optional UUID.
- productId: optional UUID.
- channel: optional WEB, APP or IOS.
- page: integer.
- size: integer.

Existing period and pagination validators reused.
Read-only transaction with 15-second timeout.
HTTP response Cache-Control: no-store.

### Report metrics

- Unique analytics subjects.
- Unique client sessions.
- Chat opened.
- Chat closed.
- Typing started.
- Typing stopped.
- Draft cleared.
- Draft abandoned.
- Messages sent.
- Messages deleted.
- Voice messages sent.
- Attachments sent.
- Reactions added.
- Product support button clicks.
- Product-attributed support messages.

### Repository implementation

- Reuse AnalyticsAdminEventSource.sql(jdbc).
- CTE source and filtered.
- Parameterized date, subject, product and channel filters.
- Inclusive start and exclusive end.
- PostgreSQL FILTER aggregate expressions.
- Separate summary and paginated product queries.
- Product rows grouped by product UUID.
- Sort by support messages, clicks and UUID.
- Fetch size plus one for hasMore.
- Long offset calculation.
- No chat content or attachment access.

### Response semantics

- summary contains filtered aggregate statistics.
- products contains paginated product statistics.
- page and size reflect validated request.
- hasMore indicates additional product rows.
- serverEventsIncluded indicates server table availability
  without a channel filter.
- serverProductAttributionAvailable indicates schema
  availability, not successful event collection.
- Server events have unknown channel.
- Channel filters therefore exclude server events.
- Server event totals must not be presented as
  platform-specific counts.
- Unique sessions exclude server events.
- Voice and attachment counts are subsets of sent messages.
- Do not sum subtype counts into total messages.
- Support clicks and sent messages are separate metrics.
- No unsupported conversion rate calculated.

### Privacy and security

- ADMIN authorization required.
- Subject-level report access audited.
- Aggregate report access audited.
- No message text returned.
- No drafts returned.
- No reaction emoji returned.
- No voice or attachment content returned.
- No filenames or private URLs returned.
- No credentials or tokens returned.

### Remaining limitations

- Java compilation pending.
- PostgreSQL query execution pending.
- New audit action database compatibility pending.
- Product names and historical product snapshots pending.
- Daily and hourly trend reports pending.
- Subject-level conversion correlation pending.
- Server platform attribution unavailable.
- Separate summary and product queries can observe
  different committed data during concurrent ingestion.
- Server event recovery and failure isolation pending.
- Chat lifecycle and queue result refinements pending.
- ADMIN frontend dashboard pending.
- Chat migrations remain unapplied.
- Runtime acceptance pending.
- Production activation remains blocked.

### Safety

- Java files created: 6.
- Java files updated: 2.
- Documentation files updated: 15.
- No backup files created.
- No compilation executed.
- No automated tests executed.
- Existing chat business operations unchanged.
- Website source unchanged.
- Android source unchanged.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.

### Next stage

Stage 3.12.8 - Final chat integration review,
remaining safety refinements and compilation.

## Analytics Stage 3.12.8.1 - 2026-12-08 12:33:39

Status: CHAT ANALYTICS COMPILATION PASSED

### Previous stage confirmation

- Stage 3.12.7.2 successfully implemented.
- All preflight checks passed.
- Six Java files created.
- Two Java files updated.
- All 15 documentation files updated.
- ADMIN chat report endpoint created:
  POST /api/admin/analytics/chat/report.
- All eleven chat event types included in report.
- Product support click and message metrics included.
- Server product projection updated.
- ADMIN authorization and audit integrated.
- Private chat content excluded.
- Database and production unchanged.

### Compilation

- Backend Maven compile with -DskipTests: PASSED.
- Website TypeScript --noEmit: PASSED.
- Android TypeScript --noEmit: PASSED.
- Existing local Maven installation reused.
- Existing local TypeScript installations reused.
- No automated test suites executed.
- No production build executed.
- No backup files created.

### Verification scope

- Java source compilation verified.
- Java imports and method signatures verified
  by compiler.
- Website TypeScript source compatibility verified.
- Android TypeScript source compatibility verified.
- Compilation does not establish runtime correctness.
- SQL queries were not executed against PostgreSQL.
- Database migrations were not executed.
- ADMIN endpoint runtime acceptance not performed.
- Actual chat event ingestion not verified.

### Remaining safety requirements

- Review chat reaction analytics failure isolation.
- Review account eligibility and consent race conditions.
- Review durable server event recovery.
- Review chat lifecycle and queue result handling.
- Verify new ADMIN audit action database compatibility.
- Verify chat event registry and migration compatibility.
- Verify product attribution SQL at runtime.
- Verify existing commerce analytics compatibility.
- Preserve unknown server platform attribution.
- Keep private chat content excluded.
- Keep analytics activation blocked until acceptance.

### Remaining reporting requirements

- Product names and historical snapshots.
- Daily and hourly trends.
- Subject-level support conversion correlation.
- ADMIN visual dashboard.
- Runtime and privacy acceptance.

### Safety

- Business source files unchanged by this stage.
- Documentation files updated: 15.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push performed.

### Next stage

Stage 3.12.8.2 - Remaining chat safety refinements
and source implementation closure review.

## Analytics Stage 3.12.8.3 - 2026-12-08 12:35:18

Status: CHAT LIFECYCLE SOURCE REFINED

### Previous verification

- Stage 3.12.8.1 compilation passed.
- Backend compiled 515 Java source files.
- Java release: 17.
- Maven BUILD SUCCESS.
- Backend compilation time: 9.848 seconds.
- Website TypeScript compilation passed.
- Android TypeScript compilation passed.
- All 15 documentation files updated.
- No automated test suites executed.
- Stage 3.12.8.2 targeted safety inspection completed.

### Audit schema inspection

- Reviewed AnalyticsAdminAuditService.java.
- Reviewed AnalyticsAdminAuditRepository.java.
- Audit writes use REQUIRES_NEW transaction.
- Audit repository stores action.name().
- Foundation migration defines action_code VARCHAR(64).
- No restrictive action enumeration constraint found
  in inspected analytics migration sources.
- CHAT_STATISTICS_VIEWED is compatible with the
  inspected source schema.
- Actual deployed database schema remains unverified.
- No new audit migration created.

### Updated source files

- frontend/src/analytics/integration/useAnalyticsChatVisit.ts
- mobile/src/analytics/integration/useAnalyticsChatVisit.ts

### Lifecycle implementation

- Replaced previous binding-only visit state.
- Added Visit type with binding, status, closed
  and closeRequested properties.
- Added PENDING, RECORDED and FAILED states.
- Added closeVisit helper.
- CHAT_OPENED is considered locally recorded only
  after INSERTED or DUPLICATE SDK result.
- Failed queue insertion permits another attempt.
- Added 15000 millisecond retry interval.
- Retry requires valid analytics binding,
  visible document and foreground application.
- Pending attempts are not repeated by the interval.
- CHAT_CLOSED is attempted only for a locally
  recorded CHAT_OPENED event.
- Closing during pending insertion requests a
  deferred close after successful insertion.
- Duplicate close attempts suppressed per Visit object.
- Current account and session binding checked.
- Promise rejection handled without propagating
  analytics errors into chat operations.
- Subscription and interval cleanup preserved.
- Backgrounding does not automatically close chat.

### Privacy

- No message text collected.
- No draft content collected.
- No voice recordings collected.
- No attachment contents collected.
- No reaction emoji collected.
- No private URLs or filenames collected.
- No new analytics payload fields introduced.

### Remaining limitations

- Local queue insertion is not backend confirmation.
- CHAT_CLOSED insertion result is not retried.
- Abrupt application termination can lose close events.
- Full remount and StrictMode replay can create
  additional visits.
- Cross-device visit deduplication remains pending.
- Draft abandonment remains provisional.
- Draft typing event queue results remain unverified.
- Chat reaction tracking performs an additional
  SELECT FOR UPDATE in the business transaction.
- Reaction query failure isolation remains pending.
- Server eligibility and consent race remains pending.
- Durable chat server event recovery remains pending.
- Deleted media and reaction history cannot be
  reconstructed reliably from current chat records.
- Chat product attribution migration remains unapplied.
- PostgreSQL runtime acceptance remains pending.
- ADMIN dashboard remains pending.
- Production activation remains blocked.

### Safety

- TypeScript files updated: 2.
- Java files unchanged.
- Documentation files updated: 15.
- Chat business operations unchanged.
- Existing UI design unchanged.
- No backup created.
- Compilation deferred until next combined milestone.
- No automated tests executed.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push performed.

### Next stage

Stage 3.12.8.4 - Backend reaction safety and
remaining chat source closure requirements.

## Analytics Stage 3.12.8.4 - 2026-12-08 12:36:06

Status: CHAT REACTION SOURCE REFINED

### Previous stage confirmation

- Stage 3.12.8.3 successfully implemented.
- Website and Android preflight checks passed.
- Two chat lifecycle TypeScript files updated.
- CHAT_OPENED queue result handling implemented.
- Failed opening retry implemented.
- Retry interval: 15000 milliseconds.
- CHAT_CLOSED guarded by recorded opening.
- Pending opening closure handled.
- All 15 documentation files updated.
- Compilation deferred.

### Updated source

backend/src/main/java/uz/osonmarket/chat/ChatService.java

Method: react(Actor actor, UUID requested,
long messageId, String emoji).

### Previous implementation

- Separate SELECT FOR UPDATE retrieved previous reaction.
- Separate UPDATE modified the reaction.
- Java compared previous and requested reaction.
- Additional database round trip was required.

### New implementation

- Preserve existing trackReaction eligibility guard.
- Introduce local ReactionResult record.
- Use one PostgreSQL statement for tracked reactions.
- previous MATERIALIZED CTE locks the target row.
- updated CTE modifies user_reaction and revision.
- IS DISTINCT FROM detects actual reaction changes.
- NULL-safe reaction comparison.
- Return updated message and reaction_changed flag.
- Preserve owner, message ID and deletion checks.
- Preserve NOT_FOUND response.
- Preserve changed() message publication.
- Preserve revision increment.
- Preserve after-commit analytics registration.
- Preserve deterministic reaction event deduplication.
- Preserve original UPDATE branch when tracking
  is disabled, actor is ADMIN or emoji is NULL.
- No reaction emoji added to analytics payload.
- No new database tables or columns required.

### Important limitations

- PostgreSQL CTE runtime execution remains unverified.
- Tracked reaction branch still uses a modified
  business SQL statement.
- Complete analytics failure isolation is not proven.
- Java compilation alone cannot verify SQL correctness.
- Durable server event recovery remains pending.
- Eligibility and consent race remains pending.
- Historical reaction transitions cannot be
  reconstructed reliably from existing chat rows.
- Production activation remains blocked.

### Safety

- Java files updated: 1.
- Documentation files updated: 15.
- Website source unchanged.
- Android source unchanged.
- No backup created.
- No automated tests executed.
- Compilation deferred.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push performed.

### Next stage

Stage 3.12.8.5 - Remaining server event safety,
final compilation and chat source closure.

## Analytics Stage 3.12.8.5 - 2026-12-08 12:37:14

Status: CORE CHAT SOURCE IMPLEMENTATION CLOSED
Runtime acceptance: PENDING
Production activation: BLOCKED

### Previous stage confirmation

- Stage 3.12.8.4 successfully implemented.
- All preflight checks passed.
- ChatService.java react method updated.
- Separate reaction SELECT and UPDATE consolidated
  into a single PostgreSQL CTE statement.
- NULL-safe reaction comparison implemented.
- Original disabled and ADMIN branches preserved.
- After-commit event registration preserved.
- Reaction content excluded from analytics.
- All 15 documentation files updated.

### Final compilation

- Backend Maven compile with -DskipTests: PASSED.
- Website TypeScript --noEmit: PASSED.
- Android TypeScript --noEmit: PASSED.
- No automated test suites executed.
- No production build executed.
- No backup files created.

### Stage 3.12 implemented event coverage

Client events:

- CHAT_OPENED
- CHAT_CLOSED
- CHAT_TYPING_STARTED
- CHAT_TYPING_STOPPED
- CHAT_DRAFT_CLEARED
- CHAT_DRAFT_ABANDONED

Server-authoritative events:

- CHAT_MESSAGE_SENT
- CHAT_MESSAGE_DELETED
- CHAT_VOICE_SENT
- CHAT_ATTACHMENT_SENT
- CHAT_REACTION_ADDED

Additional interface event:

- BUTTON_CLICKED
- Screen: PRODUCT_DETAIL
- Element: PRODUCT_SUPPORT
- Product UUID included.

All eleven planned chat event types have source
integrations. Runtime delivery is not yet verified.

### Backend implementation

- AnalyticsChatEvents adapter created.
- AnalyticsChatEligibility service created.
- Existing server event repository extended.
- Existing server event service extended.
- ChatService send, delete and react integrated.
- Successful business transactions register
  after-commit analytics callbacks.
- Duplicate message requests do not create
  additional successful send events.
- Deterministic message and reaction UUIDs used.
- Reaction revision included in deduplication identity.
- Voice and image classification uses message.kind().
- Product support attribution uses persisted product UUID.
- ADMIN and reviewer test accounts excluded
  through existing eligibility checks.
- Existing analytics consent checks preserved.

### Manual migrations

- 20270129_analytics_chat_events.sql
- 20270130_analytics_chat_product_attribution.sql

Both migrations remain unapplied.

The product attribution migration must be applied
before enabling server event inserts that reference
analytics_server_events.product_id.

### Website and Android

- SupportChat lifecycle integrated.
- CHAT_OPENED queue result handling implemented.
- PENDING, RECORDED and FAILED states introduced.
- Opening retry interval: 15000 milliseconds.
- Closing guarded by recorded opening.
- Pending opening closure handled.
- Current account/session binding checked.
- Draft and typing metadata integrated.
- ProductSupportButton analytics integrated.
- Existing support navigation and design preserved.

### ADMIN reporting

POST /api/admin/analytics/chat/report

- AnalyticsChatReportRequest
- AnalyticsChatStatisticsResponse
- AnalyticsChatReportPage
- AnalyticsAdminChatRepository
- AnalyticsAdminChatService
- AnalyticsAdminChatController

Report supports:

- Date range.
- Subject UUID.
- Product UUID.
- Optional WEB, APP or IOS channel.
- Pagination.
- Aggregate chat statistics.
- Product support statistics.
- Unique subjects and client sessions.
- Server event availability metadata.
- Server product attribution availability metadata.

Audit actions:

- CHAT_STATISTICS_VIEWED
- SUBJECT_CHAT_STATISTICS_VIEWED

Unified event source projects server product UUID
when the database column exists.

Server events have unknown channel and session.
Channel-specific reports exclude those events.
No artificial platform attribution introduced.

### Privacy requirements

- No private message text.
- No draft text.
- No keyboard values.
- No voice recordings.
- No attachment contents.
- No reaction emoji.
- No private filenames or URLs.
- No credentials or tokens in analytics payloads.
- Existing consent and account isolation preserved.

### Mandatory unresolved activation blockers

1. Durable server event recovery:

   After-commit callbacks are not a durable outbox.
   Process termination or database failure can lose
   successfully committed chat analytics events.

   Deleted media and historical reaction transitions
   cannot be reconstructed reliably from current rows.

   Design and implement consent-aware durable recovery
   before production activation. Do not invent missing
   historical events or claim complete event delivery.

2. Eligibility and consent race:

   Account eligibility is checked separately from
   the analytics event persistence transaction.

   Review account deletion, blocking, reviewer status
   changes and consent revocation concurrency.

3. Reaction SQL runtime safety:

   Consolidated PostgreSQL CTE requires execution
   verification against the actual database schema.

   Compilation does not prove SQL correctness.
   Analytics-enabled business SQL failure isolation
   remains unproven.

4. Client lifecycle reliability:

   CHAT_CLOSED queue failures are not retried.
   Abrupt application termination can lose closures.
   StrictMode replay and full remount may create
   additional visits.
   Cross-device deduplication remains unresolved.
   Draft abandonment remains provisional.

5. Database and API acceptance:

   Apply migrations only with explicit authorization.
   Verify server event constraints.
   Verify product attribution inserts.
   Verify ADMIN audit action persistence.
   Verify ADMIN report queries.
   Verify existing commerce report compatibility.
   Verify category report SQL compatibility.
   Verify consent revocation and data deletion.
   Verify Website and Android event ingestion.

### Remaining ADMIN dashboard requirements

- Product names and historical product snapshots.
- Daily and hourly trends.
- Subject-level support conversion correlation.
- Visual ADMIN chat analytics dashboard.
- Explicit distinction between unavailable metrics
  and measured zero values.
- No misleading platform-specific server totals.

### Closure decision

Core chat source integration is closed for the
current development sequence.

This is not full functional acceptance.
Unresolved safety requirements remain mandatory.
Production activation remains blocked.

### Safety

- Documentation files updated: 15.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push performed.
- No backup files created.

### Next stage

Stage 3.13 - Advertisement Analytics.

Preserve all existing advertisement functionality,
audience restrictions, reviewer test accounts,
UZ/RU localization, popup timers and current
advertisement statistics.

## Stage 3.13.3 - Advertisement analytics database foundation

Date: 2026-12-08 12:40:05 +03:00
Status: SOURCE IMPLEMENTED; MIGRATION NOT APPLIED.

### Inspection findings

- Existing useAdvertisementStatistics implementation
  exists in website and Android.
- Existing impression threshold: 50 percent visibility
  continuously for at least 1000 milliseconds.
- Existing visibility checks include document visibility,
  ancestor styles, aria-hidden and center-point occlusion.
- Existing impression and click UUIDs are preserved.
- Existing click recording requires an impression request.
- Existing backend advertisement statistics validate
  advertisement visibility, placement and audience.
- Existing statistics distinguish guest and authenticated
  visitors and store audience mode.
- Existing advertisement statistics are independent from
  the new consent-based analytics system.
- AnalyticsEventRequest and analytics_events did not
  contain dedicated advertisement context fields.

### Created migration

backend/src/main/resources/db/manual/
20270131_analytics_advertisement_context.sql

### Exact schema changes

- analytics_events.advertisement_id UUID.
- analytics_events.advertisement_placement VARCHAR(32).
- Constraint chk_analytics_advertisement_context.
- Index idx_analytics_advertisement_events.
- Advertisement context required for all six registered
  advertisement analytics event types.
- Advertisement context forbidden for unrelated events.
- Allowed placements match existing storefront API:
  HOME_BANNER, BETWEEN_CATEGORIES, BETWEEN_PRODUCTS,
  PRODUCT_DETAIL, HOME_POPUP, SEARCH_RESULTS.
- No foreign key to advertisements: historical analytics
  UUIDs may survive advertisement removal.
- Backend authoritative validation remains mandatory.
- No existing advertisement tables changed.
- No historical data backfill performed.

### Pending

- Check existing analytics rows before migration execution.
- Existing advertisement events without context would
  prevent the new constraint from being installed.
- Extend Java request DTO and event repository.
- Extend website and Android analytics payloads.
- Validate advertisement identity and placement.
- Exclude TEST_ONLY campaigns from customer analytics.
- Preserve reviewer and administrator exclusions.
- Integrate consent and account binding.
- Integrate impression, click, close and visible duration.
- Integrate video started and completed.
- Prevent hidden story and preloaded video tracking.
- Investigate image overlay click coverage.
- Add advertisement analytics reports.
- Keep legacy and consent-based statistics separate.
- Purchase attribution remains a separate pending feature.
- Compilation and runtime acceptance remain pending.

Database: UNCHANGED.
Production: UNCHANGED.
Analytics activation: UNCHANGED.
Tests: NOT EXECUTED.
Backups: NOT CREATED.

## Analytics Stage 3.13.4 - 2026-12-08 12:41:05 +03:00

Status: BACKEND ADVERTISEMENT PAYLOAD SOURCE IMPLEMENTED
Advertisement event ingestion: BLOCKED
Compilation: DEFERRED

### Previous stage confirmation

- Stage 3.13.3 successfully implemented.
- Migration created:
  20270131_analytics_advertisement_context.sql.
- Advertisement UUID and placement columns prepared.
- Advertisement context constraint prepared.
- Advertisement event index prepared.
- Existing advertisement statistics preserved.
- All 15 documentation files updated.
- Migration not applied.

### Updated Java source files

1. analytics/dto/request/AnalyticsEventRequest.java
2. AnalyticsEventValidator.java
3. analytics/repository/AnalyticsEventRepository.java

### Request DTO

- Added UUID advertisementId.
- Added String advertisementPlacement.
- Preserved all previous request fields.
- Preserved original 18-argument constructor.
- Original constructor delegates to canonical constructor
  with null advertisement context.
- Existing JSON requests without advertisement fields
  remain structurally compatible.
- Runtime JSON deserialization remains unverified.

### Validation

Added ADVERTISEMENT_EVENTS allowlist:

- ADVERTISEMENT_VIEWED
- ADVERTISEMENT_CLICKED
- ADVERTISEMENT_CLOSED
- ADVERTISEMENT_VIEW_DURATION
- ADVERTISEMENT_VIDEO_STARTED
- ADVERTISEMENT_VIDEO_COMPLETED

Added ADVERTISEMENT_PLACEMENTS allowlist:

- HOME_BANNER
- BETWEEN_CATEGORIES
- BETWEEN_PRODUCTS
- PRODUCT_DETAIL
- HOME_POPUP
- SEARCH_RESULTS

Added validateAdvertisementContext method.

- Advertisement UUID required for advertisement events.
- Valid advertisement placement required.
- Advertisement context forbidden on unrelated events.
- Unknown ADVERTISEMENT_ event types rejected.
- Unrelated product, category, variant, image, search,
  element and numeric context fields rejected.
- Advertisement duration must be positive.
- Maximum duration: 86400000 milliseconds.
- Duration forbidden for other advertisement event types.
- ADVERTISEMENT_CLOSED limited to HOME_POPUP.
- Existing event registry validation preserved.
- Existing server-only validation preserved.
- Existing event time and numeric validation preserved.

### Temporary fail-closed protection

All six advertisement events remain blocked by:

ADVERTISEMENT_ANALYTICS_NOT_READY

This protection must not be removed until authoritative
advertisement identity, placement, audience, account,
format and eligibility validation is integrated.

Client-supplied advertisement UUID is not proof of
campaign eligibility.

### Repository

- Existing insertBatch method signature preserved.
- Original SQL retained for ordinary analytics batches.
- Added advertisement context batch detection.
- Added insertAdvertisementContextBatch method.
- New SQL inserts 21 fields with 21 parameters.
- Added advertisement_id and advertisement_placement.
- Existing event UUID and sequence deduplication preserved.
- Mixed batches can use extended insert after activation.
- Existing non-advertisement batches do not reference
  unapplied advertisement columns.
- Extended insert requires advertisement migration.
- No SQL executed against PostgreSQL.

### Privacy and business safety

- Existing advertisement API unchanged.
- Existing impression and click counters unchanged.
- Existing audience restrictions unchanged.
- Existing reviewer account behavior unchanged.
- Existing popup timer unchanged.
- No advertisement HTML content collected.
- No advertisement target URL collected.
- No private visitor identifiers copied from legacy
  advertisement statistics into analytics.
- Existing analytics consent requirements preserved.

### Remaining requirements

- Authoritative campaign and audience validation.
- TEST_ONLY campaign exclusion.
- Reviewer and administrator exclusion verification.
- Advertisement format validation for video events.
- Placement and platform compatibility.
- Delayed event handling after campaign expiry.
- Website and Android payload extension.
- SDK queue and transport field propagation.
- Advertisement lifecycle integrations.
- Advertisement reporting API.
- Purchase attribution.
- Migration execution and runtime acceptance.
- Final compilation.

### Safety

- Java source files updated: 3.
- Documentation files updated: 15.
- No backups created.
- No automated tests executed.
- Compilation deferred.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push performed.

### Next stage

Stage 3.13.5 - Authoritative advertisement validation
and Website/Android analytics payload integration.

## Analytics Stage 3.13.5.2 - 2026-12-08 12:43:29 +03:00

Status: WEBSITE AND ANDROID ADVERTISEMENT PAYLOAD
SOURCE IMPLEMENTED.

### Previous stage confirmation

- Stage 3.13.4 completed successfully.
- Java DTO extended with advertisement context.
- Legacy Java constructor preserved.
- Backend advertisement validation prepared.
- Repository extended with advertisement batch insert.
- Existing ordinary batch SQL preserved.
- Backend advertisement ingestion remains blocked.
- Three Java source files updated.
- All 15 documentation files updated.

### Source inspection

- Stage 3.13.5.1 inspection completed.
- Report:
  .local-reports/analytics/STAGE-3.13.5.txt
- Report size: 355786 bytes.
- SDK payload, queue, transport, backend ingestion
  and advertisement validation sources extracted.
- Website and Android analytics type, payload validator
  and queue validator sources were identical.
- AnalyticsEventInput derives from AnalyticsEvent
  through Omit.
- analyticsEventFactory.ts spreads input into the event.
- analyticsQueueValidator.ts explicitly reconstructs
  event fields and would otherwise discard new context.
- Existing persistent queue retains sanitized events.
- Existing API serializes batch body using JSON.stringify.
- No SDK or transport rewrite required for these fields.

### Exact updated files

Website:

- frontend/src/analytics/types/analytics.ts
- frontend/src/analytics/integrity/analyticsPayloadValidator.ts
- frontend/src/analytics/queue/analyticsQueueValidator.ts

Android:

- mobile/src/analytics/types/analytics.ts
- mobile/src/analytics/integrity/analyticsPayloadValidator.ts
- mobile/src/analytics/queue/analyticsQueueValidator.ts

### Analytics types

Added exported AnalyticsAdvertisementPlacement union:

- HOME_BANNER
- BETWEEN_CATEGORIES
- BETWEEN_PRODUCTS
- PRODUCT_DETAIL
- HOME_POPUP
- SEARCH_RESULTS

Extended AnalyticsEvent:

- advertisementId?: string
- advertisementPlacement?: AnalyticsAdvertisementPlacement

AnalyticsEventInput inherits both optional fields.

Existing event fields and batch interfaces preserved.

### Payload validation

Added ADVERTISEMENT_EVENTS allowlist:

- ADVERTISEMENT_VIEWED
- ADVERTISEMENT_CLICKED
- ADVERTISEMENT_CLOSED
- ADVERTISEMENT_VIEW_DURATION
- ADVERTISEMENT_VIDEO_STARTED
- ADVERTISEMENT_VIDEO_COMPLETED

Added ADVERTISEMENT_PLACEMENTS allowlist.

Added validateAdvertisementContext function.

- Advertisement UUID required for advertisement events.
- UUID validated using existing validateUuid helper.
- Placement required and checked against allowlist.
- Unknown ADVERTISEMENT_ events rejected.
- Advertisement context forbidden on unrelated events.
- Unrelated product, category, variant, image, search,
  element and numeric context fields rejected.
- Duration required for ADVERTISEMENT_VIEW_DURATION.
- Duration must be an integer from 1 to 86400000 ms.
- Duration forbidden on other advertisement events.
- ADVERTISEMENT_CLOSED restricted to HOME_POPUP.
- Existing general UUID, code, numeric, image and search
  validations preserved.

### Persistent queue

- Extended sanitizeQueueEntry event reconstruction.
- advertisementId retained when present.
- advertisementPlacement retained when present.
- Optional fields omitted for ordinary analytics events.
- Existing ordinary event object structure preserved.
- Existing UUID, sequence, registry and client-event
  validation preserved.
- No IndexedDB schema version change introduced.
- Existing owner isolation and transport unchanged.
- Actual persistent queue compatibility remains
  subject to runtime acceptance.

### Privacy

- No advertisement HTML collected.
- No advertisement URL collected.
- No image or video content collected.
- No visitor fingerprint collected.
- No legacy advertisement visitor identifier copied.
- Existing consent and account isolation preserved.
- Only campaign UUID and placement added.

### Remaining requirements

- Authoritative backend campaign validation.
- Campaign placement and format verification.
- TEST_ONLY audience exclusion.
- Reviewer and administrator exclusion verification.
- Historical and delayed campaign event handling.
- Screen and placement compatibility validation.
- Advertisement migration execution.
- Impression and click integration.
- Visible duration and popup closure integration.
- Video started and completed integration.
- ADMIN advertisement analytics report.
- Purchase attribution.
- Final compilation and runtime acceptance.

### Safety

- TypeScript source files updated: 6.
- Java source files unchanged.
- Documentation files updated: 15.
- Existing advertisement statistics unchanged.
- Existing advertisement UI unchanged.
- No advertisement events emitted by this stage.
- Backend advertisement ingestion remains blocked.
- No backup created.
- Compilation deferred.
- No automated tests executed.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push performed.

### Next stage

Stage 3.13.5.3 - Authoritative backend advertisement
campaign, placement, audience and format validation.

## Analytics Stage 3.13.5.3.2 - 2026-12-08 12:45:12 +03:00

Status: ADVERTISEMENT ELIGIBILITY SERVICE CREATED.
Ingestion integration: PENDING.
Compilation: DEFERRED.

### Previous stage confirmation

- Stage 3.13.5.2 completed successfully.
- Website and Android payload types extended.
- Payload validators extended.
- Persistent queue context preserved.
- Six TypeScript files updated.
- All 15 documentation files updated.

### Backend source inspection

- Actual advertising package:
  uz.osonmarket.advertising.admin.
- Existing AdvertisementVisibilityPolicy checks
  published status, schedule, channel, audience
  and placement.
- Existing AdvertisementStorefrontService resolves
  universal or localized creatives.
- Supported formats: IMAGE, VIDEO, HTML, PACKAGE.
- Existing advertisement statistics remain separate.
- Existing audience modes:
  DISABLED, TEST_ONLY, ALL_USERS.

### Created Java file

backend/src/main/java/uz/osonmarket/advertising/admin/
AdvertisementAnalyticsEligibility.java

### Service implementation

- Public Spring service.
- Constructor dependency injection.
- Read-only transactional allows method.
- Uses existing advertising repositories.
- Uses existing AdvertisementVisibilityPolicy.
- Uses existing UserRepository.
- No new advertising SQL introduced.
- No existing advertising source files modified.

### Exact eligibility method

allows(
    UUID userId,
    UUID advertisementId,
    String channelCode,
    String languageCode,
    String placementCode,
    String eventType,
    Instant occurredAt
)

### Account validation

- Authenticated user UUID required.
- Existing USER account required.
- ACTIVE status required.
- Reviewer accounts excluded.
- ADMIN accounts excluded.
- Guest accounts excluded from consent-based analytics.

### Campaign validation

- Existing advertisement required.
- Existing display settings required.
- ALL_USERS audience required.
- TEST_ONLY and DISABLED excluded.
- Audience update timestamp required.
- Audience update must precede event occurrence.
- Advertisement and display update timestamps
  must precede event occurrence.
- Future event timestamps rejected.
- Existing visibility policy checked at occurrence
  time and ingestion time.
- Existing platform and placement restrictions reused.
- Popup close event restricted to HOME_POPUP.

### Creative validation

- Supported language codes: uz and ru.
- Existing universal/localized content mode reused.
- Package locale resolved using existing package IDs.
- Package metadata and SHA-256 format checked.
- Package video events rejected.
- Non-package creative resolved using existing
  creative repository and locale.
- Creative update timestamp must precede event.
- Video events accepted only for VIDEO creatives.
- HTML creative checked using existing
  AdvertisementHtmlPublicationPolicy.
- Image/video creative media UUID required.

### Conservative historical event policy

- Delayed events are rejected when current campaign
  state no longer permits delivery.
- Delayed events preceding current campaign,
  display or creative updates are rejected.
- This prevents some incorrect historical attribution
  but may discard legitimate offline events.
- Immutable campaign revision history and trusted
  impression correlation remain pending.
- Current campaign state does not prove actual
  historical advertisement visibility.
- Package revision timestamp validation remains pending.
- Media ownership and MIME validation remain pending.

### Privacy and integration requirements

- No HTML content stored in analytics.
- No media content stored in analytics.
- No target URL stored in analytics.
- No email or private visitor identifier collected.
- Service userId must come from trusted authenticated
  analytics subject resolution, not client payload.
- Channel and language must come from the verified
  analytics session.
- Analytics consent must remain enforced by ingestion.
- No client-supplied account identity accepted.
- No analytics ingestion integration performed yet.
- ADVERTISEMENT_ANALYTICS_NOT_READY remains active.
- Campaign state concurrency and batch query
  optimization remain pending.

### Safety

- Java files created: 1.
- Existing Java files modified: 0.
- Documentation files updated: 15.
- Existing advertisement statistics unchanged.
- Existing advertisement delivery unchanged.
- Existing audience and popup behavior unchanged.
- No backups created.
- No automated tests executed.
- Compilation deferred.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push performed.

### Next stage

Stage 3.13.5.3.3 - Connect eligibility service
to analytics ingestion using verified session
channel, language and authenticated user identity.

## Analytics Stage 3.13.5.3.3 - 2026-12-08 12:46:27 +03:00

Status: AUTHORITATIVE ADVERTISEMENT INGESTION
SOURCE IMPLEMENTED.

Activation: DISABLED BY DEFAULT.
Compilation: DEFERRED.

### Previous stage confirmation

- Stage 3.13.5.3.2 completed successfully.
- AdvertisementAnalyticsEligibility created.
- Existing visibility policy reused.
- TEST_ONLY campaigns excluded by eligibility.
- ADMIN and reviewer accounts excluded by eligibility.
- Campaign, placement and creative checks prepared.
- All 15 documentation files updated.
- Compilation and runtime acceptance remain pending.

### Created Java file

analytics/validation/AnalyticsAdvertisementValidator.java

### Updated Java files

- AnalyticsEventIngestionService.java
- analytics/validation/AnalyticsEventValidator.java

### Configuration

Added configuration binding:

app.analytics.advertisement-events.enabled

Default value: false.

No application configuration file modified.
No environment variable modified.
No activation performed.

### Advertisement validator

- Injects JdbcTemplate.
- Injects AdvertisementAnalyticsEligibility.
- Injects default-disabled configuration flag.
- Filters advertisement events from the validated batch.
- Ordinary batches return without additional SQL.
- Advertisement batches rejected while flag is disabled.
- Uses ADVERTISEMENT_ANALYTICS_NOT_READY error.

### Trusted session context

Added private SessionContext record:

- UUID userId
- String channel
- String language

SQL joins:

- public.analytics_sessions
- public.analytics_subjects
- public.analytics_consents

Checks:

- Exact analytics session UUID.
- Exact analytics subject UUID.
- Session has not ended.
- Authenticated user UUID exists.
- Analytics consent is allowed.
- Exactly one session context must resolve.
- WEB and APP channels accepted.
- IOS excluded because no iOS client currently exists.

Actual account UUID is obtained from analytics_subjects.
Platform and language are obtained from analytics_sessions.
No client-supplied account identity accepted.

### Campaign eligibility

Each advertisement event is checked using:

AdvertisementAnalyticsEligibility.allows(
    userId,
    advertisementId,
    channel,
    language,
    advertisementPlacement,
    eventType,
    occurredAt
)

Rejected eligibility produces:

ADVERTISEMENT_EVENT_NOT_ELIGIBLE

Existing campaign visibility, audience, account,
creative and format rules are reused.

### Ingestion integration

- Added constructor dependency.
- Preserved existing rate limiter.
- Preserved existing active-session validation.
- Preserved existing batch validation.
- Added authoritative advertisement validation after
  batch validation and before registry validation.
- Preserved registry, search and catalog validators.
- Preserved search correlation.
- Preserved product snapshot handling.
- Preserved existing insert and deduplication flow.
- Preserved session touch and batch response.
- Advertisement validation runs before database insert.

### Structural validator

- Removed temporary unconditional advertisement block.
- Preserved advertisement UUID validation.
- Preserved placement allowlist.
- Preserved duration validation.
- Preserved unrelated-context restrictions.
- Authoritative rejection now occurs in ingestion.
- Default-disabled behavior remains enforced.

### Known limitations and activation blockers

- Advertisement migration remains unapplied.
- Java and TypeScript compilation remain pending.
- Existing constructor call sites must be checked
  during compilation and test compatibility review.
- Current consent policy-version enforcement and
  concurrent consent revocation must be verified.
- Campaign state may change during validation.
- Immutable campaign revision attribution is pending.
- Actual historical impressions cannot be proven
  using current campaign metadata alone.
- Session language may differ from creative language
  after a language change; runtime verification needed.
- Delayed legitimate events may be rejected.
- Eligibility currently runs per advertisement event.
- Mixed batches containing ineligible advertisements
  are rejected as a whole by existing batch semantics.
- Batch isolation and retry handling remain pending.
- Screen-to-placement mapping remains pending.
- Media ownership and package revision verification
  remain pending.
- Existing legacy advertisement statistics unchanged.
- Do not enable advertisement analytics until these
  activation blockers have been addressed.

### Privacy

- No email collected.
- No advertisement HTML stored.
- No media bytes stored.
- No target URLs collected.
- No visitor fingerprint collected.
- No legacy visitor identifier copied.
- Existing analytics subject and session isolation
  preserved in the ingestion flow.

### Safety

- Java files created: 1.
- Java files updated: 2.
- Documentation files updated: 15.
- Existing advertising business logic unchanged.
- Existing advertisement statistics unchanged.
- No backup created.
- No automated tests executed.
- Compilation deferred.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push performed.

### Next stage

Stage 3.13.6 - Website and Android advertisement
impression and click analytics integration.

## Analytics Stage 3.13.6.1 - 2026-12-08 12:47:24 +03:00

Status: ADVERTISEMENT IMPRESSION AND CLICK
SOURCE INTEGRATED.

Client advertisement analytics: DISABLED.
Backend advertisement analytics: DISABLED.
Compilation: DEFERRED.

### Previous stage confirmation

- Stage 3.13.5.3.3 completed successfully.
- Authoritative advertisement ingestion integrated.
- Authenticated account resolved from analytics subject.
- Platform and language resolved from analytics session.
- Consent and campaign eligibility checks integrated.
- Backend advertisement activation disabled by default.
- Ordinary analytics batch SQL unchanged.
- Existing advertisement statistics unchanged.
- All 15 documentation files updated.

### Created source files

- frontend/src/analytics/integration/analyticsAdvertisement.ts
- mobile/src/analytics/integration/analyticsAdvertisement.ts

### Updated source files

- frontend/src/services/useAdvertisementStatistics.ts
- mobile/src/services/useAdvertisementStatistics.ts

### Advertisement analytics adapter

Added constant:

ADVERTISEMENT_ANALYTICS_ENABLED = false

This is an intentional temporary activation gate.

Added AdvertisementAnalyticsBinding type derived
from resolveAnalyticsUiBinding.

Added captureAdvertisementAnalyticsBinding function.

- Returns null while advertisement analytics is disabled.
- Uses existing analytics UI binding.
- Isolates binding resolution exceptions.

Added trackAdvertisementAnalytics function.

Supported event types:

- ADVERTISEMENT_VIEWED
- ADVERTISEMENT_CLICKED

Arguments:

- Captured analytics binding.
- Event type.
- Advertisement UUID.
- Advertisement placement.

Checks current analytics binding before tracking.

Returns true only when analytics.track returns
INSERTED or DUPLICATE.

Returns false for disabled, invalid binding,
rejected tracking or runtime exception.

### Existing impression integration

Reused existing useAdvertisementStatistics hook.

Existing visibility qualification preserved:

- Intersection ratio at least 50 percent.
- Continuous visibility for at least 1000 ms.
- Document visibility.
- Connected DOM element.
- Ancestor hidden and aria-hidden checks.
- Display, visibility and opacity checks.
- Center-point occlusion check.
- Existing 250 ms visibility evaluation timer.

Analytics binding captured at qualified impression time.

New ADVERTISEMENT_VIEWED tracking is attempted after
the existing impression request reports success.

Additional checks:

- Captured analytics binding exists.
- Same tracking object remains current.
- Authentication epoch remains unchanged.
- No previous analytics impression promise exists.

Analytics impression result stored in analyticsViewed.

Existing legacy impression request, retry behavior,
timer cancellation and observer disconnect preserved.

### Existing click integration

Captured analytics binding at original click time.

Preserved existing checks:

- Advertisement ready.
- Document visible.
- Existing impression request.
- Existing click deduplication.
- Matching authentication epoch.

Existing legacy click request remains unchanged.

After successful legacy click request:

- Captured click binding must exist.
- Original impression binding must exist.
- Binding keys must match.
- Analytics impression promise must exist.
- Analytics click must not have been attempted before.
- Authentication epoch must remain unchanged.

ADVERTISEMENT_CLICKED is attempted only after
analytics impression reports INSERTED or DUPLICATE.

No new legacy advertisement API requests introduced.

### Privacy

- Existing consent-aware analytics SDK reused.
- Existing account/session binding reused.
- No raw legacy visitor UUID transferred.
- No legacy impression UUID transferred.
- No legacy click UUID transferred.
- No advertisement HTML transferred.
- No target URL transferred.
- No media content transferred.
- No additional guest tracking introduced.

### Known limitations

- Legacy HTTP success does not prove that a legacy
  statistics row was inserted.
- Current campaign metadata does not prove historical
  public audience eligibility.
- Trusted impression correlation remains pending.
- TEST_ONLY rejection must not cause unrelated
  analytics batch loss.
- Client gate remains disabled until these are resolved.
- Analytics impression and click attempts are
  deduplicated only within the existing tracking object.
- Failed analytics queue insertion is not retried
  independently by this adapter.
- Clicks before qualified impressions may be excluded.
- Consent granted after the original impression may
  not produce an analytics impression for that display.
- Cross-remount and cross-device deduplication pending.
- Actual Android native lifecycle verification pending.
- Image overlay click coverage remains pending.
- HTML and PACKAGE navigation coverage remains pending.
- Screen attribution not added by this stage.
- Visible duration, popup close and video events pending.
- Compilation and runtime acceptance pending.

### Safety

- TypeScript files created: 2.
- TypeScript files updated: 2.
- Documentation files updated: 15.
- Existing advertisement statistics preserved.
- Existing advertisement design preserved.
- Existing advertisement navigation preserved.
- Existing popup timing preserved.
- No additional IntersectionObserver created.
- No additional legacy statistics API request added.
- No backup created.
- No automated tests executed.
- Compilation deferred.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push performed.

### Next stage

Stage 3.13.6.2 - Advertisement image overlay
and navigation click coverage.

## Analytics Stage 3.13.6.2 - 2026-12-08 12:48:08 +03:00

Status: IMAGE ADVERTISEMENT NAVIGATION CLICK
SOURCE INTEGRATED.

Compilation: DEFERRED.
New advertisement analytics activation: DISABLED.

### Previous stage confirmation

- Stage 3.13.6.1 completed successfully.
- ADVERTISEMENT_VIEWED integrated.
- ADVERTISEMENT_CLICKED integrated.
- Website and Android adapters created.
- Existing visibility threshold preserved:
  50 percent for 1000 milliseconds.
- Existing consent-aware SDK reused.
- Account binding integrated.
- Two TypeScript files created.
- Two TypeScript files updated.
- All 15 documentation files updated.
- Client and backend advertisement analytics disabled.

### Source inspection

Inspected StorefrontAdvertisementCard.tsx
in Website and Android.

Both implementations contained:

- Existing useAdvertisementStatistics hook.
- Existing advertisement article element reference.
- Existing CTA navigation link.
- Existing CTA onClickCapture handler.
- Existing IMAGE overlay navigation link.
- Missing statistics handler for IMAGE overlay.

The IMAGE overlay used:

AdvertisementNavigationLink
className="oson-ad-image-link"

The existing CTA used:

onClickCapture={statistics.recordClick}

### Updated files

- frontend/src/components/StorefrontAdvertisementCard.tsx
- mobile/src/components/StorefrontAdvertisementCard.tsx

### Exact implementation

Wrapped only the existing IMAGE overlay
AdvertisementNavigationLink in a div.

Added:

style={{ display: 'contents' }}

Added:

onClickCapture={statistics.recordClick}

Preserved the existing navigation component.

Preserved:

- target
- language
- className
- ariaLabel
- canNavigate condition
- IMAGE format condition
- Existing CTA click handler
- Existing navigation behavior
- Existing advertisement rendering conditions

### Click tracking behavior

IMAGE overlay and CTA now use the same existing
statistics.recordClick function.

Existing impression requirement preserved.

Existing click deduplication preserved.

Existing authentication epoch validation preserved.

Existing legacy click UUID preserved.

Existing advertisement analytics adapter reused.

No separate analytics event directly emitted
by the card component.

No independent duplicate click handler added
to the existing CTA.

### Existing statistics behavior

Previously untracked IMAGE overlay clicks can now
be submitted through the existing statistics API.

This intentionally expands legacy click coverage.

Existing database schema and statistics API unchanged.

Existing click deduplication prevents the same
tracking object from counting repeated clicks
after a successful click request.

New consent-based analytics remains disabled.

### Design and navigation

- No CSS file modified.
- No new visual button introduced.
- No new target URL introduced.
- No advertisement text modified.
- No popup timing modified.
- No advertisement media component modified.
- display: contents avoids an additional layout box.
- Actual browser and Android rendering verification
  remains pending.

### Remaining limitations

- HTML iframe internal navigation not instrumented.
- PACKAGE iframe internal navigation not instrumented.
- Existing CTA for HTML and PACKAGE remains tracked.
- Internal creative interactions are not automatically
  treated as advertisement navigation clicks.
- No iframe security restrictions relaxed.
- No private HTML or ZIP content inspected at runtime.
- Existing legacy API success does not prove insertion.
- Trusted impression correlation remains pending.
- Clicks before qualified impressions may be excluded.
- Popup story navigation coverage remains pending.
- Visible duration and popup close analytics pending.
- Video analytics pending.
- Compilation and runtime acceptance pending.

### Safety

- TypeScript files updated: 2.
- Documentation files updated: 15.
- Java files unchanged.
- Existing advertisement API unchanged.
- Existing audience restrictions unchanged.
- Existing popup timer unchanged.
- No backups created.
- No automated tests executed.
- Compilation deferred.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push performed.

### Next stage

Stage 3.13.7 - Advertisement visible duration
and explicit popup closure analytics.

## Analytics Stage 3.13.7.1 - 2026-12-08 12:49:09 +03:00

Status: ADVERTISEMENT VISIBLE DURATION
SOURCE IMPLEMENTED.

Client activation: DISABLED.
Backend activation: DISABLED.
Compilation: DEFERRED.

### Previous stage confirmation

- Stage 3.13.6.2 completed successfully.
- IMAGE overlay click integration completed.
- Website and Android updated.
- Existing CTA tracking preserved.
- Existing click deduplication reused.
- Legacy click coverage extended.
- Navigation targets unchanged.
- CSS files unchanged.
- HTML and PACKAGE CTA preserved.
- Internal iframe tracking pending.
- All 15 documentation files updated.

### Updated files

Website:

- frontend/src/analytics/integration/analyticsAdvertisement.ts
- frontend/src/services/useAdvertisementStatistics.ts

Android:

- mobile/src/analytics/integration/analyticsAdvertisement.ts
- mobile/src/services/useAdvertisementStatistics.ts

### Adapter changes

Extended trackAdvertisementAnalytics event union:

- ADVERTISEMENT_VIEWED
- ADVERTISEMENT_CLICKED
- ADVERTISEMENT_VIEW_DURATION
- ADVERTISEMENT_CLOSED

Added optional durationMs parameter.

Duration field included only when supplied.

Added isAdvertisementAnalyticsEnabled function.

Existing default-disabled constant preserved.

Existing current-binding checks preserved.

ADVERTISEMENT_CLOSED is prepared in the adapter
but not yet connected to popup UI.

### Duration tracking state

Added impressionConfirmed boolean.

Added durationLastSample timestamp.

Added accumulatedDuration counter.

Added durationBindingKey.

Added flushDuration function.

Added sampleDuration function.

### Duration measurement

- Reuses existing visibility evaluation.
- Minimum 50 percent intersection ratio.
- Document visibility required.
- Connected DOM element required.
- Existing ancestor visibility checks preserved.
- Existing center-point occlusion check preserved.
- Uses performance.now monotonic timestamps.
- Uses existing 250 ms visibility evaluation.
- Timer intervals above 1000 ms are excluded.
- Prevents suspended timer gaps from being counted
  as continuous visible duration.
- Duration measured after analytics binding is captured
  by the qualified impression flow.
- Hidden intervals are not accumulated.
- Binding changes reset pending duration.
- Authentication epoch changes reset pending duration.
- Current analytics binding checked on each sample.

### Duration checkpoints

- Flush threshold: 15000 milliseconds.
- Duration flushed when advertisement becomes hidden.
- Duration flushed on pagehide.
- Duration flushed on effect cleanup.
- Duration converted to integer milliseconds.
- Positive duration required.
- Maximum individual duration payload: 86400000 ms.
- Existing analytics impression must have returned
  INSERTED or DUPLICATE before duration is submitted.
- Existing adapter verifies binding before tracking.
- No legacy duration API request introduced.

### Observer lifecycle

- Existing legacy impression remains deduplicated.
- impressionConfirmed prevents repeated impression
  attempts within the same effect.
- When new analytics is disabled, existing observer
  disconnect and timer cancellation are preserved.
- When new analytics is enabled, observer and timer
  continue for duration measurement.
- No additional IntersectionObserver introduced.
- Pagehide listener removed during cleanup.
- Existing visibility listener cleanup preserved.

### Privacy

- No advertisement content collected.
- No raw HTML collected.
- No media bytes collected.
- No target URL collected.
- No legacy visitor identifier copied.
- No pointer coordinates transmitted.
- No keyboard values collected.
- Existing consent and account binding reused.

### Known limitations

- Initial impression qualification and network request
  time are not included in duration.
- Measurement intentionally undercounts long timer gaps.
- Final partial interval before hiding is not included.
- Duration queue failures are not recovered.
- Failed analytics impression suppresses duration.
- Abrupt process termination may lose pending duration.
- Native Android foreground/background lifecycle
  requires additional integration and verification.
- Existing observer visibility does not prove attention.
- Cross-remount and cross-device deduplication pending.
- Consent revocation concurrency requires verification.
- Trusted historical campaign attribution pending.
- Batch isolation remains pending.
- Performance impact of continuous visibility sampling
  must be verified before activation.
- Popup closure UI integration remains pending.
- Video analytics remains pending.
- Compilation and runtime acceptance remain pending.

### Safety

- TypeScript files updated: 4.
- Documentation files updated: 15.
- Existing advertisement UI unchanged.
- Existing popup countdown unchanged.
- Existing advertisement navigation unchanged.
- Existing advertisement API unchanged.
- No extra legacy statistics request introduced.
- Client advertisement analytics remains disabled.
- Backend advertisement analytics remains disabled.
- No backups created.
- No automated tests executed.
- Compilation deferred.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push performed.

### Next stage

Stage 3.13.7.2 - Explicit popup closure analytics
for Website and Android.

## Analytics Stage 3.13.7.2 - 2026-12-08 12:49:50 +03:00

Status: EXPLICIT ADVERTISEMENT POPUP CLOSE
SOURCE IMPLEMENTED.

Client activation: DISABLED.
Backend activation: DISABLED.
Compilation: DEFERRED.

### Previous stage confirmation

- Stage 3.13.7.1 completed successfully.
- ADVERTISEMENT_VIEW_DURATION integrated.
- Website and Android updated.
- Existing visibility checks reused.
- Duration checkpoint: 15000 milliseconds.
- Hidden time exclusion implemented.
- Account binding preserved.
- Pagehide and cleanup flush implemented.
- ADVERTISEMENT_CLOSED adapter prepared.
- Four TypeScript files updated.
- All 15 documentation files updated.
- Existing advertisement statistics preserved.

### Updated files

- frontend/src/components/StorefrontAdvertisementPopup.tsx
- mobile/src/components/StorefrontAdvertisementPopup.tsx

### Imports

Added existing analytics adapter imports:

- captureAdvertisementAnalyticsBinding
- trackAdvertisementAnalytics

### Popup state

Added analyticsCloseReported useRef boolean.

Initial value: false.

Purpose: prevent repeated close analytics attempts
within the same mounted popup instance.

### Explicit close handler

Added handleExplicitClose function.

Preserved existing canClose condition:

ready && allCompleted

Additional analytics eligibility checks:

- No previous close analytics attempt.
- Popup not invalidated.
- Valid configured close delay.
- Valid advertisement expiry.
- Document is visible.
- Current advertisement exists in shown.current.
- Authentication epoch remains unchanged.
- Existing analytics binding can be resolved.

Event payload:

- eventType: ADVERTISEMENT_CLOSED
- advertisementId: current advertisement UUID
- advertisementPlacement: HOME_POPUP

No duration field transmitted.

Existing onClose callback remains unchanged.

Analytics request is not awaited before closing.

Analytics failure must not prevent popup closure.

### Exact integration points

Replaced two existing occurrences of:

if (canClose) onClose();

With:

if (canClose) handleExplicitClose();

Affected interactions:

- Escape keyboard action.
- Explicit X button click.

### Excluded closure scenarios

No close event added to:

- Advertisement expiration.
- Account invalidation.
- Advertisement unavailable callback.
- Forced component unmount.
- Browser refresh.
- Story navigation.
- Blocked close attempts before timer completion.

### Existing popup behavior preserved

- Mandatory close delay unchanged.
- Existing countdown interval unchanged.
- allCompleted requirement unchanged.
- Story navigation unchanged.
- Swipe navigation unchanged.
- Video preload behavior unchanged.
- Existing focus management unchanged.
- Existing keyboard accessibility unchanged.
- Existing popup CSS unchanged.
- Existing advertisement API unchanged.
- Existing advertisement statistics unchanged.

### Attribution decision

A popup containing multiple advertisements produces
a close analytics attempt for the currently displayed
advertisement only.

Other preloaded or previously displayed advertisements
are not automatically counted as explicitly closed.

### Privacy

- Existing consent-aware analytics adapter reused.
- Existing account binding reused.
- No advertisement HTML collected.
- No advertisement target URL collected.
- No keyboard input values collected.
- No visitor fingerprint collected.
- No media content collected.

### Known limitations

- shown.current indicates existing popup presentation,
  not independently verified qualified impression.
- Popup close can occur before the 1000 ms impression
  qualification threshold when close delay is zero.
- Close binding is captured at explicit close time,
  not necessarily at original impression time.
- Trusted impression and close correlation pending.
- Consent granted during popup presentation may allow
  a close attempt without a corresponding impression.
- Failed analytics queue insertion is not retried.
- Actual popup closure commit is not independently
  confirmed after invoking onClose.
- Deduplication is scoped to mounted popup instance.
- Cross-remount and cross-device deduplication pending.
- Native Android lifecycle verification pending.
- Client and backend activation remain disabled.
- Compilation and runtime acceptance remain pending.

### Safety

- TypeScript files updated: 2.
- Documentation files updated: 15.
- Java files unchanged.
- No extra legacy API requests introduced.
- No backup created.
- No automated tests executed.
- Compilation deferred.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push performed.

### Next stage

Stage 3.13.8 - Advertisement video started
and video completed analytics for Website and Android.

## Analytics Stage 3.13.8.1 - 2026-12-08 12:51:06 +03:00

Status: ADVERTISEMENT VIDEO ANALYTICS
SOURCE IMPLEMENTED.

Advertisement event source coverage: 6/6.
Runtime acceptance: PENDING.
Client activation: DISABLED.
Backend activation: DISABLED.

### Previous stage confirmation

- Stage 3.13.7.2 completed successfully.
- ADVERTISEMENT_CLOSED integrated.
- Website and Android updated.
- X button and Escape key integrated.
- Close deduplication integrated.
- Mandatory close timer preserved.
- Forced closures excluded.
- Story navigation unchanged.
- Existing advertisement statistics preserved.
- Two TypeScript files updated.
- All 15 documentation files updated.

### Source inspection

Inspected existing AdvertisementVideoPlayer.tsx
and StorefrontAdvertisementMedia.tsx.

Existing video behavior:

- autoPlay enabled.
- loop enabled.
- playsInline enabled.
- preload auto.
- Existing onCanPlay callback.
- Existing onPlay and onPause state updates.
- Existing onEnded state update.
- Existing playback and sound controls.
- Existing popup preloading and hidden story layers.

Native looping can prevent the normal ended event
from being dispatched.

### Created files

- frontend/src/analytics/integration/useAnalyticsAdvertisementVideo.ts
- mobile/src/analytics/integration/useAnalyticsAdvertisementVideo.ts

### Updated files

Website:

- frontend/src/analytics/integration/analyticsAdvertisement.ts
- frontend/src/components/AdvertisementVideoPlayer.tsx
- frontend/src/components/StorefrontAdvertisementMedia.tsx

Android:

- mobile/src/analytics/integration/analyticsAdvertisement.ts
- mobile/src/components/AdvertisementVideoPlayer.tsx
- mobile/src/components/StorefrontAdvertisementMedia.tsx

### Adapter extension

Added supported event types:

- ADVERTISEMENT_VIDEO_STARTED
- ADVERTISEMENT_VIDEO_COMPLETED

Existing default-disabled activation gate preserved.

### Video hook

Added useAnalyticsAdvertisementVideo.

Arguments:

- HTMLVideoElement ref.
- Optional advertisement UUID.
- Optional advertisement placement.

No observers or timers created when advertisement
analytics is disabled.

### Visibility requirements

- Document must be visible.
- Video element must remain connected.
- Intersection ratio must be at least 50 percent.
- Hidden ancestor elements excluded.
- aria-hidden ancestors excluded.
- Inert ancestors excluded.
- display none excluded.
- visibility hidden excluded.
- opacity zero excluded.

### Playback measurement

- Actual currentTime progression required.
- Paused video excluded.
- Seeking video excluded.
- Insufficient readyState excluded.
- Finite positive video duration required.
- Uses performance.now for sample intervals.
- 250 millisecond fallback evaluation timer.
- Timeupdate and playing listeners.
- Pause and waiting interrupt sampling.
- Seeking resets accumulated playback.
- Visibility changes interrupt sampling.
- Pagehide interrupts sampling.
- Sample intervals above 1500 ms excluded.
- Discontinuous forward jumps reset playback progress.
- Existing playbackRate considered in progression check.

### Video started event

Attempted after actual qualified visible playback
progression is detected.

Current consent-aware analytics binding required.

Started queue result retained as a promise.

No started event generated merely from media loading
or onCanPlay.

### Video completed event

Completion requires approximately 95 percent of
video duration to have been observed as eligible
playback progression.

Completion detection:

- Near-end playback position.
- Native loop wrap from near-end to near-start.
- Existing ended event where available.

Completion attempted once per hook effect lifecycle.

Completion is submitted only after the started event
reports successful local analytics queue insertion.

No video duration field transmitted.

### Account and consent isolation

- Existing analytics binding reused.
- Current binding checked during evaluation.
- Binding change resets playback state.
- Missing binding resets playback state.
- Existing adapter rechecks binding before tracking.

### Existing video behavior preserved

- autoPlay unchanged.
- loop unchanged.
- preload unchanged.
- playsInline unchanged.
- Existing playback controls unchanged.
- Existing volume controls unchanged.
- Existing onReady callback unchanged.
- Existing error handling unchanged.
- Existing media download unchanged.
- Existing popup video management unchanged.
- No CSS file modified.
- No additional legacy statistics request introduced.

### Privacy

- Video bytes not transmitted to analytics.
- Media URLs not transmitted to analytics.
- Video title not transmitted to analytics.
- Raw playback timestamps not transmitted.
- No sound or microphone data collected.
- Only event type, campaign UUID and placement
  passed to the analytics adapter.

### Decisions and limitations

- Completion threshold selected: 95 percent.
- This is an approximate qualified playback metric,
  not proof of literal uninterrupted 100 percent viewing.
- Near-end and loop-wrap thresholds are heuristic.
- Timer sampling may undercount legitimate playback.
- Native loop seeking events may reset progress
  before loop completion is recognized.
- Playback intervals before binding resolution
  are not included.
- Center-point occlusion is not checked by video hook.
- Failed started or completed queue attempts
  are not independently retried.
- Video events are not yet linked to trusted
  advertisement impression identifiers.
- Video event deduplication across remounts
  and devices remains pending.
- Native Android foreground/background verification
  remains pending.
- HTML and PACKAGE embedded video tracking
  is not implemented.
- Existing backend eligibility restricts these events
  to native VIDEO advertisement creatives.
- Client and backend activation remain disabled.

### Advertisement event source coverage

1. ADVERTISEMENT_VIEWED
2. ADVERTISEMENT_CLICKED
3. ADVERTISEMENT_VIEW_DURATION
4. ADVERTISEMENT_CLOSED
5. ADVERTISEMENT_VIDEO_STARTED
6. ADVERTISEMENT_VIDEO_COMPLETED

All six registered advertisement event types now
have source-level integration.

This is not runtime acceptance or proof of
complete interaction coverage.

### Safety

- TypeScript files created: 2.
- TypeScript files updated: 6.
- Documentation files updated: 15.
- Java files unchanged.
- Existing advertisement statistics preserved.
- Existing advertisement UI preserved at source level.
- No backups created.
- No automated tests executed.
- Compilation deferred.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push performed.

### Next stage

Stage 3.13.9 - ADMIN advertisement analytics
report and campaign-level aggregation.

## Analytics Stage 3.13.9.1 - 2026-12-08 12:52:28 +03:00

Status: ADMIN ADVERTISEMENT REPORT SOURCE IMPLEMENTED.

Compilation: DEFERRED.
Runtime acceptance: PENDING.
Production activation: BLOCKED.

### Previous stage confirmation

- Stage 3.13.8.1 completed successfully.
- Advertisement event source coverage: 6/6.
- Video started and completed integrated.
- Website and Android integrated.
- Actual playback progression tracked.
- Hidden video excluded.
- Seek protection implemented.
- Approximate completion threshold: 95 percent.
- Existing autoplay and video controls preserved.
- Two TypeScript files created.
- Six TypeScript files updated.
- All 15 documentation files updated.
- Client and backend activation disabled.

### Architecture

Reused existing ADMIN Chat and Category report
architecture, authorization, audit, period validation,
pagination validation and no-store HTTP response.

Advertisement report uses its own repository because
advertisement context is not currently projected by
the unified AnalyticsAdminEventSource.

Existing unified event source unchanged.

### Updated Java file

analytics/enums/AnalyticsAdminAction.java

Added:

ADVERTISEMENT_STATISTICS_VIEWED

### Created Java files

analytics/dto/request/
AnalyticsAdvertisementReportRequest.java

analytics/dto/response/
AnalyticsAdvertisementStatisticsResponse.java

analytics/dto/response/
AnalyticsAdvertisementReportPage.java

analytics/repository/
AnalyticsAdminAdvertisementRepository.java

analytics/admin/
AnalyticsAdminAdvertisementService.java

analytics/controller/admin/
AnalyticsAdminAdvertisementController.java

### API endpoint

POST /api/admin/analytics/advertisements/report

Request fields:

- from: Instant, inclusive.
- to: Instant, exclusive.
- advertisementId: optional campaign UUID.
- channel: optional WEB or APP.
- placement: optional supported placement.
- page: integer.
- size: integer.

### Supported placements

- HOME_BANNER
- BETWEEN_CATEGORIES
- BETWEEN_PRODUCTS
- PRODUCT_DETAIL
- HOME_POPUP
- SEARCH_RESULTS

### Statistics response fields

- advertisementId
- channel
- placement
- day
- views
- uniqueViewers
- clicks
- uniqueClickers
- totalViewDurationMs
- closed
- videoStarted
- videoCompleted
- ctrPercent
- averageViewDurationMs
- videoCompletionRatioPercent

### Metric definitions

views:
Count of ADVERTISEMENT_VIEWED events.

uniqueViewers:
Distinct analytics subject IDs with VIEWED events.

clicks:
Count of ADVERTISEMENT_CLICKED events.

uniqueClickers:
Distinct analytics subject IDs with CLICKED events.

totalViewDurationMs:
Sum of ADVERTISEMENT_VIEW_DURATION duration values.

closed:
Count of ADVERTISEMENT_CLOSED events.

videoStarted:
Count of ADVERTISEMENT_VIDEO_STARTED events.

videoCompleted:
Count of ADVERTISEMENT_VIDEO_COMPLETED events.

ctrPercent:
clicks divided by views multiplied by 100.

averageViewDurationMs:
totalViewDurationMs divided by views.

videoCompletionRatioPercent:
videoCompleted divided by videoStarted multiplied by 100.

Ratios are rounded to two decimal places.
Zero denominator returns null, not a fabricated zero.

Ratios are period-based event ratios, not verified
impression-level or playback-level conversion rates.

Ratios are not artificially capped at 100 percent.

### Report dimensions

- Overall summary.
- Paginated advertisement campaigns.
- Website and Android channels.
- Advertisement placements.
- Daily statistics.

Campaigns ordered by views, clicks and campaign UUID.

Pagination uses size plus one to calculate hasMore.

Daily reporting timezone: Asia/Tashkent.

Daily grouping uses existing occurred_at timestamps.

Missing days are not automatically zero-filled.

### Repository implementation

- JdbcTemplate with parameterized SQL.
- PostgreSQL FILTER aggregate expressions.
- CTE filtered.
- analytics_events joined to analytics_sessions.
- Subject and platform obtained from session records.
- Advertisement UUID and placement required.
- Only six advertisement event types selected.
- Existing advertisement statistics tables not queried.
- Existing advertising repositories unchanged.
- No dynamic client-provided SQL fragments.

### Schema compatibility

Checks information_schema.columns for:

- advertisement_id
- advertisement_placement

If required migration is not available:

- schemaAvailable = false.
- summary = null.
- Report collections empty.
- No advertisement aggregation query executed.

This avoids presenting missing schema as actual
zero advertisement activity.

ingestionConfigured exposes backend configuration
state only, not successful end-to-end activation.

### ADMIN security

- Existing AnalyticsAdminAccessService reused.
- JWT authentication principal required by controller.
- Aggregate report access audited.
- Existing period validator reused.
- Existing pagination validator reused.
- WEB and APP channel allowlist.
- Six placement allowlist.
- Read-only transaction with 15-second timeout.
- HTTP Cache-Control: no-store.
- No individual subject filter introduced.
- No user identifiers returned in aggregate report.

### Privacy

- No legacy guest visitor identifiers returned.
- No advertisement HTML returned.
- No media bytes returned.
- No private URLs returned.
- No email or credentials returned.
- No personal message content returned.
- No legacy statistics combined with new analytics.

### Remaining limitations

- Advertisement context migration unapplied.
- Java compilation pending.
- PostgreSQL SQL execution pending.
- New audit action compatibility pending.
- Trusted impression correlation pending.
- Current audience eligibility does not prove
  historical public campaign eligibility.
- Batch isolation remains pending.
- Average duration is a period-based estimate.
- CTR is a period-based event ratio.
- Video completion ratio is not a verified
  playback cohort conversion rate.
- Events crossing reporting period boundaries
  can produce ratios above 100 percent.
- Unique viewer counts are not additive across
  campaigns, days, placements or channels.
- Separate aggregation queries can observe
  different committed snapshots.
- Campaign names and creative revision metadata
  are not yet included.
- Campaign-by-platform cross-tab report pending.
- Historical campaign metadata pending.
- Purchase attribution and revenue pending.
- ADMIN frontend dashboard pending.
- Client and backend activation remain disabled.

### Safety

- Java files created: 6.
- Java files updated: 1.
- Documentation files updated: 15.
- Existing unified event source unchanged.
- Existing advertisement statistics unchanged.
- Existing advertisement delivery unchanged.
- Website source unchanged.
- Android source unchanged.
- No backups created.
- No automated tests executed.
- Compilation deferred.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push performed.

### Next stage

Stage 3.13.10 - Advertisement impression correlation
and purchase attribution architecture.

## Analytics Stage 3.13.10.2 - 2026-12-08 12:55:40 +03:00

Status: ADVERTISEMENT ATTRIBUTION SCHEMA PREPARED.

Migration execution: PENDING.
Runtime acceptance: PENDING.
Production activation: BLOCKED.

### Previous stage

Stage 3.13.9.1 completed successfully.

ADMIN advertisement report source implemented.
Six advertisement event types integrated.
Campaign, platform, placement and daily reports
implemented at source level.

Stage 3.13.10.1 inspection completed.

Inspection report:

.local-reports/analytics/STAGE-3.13.10.txt

Report size: 562153 bytes.

### Source findings

AdvertisementStatisticsService.java:

- Existing advertisement statistics API records
  IMPRESSION and CLICK events.
- Authenticated visitor key uses user UUID.
- Anonymous visitor key uses guest UUID.
- CLICK insertion requires an existing matching
  IMPRESSION.
- Advertisement, impression, visitor, channel,
  language, placement and audience must match.
- Existing audience modes are ALL_USERS and TEST_ONLY.
- HTTP success alone does not prove a CLICK row
  was inserted.
- Existing CLICK insertion uses ON CONFLICT DO NOTHING.

Existing migration:

20270118_advertisement_statistics.sql

Existing statistics table:

public.advertisement_statistics_events

Existing unique constraint:

(advertisement_id, impression_id, event_type)

AnalyticsOrderEvents and AnalyticsPaymentEvents
already provide independent after-commit adapters.

AnalyticsServerEventService uses explicit activation
boundary and current analytics consent validation.

Website and Android advertisement analytics adapters
remain disabled.

### Created migration

backend/src/main/resources/db/manual/
20270201_analytics_advertisement_attribution.sql

Manual migration only.

No migration execution performed.

### Table 1

public.analytics_advertisement_clicks

Columns:

- click_event_id UUID primary key
- subject_id UUID
- advertisement_id UUID
- impression_id UUID
- channel VARCHAR(8)
- language VARCHAR(2)
- placement VARCHAR(32)
- clicked_at TIMESTAMPTZ
- recorded_at TIMESTAMPTZ

Purpose:

Store independently verified authenticated
advertisement click attribution candidates.

Only the future backend verification service may
insert eligible click records.

No client-provided user identifier will be trusted.

Existing legacy click event UUID will be reused
as the attribution candidate identity.

Subject foreign key cascades on subject deletion.

Unique click event and advertisement/impression
constraints prevent duplicate candidate records.

Channel allowlist: WEB, APP.

Language allowlist: uz, ru.

Placement allowlist:

- HOME_BANNER
- BETWEEN_CATEGORIES
- BETWEEN_PRODUCTS
- PRODUCT_DETAIL
- HOME_POPUP
- SEARCH_RESULTS

Timestamp check prevents click timestamp later
than candidate recording timestamp.

Indexes support subject-based last-click lookup
and campaign-based reporting.

### Table 2

public.analytics_advertisement_attributions

Columns:

- order_id UUID primary key
- subject_id UUID
- click_event_id UUID
- order_created_at TIMESTAMPTZ
- attributed_at TIMESTAMPTZ
- attribution_model VARCHAR(32)
- attribution_window_seconds INTEGER

One order can have at most one attribution.

Composite foreign key:

(click_event_id, subject_id)

This prevents an attribution from referencing
another analytics subject's click.

Subject deletion and candidate deletion cascade
to attribution records.

Attribution model:

LAST_VERIFIED_CLICK

Proposed attribution window:

604800 seconds, equivalent to seven days.

The model and window are implementation defaults
selected during architecture design and have not
received separate explicit user approval.

No view-through attribution introduced.

### Financial architecture

No payment amount stored in attribution tables.

Future financial reporting must obtain amounts
from authoritative committed order/payment records.

No client payment-success event will establish
financial revenue.

Manual payment and Hamyon payment identifiers
must not be treated as interchangeable.

Payment capture, refund, cancellation and
currency semantics require authoritative handling.

### Privacy requirements

- No guest visitor identifiers copied.
- No emails or usernames copied.
- No advertisement target URLs copied.
- No payment card information copied.
- No advertisement HTML or media copied.
- TEST_ONLY campaigns must be excluded.
- Reviewer accounts and orders must be excluded.
- Current analytics consent must be verified.
- Consent must precede eligible click and order.
- Explicit activation boundary required.
- Historical backfill prohibited by default.

Consent revocation cleanup for the new tables
must be integrated before activation.

Subject deletion cascade alone is insufficient
for consent revocation.

### Remaining implementation

1. Backend verified click capture service.
2. Existing statistics integration without
   changing existing statistics behavior.
3. Current policy version and consent locking.
4. Explicit attribution activation boundary.
5. Public audience and account eligibility.
6. Same-subject last-click order correlation.
7. Seven-day chronological validation.
8. Committed order ownership verification.
9. Consent revocation cleanup.
10. Payment capture and refund-aware reporting.
11. Retention and reconciliation.
12. ADMIN attribution report.
13. Final compilation and runtime acceptance.

The database constraints alone do not establish
historical click eligibility, click-before-order
chronology or the seven-day relationship.

These must be enforced by the backend service.

No attribution data is currently generated.

### Safety

SQL migration files created: 1.
Documentation files updated: 15.

Java source unchanged.
TypeScript source unchanged.
Existing advertisement statistics unchanged.
Order business logic unchanged.
Payment business logic unchanged.
Website unchanged.
Android unchanged.

No backup created.
No automated tests executed.
Compilation deferred.
Database unchanged.
Production unchanged.
Analytics activation unchanged.
No Git commit or push performed.

### Next stage

Stage 3.13.10.3:

Backend verified advertisement click capture,
consent enforcement and activation boundary.

## Analytics Stage 3.13.10.3 - 2026-12-08 12:56:58 +03:00

Status: VERIFIED ADVERTISEMENT CLICK SERVICE IMPLEMENTED.

Compilation: DEFERRED.
Runtime acceptance: PENDING.
Production activation: BLOCKED.

### Previous stage confirmation

Stage 3.13.10.2 completed successfully.

Manual migration prepared:

20270201_analytics_advertisement_attribution.sql

Tables prepared:

- analytics_advertisement_clicks
- analytics_advertisement_attributions

Attribution model: LAST_VERIFIED_CLICK.
Attribution window: seven days.
Migration remains unapplied.
All 15 documentation files updated.

### Created Java file

backend/src/main/java/uz/osonmarket/analytics/
consent/AnalyticsAdvertisementClickService.java

Spring Service dependencies:

- JdbcTemplate
- UserRepository
- AnalyticsConsentValidator.CURRENT_POLICY_VERSION

### Configuration

app.analytics.advertisement-attribution.enabled

Default: false.

app.analytics.advertisement-attribution.activation-at

Default: empty.

An explicit valid ISO Instant activation boundary
is mandatory.

Invalid, missing or future activation boundaries
prevent candidate recording.

No application configuration file modified.

### Methods

isEnabled()

Returns whether attribution configuration is enabled
and contains a parseable activation boundary.

activationBoundary()

Parses configured activation timestamp.
Returns null for missing or invalid configuration.

recordVerifiedClick(
    UUID userId,
    UUID advertisementId,
    UUID impressionId,
    UUID clickEventId
)

Independent REQUIRES_NEW transaction.
Transaction timeout: five seconds.

Returns true only if one new candidate was inserted.

Returns false for disabled configuration,
ineligible identity, invalid activation boundary,
missing consent, missing matching database evidence
or duplicate candidate.

### Account eligibility

Requires an existing authenticated user.

Required role: USER.
Required status: ACTIVE.
Reviewer test accounts excluded.

Anonymous visitors excluded.

The service does not create analytics subjects.

Future caller must supply userId from authenticated
server-side identity, never a client-provided
account identifier.

### Consent enforcement

Existing analytics subject must exist.

Current analytics consent required.

Current policy version required.

Consent row locked with FOR UPDATE OF c.

Exactly one eligible subject required.

Consent timestamp must precede the impression.

Consent is checked again in INSERT SELECT.

Consent revocation must delete the new candidate
and attribution tables before activation.

### Verified click evidence

Reads existing committed records from:

public.advertisement_statistics_events

Requires exact click event UUID.

Requires exact advertisement UUID.

Requires exact impression UUID.

Requires event_type = CLICK.

Requires visitor_key = user UUID with user prefix.

Requires audience_mode = ALL_USERS.

Requires matching IMPRESSION database row.

Matching impression and click must share:

- advertisement_id
- impression_id
- visitor_key
- channel
- language
- placement
- audience_mode

TEST_ONLY records cannot become candidates.

Existing legacy statistics HTTP success alone
is not accepted as database evidence.

### Time validation

Uses server-recorded legacy created_at timestamps.

Impression must precede or equal click timestamp.

Impression and click must both be at or after
explicit activation boundary.

Click cannot be in the future.

Click must be within the last seven days.

Consent must precede impression timestamp.

### Metadata

Supported legacy channels:

- WEB
- APP

Supported languages:

- uz
- ru

Legacy language normalized with PostgreSQL LOWER.

Supported placements:

- HOME_BANNER
- BETWEEN_CATEGORIES
- BETWEEN_PRODUCTS
- PRODUCT_DETAIL
- HOME_POPUP
- SEARCH_RESULTS

### Database write

Parameterized INSERT SELECT.

Target:

public.analytics_advertisement_clicks

Stored values:

- click_event_id
- subject_id
- advertisement_id
- impression_id
- channel
- language
- placement
- clicked_at

recorded_at uses existing database default.

ON CONFLICT DO NOTHING prevents duplicate inserts.

No update of existing attribution candidates.

No financial amount stored.

No guest visitor key stored.

No raw user UUID duplicated into candidate table.

### Existing business behavior

AdvertisementStatisticsService unchanged.

AdvertisementStatisticsController unchanged.

Existing advertisement statistics API unchanged.

Existing advertisement statistics SQL unchanged.

Order service unchanged.

Payment service unchanged.

Website and Android unchanged.

No caller currently invokes the new service.

### Remaining limitations

- Service is not connected to legacy click recording.
- After-commit invocation adapter pending.
- Exception isolation at caller pending.
- Candidate reconciliation pending.
- Consent revocation cleanup pending.
- Last-click order correlation pending.
- Payment capture and refund reporting pending.
- ADMIN attribution report pending.
- SQL migration not applied.
- Java compilation not executed.
- SQL runtime execution not verified.
- Account status change race requires final review.
- Consent locking and revocation transaction
  ordering require final review.
- Legacy WEB and APP classification does not
  necessarily distinguish native Android from
  mobile web browsers.
- Database evidence confirms accepted statistics
  records, not independent proof of human clicks.
- Legacy click fraud prevention remains pending.
- Seven-day attribution is a selected model,
  not proof of advertising causation.
- Existing historical events are excluded by
  explicit activation boundary.
- isEnabled is a configuration helper, not proof
  of database or runtime readiness.

### Safety

Java files created: 1.
Java files updated: 0.
Documentation files updated: 15.

No backups created.
No automated tests executed.
Compilation deferred.
Database unchanged.
Production unchanged.
Analytics activation unchanged.
No Git commit or push performed.

### Next stage

Stage 3.13.10.4:

Connect verified click capture to existing
advertisement statistics using an isolated
after-commit adapter.

Preserve original advertisement statistics
behavior and transaction semantics.

## Analytics Stage 3.13.10.4 - 2026-12-08 12:58:02 +03:00

Status: VERIFIED CLICK AFTER-COMMIT INTEGRATION
SOURCE IMPLEMENTED.

Compilation: DEFERRED.
Runtime acceptance: PENDING.
Production activation: BLOCKED.

### Previous stage confirmation

Stage 3.13.10.3 completed successfully.

AnalyticsAdvertisementClickService created.

Authenticated active USER required.
Reviewer and anonymous accounts excluded.
TEST_ONLY advertisements excluded.
Current analytics consent required.
Consent row locking implemented.
Current policy version required.
Matching database impression and click required.
Explicit activation boundary required.
Independent REQUIRES_NEW transaction implemented.
Seven-day attribution window retained.
All 15 documentation files updated.

### Source inspection

Source report:

.local-reports/analytics/STAGE-3.13.10.txt

AdvertisementStatisticsService.java inspected.

Existing record method is transactional.

Existing CLICK branch:

- Requires nonblank targetUrl.
- Executes INSERT SELECT from matching IMPRESSION.
- Uses ON CONFLICT DO NOTHING.
- Previously ignored JdbcTemplate.update result.
- Returns after CLICK branch.
- Existing IMPRESSION branch remains separate.

### Created Java file

backend/src/main/java/uz/osonmarket/analytics/
consent/AnalyticsAdvertisementClickEvents.java

Spring Component.

Constructor dependency:

AnalyticsAdvertisementClickService

Method:

afterCommittedClick(
    UUID userId,
    UUID advertisementId,
    UUID impressionId,
    UUID clickEventId
)

### Adapter behavior

Returns immediately when attribution is disabled.

Returns immediately for missing identifiers.

Requires actual active Spring transaction.

Requires active transaction synchronization.

Registers TransactionSynchronization.afterCommit.

No attribution operation runs before the legacy
advertisement statistics transaction commits.

Rolled-back statistics transactions do not
execute the afterCommit callback.

After successful commit, invokes:

clicks.recordVerifiedClick(
    userId,
    advertisementId,
    impressionId,
    clickEventId
)

The existing service uses REQUIRES_NEW.

The new attribution operation has an independent
transaction from legacy advertisement statistics.

RuntimeException during registration or callback
is caught and isolated.

Warning logs contain only exception class names.

No user UUID, campaign UUID, visitor identifier
or raw exception message written by the adapter.

### Updated Java file

backend/src/main/java/uz/osonmarket/advertising/
admin/AdvertisementStatisticsService.java

Changes:

1. Added AnalyticsAdvertisementClickEvents import.

2. Added final analyticsClicks dependency.

3. Extended existing constructor with adapter.

4. Assigned constructor dependency.

5. Changed existing CLICK branch from:

db.update(...)

to:

int inserted = db.update(...)

6. After existing CLICK SQL, before return,
   registered attribution callback only when:

inserted == 1
userId != null
audience equals ALL_USERS

### Legacy behavior preservation

Original CLICK SQL unchanged.

Original IMPRESSION SQL unchanged.

Original matching impression requirements unchanged.

Original visitor key handling unchanged.

Original advertisement visibility checks unchanged.

Original ADMIN exclusion unchanged.

Original TEST_ONLY statistics unchanged.

Original target URL checks unchanged.

Original HTTP response unchanged.

Original transaction annotation unchanged.

No additional client API request introduced.

### Duplicate handling

Only newly inserted CLICK rows register callbacks.

ON CONFLICT DO NOTHING returns zero for duplicate
or conflicting inserts.

Duplicate or missing-impression CLICK requests
do not register attribution callbacks.

The independent verified click service also
performs database-level deduplication.

### Account and audience isolation

Caller supplies authenticated server-side userId.

Anonymous visitors excluded before callback.

TEST_ONLY audience excluded before callback.

Verified click service rechecks account,
reviewer, consent, policy and matching database
evidence independently.

No client-provided account identity trusted.

### Activation

Existing property remains:

app.analytics.advertisement-attribution.enabled

Default: false.

Explicit activation boundary remains mandatory.

No configuration files changed.

No migration executed.

When disabled, adapter returns without performing
attribution database queries.

### Remaining limitations

- Java compilation pending.
- Existing direct constructor calls in tests
  may require adaptation.
- Verified click service SQL and imports require
  final compilation and runtime verification.
- After-commit callback is synchronous.
- When enabled, callback may add latency to the
  legacy statistics HTTP response.
- No durable outbox or automatic retry yet.
- Process failure between legacy commit and
  candidate insertion may lose attribution.
- Duplicate legacy CLICK retries do not recover
  failed candidate capture.
- Candidate reconciliation remains pending.
- Legacy channel is not guaranteed to distinguish
  native Android from mobile browser traffic.
- Legacy accepted click evidence is not independent
  proof of human interaction.
- Consent revocation cleanup remains mandatory.
- Last-click order attribution remains pending.
- Authoritative payment and refund accounting
  remains pending.
- ADMIN attribution reporting remains pending.
- Activation remains blocked.

### Safety

Java files created: 1.
Java files updated: 1.
Documentation files updated: 15.

Website source unchanged.
Android source unchanged.
Order business logic unchanged.
Payment business logic unchanged.

No backup created.
No automated tests executed.
Compilation deferred.
Database unchanged.
Production unchanged.
Analytics activation unchanged.
No Git commit or push performed.

### Next stage

Stage 3.13.10.5:

Same-subject last-verified-click order attribution.

Use committed order identity and creation timestamp.

Enforce seven-day attribution window and
one-attribution-per-order database constraint.

## Analytics Stage 3.13.10.5 - 2026-12-08 12:59:24 +03:00

Status: ORDER ADVERTISEMENT ATTRIBUTION
SOURCE IMPLEMENTED.

Compilation: DEFERRED.
Runtime acceptance: PENDING.
Production activation: BLOCKED.

### Previous stage confirmation

Stage 3.13.10.4 completed successfully.

Verified click adapter created.
Existing advertisement statistics integrated.
Successful legacy CLICK insertion required.
After-commit callback implemented.
Rollback and duplicate events excluded.
Anonymous and TEST_ONLY attribution excluded.
Exception isolation implemented.
Legacy CLICK and IMPRESSION SQL unchanged.
No extra client API requests.
All 15 documentation files updated.

### Source inspection

Source report:

.local-reports/analytics/STAGE-3.13.10.txt

Inspected AnalyticsOrderEvents.java.

Existing method:

afterCommit(
    UUID userId,
    UUID orderId,
    EventType type,
    Instant occurredAt,
    boolean reviewerTest
)

Existing server analytics callback and
transaction synchronization preserved.

Existing AnalyticsCommerceReconciliation
uses authoritative public.orders fields:

- id
- user_id
- placed_at
- reviewer_test_order

### Created Java files

analytics/consent/
AnalyticsAdvertisementOrderService.java

analytics/consent/
AnalyticsAdvertisementOrderEvents.java

### Updated Java file

analytics/consent/
AnalyticsOrderEvents.java

### Order attribution service

Spring Service with JdbcTemplate.

Uses independent REQUIRES_NEW transaction.
Transaction timeout: five seconds.

Method:

attributeOrder(UUID userId, UUID orderId)

Returns true only when a new attribution
record is inserted.

Configuration:

app.analytics.advertisement-attribution.enabled

Default: false.

app.analytics.advertisement-attribution.activation-at

Default: empty.

Valid explicit activation timestamp required.
Missing, invalid and future boundaries rejected.

### Authoritative order validation

Reads committed public.orders row.

Requires exact order ID and user ID.

Uses database placed_at timestamp.

Rejects reviewer_test_order records.

Requires active USER account.

Rejects order timestamps before activation
or after current database transaction time.

No client-provided order amount trusted.

No client-provided order timestamp trusted.

### Consent validation

Requires existing analytics subject.

Requires current analytics consent.

Requires current policy version.

Locks consent row with FOR UPDATE OF c.

Exactly one eligible subject required.

Consent must precede eligible click and order.

Consent is checked again in INSERT SELECT.

No analytics subject created automatically.

### Last verified click selection

Source:

public.analytics_advertisement_clicks

Uses PostgreSQL JOIN LATERAL.

Requires candidate subject ID to match
the committed order owner's analytics subject.

Candidate click must precede or equal
authoritative order placed_at timestamp.

Candidate click must be within 168 hours
before order creation.

Candidate click must follow activation boundary.

Candidate click must follow current
consent updated_at timestamp.

Selection order:

clicked_at DESC,
click_event_id DESC

LIMIT 1.

Equal timestamp ties use UUID ordering
for deterministic selection.

Attribution model remains LAST_VERIFIED_CLICK.

Attribution window remains seven days.

### Attribution persistence

Target:

public.analytics_advertisement_attributions

Inserted columns:

- order_id
- subject_id
- click_event_id
- order_created_at

Other fields use migration defaults.

ON CONFLICT (order_id) DO NOTHING.

One order cannot be attributed twice.

Composite subject and click foreign key
protects cross-account relationships.

Existing attribution is not overwritten.

### After-commit adapter

AnalyticsAdvertisementOrderEvents.

Method:

afterCommittedOrder(
    UUID userId,
    UUID orderId,
    boolean reviewerTest
)

Requires enabled attribution configuration.

Requires nonnull identifiers.

Excludes reviewerTest orders.

Requires active Spring transaction
and synchronization.

Registers afterCommit callback.

Calls independent attribution service
only after original transaction commits.

Runtime exceptions caught and isolated.

Warning logs contain exception class only.

### Existing order adapter integration

Added constructor dependency:

AnalyticsAdvertisementOrderEvents

Added callback registration before existing
server analytics enabled check.

Only EventType.ORDER_CREATED qualifies.

Existing occurredAt must be nonnull.

This keeps attribution configuration
independent of server analytics configuration.

Existing server analytics callback,
configuration, validation and event
recording behavior preserved.

ORDER_CANCELLED and ORDER_COMPLETED do not
create new advertisement attribution records.

### Business behavior preservation

OrderService unchanged.
PaymentService unchanged.
Order creation SQL unchanged.
Order status transitions unchanged.
Payment handling unchanged.
Advertisement statistics unchanged.
Website unchanged.
Android unchanged.

No additional client API requests.

### Financial accounting

Order attribution is not payment confirmation.

No revenue recognized by this service.

No order amount or payment amount duplicated.

Cancelled orders may retain attribution for
historical funnel reporting.

Future financial reporting must exclude
ineligible or refunded amounts using
authoritative payment and order states.

### Privacy

No raw visitor key copied.
No email or username copied.
No card details copied.
No media content copied.
No advertisement target URL copied.

Consent revocation cleanup remains mandatory.

### Remaining limitations

- Java compilation pending.
- SQL runtime execution pending.
- Attribution migration remains unapplied.
- Existing constructor tests may need adaptation.
- Verify exact policy constant and user status
  schema during final compilation and audit.
- Reviewer account eligibility must also be
  rechecked independently at order attribution.
- Existing reviewer_test_order exclusion and
  adapter reviewerTest guard are implemented.
- After-commit processing remains synchronous.
- Process interruption can lose attribution.
- Click candidate may arrive after order callback.
- Concurrent click capture can cause selection
  of an older candidate or no attribution.
- Existing attribution is not corrected
  automatically when late candidates arrive.
- Durable reconciliation and attribution
  finalization policy remain pending.
- Current consent timestamp checks are conservative.
- Retention and revocation cleanup pending.
- Trusted impression correlation for the six
  client advertisement events remains pending.
- Financial capture and refund accounting pending.
- ADMIN attribution report pending.
- Seven-day last-click model is not proof
  of advertising causation.

### Safety

Java files created: 2.
Java files updated: 1.
Documentation files updated: 15.

No backups created.
No automated tests executed.
Compilation deferred.
Database unchanged.
Production unchanged.
Attribution activation disabled.
Analytics activation unchanged.
No Git commit or push performed.

### Next stage

Stage 3.13.10.6:

Consent revocation cleanup, attribution
eligibility refinement and privacy protection.

## Analytics Stage 3.13.10.6.2 - 2026-12-08 13:00:53 +03:00

Status: ADVERTISEMENT ATTRIBUTION CONSENT
CLEANUP SOURCE IMPLEMENTED.

Compilation: DEFERRED.
Runtime acceptance: PENDING.
Production activation: BLOCKED.

### Previous stage confirmation

Stage 3.13.10.5 completed successfully.

Order attribution service and adapter created.
ORDER_CREATED integration implemented.
Committed order ownership validated.
Authoritative placed_at timestamp used.
Reviewer test orders excluded.
Current analytics consent required.
Consent row locking implemented.
LAST_VERIFIED_CLICK attribution model retained.
Attribution window: 168 hours.
Cross-account and duplicate protection implemented.
All 15 documentation files updated.

Stage 3.13.10.6 source inspection completed.

Inspected:

- AnalyticsConsentService.java
- AnalyticsConsentRepository.java
- AnalyticsSubjectRepository.java
- AnalyticsAdvertisementOrderService.java
- AnalyticsAdminSubjectRepository.java

### Updated Java files

backend/src/main/java/uz/osonmarket/analytics/
repository/AnalyticsConsentRepository.java

backend/src/main/java/uz/osonmarket/analytics/
consent/AnalyticsConsentService.java

### Repository changes

Created method:

public void deleteAdvertisementAttribution(
    UUID subjectId
)

Checks table availability using PostgreSQL
to_regclass before executing each DELETE.

First table:

public.analytics_advertisement_attributions

Deletion condition:

WHERE subject_id = ?

Second table:

public.analytics_advertisement_clicks

Deletion condition:

WHERE subject_id = ?

Both statements use parameterized subject UUID.

Child attribution rows are deleted before
verified click candidate rows.

Existing composite foreign key and cascade
remain additional integrity protections.

No other analytics subject is targeted.

No user identity, order ID or advertisement ID
is accepted from client input by this method.

### Migration compatibility

Both new attribution tables are checked
independently before deletion.

When the attribution migration is not applied,
cleanup skips missing tables.

Existing consent functionality remains available.

Cleanup does not depend on the attribution
feature flag.

Previously recorded attribution data must be
deleted even if attribution has been disabled.

No SQL migration changed or executed.

### Consent update integration

Existing method:

AnalyticsConsentService.update(
    UUID subjectId,
    AnalyticsConsentRequest request
)

Existing validator and repository.update
calls remain unchanged.

When analyticsAllowed is false:

1. Consent row is updated.
2. Advertisement attribution records are deleted.
3. Verified advertisement click candidates
   are deleted.
4. Existing active session closure runs.
5. Existing consent response is returned.

All operations remain within the existing
transactional service method.

Personalization-only opt-out while analytics
remains allowed does not delete advertisement
attribution records.

### Explicit revoke and delete integration

Existing method:

AnalyticsConsentService.revokeAndDelete(
    UUID subjectId
)

Existing consent update remains unchanged.

Existing repository.deleteBehaviorHistory
call remains unchanged.

Updated repository.deleteBehaviorHistory
now calls deleteAdvertisementAttribution
before existing server-event and session
history deletion.

Existing server event cleanup preserved.
Existing session cleanup preserved.
Existing cascade behavior preserved.

### Concurrent write protection

Existing consent repository uses:

INSERT INTO analytics_consents
ON CONFLICT (subject_id) DO UPDATE

The consent update obtains a row-level lock.

Verified click service and order attribution
service use FOR UPDATE OF c on the same
consent row.

Intended transaction ordering:

If attribution acquires the lock first,
consent revocation waits, then deletes
the newly committed attribution records.

If consent revocation acquires the lock first,
attribution waits and must re-evaluate
current consent eligibility.

Consent update and cleanup commit together.

Cleanup failures are not silently ignored.

A database failure must roll back the consent
transaction rather than falsely report
successful cleanup.

Concurrency behavior requires runtime acceptance
before activation.

### Existing business data preservation

No DELETE statements target:

- public.orders
- public.order_items
- public.payments
- public.users
- public.advertisements
- public.advertisement_statistics_events

Legacy advertisement statistics remain unchanged.

Order business logic unchanged.
Payment business logic unchanged.
Advertisement publication unchanged.

Website source unchanged.
Android source unchanged.

### Account deletion

Existing attribution table foreign keys
reference analytics_subjects with
ON DELETE CASCADE.

Hard subject deletion therefore removes
dependent attribution data after the
migration is applied.

Soft account deletion and all account
deletion entry points require final review.

### Remaining limitations

- Java compilation pending.
- SQL runtime execution pending.
- Migration remains unapplied.
- Concurrent revoke and attribution behavior
  has not been runtime tested.
- Independent reviewer account eligibility
  refinement for order attribution is pending.
- Existing verified click service imports,
  account role/status comparisons and
  repository contracts require final audit.
- Consent timestamp semantics remain conservative.
- Repeated consent updates may exclude
  otherwise eligible historical clicks.
- Legacy advertisement statistics are not
  deleted by this attribution cleanup.
- Legacy statistics privacy policy remains
  a separate concern.
- Delayed click recovery and order attribution
  reconciliation remain pending.
- Trusted impression correlation for all six
  client advertisement event types remains pending.
- Payment capture and refund accounting pending.
- ADMIN attribution reporting pending.
- Retention and historical data lifecycle pending.

### Safety

Java files created: 0.
Java files updated: 2.
Documentation files updated: 15.

No backup created.
No automated tests executed.
Compilation deferred.
Database unchanged.
Production unchanged.
Attribution activation disabled.
Analytics activation unchanged.
No Git commit or push performed.

### Next stage

Stage 3.13.10.6.3:

Independent reviewer account eligibility
and verified click service contract refinement.

Then proceed to authoritative payment and
revenue reporting.

## Analytics Stage 3.13.10.6.3 - 2026-12-08 13:04:02 +03:00

Status: ATTRIBUTION ACCOUNT ELIGIBILITY
REFINEMENT SOURCE IMPLEMENTED.

Compilation: DEFERRED.
Runtime acceptance: PENDING.
Production activation: BLOCKED.

### Previous stage confirmation

Stage 3.13.10.6.2 completed successfully.

Advertisement attribution consent cleanup
implemented.

Verified click cleanup implemented.
Consent update integration implemented.
Explicit revoke and delete integration implemented.
Migration availability checks implemented.
Transactional cleanup implemented.
Consent lock coordination implemented.
Disabled feature cleanup supported.

Existing server event cleanup preserved.
Existing session cleanup preserved.
Legacy advertisement statistics unchanged.
Orders and payments unchanged.

Java files updated: 2.
Documentation files updated: 15.

### Updated Java files

backend/src/main/java/uz/osonmarket/analytics/
consent/AnalyticsAdvertisementClickService.java

backend/src/main/java/uz/osonmarket/analytics/
consent/AnalyticsAdvertisementOrderService.java

### UserRepository contract

Resolved actual UserRepository.java from
the backend Java source tree.

Resolved package declaration dynamically.

Actual import:

import uz.osonmarket.auth.persistence.UserRepository;

No hardcoded repository package assumption
retained in the two attribution services.

### Verified click service refinement

Updated role comparison to:

"USER".equals(String.valueOf(user.getRole()))

Updated status comparison to:

"ACTIVE".equals(String.valueOf(user.getStatus()))

This avoids direct String.equals comparison
against enum objects.

Existing reviewer test account exclusion
preserved.

Existing consent validation preserved.
Existing activation boundary preserved.
Existing verified impression and click SQL
preserved.

### Order attribution service refinement

Added UserRepository import.
Added final users dependency.
Extended constructor.
Assigned constructor dependency.

Before existing consent row lookup:

Load account using users.findById(userId).

Reject missing account.

Reject account unless role is USER.

Reject account unless status is ACTIVE.

Reject account when isReviewerTestAccount()
returns true.

Existing reviewer_test_order database condition
preserved.

Existing reviewerTest adapter condition
preserved.

Existing order ownership validation preserved.

Existing current consent checks preserved.

Existing seven-day attribution window preserved.

Existing one-attribution-per-order constraint
preserved.

### Mandatory user UX decision

Decision date: December 8, 2026.

The project owner explicitly requires that
analytics must not interrupt the ordinary
USER experience.

Applies to:

- Website
- Android application
- Future supported client platforms

Mandatory requirements:

1. No additional analytics popup.
2. No analytics consent modal.
3. No mandatory analytics onboarding screen.
4. No additional analytics banner.
5. No additional analytics registration step.
6. No additional analytics login step.
7. No analytics interruption during checkout.
8. No analytics interruption during payment.
9. No analytics interruption during browsing.
10. No analytics-specific notification that
    interrupts normal application usage.
11. No visible loading spinner solely for
    background analytics processing.
12. Analytics failures must not block ordinary
    application functionality.
13. Detailed analytics reporting remains
    restricted to authorized ADMIN access.
14. Analytics processing must minimize latency,
    network usage and device resource usage.

### Privacy and transparency boundaries

The nonintrusive UX requirement does not
authorize covert individual tracking.

Existing analytics consent and personalization
consent mechanisms remain preserved.

No automatic consent grant.

No forced consent.

No consent validation bypass.

No fabricated consent records.

No unauthorized individual behavior tracking.

Existing privacy controls may remain within
ordinary profile/settings navigation without
opening additional unsolicited screens.

Privacy policy must accurately disclose
applicable data collection and purposes.

Where affirmative consent is legally required,
individual tracking remains disabled until
valid consent exists.

Where mandatory disclosure requirements apply,
production activation remains blocked until
those requirements are satisfied.

Analytics and personalization must not be
enabled merely because a user registers,
logs in or continues using the application.

### USER and ADMIN separation

USER:

Normal browsing, search, shopping, payment,
chat and account functionality must continue
without analytics-related interruption.

Optional personalized recommendations may
be provided only when appropriate privacy
requirements are satisfied.

ADMIN:

Authorized analytics dashboards.
Aggregated statistics.
Permitted subject-level analysis.
Advertisement effectiveness reports.
Order attribution and financial reports.

ADMIN authorization and audit requirements
remain mandatory.

### Performance requirements

Background analytics must not block
ordinary business operations.

Existing synchronous after-commit callbacks
require performance review before activation.

Durable asynchronous recovery remains pending.

No new frontend or Android UI introduced
by this stage.

No existing UI removed by this stage.

### Remaining limitations

- Java compilation pending.
- Exact user getter and enum contracts require
  final compilation and verification.
- Account status and reviewer state can change
  concurrently after account eligibility lookup.
- Database migration remains unapplied.
- Runtime SQL verification pending.
- Consent concurrency acceptance pending.
- Candidate and order attribution recovery pending.
- Financial reporting pending.
- Refund-aware accounting pending.
- ADMIN attribution report pending.
- Trusted impression correlation pending.
- Retention and account deletion review pending.
- Privacy and platform compliance review pending.

### Safety

Java files updated: 2.
Documentation files updated: 15.

Website source unchanged.
Android source unchanged.
Existing advertisement statistics unchanged.
Order business logic unchanged.
Payment business logic unchanged.

No backup created.
No automated tests executed.
Compilation deferred.
Database unchanged.
Production unchanged.
Attribution activation disabled.
Analytics activation unchanged.
No Git commit or push performed.

### Next stage

Stage 3.13.10.7:

Authoritative payment and advertisement
attribution revenue reporting.

Use committed financial records.

Do not treat order creation as revenue.

Do not double-count manual and Hamyon
payment records.

Account for cancellation and refund semantics.

## Analytics Stage 3.13.10.7.2 - 2026-12-08 13:06:56 +03:00

Status: ADVERTISEMENT FINANCIAL REPOSITORY
SOURCE IMPLEMENTED.

Compilation: DEFERRED.
Runtime acceptance: PENDING.
Production activation: BLOCKED.

### Previous stage confirmation

Stage 3.13.10.6.3 completed successfully.

UserRepository package resolved.
Role and status comparisons refined.
Independent order reviewer exclusion added.
Consent and ownership protection preserved.

Mandatory nonintrusive USER experience
requirements documented in all 15 files.

No additional analytics popup, modal,
banner or mandatory onboarding screen.

No unauthorized individual tracking.
No automatic consent grant.

Stage 3.13.10.7.1 financial inspection
completed without source changes.

### Inspected financial contracts

CustomerOrder.java:
- orders.id
- orders.user_id
- orders.currency_code
- orders.grand_total
- orders.status
- orders.placed_at
- orders.reviewer_test_order

Payment.java:
- payments.id
- payments.order_id
- payments.currency
- payments.status
- payments.hamyon_attempt_id

PaymentTransaction.java:
- payment_transactions.id
- payment_transactions.payment_id
- payment_transactions.kind
- payment_transactions.amount
- payment_transactions.currency
- payment_transactions.recorded_at
- payment_transactions.related_transaction_id
- payment_transactions.refund_id

PaymentTransactionKind.java:
- PAYMENT_CAPTURE
- REFUND_PAYOUT
- REVERSAL

Existing financial migration:

20261224_order_financial_integration.sql

Existing authoritative financial views:

public.payment_ledger_entries
public.order_ledger_totals

The payment ledger view accounts for
approved captures, confirmed refunds and
recursive financial reversal direction.

Existing AdminPaymentStatisticsController
also uses payment_ledger_entries.

### Created Java file

backend/src/main/java/uz/osonmarket/analytics/
repository/AnalyticsAdvertisementFinancialRepository.java

Package:

uz.osonmarket.analytics.repository

Spring annotation:

@Repository

Constructor injection:

JdbcTemplate jdbc

### Created financial response record

FinancialSnapshot:

- UUID orderId
- String currency
- String orderStatus
- BigDecimal orderTotal
- BigDecimal capturedAmount
- BigDecimal refundedAmount
- BigDecimal netReceivedAmount
- long ledgerEntries
- boolean fullyPaid
- boolean partiallyPaid
- boolean cancelled

### Created methods

boolean schemaAvailable()

Checks PostgreSQL relation availability:

- public.payment_ledger_entries
- public.payment_transactions
- public.payments
- public.orders

No migration execution.

List<FinancialSnapshot> findOrderFinancials(
    UUID orderId,
    UUID userId,
    Instant asOf
)

Rejects null input and future asOf timestamps.

Returns empty list if required relations
are unavailable.

Returns empty list for missing orders,
ownership mismatch or reviewer test orders.

### SQL structure

CTE selected_order:

Selects one authoritative order.

Requires exact order ID and user ID.

Excludes reviewer_test_order.

Requires placed_at <= asOf.

Requires nonnull currency and grand_total.

CTE financial:

Reads existing payment_ledger_entries.

Joins selected_order by order_id.

Joins payment_transactions by ledger ID.

Joins payments by payment_id and order_id.

Requires ledger recorded_at <= asOf.

Requires payment and transaction currencies
to match order currency.

Groups by order_id and currency.

Aggregates ledger gross and refunded values.

Counts financial ledger entries.

CTE totals:

LEFT JOIN preserves orders without payment.

Uses zero only for missing matching
financial aggregates.

Calculates:

capturedAmount = SUM(ledger.gross)

refundedAmount = SUM(ledger.refunded)

netReceivedAmount =
    capturedAmount - refundedAmount

fullyPaid =
    orderTotal > 0
    AND netReceivedAmount >= orderTotal

partiallyPaid =
    netReceivedAmount > 0
    AND netReceivedAmount < orderTotal

cancelled =
    current order status equals CANCELLED

### Financial accounting decisions

Reuse the existing authoritative ledger.

Do not create a second financial ledger.

Do not use order creation as revenue.

Do not use requested payment amount
as received money.

Do not use payment status alone
as proof of received money.

Do not separately add Hamyon attempt
amounts to existing payment captures.

Manual, cash and Hamyon payments are
accounted for through their existing
financial ledger entries.

Refunds and reversals are reflected
through existing ledger semantics.

Partial payments are distinguished from
fully paid orders.

Cancelled orders retain their actual
financial amounts until corresponding
refunds or reversals are recorded.

Cancellation alone is not proof of refund.

Amounts are calculated using BigDecimal
and PostgreSQL numeric aggregation.

Different currencies must not be added
into one financial total.

Net received amount is not net profit.

### Privacy and access boundaries

Repository is internal only.

No public or USER endpoint created.

No new ADMIN endpoint created yet.

No user identity or financial data
is exposed through a new controller.

Future report service must enforce
ADMIN authorization and audit.

Future report queries must restrict
results to eligible attribution records
and applicable analytics consent.

Repository ownership condition is not
a substitute for authorization.

### Remaining limitations

- Repository is not yet connected to
  advertisement attribution reporting.
- Java compilation pending.
- Runtime SQL acceptance pending.
- Existing ledger view availability
  not verified against running database.
- Current order status is not a historical
  status snapshot at asOf.
- Current payment/refund eligibility in
  the existing view may affect historical
  asOf calculations.
- Currency mismatches are excluded from
  sums; explicit discrepancy reporting
  remains pending.
- Zero-total orders require separate
  business interpretation.
- Fully paid describes current net
  financial coverage, not lifetime
  successful payment history.
- Independent reviewer account filtering
  and current consent checks must be
  enforced by the attribution report.
- Bulk aggregation required for efficient
  ADMIN campaign reporting.
- Do not execute one repository query
  per order in large ADMIN reports.
- Attribution reconciliation pending.
- Trusted impression correlation pending.
- Retention and deletion review pending.

### Safety

Java files created: 1.
Java files updated: 0.
Documentation files updated: 15.

Existing payment ledger unchanged.
Existing financial migrations unchanged.
Existing payment statistics unchanged.
Existing advertisement statistics unchanged.
Order business logic unchanged.
Payment business logic unchanged.
Website source unchanged.
Android source unchanged.

No backup created.
No automated tests executed.
Compilation deferred.
Database unchanged.
Production unchanged.
Attribution activation disabled.
Analytics activation unchanged.
No Git commit or push performed.

### Next stage

Stage 3.13.10.8:

ADMIN advertisement attribution report.

Use bulk SQL aggregation.

Include attributed orders, paid orders,
partial payments, cancelled orders,
captured amounts, refunds and net received
amounts grouped by currency.

Keep click cohort conversion distinct
from order-to-click period ratios.

## Analytics Stage 3.13.10.8 - 2026-12-08 13:10:25 +03:00

Status: ADMIN ADVERTISEMENT ATTRIBUTION REPORT
SOURCE IMPLEMENTED.

Previous stage 3.13.10.7.2 confirmed:
Financial repository exists.
Required source anchors present.
Documentation complete: 15/15.
Duplicate creation attempt stopped safely.

### Created Java files

dto/request/
AnalyticsAdvertisementAttributionRequest.java

dto/response/
AnalyticsAdvertisementAttributionResponse.java

dto/response/
AnalyticsAdvertisementAttributionPage.java

repository/
AnalyticsAdminAdvertisementAttributionRepository.java

admin/
AnalyticsAdminAdvertisementAttributionService.java

controller/admin/
AnalyticsAdminAdvertisementAttributionController.java

All paths are relative to:
backend/src/main/java/uz/osonmarket/analytics/

### Updated Java file

enums/AnalyticsAdminAction.java

Added:
ADVERTISEMENT_ATTRIBUTION_VIEWED

Dedicated ADMIN audit action.

### New endpoint

POST /api/admin/analytics/advertisements/attribution/report

JWT authentication.
Existing ADMIN access service.
Dedicated audit action.
Cache-Control no-store.
Read-only transaction.
15-second transaction timeout.
REPEATABLE_READ report snapshot.

### Request contract

Instant from
Instant to
UUID advertisementId (optional)
String channel (optional)
String placement (optional)
int page
int size

Existing period and pagination validators reused.

Allowed channels:
WEB, APP.

Allowed placements:
HOME_BANNER
BETWEEN_CATEGORIES
BETWEEN_PRODUCTS
PRODUCT_DETAIL
HOME_POPUP
SEARCH_RESULTS

### Response contract

totals: grouped by currency.
campaigns: grouped by advertisement and currency.
verifiedClicks: separate period count.
page, size, hasMore.
schemaAvailable.
attributionConfigured.
financialAsOf.
attributionModel.
attributionWindowHours.
reportingBasis.

Each financial row includes:

advertisementId
currency
attributedOrders
fullyPaidOrders
partiallyPaidOrders
cancelledOrders
completedOrders
currencyMismatchOrders
orderValue
capturedAmount
refundedAmount
netReceivedAmount

### Repository implementation

Created schemaAvailable(), filtered(),
totals(), campaigns(), verifiedClicks().

Migration model column resolved:
attribution_model

Existing attribution migration preserved.

SQL eligible_orders CTE joins:

analytics_advertisement_attributions
analytics_advertisement_clicks
analytics_subjects
analytics_consents
orders
users

Subject and order ownership matched.
Click and attribution subject matched.
Current analytics consent required.
Current consent policy required.
Consent timestamp checked.
Active USER required.
Reviewer test orders excluded.
Last verified click model required.
Click must precede order.
168-hour attribution window enforced.

Date range uses order placed_at.
Financial snapshot uses current asOf.

### Financial aggregation

financial CTE joins:

payments
payment_transactions
payment_ledger_entries

Existing ledger gross and refunded
semantics reused.

One aggregate per order.

No N+1 financial queries.

No independent addition of Hamyon
provider payment amounts.

Currency mismatches counted separately.
Mismatching ledger amounts excluded.

Totals CTE preserves unpaid orders.

Captured amount and refunded amount
reported separately.

Net received equals captured minus refunded.

Fully paid requires positive order total
and net financial coverage.

Partially paid requires positive net
amount below order total.

Currency discrepancy prevents an order
from being classified as fully or
partially paid.

Cancelled order status does not erase
actual captured money.

Completed orders:
DELIVERED or PICKED_UP.

Financial totals separated by currency.

Campaign pagination:
size + 1.
Offset uses long multiplication.
Stable ordering by attributed order count,
advertisement UUID and currency.

### Reporting semantics

Order cohort uses order creation dates.

Financial values represent current
financial state of those orders.

Verified clicks use click occurrence dates.

Do not divide order-cohort counts by
period clicks and call it conversion rate.

A separate click-cohort conversion report
is required.

Do not label net received as net profit.

Product cost, advertising cost, taxes
and operational expenses are not calculated.

### USER experience

No additional popup.
No additional modal.
No additional screen.
No additional registration or login step.
No checkout interruption.
No new USER endpoint.

No consent bypass.
No unauthorized individual tracking.

### Remaining limitations

Compilation and SQL runtime verification pending.
Attribution migration remains unapplied.
Actual financial ledger column compatibility
requires final verification.
Independent reviewer account exclusion in
report queries requires final refinement.
Existing click and order ingestion exclude
reviewer accounts.

Current order status is not historical status.
Currency mismatch totals are partial amounts.
No true click-cohort conversion rate yet.
No campaign title enrichment yet.
No campaign cost or profit calculation.
No frontend ADMIN report integration yet.
No Android changes.
Attribution recovery and reconciliation pending.
Trusted impression correlation pending.
Consent concurrency acceptance pending.
Retention and account deletion review pending.

The dedicated audit action must be checked
against existing audit transaction behavior.

### Safety

Java files created: 6.
Java files updated: 1.
Documentation files updated: 15.

No backup.
No automated tests.
Compilation deferred.
Database unchanged.
Production unchanged.
Attribution activation disabled.
Analytics activation unchanged.
Existing payment logic unchanged.
Existing order logic unchanged.
Existing advertisement statistics unchanged.
No Git commit or push.

### Next stage

3.13.10.9:
Attribution reconciliation, click-cohort
conversion and final consistency refinement.

Then consolidated compilation and
advertisement analytics source closure.

## Analytics Stage 3.13.10.9.1 - 2026-12-08 13:11:12 +03:00

Status: CLICK COHORT CONVERSION SOURCE IMPLEMENTED.

Previous stage 3.13.10.8 confirmed successful.
Six Java files created.
One audit enum updated.
All 15 documentation files updated.

### Created file

dto/response/
AnalyticsAdvertisementConversionResponse.java

Fields:

verifiedClicks
matureClicks
pendingClicks
convertedClicks
attributedOrders
conversionPercent

### Updated files

repository/
AnalyticsAdminAdvertisementAttributionRepository.java

dto/response/
AnalyticsAdvertisementAttributionPage.java

admin/
AnalyticsAdminAdvertisementAttributionService.java

All paths relative to:
backend/src/main/java/uz/osonmarket/analytics/

### Repository method

conversion(
    AnalyticsAdvertisementAttributionRequest request,
    Instant asOf
)

SQL CTE eligible_clicks:

Filters by click occurrence date.
Requires current analytics consent.
Requires current consent policy.
Requires consent timestamp before click.
Requires active USER.
Supports advertisement, channel and placement filters.

SQL CTE mature_clicks:

Includes only clicks whose full 168-hour
attribution observation window has elapsed.

Recent clicks remain pending.

SQL CTE conversions:

Matches attribution click ID and subject ID.
Matches authoritative order ownership.
Excludes reviewer test orders.
Requires order creation after click.
Requires order creation within 168 hours.
Requires order creation before report snapshot.
Counts distinct orders per click.

Final aggregation:

verifiedClicks = all eligible period clicks.
matureClicks = clicks with completed observation.
pendingClicks = verifiedClicks - matureClicks.
convertedClicks = mature clicks with attributed orders.
attributedOrders = distinct orders per mature click.

conversionPercent =
    convertedClicks * 100 / matureClicks

Uses BigDecimal scale 2 HALF_UP.

Returns null when matureClicks is zero.

One click producing multiple orders counts
as one converted click.

### Reporting semantics

Click cohort conversion is separate from
order creation cohort financial reporting.

Conversion currently means attributed
order creation, not confirmed payment.

Do not label this metric paid conversion.

Cancelled orders remain order conversions.
Financial cancellation and refund metrics
remain separate.

Seven-day observation window reused from
existing attribution model.

No independent attribution model change.

### ADMIN integration

Existing report endpoint preserved:

POST /api/admin/analytics/advertisements/attribution/report

Added conversion response field.

Missing schema returns null conversion.

Existing verifiedClicks response field
preserved using conversion result.

Removed redundant separate click count
query from report execution.

Existing ADMIN access, audit, validation,
pagination and no-store behavior preserved.

Existing financial aggregation unchanged.

### Remaining limitations

Durable click and order recovery pending.
Late attribution correction pending.
Independent reviewer account filtering
in report queries pending.
Paid click conversion pending.
Attribution model consistency checks pending.
Trusted impression correlation pending.
Runtime SQL and financial acceptance pending.
Current consent concurrency review pending.
ADMIN frontend integration pending.
Retention and deletion review pending.

No additional USER popup or screen.
No consent bypass.
No automatic consent grant.

### Safety

Java files created: 1.
Java files updated: 3.
Documentation files updated: 15.

No backup created.
No automated tests executed.
Database unchanged.
Production unchanged.
Website unchanged.
Android unchanged.
Attribution activation disabled.
Analytics activation unchanged.

Consolidated backend compilation follows.

## Analytics Stage 3.13.10.9.2 - 2026-12-08 13:11:33 +03:00

Consolidated backend compilation: SUCCESS

Command:
mvn -DskipTests compile

Maven exit code: 0

Automated tests not executed.
Runtime SQL not verified.
Database unchanged.
Production unchanged.
Analytics activation unchanged.

Advertisement analytics source closure
remains pending until reconciliation
and remaining consistency issues are resolved.

## Analytics Stage 3.13.10.10-11 - 2026-12-08 13:13:01 +03:00

Status: ORDER AND VERIFIED CLICK RECOVERY
SOURCE IMPLEMENTED.

### Previous compilation

535 Java source files compiled.
Java release 17.
BUILD SUCCESS.
Duration: 18.200 seconds.
Finished: 2026-12-08T13:11:33+03:00.

### Previous script error

TypeNotFound:
IO.Text.UTF8Encoding

The previous script stopped before
any file modifications.

Corrected encoding type:
System.Text.UTF8Encoding

### Created Java files

backend/src/main/java/uz/osonmarket/analytics/
consent/AnalyticsAdvertisementOrderReconciliation.java

backend/src/main/java/uz/osonmarket/analytics/
consent/AnalyticsAdvertisementClickReconciliation.java

### Shared configuration

app.analytics.advertisement-attribution.enabled
Default false.

app.analytics.advertisement-attribution.activation-at
Default empty.

Both schedulers return immediately when disabled.

Activation timestamp must be valid
and must not be in the future.

Required database relations checked
before candidate queries.

### Order reconciliation

Initial delay: 120 seconds.
Fixed delay: 60 seconds.
Recovery horizon: seven days.
Candidate limit: 200.

Candidate selection requires:

Existing committed order.
Order after activation.
Order within recovery horizon.
Order not already attributed.
Active USER account.
Existing analytics subject.
Current analytics consent.
Current policy version.
Consent timestamp before order.
Non-reviewer test order.
Existing eligible verified click.
Matching subject.
Click before order.
Click within 168-hour attribution window.
Click after activation and consent timestamp.

Existing method reused:

AnalyticsAdvertisementOrderService.attributeOrder(
    userId,
    orderId
)

Existing independent reviewer exclusion,
transactional consent locking,
ownership validation and unique order
attribution constraint preserved.

### Verified click reconciliation

Initial delay: 90 seconds.
Fixed delay: 60 seconds.
Recovery horizon: seven days.
Candidate limit: 200.

Existing statistics table resolved from
AnalyticsAdvertisementClickService source.

Resolved table:
advertisement_statistics_events

Candidate selection requires:

Existing committed legacy CLICK.
ALL_USERS audience.
Authenticated visitor ownership.
Existing analytics subject.
Active USER account.
Current analytics consent.
Current policy version.
Consent timestamp before click.
Click after activation.
Click within recovery horizon.
No existing attribution click event.
No duplicate advertisement/impression pair.

Matching legacy IMPRESSION required:

Same advertisement.
Same impression.
Same visitor.
Same channel.
Same language.
Same placement.
ALL_USERS audience.
Impression before click.
Impression after activation.
Impression after consent timestamp.

Existing method reused:

AnalyticsAdvertisementClickService.recordVerifiedClick(
    userId,
    advertisementId,
    impressionId,
    clickEventId
)

Existing service revalidates candidates,
account eligibility, consent and
authoritative impression/click records.

No guest visitor identifiers copied
into the analytics attribution tables.

### Failure isolation

Individual candidate exceptions isolated.

Scheduler exceptions isolated.

Only exception class names logged.

No order or payment business operations
modified.

No synthetic impressions or clicks.

No new analytics subjects created.

No automatic consent grant.

No consent bypass.

### Remaining limitations

Existing attribution is not yet corrected
when a more recent eligible click is recovered.

Recovery is bounded to seven days.

Candidate starvation remains possible.

Multi-instance coordination pending.

Scheduler intervals and batch limits are
implementation defaults, not measured
production capacity.

Legacy statistics table resolution is
source-based, not database verification.

New Java source compilation pending.

Runtime SQL verification pending.

Frontend and Android analytics compilation
pending at advertisement milestone.

ADMIN report integration pending.

Trusted impression correlation for general
advertisement events remains pending.

### Safety

Java files created: 2.
Documentation files updated: 15.

No backup created.
No automated tests executed.
No additional compilation executed.

Database unchanged.
Production unchanged.
Website unchanged.
Android unchanged.

Attribution activation disabled.
Analytics activation unchanged.

No additional USER popup or screen.
No unauthorized individual tracking.

### Next stage

Late recovered click attribution correction.
Final advertisement analytics consistency.
Consolidated milestone compilation.

## Analytics Stage 3.13.10.12 - 2026-12-08 13:13:39 +03:00

Status: LATE ATTRIBUTION CORRECTION
SOURCE IMPLEMENTED.

### Previous stage confirmation

Stages 3.13.10.10-11 implemented successfully.

Encoding error corrected.
Legacy statistics table resolved:
advertisement_statistics_events.

Order recovery implemented.
Verified click recovery implemented.
Matching impression required.
Consent protection preserved.
Duplicate protection preserved.

Recovery interval: 60 seconds.
Recovery horizon: seven days.
Candidate limit: 200 per scheduler.

Java files created: 2.
Documentation files updated: 15.

### Updated Java files

backend/src/main/java/uz/osonmarket/analytics/
consent/AnalyticsAdvertisementOrderService.java

backend/src/main/java/uz/osonmarket/analytics/
consent/AnalyticsAdvertisementOrderReconciliation.java

### Attribution service changes

Replaced:

ON CONFLICT (order_id) DO NOTHING

With conditional:

ON CONFLICT (order_id) DO UPDATE

Updates only:

click_event_id
attributed_at

Requires existing attribution subject
to match the incoming subject.

Requires both previous and replacement
click records to belong to the same subject.

Requires replacement click to be newer
according to deterministic ordering:

(clicked_at, click_event_id)

Older or identical candidates cannot
overwrite a newer attribution.

Existing unique order constraint preserved.

Existing subject ownership preserved.

Existing consent row locking preserved.

Existing independent reviewer exclusion
preserved.

Existing activation boundary preserved.

Existing 168-hour attribution window
preserved.

Existing order eligibility preserved.

### Reconciliation changes

Previously selected only orders without
an attribution record.

Now selects:

1. Orders without attribution.
2. Orders with a newer eligible verified
   click than the existing attribution.

Replacement candidate must belong to
the same analytics subject.

Replacement click must precede order.

Replacement click must be within the
existing 168-hour attribution window.

Replacement click must satisfy current
consent timestamp.

Final activation boundary and complete
eligibility validation remain enforced
by the existing transactional service.

Existing scheduler interval, recovery
horizon and candidate limit unchanged.

### Financial consistency

An order retains one attribution record.

Financial amounts are not duplicated.

Existing financial reports dynamically
join the current attribution record.

A corrected attribution may move an
order and its financial amounts from
one advertisement campaign to another.

No payment or order records modified.

No synthetic clicks created.

### Privacy and USER experience

No additional USER popup.
No additional USER screen.
No mandatory consent onboarding.
No automatic consent grant.
No unauthorized individual tracking.
No consent bypass.

### Remaining limitations

SQL runtime verification pending.

Correction is limited to the existing
seven-day order recovery horizon.

Historical reports may change when
eligible delayed clicks are recovered.

No dedicated attribution correction
history table exists.

Candidate starvation and multi-instance
coordination remain pending.

Trusted impression correlation for
general advertisement events pending.

Independent reviewer account filtering
in report SQL remains pending.

Paid click conversion remains pending.

Backend, website and Android final
compilation pending.

ADMIN frontend integration pending.

### Safety

Java files updated: 2.
Documentation files updated: 15.

No backup created.
No automated tests executed.
No additional compilation executed.
Database unchanged.
Production unchanged.
Website unchanged.
Android unchanged.
Attribution activation disabled.
Analytics activation unchanged.
No Git commit or push.

### Next stage

3.13.11:
Advertisement analytics final consistency
and consolidated compilation.

## Analytics Stage 3.13.11 - 2026-12-08 13:14:32 +03:00

Status: COMPILATION PASSED

### Previous stage confirmation

Stage 3.13.10.12 source implemented.

AnalyticsAdvertisementOrderService.java:
Conditional attribution correction implemented.
Only newer eligible verified clicks can
replace existing attribution.

AnalyticsAdvertisementOrderReconciliation.java:
Missing and outdated attribution candidates
included in recovery.

One attribution per order preserved.
Consent and subject ownership preserved.
Order and payment business logic unchanged.

### Consolidated compilation

Backend:
mvn -DskipTests compile
Result: SUCCESS
Exit code: 0

Website:
tsc --noEmit
Result: SUCCESS
Exit code: 0

Android frontend:
tsc --noEmit
Result: SUCCESS
Exit code: 0

### Advertisement analytics source coverage

ADVERTISEMENT_VIEWED
ADVERTISEMENT_CLICKED
ADVERTISEMENT_CLOSED
ADVERTISEMENT_VIEW_DURATION
ADVERTISEMENT_VIDEO_STARTED
ADVERTISEMENT_VIDEO_COMPLETED

Six registered advertisement event types
have source-level integration.

Advertisement attribution source includes:

- Verified advertisement clicks.
- Matching authoritative impressions.
- Last verified click attribution.
- 168-hour attribution window.
- Order ownership validation.
- Current consent validation.
- Reviewer exclusions during ingestion.
- Bulk financial aggregation.
- Captured payment amounts.
- Refunds and reversals.
- Net received amounts.
- Currency isolation.
- Currency discrepancy reporting.
- Mature click cohort conversion.
- Pending click observation windows.
- Missing click recovery.
- Missing order attribution recovery.
- Late attribution correction.
- Consent revocation cleanup.
- ADMIN report endpoints.
- Dedicated ADMIN audit actions.

### Outstanding activation blockers

Runtime SQL acceptance.
Manual migration execution and verification.
Trusted impression correlation for general
advertisement analytics events.
Independent reviewer filtering in reports.
Financial ledger schema verification.
Recovery fairness and multi-instance coordination.
Consent concurrency acceptance.
Retention and account deletion review.
ADMIN frontend integration.
Actual Website and Android runtime acceptance.

TypeScript compilation is not a native
Android application build or device test.

Compilation does not establish runtime
correctness or production readiness.

### Safety

No source modifications in this stage.
Documentation files updated: 15.
No backup created.
No automated tests executed.
No migration executed.
Database unchanged.
Production unchanged.
Analytics activation unchanged.
Advertisement attribution disabled.
No Git commit or push.

No additional USER popup, modal or screen.
No automatic consent grant.
No unauthorized individual tracking.

### Next stage

If all compilation checks pass:
Proceed to Stage 3.14 source implementation.

Advertisement activation blockers remain
open for the final integration phase.

## Analytics Stage 3.14.2 - 2026-12-08 13:19:20 +03:00

Status: NOTIFICATION CLIENT SOURCE INTEGRATED.

### Website and Android
- NOTIFICATION_OPENED: drawer visibility transition.
- NOTIFICATION_CLICKED: notification selection.
- Native local notification taps integrated.
- Native Android push taps integrated.
- Promotion, system, chat and order targets preserved.
- Existing navigation unchanged.
- Existing notification read behavior unchanged.

### Analytics
- Existing analytics module reused.
- Existing account and UI binding reused.
- Existing SDK and consent policy preserved.
- No notification text collected.
- No order ID collected.
- No notification ID collected.
- No additional user-facing screens.
- Analytics errors isolated.

### Changed files
- frontend/src/components/NotificationsDrawer.tsx
- frontend/src/services/orderAlerts.ts
- mobile/src/components/NotificationsDrawer.tsx
- mobile/src/services/orderAlerts.ts

### Analytics modules
- Existing frontend analytics module reused.
- Matching mobile analytics module created if absent.

### Safety
- Backend unchanged.
- Database unchanged.
- Production unchanged.
- Analytics activation disabled.
- No migration executed.
- Automated tests not executed.
- Compilation pending.
- No Git commit or push.

### Next
Stage 3.14.3 - Backend validation and ADMIN reporting.

## Analytics Stage 3.14.2.2 - 2026-12-08 13:22:27 +03:00

Status: NOTIFICATION DRAWER HOOK ORDER FIXED.

- Relocated NOTIFICATION_OPENED useEffect.
- Effect now follows useNotifications() destructuring.
- Frontend and Android source corrected.
- Existing notification click tracking preserved.
- Existing notification navigation preserved.
- No business logic changed.
- Backend unchanged.
- Database unchanged.
- Production unchanged.
- Analytics activation remains disabled.
- Automated tests not executed.
- Compilation verification pending.
- No Git commit or push.

## Analytics Stage 3.14.3 - 2026-12-08 13:25:53 +03:00

Status: ADMIN NOTIFICATION REPORT SOURCE IMPLEMENTED.

- Added notification report request and response DTOs.
- Added notification statistics repository.
- Added notification ADMIN service and controller.
- Endpoint: POST /api/admin/analytics/notifications/report.
- ADMIN authorization and dedicated audit action integrated.
- NOTIFICATION_OPENED and NOTIFICATION_CLICKED aggregated.
- Unique subjects and sessions counted.
- CTR calculated from clicks / opens.
- WEB, APP and IOS channel breakdown.
- Daily report uses Asia/Tashkent.
- Pagination and period validators reused.
- No notification content or notification IDs collected.
- No additional user-facing screens or popups.
- Existing event ingestion and SDK unchanged.
- Event registry and foundation migration already contain both event types.
- Database unchanged; no migration executed.
- Production unchanged; activation remains disabled.
- Automated tests not executed.
- Compilation pending.
- No Git commit or push.

Next: Stage 3.14.3.1 - Compile and inspect SQL compatibility.

## Analytics Stage 3.14.3.2

- Corrected daily report timestamp conversion.
- Daily boundaries remain Asia/Tashkent.
- SQL now returns timezone-aware report timestamps.
- No database migration.
- No production changes.
- CTR semantics require separate verification.
- Compilation and tests pending.

## Analytics Stage 3.14.3 - Preview Security Correction

- Preview CSP disables JavaScript.
- Uploaded script elements are excluded from preview HTML.
- JavaScript resources are excluded from preview resource loading.
- JavaScript-enabled response flag is always false.
- Resource binding rejects JavaScript resources.
- Original package metadata remains available.
- Database unchanged.
- Production unchanged.
- Focused tests pending.

## Analytics Stage 3.14.3.3 - 2026-12-08 13:44:07 +03:00

Status: FULL VALIDATION COMPLETED.

- Preview security correction implemented.
- Preview JavaScript execution disabled.
- Uploaded scripts excluded from preview.
- JavaScript resource validation tightened.
- Focused preview tests: 67/67 passed.
- Full backend test suite: PASSED.
- Website TypeScript: PASSED.
- Android TypeScript: PASSED.
- No database migration executed.
- Production unchanged.
- Analytics activation unchanged.
- No Git commit or push.

## Analytics Stage 3.14.3.3

Status: JAVASCRIPT PREVIEW SECURITY FLAG FIXED.

- AdvertisementPackageDeliveryService.prepare corrected.
- AdvertisementPackageDeliveryService.deliverProtected corrected.
- javaScriptEnabled is always false.
- Original ZIP metadata remains unchanged.
- Preview CSP script-src none preserved.
- Existing HTML sanitization preserved.
- Database unchanged.
- Production unchanged.
- Automated regression tests pending.
- No Git commit or push.

## Analytics Stage 3.14.5.1 - 2026-12-08T14:32:59.3662993+03:00

- Reviewed advertisement backend audit containing 93 Java files.
- Updated backend/src/main/java/uz/osonmarket/advertising/admin/AdvertisementAnalyticsEligibility.java.
- Method: allows.
- USER role comparison now uses String.valueOf(user.getRole()).
- ACTIVE status comparison now uses String.valueOf(user.getStatus()).
- Supports string and conventional enum representations.
- Null user and reviewer account exclusions preserved.
- Audience, campaign, placement and creative validation preserved.
- No advertisement security policy relaxed.
- Existing advertisement statistics unchanged.
- Website and Android source unchanged.
- Git LF/CRLF warnings require no correction.
- No database migration or production deployment.
- Compilation deferred to consolidated milestone.
- Runtime acceptance and remaining advertisement regression issues pending.
- Analytics activation remains blocked.

## Analytics Stage 3.14.6.1 - 2026-12-08T14:35:14.3863488+03:00

- Created frontend/src/services/adminAdvertisementAnalyticsApi.ts.
- Added AdvertisementAnalyticsFilter.
- Added AdvertisementAnalyticsRow and AdvertisementAnalyticsReport.
- Added channel and placement types.
- Connected POST /api/admin/analytics/advertisements/report.
- Connected POST /api/admin/analytics/advertisements/attribution/report.
- Uses existing fetchWithSessionRefresh and sessionManager.
- Validates dates, pagination and advertisement UUID.
- Captures authentication epoch before requests.
- Rejects responses after authentication epoch changes.
- Supports AbortSignal cancellation.
- Uzbek error messages.
- Validates advertisement report response structure.
- Attribution response remains unknown until exact DTO integration.
- Missing schema is not converted into fabricated statistics.
- No changes to existing advertisement business logic.
- No USER interface changes.
- No Android source changes.
- No analytics activation.
- No database changes or deployment.
- Compilation deferred to consolidated milestone.
- Next: typed attribution DTO, Admin dashboard component,
  date filters, KPI cards, daily charts, campaign comparison,
  currency-separated financial results and menu integration.
- Full advertisement regression and runtime SQL verification
  remain pending.

## Analytics Stage 3.14.6.2-3 - 2026-12-08T14:37:19.7955354+03:00

### Attribution DTO integration

- Updated frontend/src/services/adminAdvertisementAnalyticsApi.ts.
- Replaced attribution Promise<unknown> with typed response.
- Added AnalyticsDecimal.
- Added AdvertisementAttributionRow.
- Added AdvertisementConversion.
- Added AdvertisementAttributionReport.
- Matched backend AnalyticsAdvertisementAttributionPage,
  AnalyticsAdvertisementAttributionResponse and
  AnalyticsAdvertisementConversionResponse.
- Validates schema/configuration flags and array structure.
- Existing session refresh and auth epoch checks preserved.

### Admin advertisement analytics UI

- Created frontend/src/components/AdminAdvertisementAnalytics.tsx.
- Created frontend/src/components/AdminAdvertisementAnalytics.css.
- Uzbek-only analytics interface.
- Responsive scoped dark theme.
- Date range, channel, placement and advertisement UUID filters.
- Default filter dates cover seven Tashkent calendar days.
- Exclusive end timestamp capped at current time.
- Explicit report loading button.
- Parallel activity and attribution requests.
- Independent error handling and cancellation.
- Auth epoch response guards and periodic session invalidation.
- Activity KPI cards and daily horizontal bar charts.
- Channel, placement and campaign tables.
- Verified, mature, pending and converted click statistics.
- Backend-provided conversion percentage.
- Currency-separated financial cards and campaign table.
- Attributed, fully paid, partially paid, completed and cancelled orders.
- Order value, captured amount, refunded amount and net received.
- Currency mismatch warnings.
- Net received is not presented as profit.
- Shared campaign pagination.
- Missing schema and disabled ingestion warnings.
- No fabricated financial or activity values.
- Loading, empty, error and retry states.
- Reduced motion support and keyboard focus styles.

### Limitations and remaining work

- Component is created but not mounted in Admin navigation yet.
- Admin-only route and menu integration required before exposure.
- Backend remains authoritative for access control.
- Campaign UUIDs shown because current report has no campaign names.
- Separate reversal totals are not exposed by current attribution DTO.
- No invented reversal values.
- Financial amounts formatted through JavaScript Number;
  exact arbitrary-precision display remains a refinement.
- Full response-field runtime validation remains pending.
- Shared pagination can exhaust one report before the other.
- Runtime SQL, browser acceptance and compilation pending.
- No changes to USER interface or Android source.
- No analytics activation, database migration or deployment.
- No unnecessary backups or repeated tests.
- Previous advertisement regression remains pending.

## Analytics Stage 3.14.6.4 - 2026-12-08T14:40:05.0923741+03:00

### Admin advertisement navigation integration

- Created frontend/src/components/AdminAdvertisementWorkspace.tsx.
- Updated frontend/src/components/AdminAdvertisementsPage.tsx.
- Replaced AdminDisplayAdvertisements import with
  AdminAdvertisementWorkspace import.
- Replaced the single AdminDisplayAdvertisements JSX opening
  component reference with AdminAdvertisementWorkspace.
- Preserved existing accessToken and language props.
- Added MANAGEMENT and ANALYTICS internal navigation views.
- MANAGEMENT remains the default view.
- Existing AdminDisplayAdvertisements component is preserved.
- Existing legacy advertisement statistics remain unchanged.
- Added Megaphone and BarChart3 navigation icons.
- Added Uzbek advertisement analytics navigation label.
- Added responsive navigation buttons and aria-pressed states.
- Analytics component mounts only when selected.
- Leaving analytics unmounts its requests and session guard.
- Reuses existing AdminAdvertisementsPage access boundary.
- Backend remains authoritative for ADMIN authorization.
- No new public route.
- No changes to USER pages or Android source.
- No advertisement publishing or audience policy changes.
- No analytics activation.
- No database changes or production deployment.

### Verification and remaining work

- Exact import and single JSX anchor validated before writes.
- Compilation and browser acceptance remain pending.
- Existing Admin route authorization must be confirmed
  during consolidated acceptance.
- Management component local state resets when switching views.
- Dedicated global Admin analytics sidebar remains pending.
- Advertisement regression and runtime SQL verification pending.
- Separate reversal totals remain unavailable in current DTO.
- Next: notification analytics Admin integration and remaining
  analytics modules, followed by consolidated validation.

## Analytics Stage 3.14.7.1 - 2026-12-08T14:42:49.8165356+03:00

### Main project scope

- Continue comprehensive Oson Market analytics.
- Advertisement business module redesign is not in scope.
- Existing business functions must remain unchanged.
- Admin analytics interface must be Uzbek and dark themed.
- Avoid unnecessary backups and repeated audits.
- Essential consolidated verification remains mandatory.

### Notification analytics API

- Created frontend/src/services/adminNotificationAnalyticsApi.ts.
- Connected POST /api/admin/analytics/notifications/report.
- Matched AnalyticsNotificationReportPage backend record.
- Request fields: from, to, channel, page, size.
- Response fields: summary, channels, daily, page, size,
  hasNext and timezone.
- Summary fields: opened, clicked, uniqueSubjects,
  uniqueSessions and ctr.
- Channel fields: channel, opened, clicked, uniqueSubjects.
- Daily fields: date, opened, clicked, uniqueSubjects.
- Runtime response validation added.
- Existing session refresh mechanism reused.
- Auth epoch and AbortSignal checks added.
- Uzbek error messages.
- No local persistence of report data.

### Notification analytics Admin component

- Created frontend/src/components/AdminNotificationAnalytics.tsx.
- Exported AdminNotificationAnalytics.
- Reused scoped analytics dark CSS without modifying
  advertisement components.
- Seven-day default date selection.
- Tashkent timezone.
- Website and Android platform filters.
- Explicit report loading.
- Panel openings and notification clicks.
- Unique subjects and sessions.
- Daily charts and detailed daily table.
- Platform comparison.
- Backend pagination using hasNext.
- Loading, empty, error and retry states.
- Session invalidation and request cancellation.
- No notification text or personal identifiers displayed.
- No USER-facing UI changes.

### Metric correctness

- Backend ctr represents clicked / opened, not delivered CTR.
- UI labels this as click-to-panel-opening ratio.
- Ratio can exceed 100 percent.
- Zero denominator displayed as unavailable.
- No delivery, read-rate or conversion statistics fabricated.
- Zero events do not prove ingestion is enabled.

### Previous stage documentation reconciliation

- Notification drawer hook placement and missing mobile
  useEffect import were corrected in earlier stages.
- Backend notification report constructor order corrected.
- Daily report timezone SQL corrected.
- Runtime database verification remains pending.
- Previous advertisement targeted regression passed 52 tests.
- Full advertisement regression was not verified after that fix.
- Advertisement analytics UI source exists but compilation
  and actual runtime acceptance remain pending.

### Remaining work

- Mount notification component in unified Admin analytics center.
- Profile, settings, authentication and system analytics.
- Notification delivery and attribution require separate
  authoritative event sources if implemented later.
- No database migration or production deployment.
- No analytics activation.
- No compilation or tests executed in this stage.
- Next stage: profile and settings analytics.

## Analytics Stage 3.15.1 - 2026-12-08T14:53:06.1390834+03:00

### Scope

- Continue comprehensive Oson Market analytics.
- Profile and language analytics integration.
- Website and Android source integration.
- Existing profile and language business logic preserved.

### New files

- frontend/src/analytics/integration/analyticsProfile.ts
- mobile/src/analytics/integration/analyticsProfile.ts

### Helper methods

- trackAnalyticsProfileOpened()
- captureAnalyticsLanguageChange()
- trackAnalyticsLanguageChanged(binding)

### Profile opening

- Updated frontend and mobile useAnalyticsNavigation.ts.
- Imported trackAnalyticsProfileOpened.
- Integrated after previous.current = current.
- Uses actual resolved PROFILE screen.
- Requires transition from a different screen.
- Requires visible document.
- Existing analytics navigation lifecycle preserved.
- Existing account, consent and session binding required.
- No raw profile fields collected.

### Language selection

- Updated frontend and mobile LanguageSelector.tsx.
- Replaced existing Select onChange callback with wrapper.
- Original onChange callback preserved.
- Same-language selection does not emit analytics event.
- Captures eligible analytics binding before callback.
- Checks current binding after callback.
- Emits LANGUAGE_CHANGED without raw input.
- Does not modify language persistence or API behavior.
- Does not collect names, phone numbers, email or passwords.

### Metric limitations

- PROFILE_OPENED represents eligible profile route entry.
- Hidden initial route entry may not be counted.
- SDK initialization and session restart may affect counts.
- LANGUAGE_CHANGED represents explicit selector change.
- It does not prove backend language persistence.
- Language changes outside LanguageSelector are not covered.
- Immediate session changes may suppress the event.
- Existing analytics consent requirements remain unchanged.
- No automatic consent grant.
- No additional popup or mandatory user interface.

### Validation

- All source paths checked before writing.
- Exact integration anchors validated.
- Six source files created or updated.
- Compilation deferred to consolidated validation.
- Event registry and backend runtime acceptance remain pending.
- No backup created.
- No tests executed.
- No database changes.
- No production changes.
- No analytics activation.

### Next

- PROFILE_UPDATED after successful backend commit.
- AVATAR_CHANGED after successful upload or removal commit.
- SETTINGS_OPENED integration at actual settings entry.
- Extend authoritative server event entity mapping.
- Profile and settings Admin reporting.
- Consolidated validation after related integrations.

## Analytics Stage 3.15.2 - 2026-12-08T14:54:59.6868690+03:00

### Backend profile and avatar analytics

- Updated profile/ProfileService.java.
- Created analytics/consent/AnalyticsProfileEvents.java.
- Updated analytics/repository/AnalyticsServerEventRepository.java.
- Updated analytics/repository/AnalyticsAdminEventSource.java.
- Created manual migration:
  20270202_analytics_profile_events.sql.
- Migration location follows existing advertisement attribution migration.

### Authoritative event sources

- ProfileService.update(UUID, ProfileRequests.Update):
  compare normalized firstName, lastName and phone before mutation.
- Emit PROFILE_UPDATED only when at least one field changes.
- Preserve original phone-change security notification.
- ProfileService.username(UUID, String):
  emit PROFILE_UPDATED only on actual username change.
- ProfileService.avatar(UUID, AvatarImages.Image):
  emit AVATAR_CHANGED after successful avatar replacement.
- ProfileService.deleteAvatar(UUID):
  emit AVATAR_CHANGED only when an existing avatar is removed.
- No event for deleting an already absent avatar.
- Password, email and language persistence behavior unchanged.

### Transaction and privacy rules

- Added AnalyticsProfileEvents.profileUpdated(UUID).
- Added AnalyticsProfileEvents.avatarChanged(UUID).
- Both delegate to afterCommit(UUID, EventType).
- Require active transaction and transaction synchronization.
- Record only after successful business commit.
- Existing AnalyticsServerEventService reused.
- Existing active USER and reviewer exclusion eligibility reused.
- Existing analytics consent, policy and activation checks preserved.
- Existing server-event feature flag remains unchanged.
- Random operation UUID generated once per registered event.
- No raw names, phone, email, username, password or avatar bytes stored.
- No artificial session or platform attribution.
- Analytics exceptions isolated from business operations.
- Optional field injection preserves existing ProfileService constructor.
- No changes to Website or Android business UI.

### Repository and migration

- Added PROFILE_UPDATED and AVATAR_CHANGED enum entries.
- Both use PROFILE_CHANGE entity type.
- Excluded these server-only events from client-side Admin event union.
- Prepared manual migration extending existing entity constraints.
- Added dedicated profile event/entity mapping constraint.
- Migration has not been applied.
- Existing constraint expressions are preserved in the proposed SQL.
- Exact database constraint compatibility requires verification
  before migration execution.

### Limitations and remaining work

- Avatar replacement counts successful uploads, including
  uploads of identical image content.
- Profile updates count operations, not number of fields changed.
- Username changes are included in PROFILE_UPDATED.
- No historical backfill.
- No durable outbox or recovery of lost after-commit callbacks.
- Random operation UUID does not deduplicate separate API requests.
- Server events have no reliable channel or session attribution.
- Profile and settings dedicated Admin report remains pending.
- SETTINGS_OPENED remains pending.
- Compilation and SQL runtime acceptance remain pending.
- No backup created.
- No tests executed.
- No database migration executed.
- No production deployment.
- No analytics activation.

## Analytics Stage 3.15.3 - 2026-12-08T14:57:06.7071317+03:00

### Settings analytics

- Checked actual explicit /settings JSX route declarations.
- Existing SECURITY screen remains separate.
- No artificial SETTINGS_OPENED events.
- No new user-facing settings page created.
- No changes to existing business navigation.
- Settings integration is conditional on an existing route.

### Actual integration results

frontend: SETTINGS_ROUTE_NOT_CONFIRMED
mobile: SETTINGS_ROUTE_NOT_CONFIRMED

### Conditional source changes

- analyticsProfile.ts: trackAnalyticsSettingsOpened().
- useAnalyticsNavigation.ts: visible SETTINGS entry tracking.
- analyticsRouteResolver.ts: SETTINGS route mapping if required.
- Existing account, consent and session guards reused.
- No personal settings values collected.
- No additional consent popup.
- No automatic consent grant.
- No private data collection.

### Limitations

- Route detection covers explicit JSX path declarations only.
- Relative, nested or object-configured routes require separate
  confirmation.
- Settings dialogs and drawers are not covered by this integration.
- Unconfirmed routes must not be reported as completed coverage.
- Existing profile analytics runtime validation remains pending.
- Profile server-event migration is prepared but not applied.
- Dedicated profile and settings Admin report remains pending.
- Compilation deferred.
- No tests or backups created.
- Database and production unchanged.
- Analytics activation remains disabled.

### Next

- Profile and settings Admin reporting.
- Authentication analytics.
- System analytics.
- Unified Admin analytics center.

## Analytics Stage 3.15.4 - 2026-12-08T14:58:21.6323495+03:00

### Previous stage result

- Stage 3.15.3 completed conditional route inspection.
- Frontend: SETTINGS_ROUTE_NOT_CONFIRMED.
- Mobile: SETTINGS_ROUTE_NOT_CONFIRMED.
- No source modifications in stage 3.15.3.
- All 15 documentation files updated.
- SETTINGS_OPENED remains unintegrated.
- No artificial settings events or new settings pages.

### Admin profile analytics API

- POST /api/admin/analytics/profile/report.
- Created six Java source files.
- Updated enums/AnalyticsAdminAction.java.
- Added PROFILE_STATISTICS_VIEWED audit action.

### Created files

- dto/request/AnalyticsProfileReportRequest.java
- dto/response/AnalyticsProfileStatisticsResponse.java
- dto/response/AnalyticsProfileReportPage.java
- repository/AnalyticsAdminProfileRepository.java
- admin/AnalyticsAdminProfileService.java
- controller/admin/AnalyticsAdminProfileController.java

### Request contract

- from: Instant, inclusive.
- to: Instant, exclusive.
- channel: optional WEB, APP or IOS.
- page: integer.
- size: integer.
- Existing period and pagination validators reused.

### Report metrics

- Unique analytics subjects.
- Unique client sessions.
- PROFILE_OPENED.
- PROFILE_UPDATED.
- AVATAR_CHANGED.
- LANGUAGE_CHANGED.
- SETTINGS_OPENED, reserved for future actual integration.
- Overall summary.
- Platform and server-source breakdown.
- Daily aggregation.
- Asia/Tashkent reporting timezone.
- Daily pagination with size plus one detection.

### Source attribution

- Reuse AnalyticsAdminEventSource.sql(jdbc).
- Preserve server-authoritative profile and avatar events.
- Server events retain NULL session and platform attribution.
- SERVER is a reporting source label, not a device platform.
- Channel-specific filtering excludes server events.
- No artificial device or session assignment.
- Distinct subjects calculated independently for each group.
- Group totals must not be summed as globally unique subjects.

### Response contract

- summary
- channels
- daily
- page
- size
- hasMore
- serverEventsAvailable
- serverEventsConfigured
- serverEventsIncluded
- reportingTimeZone

### Security

- Existing Admin access and audit services reused.
- Read-only transaction, timeout 15 seconds.
- Parameterized SQL.
- HTTP Cache-Control no-store.
- No raw profile fields or personal identifiers returned.
- No USER-facing changes.
- No advertisement business logic changes.

### Limitations

- SETTINGS_OPENED is not integrated in either client.
- Zero settings events must not imply zero settings usage.
- serverEventsAvailable only checks table existence.
- It does not prove profile-specific migration compatibility.
- serverEventsConfigured reflects the feature flag only.
- It does not prove a valid activation boundary or ingestion.
- serverEventsIncluded indicates source inclusion, not successful ingestion.
- Missing profile server-event migration can prevent recording.
- Audit database constraint compatibility remains unverified.
- SQL execution and Java compilation remain pending.
- Daily report returns recorded days only.
- No historical backfill.
- Admin frontend component and unified navigation remain pending.

### Execution

- Seven Java source files created or updated.
- Documentation updated across backend, frontend and mobile.
- No tests executed.
- No backups created.
- No database migration applied.
- No production deployment.
- No analytics activation.

### Next

- Profile analytics Admin frontend API and component.
- Authentication analytics.
- System analytics.
- Unified Admin analytics center.
- Consolidated validation.

## Analytics Stage 3.15.5 - 2026-12-08T14:59:49.5972085+03:00

### Previous stage

- Stage 3.15.4 source integration confirmed.
- Seven backend Java files created or updated.
- Profile Admin report endpoint created.
- Documentation 15/15 confirmed.
- Compilation and SQL acceptance deferred.

### Created frontend files

- src/services/adminProfileAnalyticsApi.ts
- src/components/AdminProfileAnalytics.tsx
- src/components/AdminProfileAnalytics.css

### API implementation

- POST /api/admin/analytics/profile/report.
- Typed ProfileAnalyticsFilter.
- Typed ProfileAnalyticsRow.
- Typed ProfileAnalyticsReport.
- Existing fetchWithSessionRefresh reused.
- Current access token and authentication epoch captured.
- AbortSignal forwarded.
- Session checked before and after JSON processing.
- Date and pagination input validation.
- Numeric metrics validated as nonnegative safe integers.
- Summary, channels, daily and server flags validated.
- Uzbek error messages.
- No new authentication implementation.

### Admin component

- Named and default AdminProfileAnalytics export.
- No required component props.
- Uzbek interface.
- Dark theme scoped under .om-pa.
- Default date range: seven Tashkent calendar days.
- Explicit report loading.
- Inclusive selected end date converted to exclusive timestamp.
- End timestamp capped at current time.
- Website and Android platform filters.
- No iOS selector because no actual iOS app is confirmed.
- Six KPI cards.
- Daily profile-opening horizontal bar chart.
- Platform and server-source statistics table.
- Daily statistics table.
- Thirty daily rows per page.
- Previous and next pagination.
- Loading, empty and error states.
- Retry action.
- Request cancellation on unmount and filter changes.
- Authentication epoch guard every 500 milliseconds.
- Report cleared on authentication epoch change.
- Responsive layout.
- Keyboard focus indicators.
- Reduced-motion support.
- No external chart dependency.

### Metric integrity

- Backend source is not treated as a device platform.
- Server-only metrics are not attributed to Website or Android.
- Missing server source displays unavailable values.
- SETTINGS_OPENED explicitly marked unintegrated.
- No fabricated settings usage count.
- Distinct subject totals are not summed across platforms.
- Only recorded days appear in daily reports.
- Backend configuration flag is not proof of successful ingestion.

### Limitations

- AdminProfileAnalytics is not mounted in navigation yet.
- Unified Admin analytics center remains pending.
- Session epoch monitoring uses a 500ms interval.
- Response validation covers metric values and selected flags;
  complete metadata validation remains pending.
- JavaScript safe integer validation rejects oversized counts.
- Daily chart represents the currently loaded page only.
- No automatic zero-filled calendar days.
- Server schema availability does not prove profile migration
  compatibility.
- Backend configuration does not prove valid activation boundary.
- Profile and avatar runtime ingestion remains unverified.
- SETTINGS_OPENED remains unintegrated.
- Compilation and browser acceptance remain pending.

### Execution

- Three frontend source files created.
- All 15 documentation files updated.
- No existing business component modified.
- No Android source changes.
- No database changes.
- No production deployment.
- No analytics activation.
- No tests executed.
- No backups created.

### Next

- Authentication analytics.
- System analytics.
- Unified Admin analytics navigation and report integration.
- Consolidated compilation and runtime validation.


## STAGE 3.16.1 - Authentication analytics foundation

Status: SOURCE FOUNDATION CREATED; NOT ACTIVATED.

Source changes:
- analytics/consent/AnalyticsAuthEvents.java created.
- loginSucceeded(UUID userId, UUID authSessionId) added.
- Existing server-event feature flag preserved; default false.
- Transaction synchronization records successful login after commit
  when invoked inside an active synchronized transaction.
- Outside a transaction, recording requires a trusted caller
  that has already completed authentication successfully.
- Existing consent, activation boundary and subject ownership
  checks remain delegated to AnalyticsServerEventService.
- Authentication session UUID is used as the deduplication key.
- AnalyticsServerEventRepository.EventType.LOGIN_SUCCEEDED added
  with AUTH_LOGIN entity type.
- AnalyticsAdminEventSource excludes client LOGIN_SUCCEEDED
  to avoid mixing untrusted client events with server events.
- AnalyticsChatEligibility role/status comparison normalized
  through String.valueOf; reviewer exclusion preserved.
- No password, OTP, access token, refresh secret, email,
  username or Google identity data collected.

Limitations:
- AUTH_LOGIN database constraint migration still pending.
- Actual login call-site integration still pending.
- SessionTokens and Google redemption controller require
  exact source confirmation.
- LOGOUT integration still pending.
- Registration and failed-login events are not in current registry.
- Profile SETTINGS_OPENED and Admin navigation remain pending.
- No compilation or runtime validation performed.
- No database migration applied.
- No production changes, deployment, activation or backups.

Next:
- Complete trusted login and explicit logout integration.
- Prepare compatible database constraints.
- Create Admin authentication reports.
- Integrate Admin navigation and final validation.


## STAGE 3.16.2 - 2026-12-08T15:04:17.1090221+03:00

### Trusted authentication analytics integration

Updated:
- backend/src/main/java/uz/osonmarket/auth/api/SessionController.java

Exact changes:
- Imported AnalyticsAuthEvents.
- Added Spring-injected analytics adapter field.
- Preserved existing constructor signature for compatibility.
- Added recordAnalyticsLogin(AccessTokens.Token token).
- Added recordAnalyticsLogin(token) inside attach(),
  after the existing refresh-cookie response header.
- Existing JwtDecoder validates the issued access token.
- Extracts only authenticated subject UUID and sid UUID.
- Rejects missing or invalid session identifiers.
- Calls AnalyticsAuthEvents.loginSucceeded.
- Existing server event deduplication uses auth session UUID.
- Existing consent and activation guards preserved.
- Existing ADMIN and reviewer exclusion preserved.
- Analytics failures cannot prevent authentication.
- No credentials or token values persisted in analytics.
- Existing refresh endpoint remains unchanged.
- Existing logout endpoint remains unchanged.
- Existing cookie, origin and device handling preserved.
- No changes to Website or Android interfaces.

### Coverage and limitations

- AuthController successful sign-in uses attach().
- OTP-confirmed sign-in uses attach().
- Verified sign-up also uses attach() and therefore
  counts as an authenticated session, not a separate registration.
- Google redemption coverage depends on its actual attach() usage.
- All other attach() callers must be checked before activation.
- Refresh endpoint does not invoke attach() directly.
- No separate registration or failed-login metric added.
- SQL AUTH_LOGIN entity constraint migration pending.
- Explicit LOGOUT event integration pending.
- Admin authentication report and navigation pending.
- Compilation and runtime verification deferred.
- Database unchanged.
- Production unchanged.
- Analytics not activated.
- No backups created.

## STAGE 3.16.3 - 2026-12-08T15:05:16.3387640+03:00

### Previous stage

- Stage 3.16.2 source integration confirmed.
- SessionController login analytics hook created.
- Documentation 15/15 confirmed.
- Compilation remains deferred.

### Authentication analytics migration

Created:
backend/src/main/resources/db/manual/20270203_analytics_auth_events.sql

- Prepared AUTH_LOGIN entity type support.
- Prepared LOGIN_SUCCEEDED event mapping.
- Preserves previous constraint expressions as an
  alternative to the new AUTH_LOGIN mapping.
- Adds dedicated authentication event mapping constraint.
- Requires existing analytics_server_events table.
- Must follow previous analytics migrations.
- Existing event registry foreign key remains unchanged.
- Existing unique entity/event constraint remains unchanged.
- Authentication session UUID remains the deduplication key.
- No historical login backfill.
- Migration has not been executed.
- Existing constraint definitions and compatibility must
  be verified before executing this migration.

### Authentication attach call-site discovery

backend\src\main\java\uz\osonmarket\auth\api\AuthController.java : 88 : sessions.attach(response, token, request);
backend\src\main\java\uz\osonmarket\auth\api\GoogleExchangeController.java : 29 : sessions.attach(response, token, request);
backend\src\main\java\uz\osonmarket\auth\api\GoogleExchangeController.java : 39 : sessions.attach(response, token, request);

- Discovery is read-only.
- Presence of an attach call does not by itself prove
  successful Google authentication coverage.
- Refresh, redemption and other callers require semantic
  verification before analytics activation.
- No authentication business logic modified.
- No passwords, OTP codes or token values collected.

### Remaining work

- Verify Google authentication call sites.
- Verify explicit LOGOUT event integration.
- Preserve existing logout checkpoint mechanism.
- Create Admin authentication report.
- Create Uzbek Dark Admin authentication component.
- Unified Admin analytics navigation.
- SETTINGS_OPENED remains unintegrated.
- Consolidated compilation and SQL acceptance pending.

### Execution

- One manual SQL migration created.
- Documentation updated across all three project parts.
- No database migration executed.
- No production changes.
- No analytics activation.
- No tests executed.
- No backups created.

## STAGE 3.16.4 - 2026-12-08T15:06:28.3283161+03:00

### Previous stage confirmation

- AUTH_LOGIN manual migration prepared.
- Migration 20270203_analytics_auth_events.sql not applied.
- AuthController.java attach call confirmed at line 88.
- GoogleExchangeController.java attach calls confirmed
  at lines 29 and 39.
- Google authentication paths reach the shared attach hook.
- Runtime Google login verification remains pending.

### Explicit logout analytics

Created:
- frontend/src/analytics/integration/analyticsAuth.ts
- mobile/src/analytics/integration/analyticsAuth.ts

Updated in both clients:
- src/services/logoutAnalyticsBridge.ts
- src/services/sessionManager.ts
- src/analytics/integration/useAnalyticsRuntime.ts

### New methods

- trackAnalyticsExplicitLogout()
- registerExplicitLogoutAnalytics(callback)
- notifyExplicitLogoutAnalytics()

### Integration details

- Existing sessionManager.logout() method reused.
- Notification invoked before createLogoutRequestBody().
- Existing account, consent and analytics session binding required.
- Existing analytics SDK track method reused.
- LOGOUT event submitted without credentials or personal fields.
- Callback bridge avoids a direct sessionManager dependency
  on the analytics SDK.
- Runtime registers callback through React useEffect.
- Callback removed during runtime cleanup.
- Existing logout checkpoint provider remains unchanged.
- Existing authEpoch increment remains unchanged.
- Existing local session clearing remains unchanged.
- Existing push unregister remains unchanged.
- Existing server logout request remains unchanged.
- No logout delay introduced.
- Analytics exceptions cannot prevent logout.
- No automatic refresh event is emitted by this hook.

### Privacy and activation

- Existing consent and account eligibility checks preserved.
- No automatic consent grant.
- No additional popup.
- No passwords, OTP codes or token values collected.
- Existing analytics activation flags unchanged.

### Important limitations

- LOGOUT is a best-effort client event.
- Asynchronous queue insertion can race with immediate
  session clearing and account-binding invalidation.
- Existing logout checkpoint does not automatically guarantee
  delivery of the new LOGOUT event.
- Successful server logout is not established by this event.
- All callers of sessionManager.logout() require verification
  before classifying the event as exclusively user-initiated.
- Durable logout delivery and deduplication remain pending.
- Compilation and runtime acceptance remain pending.
- No completed coverage claim until verified.

### Execution

- Eight client source files created or updated.
- All 15 documentation files updated.
- No backend business logic changes.
- No database changes.
- No production deployment.
- No analytics activation.
- No tests executed.
- No backups created.

### Next

- Admin authentication analytics report.
- Uzbek Dark Admin authentication component.
- System analytics.
- Unified Admin analytics navigation.
- Consolidated validation and logout delivery verification.

## STAGE 3.16.5 - 2026-12-08T15:07:35.4670890+03:00

### Previous stage confirmation

- Stage 3.16.4 client logout source integration confirmed.
- Eight frontend/mobile source files created or updated.
- Documentation 15/15 confirmed.
- Existing logout checkpoint and session clearing preserved.
- Logout delivery remains best-effort.
- Compilation and runtime verification deferred.

### Authentication Admin analytics

Endpoint:
POST /api/admin/analytics/auth/report

Created:
- dto/request/AnalyticsAuthReportRequest.java
- dto/response/AnalyticsAuthStatisticsResponse.java
- dto/response/AnalyticsAuthReportPage.java
- repository/AnalyticsAdminAuthRepository.java
- admin/AnalyticsAdminAuthService.java
- controller/admin/AnalyticsAdminAuthController.java

Updated:
- enums/AnalyticsAdminAction.java
- Added AUTH_STATISTICS_VIEWED audit action.

### Request contract

- from: inclusive Instant.
- to: exclusive Instant.
- channel: optional platform filter.
- page: integer.
- size: integer.
- Existing period and pagination validation reused.

### Statistics response

- day
- channel
- uniqueSubjects
- uniqueSessions
- loginSucceeded
- logoutEvents

### Report response

- summary
- channels
- daily
- page
- size
- hasMore
- serverEventsAvailable
- serverEventsConfigured
- serverEventsIncluded
- reportingTimeZone

### Architecture

- Existing profile report service and controller architecture reused.
- Existing Admin access authorization preserved.
- Existing Admin audit mechanism reused.
- Existing AnalyticsAdminEventSource reused.
- LOGIN_SUCCEEDED and LOGOUT events selected.
- Parameterized SQL.
- Read-only transaction with existing timeout.
- Cache-Control no-store.
- Asia/Tashkent daily reporting.
- Daily pagination with size-plus-one detection.
- Backend source represented separately as SERVER.
- Platform filtering excludes unattributed server events.
- No artificial session or platform assignment.

### Metric interpretation

- LOGIN_SUCCEEDED represents recorded authenticated sessions.
- Verified registration sessions can also be included.
- Token refresh is not intended to count as a new login.
- Authentication session UUID provides server deduplication.
- LOGOUT represents recorded client logout events.
- LOGOUT does not prove successful server session revocation.
- Login and logout counts are not a matched session cohort.
- Their difference must not be presented as online users.
- Unique sessions represent recorded client analytics sessions,
  not all authentication sessions.
- Distinct subjects across source groups are not additive.
- No failed-login or separate registration metric fabricated.
- No password, OTP, token or identity-provider data returned.

### Limitations

- Logout queue insertion and delivery remain unverified.
- Google authentication runtime acceptance remains pending.
- Login method breakdown is unavailable.
- Server login platform attribution is unavailable.
- AUTH_LOGIN migration has not been applied.
- Server table existence does not establish migration compatibility.
- Server configuration flag does not prove active ingestion.
- Audit constraint compatibility remains unverified.
- Java compilation and SQL execution remain pending.
- Admin frontend component and unified navigation remain pending.
- No historical backfill.

### Execution

- Seven Java files created or updated.
- All 15 documentation files updated.
- No existing authentication business logic modified.
- No database changes.
- No production deployment.
- No analytics activation.
- No tests executed.
- No backups created.

### Next

- Stage 3.16.6: Uzbek Dark Admin authentication interface.
- System analytics.
- Unified Admin analytics center.
- Consolidated validation and outstanding reliability fixes.

## STAGE 3.16.6 - 2026-12-08T15:09:08.9473504+03:00

### Previous stage confirmation

- Stage 3.16.5 source integration confirmed.
- Seven backend Java files created or updated.
- Authentication Admin report endpoint created.
- Documentation 15/15 confirmed.
- Compilation and runtime verification deferred.

### Created frontend files

- src/services/adminAuthAnalyticsApi.ts
- src/components/AdminAuthAnalytics.tsx
- src/components/AdminAuthAnalytics.css

### API integration

- POST /api/admin/analytics/auth/report.
- Existing profile API transport architecture reused.
- AuthAnalyticsFilter request contract.
- AuthAnalyticsRow response contract.
- AuthAnalyticsReport response contract.
- loginSucceeded and logoutEvents metrics.
- Removed profile-specific metric fields and validators.
- Existing fetchWithSessionRefresh reused.
- Existing access token and auth epoch guards preserved.
- AbortSignal forwarded.
- Numeric metric validation preserved.
- Date and pagination validation preserved.
- Uzbek error messages.

### Admin interface

- Named and default AdminAuthAnalytics exports.
- No required component props.
- Uzbek interface.
- Scoped dark theme under .om-au.
- Existing profile analytics visual standard reused.
- Default seven-day Tashkent date range.
- Explicit report loading.
- Website and Android filters.
- Four KPI cards.
- Daily dual-series login/logout bar chart.
- Separate login and logout colors.
- Platform and server-source statistics.
- Daily statistics table.
- Thirty daily rows per page.
- Pagination.
- Loading, empty, error and retry states.
- Responsive layout.
- Reduced-motion support.
- Keyboard focus indicators.
- Request cancellation.
- Authentication epoch monitoring every 500 milliseconds.
- No external chart dependencies.

### Metric integrity

- Server login counts have no fabricated platform attribution.
- Server source is not treated as a device platform.
- Unavailable server login metrics display a dash.
- Logout delivery limitation is explicitly displayed.
- Login and logout counts are not matched session cohorts.
- Online users are not calculated from their difference.
- No fabricated failed-login metric.
- No fabricated separate registration metric.
- No fabricated login-method breakdown.
- Unique subject totals are not additive across sources.
- Backend configuration is not proof of successful ingestion.
- No personal identifiers or credentials displayed.

### Limitations

- AdminAuthAnalytics is not mounted in navigation yet.
- AdminProfileAnalytics navigation also remains pending.
- Unified Admin analytics center remains pending.
- AUTH_LOGIN migration prepared but not applied.
- Login integration runtime acceptance pending.
- Google login runtime acceptance pending.
- Logout delivery remains best-effort.
- Logout caller classification remains unverified.
- Logout event queue insertion can race with session clearing.
- Authentication report SQL execution remains unverified.
- Audit constraint compatibility remains unverified.
- API metadata validation remains partial.
- Daily chart displays the current report page only.
- Java and TypeScript compilation remains pending.
- No complete authentication coverage claim.

### Execution

- Three frontend source files created.
- All 15 documentation files updated.
- No existing business component modified.
- No database changes.
- No production deployment.
- No analytics activation.
- No tests executed.
- No backups created.

### Next

- Stage 3.17: system analytics.
- Remaining registered analytics event coverage.
- Unified Admin analytics center.
- Outstanding delivery and schema reliability fixes.
- Consolidated compilation and runtime acceptance.

## STAGE 3.17.1 - 2026-12-08T15:10:28.0303744+03:00

### Previous stage confirmation

- Stage 3.16.6 source creation confirmed.
- Authentication Admin API and component created.
- Uzbek dark theme and daily charts created.
- Three frontend source files created.
- Documentation 15/15 confirmed.
- Admin navigation remains pending.
- Authentication runtime verification remains pending.

### System analytics registry

Existing registered events:
- API_ERROR
- UI_ERROR
- PAGE_LOAD_DURATION

### Created files

- frontend/src/analytics/integration/analyticsSystem.ts
- mobile/src/analytics/integration/analyticsSystem.ts

### Updated files

- frontend/src/analytics/integration/useAnalyticsRuntime.ts
- mobile/src/analytics/integration/useAnalyticsRuntime.ts

### New methods

- trackSystemEvent()
- trackAnalyticsApiError(status)
- trackAnalyticsUiError()
- trackAnalyticsPageLoad(durationMs)
- installAnalyticsSystemMonitoring()

### System monitoring

- Existing analytics SDK reused.
- Existing consent and account binding required.
- Current analytics session binding checked.
- Existing runtime activation flag preserved.
- UI_ERROR connected to browser ErrorEvent listener.
- Event listener removed during runtime cleanup.
- API_ERROR helper accepts HTTP 500-599 only.
- API_ERROR transport call-site integration remains pending.
- Error telemetry limited to five attempts per ten seconds.
- Error limit resets when analytics binding changes.
- PAGE_LOAD_DURATION helper validates positive duration.
- Duration is rounded to integer milliseconds.
- Navigation Timing API integration prepared.
- Historical navigation timing is not backfilled.
- No synthetic page load durations.
- No global fetch monkey patch.
- No changes to existing API requests.
- No changes to application error handling.

### Privacy

- No raw error messages collected.
- No stack traces collected.
- No request URLs collected.
- No request or response bodies collected.
- No headers, passwords, OTP or token values collected.
- No private user data added to analytics.
- No additional consent popup.
- No automatic consent grant.
- Existing analytics activation remains unchanged.

### Limitations

- API_ERROR helper is not connected to transport yet.
- UI_ERROR covers browser ErrorEvent only.
- React error boundaries and native Android crashes
  require separate integration.
- Unhandled promise rejections are not collected.
- Error throttling can intentionally undercount events.
- Error counts are not total application failure counts.
- Initial document navigation generally begins before
  runtime monitoring installation and is therefore excluded.
- PAGE_LOAD_DURATION actual eligible measurement remains
  pending a trusted page-readiness integration.
- SPA route readiness measurement is not yet implemented.
- No native Android startup duration measurement.
- Compilation and runtime acceptance pending.
- Admin system report and navigation pending.

### Execution

- Four client source files created or updated.
- All 15 documentation files updated.
- No backend business logic changes.
- No database changes.
- No production deployment.
- No analytics activation.
- No tests executed.
- No backups created.

### Next

- Integrate API_ERROR with existing API transport.
- Exclude analytics transport errors to prevent recursion.
- Integrate actual page-readiness duration.
- Create Admin system analytics report.
- Create Uzbek Dark Admin system interface.
- Unified Admin analytics center.
- Consolidated validation.

## STAGE 3.17.2 - 2026-12-08T15:11:38.1396157+03:00

### Previous stage confirmation

- Stage 3.17.1 source integration confirmed.
- System analytics helpers created in both clients.
- UI_ERROR browser listener integrated.
- Four source files updated.
- Documentation 15/15 confirmed.
- Compilation and runtime acceptance pending.

### API error analytics integration

Created in frontend and mobile:
- src/services/systemAnalyticsBridge.ts

Updated in frontend and mobile:
- src/services/sessionManager.ts
- src/analytics/integration/analyticsSystem.ts
- src/analytics/integration/useAnalyticsRuntime.ts

### New methods

- registerAnalyticsApiErrorObserver()
- captureAnalyticsApiErrorObserver()
- captureAnalyticsApiError()

### Transport integration

- Existing fetchWithSessionRefresh() reused.
- Existing performFetch() transport reused.
- Observer captured before the network request.
- Current analytics binding required before capture.
- Current binding checked again before event submission.
- Request auth epoch captured.
- Changed auth epoch suppresses reporting.
- Aborted requests excluded.
- Only HTTP 500-599 responses recorded.
- Original Response object returned unchanged.
- Existing headers, body, credentials and signal preserved.
- Existing retry and refresh behavior preserved.
- Existing network error handling preserved.
- No additional API request retries.
- No global fetch monkey patch.
- Callback bridge avoids direct SDK dependency
  from sessionManager.
- Observer removed during runtime cleanup.
- Existing runtime activation flag preserved.

### Recursion and privacy protection

- Only requests to configured backend origin eligible.
- Only /api/ paths eligible.
- Paths containing analytics excluded.
- Admin API paths excluded.
- Authentication API paths excluded.
- External origin requests excluded.
- No endpoint URL transmitted.
- No request body or response body collected.
- No headers or credentials collected.
- No raw error message collected.
- HTTP status used for eligibility only.
- Existing error rate limit preserved.
- Existing consent and account binding preserved.
- No automatic consent grant.
- No additional popup.
- No private user information added.

### Limitations

- Only requests using fetchWithSessionRefresh covered.
- Direct fetch and native transports outside this function
  require separate source verification.
- Network exceptions are not counted as HTTP API errors.
- HTTP 4xx responses intentionally excluded.
- Authentication and Admin failures intentionally excluded.
- API_ERROR counts are throttled observed server failures,
  not complete backend failure totals.
- No endpoint-specific or HTTP-status breakdown.
- No request denominator for calculating error rates.
- PAGE_LOAD_DURATION actual page-readiness integration
  remains pending.
- UI_ERROR React boundary and native crash coverage pending.
- Compilation and runtime verification pending.
- No complete system analytics coverage claim.

### Execution

- Eight client source files created or updated.
- All 15 documentation files updated.
- No backend business logic changes.
- No database changes.
- No production deployment.
- No analytics activation.
- No tests executed.
- No backups created.

### Next

- Stage 3.17.3: page-readiness duration integration.
- Admin system analytics backend report.
- Uzbek Dark Admin system interface.
- Unified Admin analytics navigation.
- Consolidated validation.

## STAGE 3.17.3 - 2026-12-08T15:12:58.4617154+03:00

### Previous stage confirmation

- Stage 3.17.2 source integration confirmed.
- API_ERROR integrated into shared authenticated transport.
- Website and Android source updated.
- Eight source files updated.
- Documentation 15/15 confirmed.
- Compilation and runtime verification deferred.

### Created in frontend and mobile

- src/analytics/integration/useAnalyticsPageReadiness.ts

### Updated in frontend and mobile

- src/analytics/integration/useAnalyticsNavigation.ts

### New hook

useAnalyticsPageReadiness(
    enabled,
    routeKey,
    measurable,
    contentReady
)

### Measurement architecture

- Existing analytics navigation architecture reused.
- Existing resolveAnalyticsRoute reused.
- Existing analyticsCatalogContextStore reused.
- Initial integration restricted to PRODUCT_DETAIL.
- Starts measurement when an eligible unresolved
  product route is observed.
- Completes measurement after product context becomes
  available and the next animation-frame callback runs.
- Uses monotonic performance.now timing.
- Uses existing trackAnalyticsPageLoad helper.
- Emits PAGE_LOAD_DURATION.
- Maximum accepted measurement is 120 seconds.
- Already-resolved product routes are not measured.
- No synthetic zero-duration events.
- No historical measurements.
- No fabricated readiness for other screens.
- Existing navigation events preserved.
- Existing catalog context behavior preserved.
- Existing product business logic preserved.

### Account and lifecycle protection

- Current analytics binding required at measurement start.
- Same binding required at measurement completion.
- Route changes invalidate pending measurement.
- Background visibility invalidates measurement.
- Pagehide invalidates measurement.
- Animation-frame callback cancelled during cleanup.
- Duplicate completion suppressed per measurement.
- Existing consent and runtime activation guards preserved.
- No additional consent popup.
- No automatic consent grant.

### Privacy

- Route key remains in temporary memory only.
- No raw URL transmitted.
- No product name transmitted.
- No request or response body transmitted.
- No credentials or private data collected.
- Only duration and registered event type submitted.

### Metric interpretation and limitations

- Measures observed product-route context readiness.
- Does not measure complete browser navigation duration.
- Does not establish actual completed browser paint.
- Does not guarantee all images or secondary resources loaded.
- Timing begins after React observes the unresolved route,
  not necessarily at the original user click.
- Cached or immediately resolved routes may be excluded.
- Backgrounded and abandoned measurements excluded.
- Other application screens remain unintegrated.
- Native Android startup measurement remains pending.
- Initial document load remains conservatively excluded.
- SDK queue acceptance and backend ingestion unverified.
- No complete page-load coverage claim.
- Compilation and runtime acceptance pending.

### Execution

- Four client source files created or updated.
- All 15 documentation files updated.
- No backend business logic changes.
- No database changes.
- No production deployment.
- No analytics activation.
- No tests executed.
- No backups created.

### Next

- Stage 3.17.4: Admin system analytics backend report.
- Stage 3.17.5: Uzbek Dark Admin system interface.
- Remaining event coverage.
- Unified Admin analytics navigation.
- Consolidated compilation and runtime acceptance.

## STAGE 3.17.4 - 2026-12-08T15:14:42.3615408+03:00

### Previous stage confirmation

- Stage 3.17.3 source integration confirmed.
- Product-route readiness measurement integrated.
- Website and Android updated.
- Four client source files updated.
- Documentation 15/15 confirmed.
- Other screen readiness remains pending.
- Compilation and runtime acceptance remain pending.

### System Admin analytics endpoint

POST /api/admin/analytics/system/report

### Created files

- dto/request/AnalyticsSystemReportRequest.java
- dto/response/AnalyticsSystemStatisticsResponse.java
- dto/response/AnalyticsSystemReportPage.java
- repository/AnalyticsAdminSystemRepository.java
- admin/AnalyticsAdminSystemService.java
- controller/admin/AnalyticsAdminSystemController.java

### Updated file

- enums/AnalyticsAdminAction.java
- Added SYSTEM_STATISTICS_VIEWED audit action.

### Request contract

- from: inclusive Instant.
- to: exclusive Instant.
- channel: optional platform filter.
- page: integer.
- size: integer.
- Existing period and pagination validation reused.

### Statistics response contract

- day
- channel
- uniqueSubjects
- uniqueSessions
- apiErrors
- uiErrors
- pageLoadSamples
- averageLoadMs
- minimumLoadMs
- maximumLoadMs
- p50LoadMs
- p95LoadMs
- p99LoadMs

### Report response contract

- summary
- channels
- daily
- page
- size
- hasMore
- serverEventsAvailable
- serverEventsConfigured
- serverEventsIncluded
- reportingTimeZone

### Repository implementation

- Reads existing analytics_events.
- Joins analytics_sessions.
- Checks matching session and subject.
- Selects API_ERROR, UI_ERROR and PAGE_LOAD_DURATION.
- Uses parameterized period and channel filters.
- Counts observed API errors.
- Counts observed UI errors.
- Counts valid page-load samples.
- Accepts positive durations up to 86400000 milliseconds.
- Calculates average duration.
- Calculates minimum and maximum duration.
- Calculates P50, P95 and P99 using percentile_cont.
- Rounds decimal statistics to two decimal places.
- Missing duration samples return null duration metrics.
- Summary aggregates complete selected period.
- Channel grouping.
- Daily grouping in Asia/Tashkent timezone.
- Daily pagination using size-plus-one.
- No artificial zero-duration measurements.
- No new database table required by this report.

### Admin security

- Existing authentication report service architecture reused.
- Existing Admin authorization reused.
- Existing audit mechanism reused.
- Existing read-only transaction configuration reused.
- Existing period and pagination validation reused.
- Existing Cache-Control no-store behavior reused.
- No user-facing report endpoint.
- No raw error content returned.
- No URLs, request bodies or credentials returned.

### Metric interpretation

- API_ERROR represents throttled observed HTTP 5xx errors
  from eligible shared client transport requests.
- UI_ERROR represents throttled observed browser ErrorEvents.
- Neither metric represents every system failure.
- No total request denominator is currently available.
- No fabricated API error percentage.
- No fabricated uptime or availability percentage.
- Page-load samples currently represent observed product
  context readiness, not full page resource loading.
- P50, P95 and P99 are interpolated sample percentiles.
- All duration metrics are expressed in milliseconds.
- Percentiles from separate channels must not be averaged
  to obtain a global percentile.
- Distinct subjects and sessions are not additive
  across daily or channel groups.
- Server event ingestion is not required for this report.
- Existing report envelope retained for compatibility.
- Server source availability returns false intentionally.
- Server configuration metadata is not a system health signal.

### Limitations

- PostgreSQL execution remains unverified.
- Actual schema column and join compatibility require
  consolidated verification.
- Java compilation remains pending.
- Admin audit constraint compatibility remains pending.
- Percentile query performance remains unverified.
- Small sample counts can produce unstable percentiles.
- No complete backend error monitoring.
- No endpoint-specific breakdown.
- No native Android crash monitoring.
- No React error boundary coverage.
- No other screen readiness integration.
- No full browser navigation timing coverage.
- Admin system frontend component remains pending.
- Unified Admin navigation remains pending.
- Existing analytics runtime remains disabled.

### Execution

- Seven Java files created or updated.
- All 15 documentation files updated.
- No existing business logic modified.
- No database changes.
- No production deployment.
- No analytics activation.
- No tests executed.
- No backups created.

### Next

- Stage 3.17.5: Uzbek Dark Admin system interface.
- Unified Admin analytics center.
- Remaining registered event coverage.
- Outstanding reliability fixes.
- Consolidated compilation and runtime acceptance.

## STAGE 3.17.5 - 2026-12-08T15:16:06.7896390+03:00

### Previous stage confirmation

- Stage 3.17.4 source integration confirmed.
- Seven backend Java files created or updated.
- System Admin report endpoint created.
- API and UI error statistics created.
- Average, minimum and maximum duration created.
- P50, P95 and P99 percentile queries created.
- Daily and platform grouping created.
- Documentation 15/15 confirmed.
- Compilation and runtime acceptance deferred.

### Created frontend files

- src/services/adminSystemAnalyticsApi.ts
- src/components/AdminSystemAnalytics.tsx
- src/components/AdminSystemAnalytics.css

### API contract

POST /api/admin/analytics/system/report

- Existing authentication analytics transport reused.
- SystemAnalyticsChannel.
- SystemAnalyticsFilter.
- SystemAnalyticsRow.
- SystemAnalyticsReport.
- Existing access token handling preserved.
- Existing fetchWithSessionRefresh preserved.
- Existing auth epoch validation preserved.
- AbortSignal forwarded.
- Existing integer metric validation preserved.
- API error, UI error and page-load sample counts added.
- Six nullable duration metrics added.
- Component validates finite positive duration metrics.
- Missing duration values must be null.
- Duration values must agree with sample availability.
- Invalid duration payloads rejected.

### Admin interface

- Named and default AdminSystemAnalytics exports.
- No required component props.
- Uzbek interface.
- Scoped dark theme under .om-sy.
- Existing Admin visual standard reused.
- Eight KPI cards.
- API error count.
- UI error count.
- Page-load sample count.
- Average load duration.
- Minimum load duration.
- Maximum load duration.
- Unique subjects.
- Unique analytics sessions.
- P50, P95 and P99 percentile visualization.
- Daily dual-series API/UI error chart.
- Daily average load duration chart.
- Platform statistics table.
- Daily detailed statistics table.
- Default seven-day Asia/Tashkent period.
- Website and Android filters.
- Explicit report loading.
- Thirty daily rows per page.
- Pagination.
- Loading, empty, error and retry states.
- Request cancellation.
- Auth epoch monitoring every 500 milliseconds.
- Responsive KPI grid.
- Horizontally scrollable detailed tables.
- Reduced-motion support.
- No external chart dependencies.

### Metric integrity

- Missing durations displayed as a dash.
- No fabricated duration values.
- Zero recorded errors does not prove zero actual errors.
- API error counts represent eligible observed HTTP 5xx.
- UI error counts represent observed browser ErrorEvents.
- Existing throttling can intentionally undercount errors.
- No fabricated API error percentage.
- No fabricated uptime or availability percentage.
- Page-load duration currently represents observed
  product-context readiness.
- Full resource loading is not established.
- Small sample percentile limitation displayed.
- Daily charts display the current report page only.
- Server-event availability flags are not interpreted
  as system health indicators.

### Privacy

- No raw error messages displayed.
- No stack traces displayed.
- No credentials or private user content displayed.
- No new user-facing interface.
- No additional consent popup.
- No analytics activation.

### Limitations

- AdminSystemAnalytics not mounted in navigation.
- Other Admin analytics components also require mounting.
- Other screen readiness integration pending.
- Native Android crash monitoring pending.
- React error boundary monitoring pending.
- Direct fetch coverage remains incomplete.
- No complete backend infrastructure monitoring.
- No API request denominator.
- No endpoint-specific error statistics.
- SQL execution remains unverified.
- Percentile query performance remains unverified.
- Java and TypeScript compilation pending.
- Runtime analytics ingestion pending.
- Existing analytics activation remains disabled.
- No complete system monitoring coverage claim.

### Execution

- Three frontend source files created.
- All 15 documentation files updated.
- No existing business component modified.
- No database changes.
- No production deployment.
- No tests executed.
- No backups created.

### Next

- Stage 3.18: Unified Admin Analytics Center.
- Integrate existing Admin analytics components.
- Remaining registered event coverage audit.
- Consolidated Java and TypeScript compilation.
- Outstanding schema and delivery reliability fixes.
- Runtime acceptance before activation.

## STAGE 3.18.1 - 2026-12-08T15:18:14.0714524+03:00

### Previous stage confirmation

- Stage 3.17.5 source creation confirmed.
- System analytics API and Dark Admin component created.
- Three frontend files created.
- Documentation 15/15 confirmed.
- Compilation and runtime acceptance pending.

### Unified Admin Analytics Center

Created:
- frontend/src/components/AdminAnalyticsCenter.tsx
- frontend/src/components/AdminAnalyticsCenter.css

Updated:
- frontend/src/App.tsx

### Route

- /admin/analytics
- Existing authenticated route tree reused.
- ADMIN role required.
- Native Android platform excluded.
- Existing StoreHeader preserved.
- Existing unauthorized redirect preserved.
- Component keyed by current profile ID.
- Existing backend Admin authorization remains mandatory.

### Integrated reports

- AdminAdvertisementAnalytics
- AdminNotificationAnalytics
- AdminProfileAnalytics
- AdminAuthAnalytics
- AdminSystemAnalytics

### Navigation

- Dedicated analytics sidebar.
- Overview report-selection screen.
- Five functional report navigation entries.
- URL query parameter section.
- Browser back and forward navigation supported.
- Selected report mounted on demand.
- Previous report unmounted when switching.
- Existing report filters remain independent.
- Existing advertisement management remains unchanged.
- Existing Admin routes remain unchanged.
- Main Admin menu link remains pending.

### Design

- Uzbek-only analytics interface.
- Scoped dark design under .om-ac.
- Responsive sidebar and report grid.
- Lucide icons.
- Hover transitions.
- Reduced-motion support.
- Keyboard focus indicators.
- Accessible current-page indication.
- No fabricated KPI data.
- Overview currently provides report navigation,
  not aggregate business statistics.

### Security

- Existing ADMIN route guard reused.
- Auth epoch captured on mount.
- Auth epoch checked every 500 milliseconds.
- Changed session removes report content.
- Existing report request cancellation preserved.
- No additional user-facing consent popup.
- No analytics activation.

### Remaining work

- Main Admin navigation link.
- Overall analytics dashboard.
- User and session analytics interface.
- Product and image analytics interface.
- Category analytics interface.
- Search analytics interface.
- Commerce analytics interface.
- Chat analytics interface.
- Existing report API integration verification.
- Registered event coverage audit.
- Consolidated compilation.
- SQL schema compatibility.
- Runtime acceptance.
- Outstanding logout reliability.
- Existing analytics runtime remains disabled.

### Execution

- Two frontend files created.
- App.tsx updated.
- All 15 documentation files updated.
- No mobile interface changes.
- No backend business logic changes.
- No database changes.
- No production deployment.
- No analytics activation.
- No tests executed.
- No backups created.

## STAGE 3.18.2 - ADMIN ANALYTICS NAVIGATION

Date: 2026-12-08 15:21:44

Status: SOURCE INTEGRATED

### Modified source

- frontend/src/components/StoreHeader.tsx
- Existing adminNavItems array extended.
- Navigation key: admin-analytics.
- Navigation path: /admin/analytics.
- Uzbek label: Analitika.
- Existing BarChart3 icon reused.
- Analytics entry positioned before admin-statistics.
- Existing statistics menu preserved.
- Active state supports analytics root and nested paths.
- Existing ADMIN role condition preserved.
- Native Android navigation excluded.
- Desktop AdaptiveNavRow automatically consumes the new entry.
- Responsive website drawer automatically consumes the new entry.
- Existing handleNavigate implementation preserved.
- Customer navigation unchanged.

### Existing analytics center

- frontend/src/components/AdminAnalyticsCenter.tsx
- URL query parameter: section.
- Overview and five existing reports preserved.
- advertisements
- notifications
- profile
- authentication
- system
- Existing authentication epoch protection preserved.
- Existing dark analytics design preserved.

### Verification

- Existing analytics route checked before source modification.
- Navigation insertion anchor checked for uniqueness.
- Existing statistics entry verified.
- Mandatory documentation paths checked.
- Compilation and browser acceptance deferred.
- No database migrations executed.
- No analytics feature flags enabled.
- No production deployment.
- No Git commit or push.
- No backup created.

### Remaining work

- Integrate remaining analytics reports into the center.
- Overview and general statistics.
- Users and sessions.
- Navigation and UI interactions.
- Products and images.
- Categories.
- Search.
- Cart and checkout.
- Orders and payments.
- Chat analytics.
- Platform statistics.
- Audit and privacy controls.
- Verify existing route authorization.
- Final essential compilation and runtime acceptance.
- Analytics activation remains blocked pending approval.

## STAGE 3.18.3.1 - 2026-12-08T15:24:03.3677900+03:00

Status: SOURCE INTEGRATED

### Previous stage

- Stage 3.18.2 confirmed by terminal output.
- Admin analytics navigation connected.
- Existing statistics preserved.
- Documentation 15/15 processed.
- Compilation deferred.

### Created

- frontend/src/components/AdminCoreAnalytics.tsx
- frontend/src/components/AdminCoreAnalytics.css

### Updated

- frontend/src/components/AdminAnalyticsCenter.tsx

### New report components

- AdminGeneralAnalytics
- AdminCategoryAnalytics
- AdminCommerceAnalytics
- AdminChatAnalytics

### Existing backend endpoints

- GET /api/admin/analytics/overview
- POST /api/admin/analytics/categories/report
- POST /api/admin/analytics/commerce/overview
- POST /api/admin/analytics/chat/report

### Shared interface

- CoreAnalytics component.
- Uzbek dark interface.
- Scoped om-core CSS.
- Default seven calendar days.
- Asia/Tashkent reporting dates.
- Current time upper bound.
- WEB and APP filters for POST reports.
- Page size 25.
- Pagination when hasMore is returned.
- Explicit refresh and retry.
- Loading and error states.
- AbortController cleanup.
- Auth epoch checks before and after requests.
- Existing session refresh transport reused.
- Scalar metric cards.
- Allowlisted Uzbek field labels.
- Allowlisted report tables.
- Missing values are not fabricated.
- No raw JSON response displayed.
- Private fields excluded.
- Server source exclusion warning when provided.
- No financial profit inference.

### Analytics center

- Four new report entries.
- Existing five report entries preserved.
- Total connected report entries: nine.
- Existing report-selection landing screen preserved.
- Existing Admin navigation preserved.
- No customer interface changes.
- No mobile source changes.

### Limitations

- Generic initial report presentation.
- Exact response DTO field coverage requires verification.
- Unknown response fields are intentionally not displayed.
- POST request compatibility requires final verification.
- Dedicated charts and complete report-specific layouts pending.
- Commerce product breakdown pending.
- General event-count report pending.
- Users, sessions, screens, products, images and search pending.
- Compilation and runtime acceptance deferred.
- Source integration does not prove operational readiness.

### Execution

- Three frontend source files written.
- All 15 documentation files updated.
- No database changes.
- No production deployment.
- No analytics activation.
- No Git commit or push.
- No unnecessary tests or backups.

## STAGE 3.18.3.1 - INTEGRATION RECOVERY

Date: 2026-12-08T15:26:32.0477662+03:00

### Error

- Previous script stopped because AdminCoreAnalytics.tsx
  already existed.
- Existing-file protection prevented overwriting.
- The failed invocation did not establish successful integration.

### Recovery

- Existing AdminCoreAnalytics.tsx preserved.
- Existing AdminCoreAnalytics.css preserved.
- Existing stylesheet import verified.
- Four named component exports verified.
- Four backend endpoint references verified.
- AdminAnalyticsCenter.tsx inspected.
- Missing named imports added: 0.
- Missing report entries added: 0.
- Existing report entries preserved.
- Duplicate report identifiers prevented.
- All nine expected report identifiers verified.

### Connected reports

- general: AdminGeneralAnalytics
- categories: AdminCategoryAnalytics
- commerce: AdminCommerceAnalytics
- chat: AdminChatAnalytics
- advertisements
- notifications
- profile
- authentication
- system

### Existing endpoints

- GET /api/admin/analytics/overview
- POST /api/admin/analytics/categories/report
- POST /api/admin/analytics/commerce/overview
- POST /api/admin/analytics/chat/report

### Execution

- Source files modified: 0.
- Existing core component not overwritten.
- Existing CSS not overwritten.
- All 15 mandatory documentation files processed.
- No database changes.
- No production deployment.
- No analytics activation.
- No backup created.
- No tests executed.
- Compilation deferred.

### Limitations

- Source-level integration only.
- Existing component implementation preserved.
- Full DTO compatibility not established.
- Runtime API execution not verified.
- Browser acceptance pending.
- Dedicated report charts pending.
- Nine menu entries do not represent full analytics coverage.

### Next

- Stage 3.18.3.2.
- Users and sessions.
- Platform and screen statistics.
- Products and images.
- Search analytics.
- Final DTO compatibility and compilation.

## STAGE 3.18.3.2 - EXTENDED ADMIN ANALYTICS

Date: 2026-12-08T15:28:35.8732514+03:00

### Previous stage confirmation

- Stage 3.18.3.1 recovery completed.
- Nine existing report entries verified.
- Existing core component and stylesheet preserved.
- No duplicate reports created.
- Documentation 15/15 confirmed.

### Modified source

- frontend/src/components/AdminCoreAnalytics.tsx
- frontend/src/components/AdminAnalyticsCenter.tsx

### New report groups

- AdminUserAnalytics
- AdminProductAnalytics
- AdminSearchAnalytics

### Backend endpoints connected

- GET /api/admin/analytics/subjects
- POST /api/admin/analytics/sessions/report
- POST /api/admin/analytics/platforms/report
- POST /api/admin/analytics/screens/report
- POST /api/admin/analytics/products/report
- POST /api/admin/analytics/images/report
- POST /api/admin/analytics/search/overview
- POST /api/admin/analytics/search/keywords

### User and session analytics

- Subject listing uses page and size query parameters.
- Subject listing is not period-filtered.
- Session report.
- Platform report.
- Screen report.
- Platform array response normalized into a report object.
- Existing request cancellation preserved.
- Existing auth epoch protection preserved.

### Product analytics

- Product statistics report.
- Product image statistics report.
- Independent report selection.
- Existing date and platform filters reused.
- Existing pagination reused.

### Search analytics

- Search overview report.
- Keyword statistics report.
- Raw search queries excluded.
- Free-text keyword values withheld pending contract verification.
- Search history and individual click drill-down not connected.

### Shared presentation

- ReportKind expanded.
- ReportConfig expanded.
- Uzbek field-label allowlist expanded.
- AnalyticsReportGroup created.
- Sub-report buttons use aria-pressed.
- Switching reports remounts CoreAnalytics.
- Existing dark CSS reused.
- No external dependencies added.
- Missing values are not fabricated.
- Unknown DTO fields remain hidden.
- Private identifiers and sensitive fields excluded.

### Analytics center

- users menu added.
- products menu added.
- search menu added.
- All twelve expected report IDs verified.
- Existing nine report entries preserved.
- Duplicate report IDs prevented.
- Existing Admin route and StoreHeader unchanged.
- Customer and Android interfaces unchanged.

### Limitations

- Source integration only.
- Exact DTO field compatibility requires final verification.
- Existing generic report presentation is not a complete
  dedicated dashboard for each analytics domain.
- Subject drill-down and timeline remain pending.
- Individual search history remains pending.
- Product-specific and image-specific filters remain pending.
- Approved catalog keyword display remains pending.
- Dedicated charts remain pending.
- General event-count endpoint remains pending.
- Commerce product breakdown remains pending.
- Java and TypeScript compilation remain pending.
- Runtime SQL and API acceptance remain pending.
- Twelve menu entries do not prove full analytics coverage.

### Execution

- Source files modified: 2.
- All 15 documentation files processed.
- No database changes.
- No production deployment.
- No analytics activation.
- No Git commit or push.
- No backups created.
- No tests executed.

### Next

- Stage 3.18.4: exact DTO and API compatibility.
- Complete report-specific filters and metric mappings.
- Consolidated compilation.
- Remaining event coverage and reliability work.
- Runtime acceptance before analytics activation.

## STAGE 3.18.4.1 - ADMIN DTO FIELD ALIGNMENT

Date: 2026-12-08T15:30:05.6907999+03:00

### Previous stage

- Stage 3.18.3.2 confirmed by terminal output.
- Twelve primary report entries connected.
- Two frontend source files updated.
- Documentation 15/15 confirmed.
- Compilation deferred.

### Modified files

- frontend/src/components/AdminCoreAnalytics.tsx
- frontend/src/components/AdminAnalyticsCenter.tsx
  when optional selected-report narrowing requires correction.

### Backend DTO contracts studied

- AnalyticsOverviewResponse
- AnalyticsPlatformStatisticsResponse
- AnalyticsPlatformReportPage
- AnalyticsSessionStatisticsResponse
- AnalyticsScreenStatisticsResponse
- AnalyticsProductStatisticsResponse
- AnalyticsProductReportPage
- AnalyticsImageStatisticsResponse
- AnalyticsImageReportPage
- AnalyticsSearchStatisticsResponse
- AnalyticsSearchKeywordStatisticsResponse
- AnalyticsSearchReportPage
- AnalyticsCommerceProductResponse
- AnalyticsCommerceStageResponse
- AnalyticsEventCountResponse

### Implemented

- Added 83 missing Uzbek DTO field labels.
- Existing field labels preserved.
- Product names and brand names supported.
- Product interaction counters supported.
- Image open, close, change, zoom and swipe counters supported.
- Recorded active session duration supported.
- Platform lifecycle counters supported.
- Network disconnect and reconnect counters supported.
- Screen refresh and button click counters supported.
- Search result and abandonment counters supported.
- Search rates displayed without unverified percentage conversion.
- Duration formatting retains original milliseconds.
- Timestamp formatting uses Asia/Tashkent.
- formatReportField introduced.
- General event-count report connected.
- GET /api/admin/analytics/event-counts.
- Array response handling extended for eventCounts.
- General analytics sub-report navigation added.
- Existing twelve primary report entries preserved.
- Optional selected report key narrowing corrected where applicable.
- Existing authentication epoch and request cancellation preserved.
- Existing privacy field exclusions preserved.
- No raw search query or private message content exposed.

### Remaining limitations

- Exact request DTO validation still pending.
- Category and chat DTO mapping still requires review.
- Commerce product breakdown not yet connected.
- Subject drill-down and timeline not connected.
- Catalog keyword display remains restricted.
- Search rate units require repository formula verification.
- Dedicated report charts remain pending.
- Generic tables remain initial presentation.
- Compilation and runtime acceptance remain pending.
- No claim of full analytics readiness.

### Execution

- Source files modified: 2.
- Documentation files processed: 15.
- No database migrations.
- No production deployment.
- No analytics activation.
- No Git commit or push.
- No backups.
- No tests executed.

### Next

- Stage 3.18.4.2: remaining request and response DTO alignment.
- Category, commerce and chat reports.
- Commerce product breakdown.
- Essential consolidated compilation.
- Runtime acceptance and remaining analytics coverage.

## STAGE 3.18.4.2 - COMMERCE CATEGORY CHAT DTO ALIGNMENT

Date: 2026-12-08T15:32:12.9401383+03:00

### Previous stage confirmation

- Stage 3.18.4.1 source integration confirmed.
- 83 additional DTO labels integrated.
- Duration and Tashkent timestamp formatting integrated.
- Event-count report connected.
- Twelve main report entries preserved.
- Documentation 15/15 confirmed.
- Compilation deferred.

### Modified source

- frontend/src/components/AdminCoreAnalytics.tsx

### Commerce analytics

- Added commerceProducts report kind.
- Added POST /api/admin/analytics/commerce/products.
- AdminCommerceAnalytics now uses AnalyticsReportGroup.
- General commerce report preserved.
- Product-level commerce report connected.
- Actual plural DTO counter names supported.
- Order creation, cancellation and completion supported.
- Payment start, success, failure and cancellation supported.
- Cart quantity changes and abandonment supported.
- Checkout abandonment supported.
- Commerce stages table preserved.
- Product interaction counts are not presented as revenue.
- Platform-filtered server-event limitations disclosed.

### Category analytics

- Category nameUz supported.
- Category parentId supported.
- Category active status supported.
- Unique product counts supported.
- Existing category counters preserved.

### Chat analytics

- productSupportClicks supported.
- productSupportMessages supported.
- Server product attribution availability warning added.
- Missing attribution is not presented as zero messages.
- Private message content remains excluded.

### Shared DTO labels

- Missing labels added: 17.
- Duplicate label keys removed: 0.
- Deduplication limited to the labels object.
- Existing first label definition preserved.
- Existing privacy exclusions preserved.

### Request DTO contracts read from local Java source

- categories: AnalyticsCategoryReportRequest (from, to, subjectId, categoryId, channel, page, size)
- chat: AnalyticsChatReportRequest (from, to, subjectId, productId, channel, page, size)
- commerce: AnalyticsCommerceReportRequest (from, to, subjectId, productId, channel, page, size)
- commerceProducts: AnalyticsCommerceReportRequest (from, to, subjectId, productId, channel, page, size)
- sessions: AnalyticsPlatformReportRequest (from, to, subjectId, channel, page, size)
- platforms: AnalyticsPlatformReportRequest (from, to, subjectId, channel, page, size)
- screens: AnalyticsPlatformReportRequest (from, to, subjectId, channel, page, size)
- products: AnalyticsProductReportRequest (from, to, subjectId, productId, channel, page, size)
- images: AnalyticsProductReportRequest (from, to, subjectId, productId, channel, page, size)
- search: AnalyticsSearchReportRequest (from, to, subjectId, channel, page, size)
- keywords: AnalyticsSearchReportRequest (from, to, subjectId, channel, page, size)

### Request handling

- reportRequestFields generated from actual Java records.
- buildReportRequest introduced.
- Only recognized request fields are sent.
- Period, channel and pagination fields included when supported.
- Optional subject and entity filters remain omitted.
- Platform selector shown only when channel is supported.
- Existing GET report handling preserved.
- Existing auth epoch and AbortController preserved.
- List-only reports no longer require scalar KPI cards.

### Limitations

- Request record fields checked structurally.
- Service-level validation and SQL runtime not yet verified.
- Optional entity filters and subject drill-down remain pending.
- Full response schema validation remains pending.
- Generic report tables are not final dedicated visual dashboards.
- Existing five dedicated report components require compilation.
- Search rate units require formula verification.
- Catalog keyword display remains restricted.
- Full analytics event coverage and delivery reliability pending.

### Execution

- Source files modified: 1.
- All 15 mandatory documentation files processed.
- No backend source changes.
- No Android source changes.
- No database migrations.
- No production deployment.
- No analytics activation.
- No Git commit or push.
- No backups.
- No tests executed.
- Compilation deferred.

### Next

- Stage 3.18.5: consolidated Java and TypeScript compilation.
- Resolve actual compiler errors together.
- Complete remaining report presentation and filters.
- Continue remaining analytics coverage and reliability work.
- Runtime acceptance before activation.

## STAGE 3.18.5 - CONSOLIDATED COMPILATION

Date: 2026-12-08T15:35:04.3180076+03:00

Status: COMPILATION PASSED

### Previous stage

- Stage 3.18.4.2 source integration confirmed.
- Eleven backend request DTO contracts verified.
- Seventeen additional DTO labels integrated.
- Commerce product report connected.
- Category and chat metrics extended.
- Twelve main Admin analytics menus preserved.
- All fifteen mandatory documents updated.

### Compilation commands

- Backend: IntelliJ bundled Maven -DskipTests compile.
- Frontend: local TypeScript compiler --noEmit --pretty false.
- Mobile: local TypeScript compiler --noEmit --pretty false.
- Each project compiled independently.
- Failure in one project did not prevent remaining checks.

### Actual results

- BACKEND: PASSED; exit code: 0; duration: 18.37 seconds.
- FRONTEND: PASSED; exit code: 0; duration: 1.87 seconds.
- MOBILE: PASSED; exit code: 0; duration: 5.12 seconds.

- Passed: 3/3.
- Failed: 0.
- Blocked: 0.

### Actual compiler diagnostics

No matching compiler error lines recorded.

### Report

- .local-reports/analytics/STAGE-3.18.5-COMPILATION.txt
- Contains commands, output, exit codes, duration and errors.
- Report is local only.

### Source and environment

- Application source files modified: 0.
- Compilation artifacts may have been updated.
- No dependency installation.
- No unnecessary backup.
- No test suite execution.
- No application startup.
- No database migrations.
- No production deployment.
- No analytics activation.
- No Git commit or push.

### Remaining limitations

- Compilation does not establish runtime API correctness.
- SQL execution and migration acceptance remain pending.
- Browser acceptance remains pending.
- Native Android APK build remains pending.
- Full regression testing remains pending.
- Advertisement regression concerns remain unresolved.
- Analytics delivery reliability and coverage remain pending.
- Dedicated charts and detailed report filters remain pending.
- Analytics activation remains subject to explicit approval.

### Next

3.19 - Remaining analytics coverage and report presentation

## STAGE 3.18.6.1 - REQUIRED REPORT ENTITY FIX

Date: 2026-12-08T15:43:37.7944944+03:00

### Runtime acceptance evidence

- Stage 3.18.5 compilation passed for all three projects.
- Backend compiled 562 Java source files.
- User subsequently tested analytics in localhost.
- Search statistics returned zero counters.
- Product report returned no recorded data.
- Session report returned HTTP 500.
- Backend logged AnalyticsValidationException.
- Changing the reporting end date did not resolve the error.
- Compilation success did not establish runtime readiness.

### Source findings

- AnalyticsAdminPlatformService requires subjectId
  for individual reports.
- AnalyticsProductReportValidator requires productId
  for image reports.
- Previous frontend request builder omitted these fields.

### Modified source

- frontend/src/components/AdminCoreAnalytics.tsx

### Implemented corrections

- AnalyticsEntitySelection type introduced.
- AnalyticsEntityContext introduced.
- UUID format validation introduced.
- buildReportRequest accepts selected entity context.
- subjectId included in supported request DTOs.
- productId included in supported request DTOs.
- Sessions require a selected analytics subject.
- Images require a selected product.
- CoreAnalytics is not mounted for incomplete selections.
- Invalid mandatory-entity requests are prevented.
- Report component remounts when selected entity changes.
- Aggregate platform statistics opened by default.
- Existing twelve main analytics menus preserved.
- Existing backend authorization preserved.
- Existing consent requirements preserved.
- Existing request cancellation preserved.

### Remaining work

- Replace manual UUID inputs with authorized entity selectors.
- Verify other individual report requirements.
- Correct backend analytics validation HTTP status mapping.
- Verify local analytics runtime and ingestion configuration.
- Verify database migration status.
- Verify actual event persistence.
- Correct analytics browser page title.
- Complete runtime acceptance for every report.
- No runtime success claimed before verification.

### Execution

- Source files modified: 1.
- Documentation files processed: 15.
- Backend source unchanged.
- Android source unchanged.
- Database unchanged.
- Production unchanged.
- Analytics activation unchanged.
- No backups.
- No test suite execution.
- Compilation deferred.

### Next

- Verify corrected report navigation in localhost.
- Resolve local analytics ingestion and persistence.

## STAGE 3.18.6.2 - LOCAL ANALYTICS RUNTIME

Date: 2026-12-08T15:45:42.1540072+03:00

### Audit evidence

- Ingestion audit inspected 632 source files.
- Audit report size: 2420085 bytes.
- Root Git status failed because root is not a Git repository.
- Both website and mobile analytics runtime flags were false.
- Analytics auth bridge startup was disabled.
- System monitoring startup was disabled.
- Logout checkpoint provider registration was disabled.

### Modified files

- frontend/src/analytics/integration/useAnalyticsRuntime.ts
- mobile/src/analytics/integration/useAnalyticsRuntime.ts
- frontend/.env.development.local
- mobile/.env.development.local

### Changes

- Replaced hardcoded false runtime flag with development-only gate.
- Requires import.meta.env.DEV.
- Requires VITE_ANALYTICS_LOCAL_ENABLED=true.
- Enabled the flag in local development configuration.
- Existing environment settings preserved.
- Existing consent and eligibility checks preserved.
- Existing authentication and session protections preserved.
- Existing analytics SDK and event transport preserved.
- No additional consent popup introduced.
- Production builds remain disabled.

### Remaining verification

- Restart local Vite development server.
- Verify eligible USER analytics session creation.
- Verify analytics consent status.
- Verify event batch delivery.
- Verify PostgreSQL event persistence.
- Verify ADMIN report counters.
- Server event flags remain unchanged.
- Advertisement event flags remain unchanged.
- Database migrations remain unchanged.
- Runtime acceptance remains pending.
- Android packaged release remains disabled.

### Execution

- No backups created.
- No test suite executed.
- Database unchanged.
- Production unchanged.
- Documentation updated across all 15 files.


## STAGE 3.18.6.5 - LOCAL ANALYTICS DATABASE MIGRATIONS

Date: 2026-12-08 15:56:10

Database: osonmarket_local_test
Host: 127.0.0.1
Port: 5432

### Confirmed previous runtime problems

- Analytics events: 0.
- Analytics sessions: 0.
- Analytics searches: 0.
- Existing analytics consent: false.
- Existing personalization consent: false.
- Session duration and authentication binding columns missing.
- Server analytics and advertisement attribution tables missing.
- Admin reports displayed zero values or HTTP 500 errors.
- Previous backend/frontend/mobile compilation passed 3/3.
- Compilation did not establish runtime correctness.

### Applied migrations

Directory: backend/src/main/resources/db/manual/

- 20270123_analytics_session_durations.sql
- 20270124_analytics_auth_session_binding.sql
- 20270125_analytics_auth_session_closure.sql
- 20270126_analytics_session_reconciliation.sql
- 20270127_analytics_logout_checkpoint.sql
- 20270128_analytics_server_events.sql
- 20270129_analytics_chat_events.sql
- 20270130_analytics_chat_product_attribution.sql
- 20270131_analytics_advertisement_context.sql
- 20270201_analytics_advertisement_attribution.sql
- 20270202_analytics_profile_events.sql
- 20270203_analytics_auth_events.sql

Foundation and search snapshot migrations were not repeated.

All 12 pending migrations were executed in one PostgreSQL
transaction with ON_ERROR_STOP enabled.

The original strict chk_analytics_server_product_context
constraint was restored after profile/auth migrations to
prevent unrelated product context permissions.

Original SQL source files were not modified.

### Verified database structures

- analytics_sessions.idle_duration_ms
- analytics_sessions.background_duration_ms
- analytics_sessions.unknown_duration_ms
- analytics_sessions.auth_session_id
- analytics_events.advertisement_id
- analytics_events.advertisement_placement
- analytics_server_events
- analytics_advertisement_clicks
- analytics_advertisement_attributions
- analytics_reconcile_closed_sessions(integer)
- analytics_save_logout_checkpoint(...)
- trg_analytics_auth_session_revoked

### Safety and scope

- Local database only.
- Production unchanged.
- No deployment.
- No backup created.
- No source files modified.
- No consent values modified.
- No automatic consent grant.
- No analytics activation flags modified.
- No compilation or regression tests executed.
- Database structure verification completed.
- Actual event ingestion remains unverified.

### Next stage

3.18.6.6 - Local test USER consent and ingestion verification.

Use an explicitly authorized test account.
Verify consent API, session creation, event ingestion,
search snapshots and ADMIN reports end to end.

Review application database permissions if function
execution fails.

Review original profile/auth migration constraints before
any future production application.

Do not mark analytics runtime completed until actual
database records and ADMIN report values are verified.


## STAGE 3.18.6.6 - LOCAL TEST ACCOUNT CONSENT

Date: 2026-12-08T15:58:08.1780017+03:00

- Database: osonmarket_local_test.
- Test account: osonmarket24@gmail.com.
- Explicit account-owner confirmation required.
- Only the selected USER account was updated.
- Existing analytics subject preserved.
- Existing policy version 1 preserved.
- analytics_allowed enabled.
- updated_at refreshed.
- personalization_allowed unchanged.
- Other accounts unchanged.
- Production unchanged.
- No source files modified.
- No backups created.
- No regression tests executed.
- Local event ingestion remains pending verification.
- Next: verify consent API, session creation,
  event persistence, search statistics and ADMIN reports.

## STAGE 3.18.6.7 - SESSION DURATION SECURITY FIX

Date: 2026-12-08T16:05:18.8083738+03:00

Observed:
- Local test account analytics consent enabled.
- Consent API returned analyticsAllowed=true.
- Analytics session creation returned a session UUID.
- PUT /api/analytics/sessions/{sessionId}/duration
  returned HTTP 403.
- Browser payload contained activeDurationMs,
  idleDurationMs, backgroundDurationMs,
  unknownDurationMs.
- Observed backgroundDurationMs: 8925.

Root cause candidate:
- SecurityConfig.java contained session collection
  and single-segment session matchers.
- Nested duration endpoint matcher was missing.

Source change:
- File: backend/src/main/java/uz/osonmarket/auth/config/SecurityConfig.java
- Method: api(HttpSecurity,...).
- Added "/api/analytics/sessions/*/duration"
  immediately after "/api/analytics/sessions/*".
- Existing authorization requirements preserved.
- No permitAll rule added.
- No authentication or CSRF protection disabled.
- Existing session ownership and consent checks unchanged.
- Frontend and Android source unchanged.
- Database unchanged.
- Production unchanged.
- No backups created.
- No regression tests executed.
- Backend restart required.
- HTTP 204 and database persistence verification pending.
- Event ingestion and search statistics verification pending.

## STAGE 3.18.6.8 - DURATION CONFLICT FIX

Date: 2026-12-08T16:20:39.5047908+03:00

Observed:
- Consent API returned analyticsAllowed=true.
- Analytics session creation returned HTTP 200.
- Duration endpoint returned mixed HTTP 204 and 409.
- Example cumulative duration: 120198 milliseconds.

Modified:
- backend/src/main/java/uz/osonmarket/analytics/repository/AnalyticsSessionRepository.java
- Method: saveDurations.

Implementation:
- Validate non-negative duration counters.
- Reject arithmetic overflow.
- Use clock_timestamp for actual database time.
- Preserve cumulative monotonic duration validation.
- Preserve maximum elapsed session duration validation.
- Preserve session ownership and open-session checks.
- Accept fully superseded snapshots without overwriting data.
- Do not merge incompatible duration counters.
- Do not modify authentication or consent enforcement.
- Do not modify logout checkpoint SQL.
- Shared backend correction applies to WEB and Android.

Status:
- Source correction applied.
- Exact cause of all HTTP 409 responses not yet proven.
- Client duration lifecycle remains pending verification.
- Event ingestion remains pending verification.
- No database changes.
- No production changes.
- No backups created.
- Compilation and runtime verification pending.

Next:
- Restart backend.
- Verify duration persistence.
- Verify client event ingestion.
- Verify search and ADMIN reports.

## STAGE 3.18.6.9 - LOCAL EVENT TRANSPORT FIX

Date: 2026-12-08T16:30:10.8562350+03:00

- Source inspected: analyticsSdk.ts.
- Source inspected: analyticsTransportManager.ts.
- Root defect identified in supplied source:
  SDK initialized the offline queue but did not
  activate the event transport manager.
- Modified file:
  frontend/src/analytics/sdk/analyticsSdk.ts.
- Modified method: initializeInternal.
- Replaced the three-line transport gating comment
  with an explicit localhost-only activation block.
- Calls analyticsTransportManager.activate with
  options.ownerKey and identity.
- Existing generation and allowed checks preserved.
- Existing consent, account ownership, queue,
  retry and delivery lock mechanisms preserved.
- No new dependencies or modules.
- No additional USER consent popup.
- Android source unchanged.
- Backend source unchanged.
- Database unchanged.
- Production transport activation unchanged.
- No backups created.
- No regression tests executed.
- Runtime delivery not yet verified.
- Next: reload website and perform real product
  interactions. Verify event delivery and database
  persistence before closing this stage.

## STAGE 3.18.6.10 - LOCAL BLOCKED SESSION ISOLATION

Date: 2026-12-08T16:34:39.4293145+03:00

### Observed runtime evidence

- Stage 3.18.6.9 successfully activated local transport.
- POST http://localhost:8080/api/analytics/events reached backend.
- HTTP response: 404 Not Found.
- CORS preflight: 200.
- Response body: empty.
- Payload included PRODUCT_OPENED.
- Rejected session:
  ba5ca166-f2fd-499f-961e-aa78be81814e.
- Exact backend rejection branch not yet confirmed.

### Source findings

- AnalyticsEventController already exposes POST /api/analytics/events.
- AnalyticsEventIngestionService invokes sessions.requireActive.
- AnalyticsSessionService validates consent, subject ownership,
  active authentication session and analytics session ownership.
- AnalyticsTransportManager previously entered BLOCKED
  after a non-retryable HTTP error.
- This could prevent unrelated newer sessions from sending events.

### Modified source files

1. frontend/src/analytics/queue/analyticsPersistentQueue.ts

- Extended peek with optional excludedSessions parameter.
- Skip excluded session records during cursor traversal.
- Preserve existing owner filter and batch size.
- Preserve original session IDs and event IDs.
- No rejected events deleted or acknowledged.

2. frontend/src/analytics/transport/analyticsTransportManager.ts

- Added unavailableLocalSessions in-memory Set.
- Pass excluded session IDs into queue peek.
- Handle observed local session HTTP 404 separately.
- Keep transport READY and schedule next flush.
- Preserve original handling for other errors.
- Clear isolation state when transport stops.
- Isolation limited to localhost and observed session UUID.

### Security and scope

- Consent checks unchanged.
- Account ownership checks unchanged.
- Authentication checks unchanged.
- Backend unchanged.
- PostgreSQL unchanged.
- Android unchanged.
- Production behavior unchanged.
- Existing business features unchanged.
- No new dependencies.
- No additional USER popup.
- No backups created.
- No compilation or regression tests executed.

### Remaining verification

- Reload local website.
- Verify new session events return HTTP 200.
- Verify accepted event count.
- Verify PostgreSQL persistence.
- Verify ADMIN report data.
- General stale-session recovery remains pending.
- Stage not closed until runtime verification.

## STAGE 3.18.6.11 - GENERAL LOCAL SESSION ISOLATION

Date: 2026-12-08T19:22:18.7975755+03:00

- Previous runtime verification returned two HTTP 404 errors.
- Stage 3.18.6.10 isolated only one hardcoded session UUID.
- Modified frontend/src/analytics/transport/analyticsTransportManager.ts.
- Removed hardcoded session UUID comparison.
- Replaced it with sessionId !== null.
- All locally rejected HTTP 404 sessions can now be isolated.
- Other queued sessions remain eligible for delivery.
- Rejected events are not deleted or acknowledged.
- Existing queue exclusion mechanism preserved.
- Existing localhost restriction preserved.
- Consent, identity and ownership checks unchanged.
- No backend, Android or database changes.
- No production changes.
- No additional user interface or consent popup.
- No backups or regression tests executed.
- Exact backend 404 cause remains unconfirmed.
- Successful event ingestion and DB persistence remain pending.

## STAGE 3.18.6.12 - ANALYTICS SESSION ERROR HANDLING

Date: 2026-12-08T19:29:07.6543594+03:00

- Runtime POST /api/analytics/events returned HTTP 500.
- Backend AuthErrorHandler logged repeated
  AnalyticsSessionExpiredException errors.
- Existing AnalyticsSessionExpiredException declares
  HTTP 409 CONFLICT.
- Added AnalyticsSessionErrorHandler.java in
  backend/src/main/java/uz/osonmarket/analytics/exception.
- Added highest-precedence analytics-scoped advice.
- Handles only AnalyticsSessionExpiredException.
- Returns HTTP 409 and ANALYTICS_SESSION_EXPIRED.
- No-store response caching.
- Existing authentication, consent, ownership,
  session expiration and validation remain unchanged.
- Existing AuthErrorHandler unchanged.
- No database modifications.
- No frontend or Android modifications.
- No production deployment.
- No backups or regression tests executed.
- Backend restart required.
- Automatic session renewal and successful event
  persistence remain pending runtime verification.

## STAGE 3.18.6.13 - AUTOMATIC SESSION RECOVERY

Date: 2026-12-08T19:36:16.1345294+03:00

### Runtime evidence

- Backend previously logged AnalyticsSessionExpiredException.
- Stage 3.18.6.12 added dedicated exception handling.
- Latest Network showed HTTP 404 and HTTP 409.
- HTTP 500 was not present in the latest events sample.
- Successful event persistence remains unverified.

### Source changes

Modified:
frontend/src/analytics/transport/analyticsTransportManager.ts

- Imported existing analyticsSessionManager.
- Extended local session isolation to HTTP 409.
- Read the current active session using getActive(identity).
- Compare rejected session with current active session.
- Invalidate only the matching active session.
- Request a replacement session using ensure(identity, channel).
- Preserve generation and consent guards before and after renewal.
- Keep old queued events attached to their original session.
- Do not delete or falsely acknowledge rejected events.
- Continue existing transport scheduling.

### Scope and limitations

- Localhost-only recovery.
- No hardcoded session UUID.
- HTTP 409 isolation is broad and may include other conflicts.
- Historical event recovery remains pending.
- No backend changes in this stage.
- No Android changes.
- No database changes.
- No production deployment.
- No additional user popup.
- No backups created.
- Compilation and runtime recovery not yet verified.
- Next: verify new session creation and HTTP 200 event ingestion.
- Stage remains OPEN until PostgreSQL persistence is confirmed.

## STAGE-3.18.6.14 - Active session delivery isolation

Date: 2026-12-08 19:58:04

Status: SOURCE UPDATED; RUNTIME ACCEPTANCE PENDING.

### Observed problem

- POST /api/analytics/events returned repeated HTTP 404.
- Historical queued session IDs were selected for delivery.
- unavailableLocalSessions was held only in memory.
- Transport stop cleared that temporary exclusion set.
- Persistent IndexedDB records survived reload.
- Duration endpoint separately returned HTTP 204.
- Admin report showed 15 sessions, 14 closed,
  1 unclosed, 1 unique user and 185 events.

### Changed files

1. frontend/src/analytics/queue/analyticsPersistentQueue.ts
   - Added optional requiredSessionId to peek().
   - Cursor excludes records outside the required session.
   - Existing owner validation, ordering and limits retained.
   - No historical event reassignment or deletion.

2. frontend/src/analytics/transport/analyticsTransportManager.ts
   - Resolve current active session before queue selection.
   - Pass current session ID to persistent queue peek().
   - Recheck active session immediately before batch delivery.
   - Retain existing identity and consent guards.
   - Retain original HTTP error handling.
   - Retain existing localhost-only activation.

### Decisions and limitations

- Historical events remain queued under their original IDs.
- Historical session delivery is deferred, not implemented.
- Existing queue retention and capacity rules remain.
- This change does not implement session restoration on reload.
- Existing active-session 404/409 recovery requires verification.
- No backend, database or Android source changes.
- No security relaxation, fake acknowledgements or production deployment.
- Compilation and browser acceptance are not yet verified.

### Next acceptance steps

1. Run frontend TypeScript compiler.
2. Reload localhost website.
3. Verify current session creation.
4. Verify current-session event delivery returns HTTP 200.
5. Verify historical session IDs are not submitted.
6. Verify duration requests continue returning HTTP 204.
7. Verify admin event totals increase correctly.
8. Continue session lifecycle and page refresh tests.
9. Design secure historical-event recovery separately.

TypeScript --noEmit: PASSED.


---

## 3.18.6.15-A - Analytics session foundation

Date: 2026-12-08 20:19:09
Status: PARTIAL / OPEN

### Root cause
AnalyticsSessionService.start() creates a new session
without reusing an existing active session.
Frontend sequence reset prevents safe session reuse.

### Changes
- AnalyticsSessionRepository.java:
  Added findLatestOpenForAuthSession().
  Scoped lookup by subject, auth session and channel.
  PostgreSQL row locking using FOR UPDATE.
- AnalyticsSessionPolicy.java:
  Added isActive() for inactivity evaluation.
- AnalyticsSessionService remains unchanged.
- Session reuse is not activated.

### Previous execution failure
Maven was missing from PATH.
The first patch attempt was rolled back.
IntelliJ IDEA bundled Maven 3.9.11 was discovered.
Baseline compilation of 563 Java sources succeeded.

### Verification
Patched backend Maven compile: PASSED.
Runtime integration tests: NOT RUN.
Frontend acceptance tests: NOT RUN.
Android acceptance tests: NOT RUN.

### Security
Existing auth, ownership, consent and rate limits
remain unchanged.
No database migration or data deletion.
No production deployment.
No Git push.

### Next step
Coordinate persistent sequence allocation,
parallel tabs, duration accounting and offline queue.
Activate session reuse only after compatibility
and concurrency verification.

3.18.6.15 remains OPEN.


---

## 3.18.6.15-B1 - Duration and inactivity separation

Date: 2026-12-08 20:24:33
Status: PARTIAL / OPEN

### Root cause

AnalyticsSessionRepository.saveDurations() updated
last_activity_at to clock_timestamp() whenever a
cumulative duration snapshot was stored.

Periodic duration submissions could therefore extend
session inactivity even without genuine user activity.

### Implementation

File:
backend/src/main/java/uz/osonmarket/analytics/repository/AnalyticsSessionRepository.java

Method:
saveDurations()

Removed last_activity_at assignment from the duration
UPDATE statement.

Duration storage no longer extends the inactivity
timestamp merely because a snapshot was submitted.

### Preserved mechanisms

- Active, idle, background and unknown duration fields.
- Nonnegative duration validation.
- Math.addExact overflow protection.
- Cumulative snapshot monotonicity checks.
- Older snapshot acknowledgement.
- Elapsed wall-clock duration bound.
- Existing touch() method.
- Authentication session locking.
- Session ownership and consent checks.
- Existing database records.

### Verification

Source structure precheck: PASSED.
Backend Maven compile: PASSED.
Runtime inactivity verification: NOT RUN.
PostgreSQL integration tests: NOT RUN.
Parallel tab duration verification: NOT RUN.

### Technical limitations

This patch does not establish that every remaining
touch() caller represents genuine user activity.

Session reuse remains disabled.
Existing duplicate open sessions remain unchanged.
Sequence allocation is not yet coordinated across tabs.

### Next step

Implement durable sequence allocation and coordinate
duration accounting between browser tabs and reloads.
Review event ingestion activity semantics and
authentication session rotation before activating reuse.

### Safety

No database migration.
No existing analytics records deleted or reassigned.
No frontend or Android source changes in this substage.
No production deployment.
No Git push.

Stage 3.18.6.15 remains OPEN.


---

## 3.18.6.16-A - Product viewing analytics

Date: 2026-12-09 08:13:48
Status: PARTIAL / OPEN

### Root cause

Product visit duration was emitted only during
React effect cleanup. Browser pagehide paused
the timer without reporting accumulated duration.

### Updated files

- frontend/src/analytics/integration/useAnalyticsProductVisit.ts
- mobile/src/analytics/integration/useAnalyticsProductVisit.ts

### Implementation

- Added 15-second foreground duration reporting.
- Added reporting on visibility loss and pagehide.
- Added reportedDuration counter.
- Reports incremental unreported duration.
- Prevents duplicate duration allocation within
  the same hook instance.
- Preserved existing PRODUCT_OPENED,
  PRODUCT_CLOSED and PRODUCT_VIEW_DURATION events.
- Preserved productId and categoryId attribution.
- Preserved identity, consent and UI binding guards.
- Clears periodic timer during effect cleanup.
- No new consent popup or onboarding.

### Verification

Frontend TypeScript: PASSED.
Frontend production build: PASSED.
Mobile TypeScript: PASSED.
Mobile web build: PASSED.
Real browser event delivery: NOT RUN.
Real Android event delivery: NOT RUN.
Admin aggregation verification: NOT RUN.

### Limitations

Browser termination can interrupt asynchronous
queue writes. Final event delivery is not guaranteed.
Incremental duration aggregation must be verified
against existing backend reporting semantics.
Parallel tab deduplication remains unresolved.
Session reuse remains disabled.
Android native assets were not synchronized.

### Next step

Verify product duration ingestion and admin totals.
Complete product impressions, images, variants,
description, favorites, support, cart and purchase
event integration using the existing registry.

No database migration.
No production deployment.
No Git push.


---

## 3.18.6.17-A - Admin individual user activity

Date: 2026-12-09 08:20:49
Status: PARTIAL / OPEN

### Source files

- frontend/src/components/AdminUsersPage.tsx
- frontend/src/components/AdminUserActivity.tsx
- frontend/src/services/adminUserApi.ts

### Implementation

- Desktop and responsive user names are clickable.
- Existing user detail drawer is preserved.
- Added individual user activity section.
- Reused existing analytics profile and timeline APIs.
- Seven-day reporting period.
- Twenty events per cursor page.
- Website and Android event filters.
- Product and variant snapshot titles.
- Event timestamps, duration, image position and quantity.
- Uzbek and Russian interface labels.
- Unknown event codes displayed without inventing labels.
- Request generation guard against stale responses.
- Duplicate event IDs removed during pagination.
- Analytics permission checked before timeline requests.
- Existing admin authorization and audit reused.
- No additional customer consent popup.

### Verification

Frontend TypeScript: PASSED.
Frontend build: PASSED.
Runtime API contract verification: NOT RUN.
Consent revocation runtime verification: NOT RUN.
Admin authorization runtime verification: NOT RUN.

### Limitations

Existing backend authorization and consent enforcement
were not modified by this frontend patch.

Timeline access must be verified server-side before
production release.

Profile summary covers all platforms; platform filter
applies to timeline events only.

Event coverage depends on existing analytics ingestion.
Not all event codes have localized labels yet.

Mobile native admin interface was not modified.
No database migration.
No production deployment.
No Git push.


---

## 3.18.6.17-A - Admin live analytics WebSocket foundation

Date: 2026-12-09 08:26:14
Status: PARTIAL / OPEN

### Source changes

- Added analytics/config/AnalyticsAdminSocket.java.
- Updated auth/config/SecurityConfig.java.
- Registered /ws/admin/analytics.
- Reused existing Jakarta WebSocket infrastructure.
- No new dependencies.
- Existing order and chat sockets unchanged.

### Security

- Explicit allowed website origins.
- JWT authentication required within 10 seconds.
- Current ADMIN role and ACTIVE status required.
- Existing JWT decoder validates account and auth session.
- RestoreGate checked.
- Expired or revoked sessions disconnected.
- Authenticated connections revalidated every 5 seconds.
- AUTH, READY, PING and PONG protocol.
- Unsupported messages rejected.
- No customer analytics data exposed by this stage.

### Final monitoring requirements

- All registered customers listed.
- Users sorted by lastActivityAt DESC NULLS LAST.
- Full permitted retained activity history.
- History sorted by occurredAt DESC, eventId DESC.
- Live WebSocket updates.
- Cursor pagination and reconnect synchronization.
- Website and Android activity.
- Existing consent and admin audit enforcement.
- No additional customer consent popup.

### Verification

Backend Maven compilation: PASSED.
WebSocket runtime verification: NOT RUN.
Admin authorization runtime verification: NOT RUN.
Live analytics event delivery: NOT IMPLEMENTED.
User monitoring list: NOT IMPLEMENTED.
Full history interface: NOT IMPLEMENTED.

### Next stage

Connect committed analytics events to authorized monitoring.
Implement server-side descending user activity ordering.
Implement full retained history and cursor pagination.
Integrate admin frontend and reconnect handling.

No database changes.
No production deployment.
No Git push.


---

## 3.18.6.17-B - Admin monitoring user list

Date: 2026-12-09 08:28:12
Status: PARTIAL / OPEN

### Source changes

- Added AnalyticsMonitoringRepository.java.
- Added AnalyticsMonitoringController.java.
- Added GET /api/admin/analytics/monitoring/users.
- Existing analytics reports remain unchanged.
- Reused AnalyticsAdminEventSource.
- Reused existing ADMIN authorization and audit.
- Reused existing pagination validator.

### Monitoring behavior

- Includes registered USER accounts without analytics history.
- Analytics details require current analytics consent.
- Latest event selected by occurred_at DESC, event_id DESC.
- User list sorted by last_activity_at DESC NULLS LAST,
  user_id DESC.
- Returns username, user ID, permitted subject ID,
  latest event, platform, product ID and event timestamp.
- Default page size: 50.
- No artificial seven-day history restriction.

### Verification

Backend compilation: PASSED.
PostgreSQL runtime query: NOT RUN.
HTTP endpoint runtime verification: NOT RUN.
WebSocket event delivery: NOT IMPLEMENTED.
Online presence detection: NOT IMPLEMENTED.
Full activity history interface: NOT IMPLEMENTED.

### Database target for upcoming local verification

Database: osonmarket_local_test
Username: postgres
Port: 5432

No credentials stored.
No database migration.
No production deployment.
No Git push.

### Limitations

Offset pagination may shift during concurrent activity.
Frontend live reconciliation remains pending.
Latest event does not prove current online presence.
SQL runtime compatibility must be verified locally.


---

## 3.18.6.17-C - Live analytics WebSocket invalidation

Date: 2026-12-09 08:34:36
Status: PARTIAL / OPEN

### Previous stage verification

3.18.6.17-B backend compilation passed.
566 Java source files compiled successfully.

Local PostgreSQL database:
osonmarket_local_test, port 5432.

Schema verification passed.
Monitoring repository SQL execution passed.

Observed results:
- Registered USER accounts: 10.
- Returned users: 10.
- Unique users: 10.
- Analytics consented users: 1.
- Analytics events: 212.
- Consent violations: 0.
- SQL errors: 0.

### Implementation

- Updated AnalyticsAdminSocket.java.
- Updated AnalyticsEventIngestionService.java.
- Registered afterCommit callback for accepted event batches.
- Rolled-back transactions do not trigger invalidation.
- Duplicate-only batches do not trigger invalidation.
- Added atomic pending invalidation flag.
- Added scheduled invalidation publishing.
- WebSocket message type: ANALYTICS_UPDATED.
- Signals coalesced using a 1000ms scheduler.
- Existing WebSocket ADMIN authentication retained.
- Existing token and account validation retained.
- WebSocket invalidation contains no user or product data.
- No additional consent popup or modal introduced.
- Existing privacy controls retained.

### Verification

Backend compilation: PASSED.
WebSocket runtime delivery: NOT RUN.
Frontend subscription: NOT IMPLEMENTED.
Server-event invalidation integration: NOT IMPLEMENTED.
Consent-change invalidation: NOT IMPLEMENTED.
Multi-instance broadcasting: NOT IMPLEMENTED.

### Next steps

Implement complete user activity history with DESC ordering.
Integrate monitoring WebSocket into ADMIN frontend.
Reload current monitoring data on invalidation and reconnect.
Verify Website and Android analytics delivery.
Verify unauthorized WebSocket access rejection.

### Limitations

Invalidation is process-local.
Scheduled invalidation may be delayed by server load.
The signal does not guarantee client receipt.
Only accepted client analytics batches are connected in this patch.
Existing server-side event publishers require separate integration.

Database changes: NONE.
Production deployment: NONE.
Git push: NONE.


---

## 3.18.6.17-D - Complete monitoring activity history

Date: 2026-12-09 08:35:47
Status: PARTIAL / OPEN

### Previous stage

3.18.6.17-C compilation passed.
566 Java sources compiled successfully.
WebSocket invalidation and afterCommit integration implemented.
Runtime WebSocket delivery remains unverified.

### Source changes

- Added AnalyticsMonitoringHistoryRepository.java.
- Added AnalyticsMonitoringHistoryController.java.
- Added endpoint:
  GET /api/admin/analytics/monitoring/users/{userId}/history
- Reused AnalyticsAdminEventSource.
- Reused existing ADMIN authorization and subject audit.
- Existing analytics report endpoints remain unchanged.

### History behavior

- User activity ordered by occurred_at DESC, event_id DESC.
- Cursor pagination using timestamp and event UUID.
- Default page size: 50.
- Maximum page size: 100.
- No artificial seven-day or ninety-day date restriction.
- Existing database retention policies remain unchanged.
- Product and variant titles loaded from historical snapshots.
- Returns event, platform, screen, product, variant, image,
  duration, zoom, scroll, quantity and result-count metadata.
- Current analytics consent enforced in history SQL.
- Passwords, payment credentials and private message
  contents are not included.
- No new consent popup or modal.

### Verification

Backend compilation: PASSED.
History SQL runtime: NOT RUN.
HTTP authorization verification: NOT RUN.
Cursor pagination runtime: NOT RUN.
Frontend integration: NOT IMPLEMENTED.

### Limitations

- Only retained and authorized analytics events are available.
- Users without analytics subjects may receive HTTP 404.
- Missing product snapshots may result in null product titles.
- Raw search keywords and advertisement-specific context
  are not included in this monitoring response.
- Historical data deleted by retention cannot be restored.
- Live history refresh requires frontend integration.
- Server-event WebSocket invalidation remains pending.

Database changes: NONE.
Production deployment: NONE.
Git push: NONE.


## 3.18.6.17-E - Admin live user monitoring

Date: 2026-12-09 08:40:04
Status: PARTIAL / OPEN - runtime acceptance pending.

Implemented:
- Added AdminLiveMonitoring.tsx and AdminLiveMonitoring.css.
- Integrated monitoring into existing AdminAnalyticsCenter.
- Route: /admin/analytics?section=monitoring.
- Uses existing monitoring users and history REST endpoints.
- Uses /ws/admin/analytics with AUTH, READY, PING and
  ANALYTICS_UPDATED protocol.
- Access token is transmitted in AUTH frame, not URL.
- Reconnect backoff: 1-30 seconds.
- Heartbeat: 25 seconds.
- REST catch-up: 30 seconds.
- WebSocket update coalescing: 750 milliseconds.
- User list: backend last activity DESC, 50 rows per page.
- History: occurredAt DESC, eventId DESC, cursor pagination.
- Displays available product snapshots, variant, screen,
  element, duration, image position, zoom, scroll and quantity.
- Existing dark analytics design preserved.
- Uzbek monitoring interface.
- Auth epoch and request cancellation protections.
- Existing analytics consent restrictions preserved.
- No automatic consent grants or new consent popup.
- Corrected accidental repository class-name typo if present.

Verification:
- Backend Maven compile PASSED.
- Frontend TypeScript typecheck PASSED.
- Frontend production build PASSED.

Limitations:
- Browser runtime and WebSocket handshake not yet verified.
- Live refresh currently reloads first history page;
  previously expanded older history may need reopening.
- User online/offline presence is not inferred from analytics.
- Untranslated event codes use raw-code fallback.
- Existing server-event notification coverage remains to verify.
- Mobile source and APK unchanged: ADMIN monitoring is web-only.
- No database migration, production deployment or Git push.

Next:
- Runtime ADMIN/USER acceptance on local environment.
- Verify WebSocket authentication, reconnect and event delivery.
- Preserve expanded history during live updates.
- Verify consent revocation and cross-account isolation.
- Verify event labels against actual event registry.


---

## 3.18.6.18-A - Android analytics local transport

Date: 2026-12-09 08:50:48
Status: PARTIAL / OPEN

- Previous shared SDK patch stopped during precheck.
- No files were modified by that failed attempt.
- Website already contains localhost transport activation.
- Android SDK had no transport activation call.
- Added explicitly gated Android local-test activation.
- Test backend: https://diet-pollution-flowers-rounds.trycloudflare.com
- Existing identity and consent guards retained.
- No new consent popup or modal.
- Website source unchanged.
- Mobile TypeScript check: PASSED.
- Mobile build: PASSED.
- Capacitor sync: PASSED.
- Debug APK build: PASSED.
- ADB installation: PASSED.
- Runtime analytics delivery: NOT VERIFIED.
- Cross-account replay safety: NOT VERIFIED.
- Automatic operational analytics: PENDING.
- Database changes: NONE.
- Production deployment: NONE.
- Git push: NONE.


---

## 3.18.6.18-C - Analytics default local verification

Date: 2026-12-09 08:57:25
Status: PARTIAL / OPEN

- Updated AnalyticsConsentRepository.java.
- New analytics records default to analytics_allowed TRUE.
- Personalization remains FALSE.
- Existing consent records are not overwritten.
- Existing explicit opt-out records remain unchanged.
- ADMIN authorization unchanged.
- No additional popup or modal.
- Backend compilation: PASSED.
- Runtime verification: PENDING.
- Production privacy and lawful-basis review: PENDING.
- Automatic default must not be represented as explicit user consent.
- Database records modified: NONE.
- Production deployment: NONE.
- Git push: NONE.


---

## 3.18.6.19-A - Automatic customer analytics identity

Date: 2026-12-09 09:12:46
Status: PARTIAL / OPEN

- Updated AccountProfiles.java.
- New USER account creation provisions analytics subject.
- ADMIN accounts excluded.
- User entity flushed before analytics subject insertion.
- Duplicate subjects prevented by ON CONFLICT.
- Existing consent records unchanged.
- No implicit consent recorded by this patch.
- No additional popup or modal.
- Backend compilation: PASSED.
- Existing USER subject backfill: PENDING.
- Operational analytics integration: PENDING.
- Android and Website SDK initialization fix: PENDING.
- Registration runtime verification: PENDING.
- Database migration: NONE.
- Production deployment: NONE.
- Git push: NONE.


---

## 3.18.6.19-B/C - Analytics identity backfill

Date: 2026-12-09 09:15:16
Status: PARTIAL / OPEN

- Local database: osonmarket_local_test.
- Database transaction: COMMITTED.
- Existing USER accounts: 11.
- New analytics subjects inserted: 9.
- USER accounts with analytics subjects: 11/11.
- Existing consent values preserved.
- Individual analytics enabled: 1.
- Individual analytics disabled: 1.
- Missing consent records: 9.
- No accounts or history deleted.
- Restored explicit consent initialization.
- Backend compilation: PASSED.
- Separate automatic operational analytics: PENDING.
- Website and Android SDK runtime fix: PENDING.
- Production deployment: NONE.
- Git push: NONE.


---

## 3.18.6.19-D - Analytics settings initialization

Date: 2026-12-09 09:25:49
Status: PARTIAL / OPEN

- New registration verified: analytics subject created.
- Previous boburjon test account deleted locally.
- New boburjon account registered successfully.
- Added analytics settings initialization to AccountProfiles.
- Missing settings backfilled in local database.
- Existing consent choices preserved.
- No implicit individual tracking consent.
- Backend compilation: PASSED.
- Local database transaction: COMMITTED.
- Automatic operational event collection: PENDING.
- Android and Website SDK runtime repair: PENDING.
- Production deployment: NONE.
- Git push: NONE.


---

## 3.18.6.20-A - Analytics consent UI integration

Date: 2026-12-09 09:43:24
Status: PARTIAL / OPEN

- Added AnalyticsConsentPrompt to Website and Android.
- Connected existing analytics.updateConsent method.
- Explicit accept and decline actions.
- Uzbek and Russian interface.
- ADMIN and reviewer accounts excluded.
- Personalization remains disabled.
- Existing backend consent API preserved.
- Local decline marker scoped to user ID.
- Cross-device decision marker: PENDING.
- SDK transport runtime verification: PENDING.
- Website TypeScript and build: PASSED.
- Mobile TypeScript and build: PASSED.
- Database changes: NONE.
- Production deployment: NONE.
- Git push: NONE.


---

## 3.18.6.20-B - Premium Analytics Consent Design

Date: 2026-12-09 09:49:45
Status: IMPLEMENTED / VISUAL ACCEPTANCE PENDING

- User approved purple premium consent design.
- Accept button: purple #7024D7.
- Decline button: red #DC2626.
- Equal button dimensions and visibility.
- Animated SVG chart, shield and decorative particles.
- Responsive modal layout.
- Uzbek and Russian interface.
- Reduced-motion accessibility support.
- Existing consent submission logic preserved.
- Existing account and authorization guards preserved.
- Administrator visibility disclosed in consent text.
- Website TypeScript and build: PASSED.
- Mobile TypeScript and build: PASSED.
- Android APK rebuild/install: PENDING.
- Visual and runtime acceptance: PENDING.
- Cross-device consent decision persistence: PENDING.
- Backend and database changes: NONE.
- Production deployment: NONE.
- Git push: NONE.

## 3.18.6.20-C - Android Analytics Runtime Fix

Date: 2026-12-09 10:03:27

Status: IMPLEMENTED / RUNTIME ACCEPTANCE PENDING

Root cause:
- Android APK uses a Vite production build.
- import.meta.env.DEV evaluates to false.
- Existing runtime guard prevented analytics initialization.
- Consent loading and consent prompt could not start normally.

Implementation:
- Updated mobile/src/analytics/integration/useAnalyticsRuntime.ts.
- Preserved existing development runtime condition.
- Added explicit local Android test flag and exact test API URL guard.
- Existing authentication, consent and account isolation remain unchanged.
- Website and backend application source unchanged.
- No database mutations.

Verification:
- Mobile TypeScript: PASSED.
- Mobile Vite build: PASSED.
- Capacitor Android sync: PASSED.
- Android debug APK build: PASSED.
- ADB installation: PASSED.

Pending:
- Real Android consent modal acceptance.
- Consent persistence verification.
- Android event delivery verification.
- Durable cross-device consent decision marker.
- Production activation remains outside this stage.

No production deployment.
No Git push.
No Desktop files created.

## ADMIN-1 - Independent Admin Frontend

Date: 2026-12-09 11:19:18
Status: IMPLEMENTED / BUILD PASSED

- Created independent admin-frontend module.
- React, TypeScript and Vite.
- Local development port: 3001.
- Dark mode only, Uzbek UI.
- Initial design tokens and temporary foundation screen.
- Backend API integration intentionally deferred.
- Existing application source code unchanged.
- Admin frontend build passed.
- Browser runtime and final visual acceptance pending.
- Existing Android analytics acceptance remains separate.
- Total core documentation files: 20.
- No database mutation, deployment or Git push.
- No Desktop files created.

## ADMIN-2 - Dark Demo Login

Date: 2026-12-09 11:21:27
Status: IMPLEMENTED / BUILD PASSED / VISUAL ACCEPTANCE PENDING

Created:
- admin-frontend/src/pages/auth/LoginPage.tsx
- admin-frontend/src/pages/auth/LoginPage.css
- admin-frontend/src/services/demoAuth.ts

Updated:
- admin-frontend/src/App.tsx

Implementation:
- Independent dark-only Uzbek login interface.
- Dark blue-black background and green accent colors.
- Animated shield, subtle background lighting and transitions.
- Username and password fields.
- Password visibility toggle.
- Empty field and incorrect credential validation.
- Loading and successful login states.
- Duplicate submission protection.
- Reduced motion accessibility.
- Responsive login layout.
- Local demo session stored in sessionStorage.
- Login and dashboard routes.
- Demo dashboard access guard and logout.
- Dashboard remains a temporary placeholder.

Security limitations:
- Demo credentials are public frontend constants.
- Demo session is not a real authorization mechanism.
- Must be replaced by backend authentication before production.
- No real customer or administrator data is used.
- No backend requests or API integration.

Verification:
- TypeScript build: PASSED.
- Vite build: PASSED.
- Browser login and logout acceptance: PENDING.
- User visual approval: PENDING.

Next:
- ADMIN-3: Screenshot-matched sidebar and header.
- ADMIN-4: General analytics dashboard.
- ADMIN-5: Order analytics dashboard.

Existing backend, frontend and mobile application source unchanged.
No database mutations.
No deployment or Git push.
No Desktop files created.

## ADMIN-2.1 - Login Bug Fix

Date: 2026-12-09 11:24:11
Status: IMPLEMENTED / BUILD PASSED / RUNTIME ACCEPTANCE PENDING

Reported issue:
- Login displays successful authentication.
- User remains on or returns to the login page.

Suspected cause:
- sessionStorage authentication changes were not represented
  by reactive authentication state in App.tsx.

Implementation:
- Added React useState authentication state.
- Initialized state from the existing demo session.
- LoginPage now receives an onLogin callback.
- Successful login updates the application authentication state.
- Dashboard navigation occurs after the success animation.
- Dashboard logout updates both storage and React state.
- Route guards now use reactive authentication state.
- Existing login design and animations preserved.

Modified source files:
- admin-frontend/src/App.tsx
- admin-frontend/src/pages/auth/LoginPage.tsx

Verification:
- TypeScript and Vite build: PASSED.
- Browser login, reload and logout: PENDING.
- Root cause requires runtime confirmation.

Limitations:
- Authentication remains local demo only.
- Backend APIs remain disconnected.
- Existing application source code unchanged.
- No database mutations or production deployment.
- No Git push.
- No Desktop files created.

Previous development issue:
- Vite reported an existing process on port 3001.
- Duplicate server startup is unnecessary.
- Existing development server can apply changes through HMR.

Next:
- Confirm successful dashboard navigation.
- Verify reload and logout.
- ADMIN-3: Screenshot-matched sidebar and header.
- Backfill ADMIN-01 and ADMIN-02 individual stage documents.

## ADMIN-3 + ADMIN-4 - Layout and General Analytics

Date: 2026-12-09 11:28:05
Status: IMPLEMENTED / BUILD PASSED / VISUAL ACCEPTANCE PENDING

- Replaced temporary dashboard with independent admin shell.
- Preserved ADMIN-2.1 reactive demo authentication.
- Created sidebar, expandable analytics navigation, header,
  notification popover, administrator menu and nested routes.
- Implemented all general analytics dashboard panels.
- Added local mock data and interactive Recharts charts.
- Added demo filters, timestamp refresh and CSV export.
- Added AI assistant visual interface without AI integration.
- Dark mode only. Uzbek interface.
- Created detailed ADMIN-01, ADMIN-02, ADMIN-03 and ADMIN-04
  stage documents under admin-frontend/docs/stages.
- Preserved existing ADMIN-02.1 document.

Source files:
- admin-frontend/src/App.tsx
- admin-frontend/src/layouts/AdminLayout.tsx
- admin-frontend/src/pages/dashboard/AnalyticsDashboard.tsx
- admin-frontend/src/mock/analytics.ts
- admin-frontend/src/styles/admin-dashboard.css

Verification:
- TypeScript and Vite build: PASSED.
- Previous login navigation confirmed by user screenshot.
- Current dashboard runtime and visual comparison: PENDING.

Limitations:
- Demo data only.
- Filters do not recalculate data.
- Geographic map is schematic.
- Product thumbnails are icons.
- AI functionality is not connected.
- Other pages remain placeholders.
- Exact visual acceptance pending.

Mandatory documentation:
- Maintain all 20 core Markdown documents.
- Create a separate detailed Markdown document for every stage.
- Record all changes, errors, decisions, actual verification
  results, limitations and remaining tasks.

Next:
- Visual comparison with reference screenshot.
- ADMIN-05: Order analytics.

Existing backend, frontend and mobile source unchanged.
No database mutation, production deployment or Git push.
No Desktop files created.


## ADMIN 5.1 - Backend CORS integration

- Dedicated admin frontend: localhost:3001.
- localhost and 127.0.0.1 origins added for local-test profile.
- Existing /api/admin/** authorization preserved.
- ADMIN role verification remains server-side.
- No permitAll rule added for admin endpoints.
- Backend Maven compilation: SUCCESS.
- Existing frontend and mobile source unchanged.
- Database unchanged.
- Dark Mode design unchanged.
- Production deployment not performed.
- Runtime CORS and authentication tests pending.
- Next: replace demo authentication with backend login.


## Mandatory continuity and production rules

- Maintain all 20 core Markdown documents.
- Create a detailed document for every stage.
- Record future architecture, security and production
  requirements even when implementation is pending.
- Record actual test results and unresolved issues.
- Maintain Desktop/main-prompt.txt after every stage.
- This is the only permitted Desktop file.
- Do not create additional Desktop files or folders.

### Future production architecture

- Customer website: https://osonmarket24.uz
- Backend: https://api.osonmarket24.uz
- Android customer application.
- Proposed admin frontend: https://admin.osonmarket24.uz
- Shared Spring Boot backend and PostgreSQL.
- Proposed admin subdomain is not deployed yet.

### Admin security

- Local admin frontend port: 3001.
- Backend port: 8080.
- Exact local origins:
  http://localhost:3001
  http://127.0.0.1:3001
- Local admin CORS additions restricted to local-test.
- Never activate local-test in production.
- Production admin origin requires explicit configuration.
- Existing ADMIN authorization must remain enforced.
- No permitAll for /api/admin/**.
- Preserve existing authentication and refresh security.
- Verify ADMIN and USER access before production deployment.
- Audit existing broad CORS rules before production release.

### Current status

- ADMIN-03 and ADMIN-04 design accepted by user.
- ADMIN-05.1 script provided; execution not yet confirmed.
- Real authentication integration remains pending.
- No production deployment performed by this script.


## ADMIN-05.1 - Backend Security

- Local admin frontend: port 3001.
- Backend: port 8080.
- Exact localhost and 127.0.0.1 origins added
  under local-test profile.
- Existing ADMIN database authorization preserved.
- Backend compilation successful.
- No database changes.
- No production deployment.
- SessionController has additional Origin validation.
- SessionController integration remains pending.
- Refresh cookie isolation between customer website
  and admin frontend must be addressed.
- Existing OTP, JWT and logout protections must remain.
- Runtime authentication and CORS tests pending.
- Next: ADMIN-05.2 authentication integration.


Date: 2026-12-09 11:41:58

## ADMIN-05.2-A - Dedicated admin authentication service

- ADMIN-05.1 runtime CORS preflight confirmed HTTP 200.
- Origin http://localhost:3001 accepted.
- Credentials and Authorization headers allowed.
- Added PasswordAuthService.signInAdmin.
- Existing password validation and dummy hash preserved.
- Active status and verified email required.
- Deletion ledger checked.
- Non-ADMIN accounts rejected before token issuance.
- Added SessionTokens.refreshAdmin.
- ADMIN role checked in database during refresh.
- Existing customer authentication methods unchanged.
- Existing refresh implementation does not rotate secrets.
- Dedicated admin cookie and endpoints not yet implemented.
- Admin session audience isolation remains pending.
- Admin endpoint rate limiting must be verified.
- Existing ADMIN login policy must be preserved.
- Backend compilation successful.
- Runtime service tests pending.
- Database schema unchanged.
- No production deployment.
- Next: ADMIN-05.2-B controller, cookie and security routes.


Date: 2026-12-09 11:44:35

## ADMIN-05.2-A.1 - Mandatory ADMIN OTP security

### Discovered issue

The original customer authentication service requires
email OTP for ADMIN accounts.

ADMIN-05.2-A initially issued an access token immediately
after password verification.

This could bypass the existing ADMIN OTP policy if exposed.

The method was not connected to a public endpoint.

### Implemented correction

- Replaced the password-only ADMIN token issuance.
- ADMIN login now returns an OTP challenge.
- Added verifyAdminSignIn.
- ADMIN role checked before issuing the challenge.
- ADMIN role checked again before issuing tokens.
- Active account and verified email required.
- Deletion ledger checked.
- Existing SIGN_IN challenge mechanism reused.
- Existing OTP expiry and resend cooldown reused.
- Existing OTP attempt limit reused.
- Existing challenge consumption preserved.
- Existing credential version validation preserved.
- Existing customer authentication unchanged.
- Existing reviewer account exceptions unchanged.

### Files

backend/src/main/java/uz/osonmarket/auth/service/PasswordAuthService.java

### Verification

- Backend compilation successful.
- Runtime OTP delivery not yet tested.
- No database schema changes.
- No production deployment.

### Remaining security work

- ADMIN controller endpoints.
- Dedicated HttpOnly refresh cookie.
- Strict admin Origin validation.
- Password attempt rate limiting.
- Server-side session audience isolation.
- Refresh and logout integration.
- ADMIN and USER authorization runtime tests.
- Dedicated admin frontend OTP interface.

The existing SIGN_IN challenge purpose is shared.
Admin-specific challenge and session isolation must be
reviewed before production deployment.

The diagnostic did not establish an existing password
attempt rate limiter. OTP cooldown is not equivalent
to password brute-force protection.

Next: ADMIN-05.2-B controller and session integration.


Date: 2026-12-09 11:46:21

## ADMIN-05.2-B - Admin authentication controller foundation

### Implemented

- Created AdminAuthController.
- Controller restricted to local-test profile.
- Added exact POST authentication route matchers.
- Existing /api/admin/** ADMIN authorization preserved.
- GET /api/admin/auth/me remains ADMIN protected.
- Strict Origin validation for localhost:3001
  and 127.0.0.1:3001.
- Dedicated oson_admin_refresh cookie configuration.
- HttpOnly and SameSite Strict.
- Cookie path restricted to /api/admin/auth.
- JSON content type required for POST requests.
- Existing customer controller unchanged.

### Security limitations

- Login, OTP verification and refresh deliberately
  return HTTP 503 until remaining security work.
- Logout currently clears the dedicated cookie only.
- No admin session is issued by this controller.
- Password attempt rate limiting remains pending.
- Dedicated OTP challenge isolation remains pending.
- Server-side refresh session isolation remains pending.
- Server-side logout revocation remains pending.
- Production route matcher exceptions exist, but
  AdminAuthController is not registered outside local-test.
- Production activation requires a separate security review.

### Files

backend/src/main/java/uz/osonmarket/auth/api/AdminAuthController.java
backend/src/main/java/uz/osonmarket/auth/config/SecurityConfig.java

### Verification

- Backend compilation successful.
- Runtime tests pending.
- Database schema unchanged.
- Customer authentication source unchanged.
- No production deployment.

### Next

ADMIN-05.2-C:
Complete password rate limiting, dedicated OTP
challenge handling and persistent admin session
isolation before enabling token issuance.


Date: 2026-12-09 11:48:00

## ADMIN-05.2-C.1 - Admin password rate limit and OTP isolation

### Implemented

- Dedicated admin-sign-in OTP purpose.
- Customer SIGN_IN challenges cannot be verified
  by the dedicated ADMIN verification method.
- Existing Brevo sign-in email template reused.
- Existing OTP expiry, cooldown and attempt checks reused.
- Database-backed admin login attempt markers.
- Maximum 5 password attempts per account per 15 minutes.
- Maximum 30 password attempts globally per minute.
- Username and email aliases use the same account key.
- Unknown accounts also count towards rate limits.
- Existing AuthLocks used for concurrent requests.
- Failed password attempts persist using noRollbackFor.
- Null password hash handled safely.
- ADMIN role checked before OTP and token issuance.
- Customer authentication methods preserved.

### Verification

- Backend compilation successful.
- Runtime rate-limit verification pending.
- Database constraints for new purpose values pending.
- Actual Brevo delivery pending.
- No database schema changes.
- No production deployment.

### Limitations

- Global limit can temporarily affect legitimate admins.
- Attempt-marker retention must be reviewed.
- Account-specific cooldown is conservative.
- SessionTokens.issue still uses the shared token store.
- Dedicated persistent refresh-session audience pending.
- ADMIN controller login remains disabled.
- Refresh rotation and server-side logout pending.

### Next

ADMIN-05.2-C.2:
Persistent admin session isolation, controller activation,
refresh and logout integration.


Date: 2026-12-09 11:49:44

## ADMIN-05.2-C.2 - Admin refresh session isolation

### Implemented

- Dedicated admin refresh secret format: adm_ prefix.
- Existing 256-bit SecureRandom entropy preserved.
- Only hashed refresh secrets stored in PostgreSQL.
- Customer refresh token format remains unchanged.
- Customer refresh and logout reject admin secret format.
- Admin refresh and logout reject customer secret format.
- Dedicated SessionTokens.issueAdmin method.
- Dedicated SessionTokens.refreshAdmin method.
- Dedicated SessionTokens.logoutAdmin method.
- ADMIN OTP verification now issues dedicated secrets.
- Active status, verified email, role and deletion ledger
  checked before issuing administrator sessions.
- Administrator role checked again during refresh.
- Existing refresh expiry preserved.
- Pessimistic database lock used during admin refresh.
- Server-side administrator session revocation implemented.
- Existing customer token issuance unchanged.

### Modified files

backend/src/main/java/uz/osonmarket/auth/service/SessionTokens.java
backend/src/main/java/uz/osonmarket/auth/service/PasswordAuthService.java

### Verification

- Backend compilation successful.
- Database schema unchanged.
- No production deployment.
- Runtime session isolation tests pending.

### Limitations

- Dedicated refresh secret format separates refresh
  and logout operations without a schema migration.
- Access JWT audience remains shared with existing ADMIN
  authentication; full JWT audience isolation is not implemented.
- Refresh secrets are not rotated in this stage.
- Existing database-backed session revocation is reused.
- Admin controller endpoints remain disabled.
- New OTP purpose database constraints and Brevo delivery
  still require runtime verification.
- Password rate limit runtime verification pending.

### Next

ADMIN-05.2-D:
Connect admin controller to the implemented services,
activate local-test login, OTP, refresh and logout,
then perform runtime security verification.

ADMIN-05.3:
Replace demo authentication in admin-frontend,
implement OTP UI, session restoration and API client.


Date: 2026-12-09 11:51:19

## ADMIN-05.2-D - Local admin endpoint activation

### Implemented

- Activated dedicated ADMIN sign-in endpoint.
- Password verification returns HTTP 202 and OTP challenge.
- No access token issued before OTP verification.
- Activated dedicated ADMIN OTP verification endpoint.
- Dedicated refresh secret delivered only through
  HttpOnly oson_admin_refresh cookie.
- Explicit public token response excludes refresh secret.
- Activated ADMIN refresh endpoint.
- Activated server-side ADMIN logout revocation.
- Logout clears the dedicated refresh cookie.
- ADMIN profile endpoint remains role protected.
- Strict local Origin validation preserved.
- SameSite Strict and restricted cookie path preserved.
- Existing customer authentication unchanged.
- Controller remains restricted to local-test profile.

### Modified file

backend/src/main/java/uz/osonmarket/auth/api/AdminAuthController.java

### Verification

- Backend compilation successful.
- Database schema unchanged.
- No production deployment.
- Backend restart required.
- Runtime authentication tests pending.

### Remaining verification

- Actual ADMIN password and OTP login.
- Brevo email delivery.
- New OTP purpose database compatibility.
- Invalid password rejection.
- USER account rejection.
- OTP expiry and attempt limits.
- Database-backed password rate limits.
- Admin and customer refresh-secret isolation.
- Logout revocation and access JWT invalidation.
- Protected endpoint authorization.

### Known limitations

- Access JWT audience remains shared.
- Refresh secret rotation is not implemented.
- Existing production security matchers remain unchanged
  from ADMIN-05.2-B.
- Local HTTP cookie is not Secure unless HTTPS is used.
- Production activation requires separate configuration
  and security verification.

### Next

ADMIN-05.3:
Replace frontend demo authentication with real backend
login, OTP verification, memory-only access token,
session restoration, refresh and logout.

Preserve approved Uzbek Dark Mode design.


Date: 2026-12-09 11:55:50

## ADMIN-05.2-E - Triple credential authentication

### New mandatory requirements

Administrator authentication requires:

1. Username.
2. Email.
3. Password.
4. Active and verified account.
5. ADMIN role.
6. Email OTP verification.

All three credentials must belong to the same account.

### Implemented

- Dedicated ADMIN login request now accepts username,
  email and password.
- All three fields are mandatory.
- Email format validation added.
- Username maximum length: 64.
- Email maximum length: 255.
- Password maximum length: 72.
- Account lookup uses username only.
- Email must match the selected account.
- Email comparison uses existing normalization.
- Incorrect email returns generic credential error.
- Existing password hash validation preserved.
- Existing database-backed rate limiting preserved.
- Incorrect email attempts count towards rate limits.
- Existing ADMIN role verification preserved.
- Dedicated ADMIN OTP challenge preserved.
- Dedicated ADMIN refresh session preserved.
- Existing customer authentication unchanged.
- No changes to website or Android login.

### Updated API contract

POST /api/admin/auth/sign-in

Request:

{
  "username": "...",
  "email": "...",
  "password": "..."
}

Successful credential verification returns HTTP 202
with an OTP challenge.

No access token is issued before OTP verification.

### Main administrator requirement

The account with username admin is intended to be
the main administrator.

Only the designated main administrator may create
additional ADMIN accounts.

Security design:

- Main administrator must be identified by immutable UUID.
- Username admin must be reserved and protected.
- Username alone must not grant elevated permissions.
- Main administrator authorization must be enforced
  by the backend, not merely by hiding frontend buttons.
- Ordinary ADMIN accounts cannot create other admins.
- Ordinary ADMIN accounts cannot grant themselves
  main administrator permissions.
- Existing ADMIN and USER roles remain unchanged.
- Main administrator management must be audited.

The main administrator UUID has not yet been configured.
Administrator creation endpoints are not implemented.
No elevated permission has been granted by this stage.

### Modified files

backend/src/main/java/uz/osonmarket/auth/service/PasswordAuthService.java
backend/src/main/java/uz/osonmarket/auth/api/AdminAuthController.java

### Verification

- Backend compilation successful.
- Runtime triple credential verification pending.
- Actual OTP delivery pending.
- Database schema unchanged.
- Production not deployed.
- Frontend integration pending.

### Next

ADMIN-05.3 and ADMIN-05.4:

- Remove demo authentication.
- Add username, email and password fields.
- Add premium Dark Mode OTP interface.
- Integrate real ADMIN backend authentication.
- Memory-only access token.
- HttpOnly refresh cookie.
- Session restoration after page reload.
- Automatic access token refresh.
- Server-side logout.
- Protected admin routes.
- Centralized admin API client.

ADMIN-05.5:

- Runtime authentication and authorization verification.
- Correct and incorrect credential combinations.
- USER account rejection.
- OTP validation.
- Session restoration and logout.
- Rate limiting and session isolation.

ADMIN-06:

- Configure immutable main administrator identity.
- Protect reserved admin username.
- Administrator management API.
- Administrator creation interface.
- Backend permission enforcement.
- Administrator management audit history.
- Main administrator protection.


Date: 2026-12-09 11:59:58

## ADMIN-05.3 + ADMIN-05.4 - Real frontend authentication

### Previous error and correction

The initial frontend integration attempt failed
with TypeScript TS1294 because erasableSyntaxOnly
does not support constructor parameter properties.

Previous changes were rolled back successfully.

Correction:
- AdminAuthError.status declared explicitly.
- Constructor assigns this.status manually.
- Error name set to AdminAuthError.
- TypeScript configuration preserved.
- erasableSyntaxOnly remains enabled.
- Full integration script executed again.

### Implemented

- Removed demo authentication service.
- Removed hardcoded demo credentials.
- Added mandatory username input.
- Added mandatory email input.
- Added mandatory password input.
- Integrated real ADMIN sign-in endpoint.
- Integrated dedicated six-digit OTP verification.
- Added password visibility toggle.
- Added loading states.
- Added Uzbek authentication error messages.
- Added centralized adminAuth API client.
- Restricted client requests to admin API paths.
- Validated API destination origin.
- Access token stored in memory only.
- Refresh cookie handled by browser.
- Refresh secret not stored in JavaScript.
- ADMIN role verified using backend profile endpoint.
- Protected routes wait for session restoration.
- Single-flight refresh implementation.
- Proactive access token refresh timer.
- F5 session restoration implementation.
- Server-side logout integration.
- Logout loading screen.
- Failed logout retry screen.
- Session epoch checks.
- Automatic retry restricted to GET and HEAD.
- Mutation requests are not automatically replayed.
- Existing dashboard and sidebar preserved.
- Login form recreated using dark green design.
- Reduced-motion support added.
- Local backend port 8080.
- Admin frontend port 3001.

### Modified files

admin-frontend/src/App.tsx
admin-frontend/src/pages/auth/LoginPage.tsx
admin-frontend/src/pages/auth/LoginPage.css
admin-frontend/src/services/adminAuth.ts

### Removed file

admin-frontend/src/services/demoAuth.ts

### Verification

- Admin frontend production build successful.
- TypeScript compilation successful.
- TS1294 corrected.
- Runtime verification pending.
- Backend source unchanged in this stage.
- Customer frontend source unchanged.
- Android source unchanged.
- Database schema unchanged.
- Production not deployed.

### Limitations

- Login visual parity requires manual review.
- Actual OTP delivery remains unverified.
- Backend database compatibility remains unverified.
- Refresh rotation is not implemented in backend.
- Cross-tab session synchronization is pending.
- Temporary network failure clears local auth state.
- Offline logout cannot guarantee server revocation.
- OTP resend uses return-to-login flow.
- Backend OTP cooldown remains applicable.
- Backend production matcher scoping remains pending.
- Old demo storage keys are no longer read.
- Main administrator UUID is not yet configured.
- Administrator creation is not yet implemented.
- Runtime role rejection and session tests are pending.

### Mandatory main administrator requirements

- Main administrator username: admin.
- Main administrator must have ADMIN role.
- Main administrator identity must be bound to UUID.
- Username alone must not grant elevated permissions.
- Only designated main administrator can add admins.
- Ordinary ADMIN accounts cannot create admins.
- Main administrator account must be protected.
- Authorization must be enforced in backend.
- Administrator management actions must be audited.

### Next

ADMIN-05.5:
Runtime verification and remaining authentication
security corrections.

ADMIN-06:
Main administrator UUID configuration,
reserved username protection,
administrator management backend and UI.


Date: 2026-12-09 12:05:17

## ADMIN-05.4.1 - Responsive admin design

### Implemented

- Responsive mobile and tablet navigation.
- Mobile/tablet breakpoint: 1023px.
- Animated sidebar drawer below 1024px.
- Drawer backdrop and explicit close button.
- Drawer closes when navigation link is selected.
- Escape key closes the drawer.
- Closed drawer uses inert attribute.
- Body scroll locked while drawer is open.
- Viewport change closes drawer.
- Desktop sidebar collapse behavior preserved.
- Responsive header and profile controls.
- Horizontally scrollable analytics navigation.
- Responsive dashboard grid CSS.
- Two-column grid rules on tablets.
- Single-column grid rules on mobile.
- Responsive filter wrapping.
- Responsive chart container sizing.
- Table wrapper horizontal scrolling.
- Responsive login and OTP forms.
- Small phone layout adjustments.
- Mobile input font size 16px.
- Larger touch targets.
- Short viewport and landscape adjustments.
- Reduced-motion support.
- Dark theme and Uzbek language preserved.

### Modified files

admin-frontend/src/layouts/AdminLayout.tsx
admin-frontend/src/styles/admin-dashboard.css
admin-frontend/src/pages/auth/LoginPage.css

### Verification

- TypeScript and Vite build successful.
- Authentication service unchanged.
- Backend source unchanged.
- Customer website and Android source unchanged.
- Database schema unchanged.
- Production not deployed.

### Limitations

- Actual browser viewport tests are pending.
- Dashboard grid overrides require visual verification
  against all existing dashboard component classes.
- Tablet uses a full drawer rather than a permanent
  compact icon sidebar.
- Filter wrapping implemented; dedicated filter
  drawer is not implemented.
- Full keyboard focus trapping is pending.
- Existing analytics data remains mock data.
- Previous Vite bundle size warning remains open.
- Actual authentication runtime verification pending.

### Mandatory responsive standard

All current and future administrator pages must support:

320, 360, 375, 390, 414, 480, 600,
768, 820, 1024, 1280, 1440, 1600,
1920, 2560 and 3840px viewport widths.

Portrait and landscape layouts must remain usable.

### Next

ADMIN-05.5:
Real browser responsive verification,
ADMIN login, OTP, session and security testing.

ADMIN-06:
Main administrator UUID protection and
administrator management.


Date: 2026-12-09 12:07:54

## ADMIN-05.4.1.1 - Mobile sidebar visual correction

### Reported issue

User reported poor mobile sidebar appearance.

Screenshot viewport: 400 x 631.

Observed:
- Navigation labels were invisible.
- Brand title and subtitle were invisible.
- Icons were centered in the expanded drawer.
- Expanded drawer retained collapsed visual styling.
- Analytics navigation was visually incomplete.

### Diagnosis

Previous responsive CSS is suspected of conflicting
with the expanded mobile drawer styles.

React compact mode already sets collapsed to false.

The correction targets mobile and tablet sidebar
CSS without changing authentication or routes.

### Implemented

- Expanded drawer width up to 320px.
- Restored brand title and subtitle visibility.
- Restored navigation label visibility.
- Left-aligned icons and labels.
- Consistent 46px main navigation touch targets.
- Improved spacing and typography.
- Soft green active navigation styling.
- Restored analytics submenu visibility.
- Restored submenu expansion arrow.
- Improved nested menu indentation.
- Independent vertical navigation scrolling.
- Improved close button.
- Small phone adjustments below 375px.
- Keyboard focus visibility.
- Reduced-motion support.
- Existing navigation state preserved.
- Desktop styles outside mobile breakpoint unchanged.

### Modified file

admin-frontend/src/styles/admin-dashboard.css

### Verification

- TypeScript and Vite build successful.
- Previous responsive stage build was successful.
- User screenshot revealed a visual defect despite
  successful compilation.
- Browser visual confirmation remains pending.

### Safety

- Authentication service unchanged.
- Backend unchanged.
- Customer website unchanged.
- Android unchanged.
- Database unchanged.
- No production deployment.
- No Git push.

### Limitations

- Actual mobile and tablet appearance requires
  user confirmation.
- Existing demo analytics data remains unchanged.
- Existing bundle size warning remains open.
- Authentication runtime security verification
  remains pending.

### Next

Confirm mobile sidebar appearance before continuing
ADMIN-05.5 authentication and security verification.


Date: 2026-12-09 12:14:18

## ADMIN-05.4.2 - Soft Premium Dark Design System

### User feedback

The user reported that the existing design feels
too rigid on both desktop and mobile.

The design must be softer, premium, minimalistic,
comfortable and consistent across all devices.

### Architecture

Created a centralized premium-design.css stylesheet.

The stylesheet is imported after existing dashboard
and login component dependencies in App.tsx.

Existing responsive layout and authentication logic
are preserved.

### Design tokens

- Background: #10151d
- Sidebar: #151c25
- Surface: #171f29
- Raised surface: #1c2631
- Interactive surface: #202b36
- Primary text: #dce5ee
- Secondary text: #a9b6c5
- Muted text: #93a2b5
- Pastel accent: #80cba7
- Soft accent background: #203a32
- Shared semantic status colors.
- Shared spacing tokens.
- Shared border tokens.
- Shared shadow tokens.
- Shared radius tokens.
- Shared animation duration and easing tokens.

### Implemented

- Softer dark background.
- Muted pastel green accents.
- Reduced visual border intensity.
- Reduced shadow intensity.
- Improved navigation typography.
- Softer active menu backgrounds.
- Consistent navigation hover states.
- Rounded sidebar navigation.
- Softer header controls.
- Rounded analytics navigation.
- Shared dashboard surface styles.
- Shared form field styles.
- Softer table borders.
- Improved chart grid and tooltip styling.
- Softer popover styling.
- Login and OTP visual improvements.
- Soft mobile drawer background.
- Rounded mobile drawer corners.
- Backdrop blur and fade animation.
- Responsive navigation label visibility.
- Mobile and tablet spacing adjustments.
- Small-screen typography adjustments.
- Reduced-motion accessibility support.

### Created file

admin-frontend/src/styles/premium-design.css

### Modified file

admin-frontend/src/App.tsx

### Verification

- TypeScript compilation successful.
- Vite build successful.
- Browser visual acceptance pending.
- Desktop, tablet and mobile visual tests pending.

### Limitations

- Existing CSS files are preserved.
- The new design is a centralized visual override layer,
  not a complete removal of legacy CSS.
- Dashboard surface selectors require verification
  against the actual rendered dashboard.
- Chart data series colors are not rewritten.
- Existing mock data is unchanged.
- Dedicated filter drawers are not added.
- No new business functionality is introduced.
- Actual visual quality requires user confirmation.
- Existing bundle size warning remains open.

### Safety

- Authentication logic unchanged.
- OTP logic unchanged.
- JWT and refresh logic unchanged.
- Backend unchanged.
- Customer website unchanged.
- Android unchanged.
- Database unchanged.
- No production deployment.
- No Git push.

### Mandatory future design standard

All future admin pages must reuse the centralized
Soft Premium Dark design tokens.

Avoid aggressive neon colors, excessive borders,
heavy shadows, rigid spacing and inconsistent radii.

Maintain desktop, tablet and mobile compatibility.

### Next

Visual acceptance of ADMIN-05.4.2.

Then ADMIN-05.5:
Authentication runtime and security verification.

Then ADMIN-06:
Main administrator protection and admin management.


Date: 2026-12-09 12:18:26

## ADMIN-05.4.3 - Navigation separation

### Reported defect

Clicking Bosh sahifa displayed Analytics and AI.

### Root cause

Home and analytics overview shared /dashboard.
Analytics active state also included /dashboard.
Home active navigation styling was suppressed.
Analytics submenu was initially always expanded.

### PowerShell execution error

The initial implementation script used $home.

PowerShell variable names are case-insensitive.
$home conflicted with the built-in read-only $HOME.

Error:
Cannot overwrite variable HOME because it is
read-only or constant.

FullyQualifiedErrorId:
VariableNotWritable.

The initial script stopped before file modification.

Correction:
Renamed the target file variable to $homeFile
in all three relevant locations.

### Implemented

- Home route: /dashboard.
- Analytics overview: /analytics/overview.
- /analytics redirects to /analytics/overview.
- Existing AnalyticsDashboard preserved.
- Separate HomeDashboard component created.
- Responsive quick navigation cards.
- No invented home statistics.
- Correct active navigation state.
- Analytics submenu synchronized with route.
- Main navigation closes analytics submenu.
- Analytics menu opens analytics overview.
- Browser history route synchronization.
- Context-specific page headings and icons.
- Analytics tabs intended for analytics routes only.
- Existing authentication guards preserved.
- Premium design tokens reused.
- Desktop, tablet and mobile compatibility preserved.

### Modified files

admin-frontend/src/App.tsx
admin-frontend/src/layouts/AdminLayout.tsx

### Created file

admin-frontend/src/pages/dashboard/HomeDashboard.tsx

### Verification

- TypeScript compilation successful.
- Vite build successful.
- Browser navigation verification pending.
- Mobile and tablet visual verification pending.
- Actual active menu behavior requires confirmation.

### Limitations

- Home page is an initial navigation dashboard.
- Real operational statistics are not connected.
- Existing analytics dashboard still uses demo data.
- Existing bundle size warning remains open.
- Authentication runtime verification remains pending.
- Browser behavior is not considered verified by
  successful compilation alone.

### Safety

- Backend unchanged.
- Authentication unchanged.
- JWT and refresh logic unchanged.
- Database unchanged.
- Customer website unchanged.
- Android unchanged.
- No production deployment.
- No Git push.

### Acceptance criteria

1. Clicking Bosh sahifa opens /dashboard.
2. Home navigation is highlighted.
3. Analytics submenu closes on home navigation.
4. Analytics overview opens /analytics/overview.
5. Existing analytics dashboard remains available.
6. Analytics navigation is highlighted correctly.
7. Browser Back and Forward remain functional.
8. F5 preserves the correct route.
9. Mobile navigation drawer remains functional.
10. Desktop and tablet navigation remain functional.

### Next

Confirm navigation behavior and home page design.

Complete ADMIN-05.5:
Authentication runtime and security verification.

Continue ADMIN-06:
Main administrator protection and admin management.


## ADMIN-07.1 — 2026-12-09 12:45:41

Holat: kod integratsiyasi va build muvaffaqiyatli.
Brauzer orqali real API acceptance hali bajarilmagan.

Bajarilgan ishlar:
- admin-frontend/src/pages/orders/OrdersPage.tsx yaratildi.
- admin-frontend/src/pages/orders/orders.css yaratildi.
- App.tsx ichida /orders haqiqiy sahifaga ulandi.
- GET /api/admin/orders mavjud API ishlatiladi.
- page, size, status va orderNumber parametrlari uzatiladi.
- Mavjud adminAuth sessiyasi ishlatiladi.
- JWT yoki refresh token boshqaruvi o'zgartirilmadi.
- Buyurtma raqami, aloqa, filial, qabul qilish usuli,
  summa, status va sana backenddan olinadi.
- Faqat o'zbekcha interfeys.
- Soft Premium Dark dizayn.
- Desktop jadval, kichik ekranlarda kartochkalar.
- Loading, empty, error va retry holatlari.
- 30 sekundlik polling; yashirin tabda polling bajarilmaydi.
- Eskirgan so'rov natijalari yangi filtr holatiga yozilmaydi.
- Asia/Tashkent vaqt zonasi.
- Demo buyurtmalar ishlatilmaydi.
- Sidebar 248 demo soni aniq anchor mavjud bo'lsa olib tashlandi.

Tekshiruv:
- npm run build: PASS.
- Runtime API: PENDING.
- Brauzer acceptance: PENDING.
- Backend, database, frontend va mobile source o'zgarmadi.
- Production deploy va Git push bajarilmadi.

Cheklovlar:
- ADMIN-07 hali to'liq tugamagan.
- Buyurtma detail sahifasi keyingi qismda.
- Status mutation, fulfillment, xarita, to'lov tafsilotlari,
  Telegram recipients va WebSocket hali integratsiya qilinmagan.
- Filial nomi backend javobida bo'lmasa ID ko'rsatiladi.
- ADMIN-05.5 va ADMIN-06 holatlari o'zgartirilmadi.

Keyingi qadam:
ADMIN-07.2 — Buyurtma tafsilotlari va mavjud biznes
qoidalariga mos boshqaruv amallari.


## ADMIN-07.2 — 2026-12-09 12:50:24

Holat: source integratsiyasi va build PASS.
Real backend acceptance PENDING.

Yaratilgan fayllar:
- admin-frontend/src/pages/orders/OrderDetailPage.tsx
- admin-frontend/src/pages/orders/order-detail.css

O'zgartirilgan fayllar:
- admin-frontend/src/App.tsx
- admin-frontend/src/pages/orders/OrdersPage.tsx

Bajarilgan ishlar:
- /orders/:orderId himoyalangan route.
- Buyurtma raqami orqali detail sahifasiga o'tish.
- GET /api/admin/orders/{id}.
- PATCH /api/admin/orders/{id}/status.
- Mavjud adminAuth orqali autentifikatsiya.
- Backend allowedStatuses asosida status amallari.
- expectedStatus bilan concurrency nazorati.
- CANCELLED, DELIVERY_FAILED va NEW_PAID uchun
  majburiy sabab, trim va 1000 belgilik limit.
- Har bir status amali uchun tasdiqlash dialogi.
- NEW_PAID moliyaviy ogohlantirishi.
- Takroriy mutation yuborishdan himoya.
- HTTP 409 holatida detail qayta yuklanadi.
- Mahsulotlar, variantlar, SKU, rasmlar va miqdor.
- Mahsulot summasi, chegirma va jami summa.
- Tasdiqlangan, qaytarilgan, sof to'langan,
  qolgan va tekshiruvdagi to'lov summalari.
- To'lov statusi mavjud eski frontend qoidalari asosida.
- Pul qiymatlarini string asosida formatlash.
- Telefon va Telegram ma'lumotlari.
- Filial, manzil, koordinata, masofa va tarif.
- Buyurtma statuslari tarixi.
- Xizmat bahosi va izohi mavjud bo'lsa ko'rsatiladi.
- 30 sekundlik visibility-aware polling.
- Status dialogi ochiq bo'lganda polling to'xtaydi.
- Mutation vaqtida eskirgan GET natijasi qo'llanmaydi.
- Buyurtma ID o'zgarganda komponent state reset.
- Faqat o'zbekcha interfeys.
- Soft Premium Dark va responsive dizayn.
- Asia/Tashkent vaqt zonasi.
- Mahsulot rasmlari faqat backend origin orqali.

Tekshiruv:
- npm run build: PASS.
- Runtime API va mutation acceptance: PENDING.
- Backend, DB, frontend va mobile source o'zgarmadi.
- Production deploy, Git push bajarilmadi.

Cheklovlar:
- ADMIN-07 hali yopilmagan.
- Filial va fulfillment tahrirlash hali mavjud emas.
- Interaktiv xarita va delivery quote hali ulanmagan.
- Telegram recipients boshqaruvi hali ulanmagan.
- WebSocket hali ulanmagan.
- Real status mutation xavfsiz test buyurtmasida tekshirilishi kerak.
- HTTP 409 qayta yuklash muvaffaqiyatsiz bo'lsa
  detail ma'lumoti tozalanadi.
- ADMIN-05.5 va ADMIN-06 holatlari o'zgarmadi.

Keyingi bosqich:
ADMIN-07.3 — Filial, fulfillment, xarita,
delivery quote va Telegram recipients.


## ADMIN-07.2.1 — 2026-12-09 14:07:06

Holat: Soft Premium Orders UI source integratsiyasi.
PowerShell tuzatish: Unicode apostrof char orqali yozildi,
CRLF/LF anchor normalizatsiyasi va data.content ishlatildi.
npm run build: PASS.
Visual va runtime acceptance: PENDING.

Foydalanuvchi 1-variant — Soft Premium dizaynini tanladi.

Yaratilgan fayl:
- admin-frontend/src/pages/orders/orders-premium.css

O'zgartirilgan fayllar:
- admin-frontend/src/pages/orders/OrdersPage.tsx
- admin-frontend/src/pages/orders/OrderDetailPage.tsx

Bajarilgan ishlar:
- Soft Premium Dark dizayn tizimi.
- Pastel yashil, moviy, amber va binafsha aksentlar.
- Yumshoq radiuslar va minimal chegaralar.
- Buyurtmalar ro'yxatida 4 ta statistik kartochka.
- Jami yoki filtrlangan buyurtmalar soni backend
  page.totalElements qiymatidan olinadi.
- Yangi, yetkazilayotgan va yakunlangan buyurtmalar
  soni faqat joriy sahifa ma'lumotlaridan hisoblanadi.
- Ushbu kartochkalar "Joriy sahifada" deb belgilangan.
- Soxta statistika qo'shilmadi.
- Qidiruv, filtr va pagination vizual takomillashtirildi.
- Buyurtma raqami yonida detail navigatsiya indikatori.
- Yumshoq status pill va rangli status nuqtalari.
- Desktop jadval dizayni takomillashtirildi.
- Tablet va mobil kartochkalar takomillashtirildi.
- Detail summary va moliyaviy kartochkalar yangilandi.
- Mahsulot rasmlari va variantlari vizual yaxshilandi.
- To'lov progress indikatori netPaid / grandTotal
  asosida hisoblanadi.
- Progress faqat haqiqiy qiymatlar mavjud bo'lganda chiqadi.
- Progress 0–100 foiz oralig'ida cheklanadi.
- Moliyaviy qiymatlarning asl ko'rsatilishi saqlanadi.
- Progress faqat vizual indikator, to'lov holatini o'zgartirmaydi.
- Statuslar tarixi vertikal timeline ko'rinishida.
- Status tasdiqlash dialogi takomillashtirildi.
- Hover, focus, kirish va dialog animatsiyalari.
- Reduced-motion qo'llab-quvvatlanadi.
- Faqat o'zbekcha interfeys.

Arxitektura va xavfsizlik:
- Mavjud API endpointlari o'zgarmadi.
- adminAuth va token boshqaruvi o'zgarmadi.
- Buyurtma status mutation logikasi o'zgarmadi.
- Backend, frontend va mobile source o'zgarmadi.
- Database va migration o'zgarmadi.
- Yangi npm dependency qo'shilmadi.
- Production deploy va Git push bajarilmadi.

Tekshiruv:
- TypeScript va Vite build: PASS.
- Desktop/tablet/mobile visual acceptance: PENDING.
- Real API va status mutation acceptance: PENDING.

Cheklovlar:
- Umumiy status statistikasi uchun alohida backend
  aggregate endpoint ulanmagan.
- ADMIN-07.2.1 vizual qabul hali bajarilmagan.
- ADMIN-07.3 fulfillment, filial, xarita,
  delivery quote va Telegram boshqaruvi ochiq.
- ADMIN-07.4 WebSocket va yakuniy acceptance ochiq.
- ADMIN-07 to'liq yopilmagan.

Keyingi bosqich:
ADMIN-07.3 — Filial, fulfillment, interaktiv xarita,
yetkazib berish narxi va Telegram recipients.


## ADMIN-07.2.2 - 2026-12-09 14:12:19

Status: source integration and build PASS.
Runtime and visual acceptance: PENDING.

User decision:
- Frontend-only implementation.
- Backend and database must remain unchanged.
- Fulfillment method must use a Select.
- Status Select must depend on fulfillment method.

Changed files:
- admin-frontend/src/pages/orders/OrdersPage.tsx
- admin-frontend/src/pages/orders/orders-smart-filters.css
- admin-frontend/src/layouts/AdminLayout.tsx, if counter matched.

Implementation:
- All, PICKUP and DELIVERY method Select.
- Method-specific status options.
- Common order statuses remain available.
- Changing method resets status and pagination.
- Search, method and status filters work together.
- Active filter chips and clear filters.
- Existing authenticated orders API is reused.
- All server pages are loaded sequentially.
- Duplicate order IDs are removed.
- Pagination metadata and record count are validated.
- Inconsistent page counts cause an explicit error.
- Maximum 100 pages with 50 records per request.
- No silently truncated results.
- Filtering and pagination are performed in admin frontend.
- Statistics use all loaded records matching method and search.
- Statistics intentionally ignore the status filter.
- Existing branches API provides real branch names.
- Uzbek branch name has priority.
- Missing branch names have explicit fallback.
- Branch loading errors are visible.
- Sidebar counter: Hardcoded sidebar counter removed.
- Premium dark Select styling and responsive layout.
- Native accessible Select controls.
- 30-second visibility-aware refresh.
- Existing adminAuth security remains unchanged.
- Existing order detail route remains unchanged.
- Uzbek interface.
- Asia/Tashkent time zone.
- Reduced-motion support.

Verification:
- npm run build: PASS.
- Runtime and visual verification: PENDING.
- No backend source changes.
- No database or migration changes.
- No website or Android source changes.
- No new npm dependencies.
- No production deploy or Git push.

Limitations:
- Client-side filtering is not suitable for unlimited data.
- Maximum supported snapshot is approximately 5000 records.
- Multiple page requests do not provide an atomic DB snapshot.
- Native dropdown popup appearance depends on browser and OS.
- Global statistics are limited to successfully loaded records.
- Sidebar removal requires visual confirmation.
- Backend aggregate and fulfillment filters remain future work.

Next:
ADMIN-07.3 - Fulfillment editing, branches,
interactive map, delivery quote and Telegram recipients.


## ADMIN-07.2.3 - 2026-12-09 14:14:31

Status: source integration and build PASS.
Runtime and visual acceptance: PENDING.

User decision:
- Replace native Select dropdowns.
- Match approved Soft Premium Custom Select design.
- Keep existing filtering logic and backend unchanged.

Created:
- admin-frontend/src/components/ui/PremiumSelect.tsx
- admin-frontend/src/components/ui/premium-select.css

Updated:
- admin-frontend/src/pages/orders/OrdersPage.tsx

Implementation:
- Reusable PremiumSelect component.
- Custom dropdown without native option popup.
- Soft Premium Dark colors.
- Rounded popup and option rows.
- Method-specific icons.
- Colored order status indicators.
- Selected option check mark.
- Hover and keyboard active states.
- Opening animation.
- Chevron rotation.
- Outside pointer dismissal.
- Escape and Tab dismissal.
- Arrow keys, Home, End, Enter and Space support.
- Single-character option navigation.
- Combobox and listbox accessibility roles.
- Portal rendering to avoid parent overflow clipping.
- Viewport-aware popup positioning.
- Upward opening when appropriate.
- Scrollable long option lists.
- Mobile responsive styling.
- Reduced-motion support.
- Fulfillment method Select replaced.
- Order status Select replaced.
- Pagination size Select replaced.
- Method-dependent status filtering preserved.
- Existing pagination and statistics preserved.
- Existing authenticated API unchanged.

Verification:
- TypeScript and Vite build: PASS.
- Browser keyboard and mobile touch acceptance: PENDING.
- Visual acceptance: PENDING.

Limitations:
- Popup closes immediately; opening is animated.
- Popup closes on viewport resize or external scrolling.
- Full accessibility and touch testing remains pending.
- Component has not yet been applied to other admin pages.
- Frontend snapshot limitations from ADMIN-07.2.2 remain.

Safety:
- No backend changes.
- No database changes.
- No website or Android source changes.
- No new npm dependencies.
- No production deployment or Git push.

Next:
ADMIN-07.3 - Fulfillment editing, branches,
interactive map, delivery quote and Telegram recipients.


## ADMIN-07.2.4-A - 2026-12-09 14:24:00

Status: website image URL correction and build PASS.

Changed:
- frontend/src/components/OrderPaymentOverview.tsx

Implementation:
- Replaced direct API_BASE_URL concatenation.
- Supports relative and absolute HTTP/HTTPS image URLs.
- Restricts image URLs to approved origins.
- Rejects invalid URLs and embedded credentials.
- Preserves existing missing-image fallback.

Limitations:
- Actual thumbnailUrl API values not yet verified.
- Missing server image files cannot be repaired by URL normalization.
- Website browser acceptance pending.
- Admin image implementation inspected but not modified.
- Premium order detail redesign remains pending.

Safety:
- No backend changes.
- No database changes.
- No Android source changes.
- No production deployment or Git push.

Next:
ADMIN-07.2.4-B - Premium order detail redesign
and verified admin image correction.


## ADMIN-07.2.4 - 2026-12-09 14:27:17

Status: implementation and build PASS.
Browser acceptance: PENDING.

User requirement:
- Match the supplied order detail reference design.
- Compact dark navy panels and green accents.
- Horizontal order process timeline.
- Product table on the left.
- Financial summary on the right.
- Premium Custom Select for status management.

Changed files:
- admin-frontend/src/pages/orders/OrderDetailPage.tsx
- admin-frontend/src/pages/orders/order-detail-v2.css

Implementation:
- Replaced previous detail page visual structure.
- Compact four-section overview.
- Responsive horizontal timeline.
- Method-specific pickup and delivery steps.
- Actual history timestamps where available.
- Product thumbnail, title, variant, SKU, quantity and prices.
- Real branch name lookup using existing API.
- Existing authenticated order detail API.
- Existing PATCH status endpoint.
- Backend allowedStatuses remain authoritative.
- Expected status conflict protection.
- Required cancellation and failure reasons.
- Native confirmation dialog.
- Existing payment summary fields.
- Actual payment progress.
- Customer contact information.
- Delivery distance, tariff and coordinates.
- Cancellation reason and service feedback.
- Visibility-aware 30-second refresh.
- Relative and approved absolute image URL support.
- Image failure fallback.
- Responsive mobile product layout.
- Reduced-motion support.

Verification:
- npm run build: PASS.
- Runtime status update verification: PENDING.
- Actual product image availability: PENDING.
- Visual comparison against reference: PENDING.

Limitations:
- Image URL correction cannot restore missing server files.
- No fake warehouse or product picking progress.
- No invented customer names.
- No new backend workflow statuses.
- No PDF download or fulfillment editing added in this stage.
- Actual image API response still requires verification.

Safety:
- No backend changes.
- No database changes.
- No Android changes.
- No production deployment.
- No Git push.

Next:
- Visual acceptance and image runtime verification.
- ADMIN-07.3 fulfillment management.


## ADMIN-07.2.5 - 2026-12-10 01:23:02

Status:
- Admin order thumbnail mapper corrected.
- Backend test compilation PASS.
- Runtime verification PENDING.

Root cause:
- OrderOperationsService.detail passed variant -> null.
- Admin order API always returned null thumbnailUrl.

Changed:
- backend/src/main/java/uz/osonmarket/order/OrderOperationsService.java

Implementation:
- Injected existing CatalogTreeService.
- Replaced null thumbnail mapper with orderThumbnail.
- Reused the existing customer catalog image resolver.
- Preserved existing public image access restrictions.
- Preserved order status and payment business logic.

Verification:
- Maven test-compile PASS.
- Automated tests not executed.
- Backend restart required.
- Browser image verification pending.

Limitations:
- Website and Android already use the catalog resolver.
- Inactive or non-orderable products may still return null.
- Hidden product images remain protected.
- Missing media content cannot be restored by this fix.
- Historical image access requires a separate authorized solution.
- Field injection used to preserve existing constructor signatures.

Safety:
- No database changes.
- No migration.
- No frontend redesign.
- No authentication changes.
- No production deployment.
- No Git push.

Next:
- Restart local backend.
- Verify admin thumbnailUrl and actual image response.
- Investigate remaining website image failures.
- Implement authorized historical order images if required.


## ADMIN-08.2 - 2026-12-10 01:31:29

Status:
- Product list implemented.
- Frontend build PASS.
- Runtime acceptance PENDING.

Files:
- admin-frontend/src/App.tsx
- admin-frontend/src/pages/products/ProductsPage.tsx
- admin-frontend/src/pages/products/products.css

Implementation:
- Replaced products placeholder with real route.
- Reused existing adminAuth API transport.
- GET /api/admin/products with page, size, categoryId.
- GET /api/admin/categories and /api/admin/brands.
- Existing id/data and content/page contracts.
- Category and brand name resolution.
- UZ title with RU fallback.
- ACTIVE, DRAFT, ARCHIVED status display.
- Real backend totalElements.
- Responsive premium dark UI.
- Loading, empty, error and retry states.
- Stale response protection.

Limitations:
- Reference data limited to 25 pages of 20 records.
- No product images, prices or variants in this stage.
- No create, edit or delete actions.
- No unsupported server search parameters.
- Runtime API and responsive verification pending.
- No automated tests executed.

Safety:
- Read-only API calls.
- No backend or database changes.
- Website and Android unchanged.
- No production deployment or Git push.

Next:
- Verify product list in browser.
- ADMIN-08.3 product detail page.


## ADMIN-08.2 - Premium Products UI - 2026-12-10 01:38:30

Status:
- Reference-based product list UI implemented.
- Frontend build PASS.
- Runtime and visual acceptance PENDING.

Changed:
- admin-frontend/src/App.tsx
- admin-frontend/src/pages/products/ProductsPage.tsx
- admin-frontend/src/pages/products/products.css

Implementation:
- Premium black-green design based on user reference.
- Four compact statistic cards.
- Real product, category and brand totals.
- Real product list and server category filtering.
- Custom animated category and page-size dropdowns.
- Compact table, status badges and pagination.
- Responsive mobile product cards.
- Loading, error, empty and retry states.
- Stale response protection.

Limitations:
- Product images, SKU, barcode and prices pending.
- Warehouse stock not connected.
- Search and status filters not connected.
- Create, edit, copy, delete and import/export disabled.
- Bulk selection disabled.
- Missing values shown as dashes, never invented.
- Reference pagination capped at 2000 records.
- Keyboard dropdown support uses native buttons and Escape.
- Full accessibility and visual acceptance pending.
- Automated tests not executed.

Safety:
- Read-only existing admin APIs.
- No backend changes.
- No database changes.
- Website and Android unchanged.
- No production deployment.
- No Git push.

Next:
- User visual acceptance of ADMIN-08.2.
- ADMIN-08.3 real images, prices, SKU and barcode.
- Verify authenticated product image transport.


## ADMIN-08.3 - Product Row Data - 2026-12-10 01:40:34

Status:
- Product detail enrichment implemented.
- Frontend build PASS.
- Runtime verification PENDING.

Changed files:
- admin-frontend/src/services/adminAuth.ts
- admin-frontend/src/pages/products/ProductsPage.tsx
- admin-frontend/src/pages/products/ProductRowData.tsx
- admin-frontend/src/pages/products/products.css

Implementation:
- Reused existing GET /api/admin/products/{id}.
- Loaded details only for the current product page.
- Limited concurrent detail requests to four workers.
- Selected defaultType variant, otherwise first variant.
- Displayed real SKU and barcode.
- Displayed real variant count.
- Used effective amount, salePrice or regularPrice.
- Displayed regular price when discounted.
- Prioritized primary image and image sort order.
- Used existing authenticated admin transport for images.
- Restricted image paths to the same backend origin.
- Restricted image path to the matching product ID.
- Validated image response MIME type.
- Used Blob object URLs with cleanup.
- Added cancellation and stale response protection.
- Added image fallback and row loading skeletons.
- Preserved ADMIN-08.2 premium design.

Limitations:
- Existing list API does not contain variant details.
- Additional detail requests are required per visible product.
- Image requests are separate from detail worker limit.
- Missing images or unsupported image formats show fallback.
- Image URL contract requires runtime confirmation.
- Default variant price is shown, not a product price range.
- Currency is not invented when absent.
- Warehouse stock remains unconnected.
- Search, status filters and mutations remain pending.
- Automated tests not executed.
- Browser verification pending.

Safety:
- Read-only API requests.
- No database changes.
- No backend changes.
- No authentication policy changes.
- No tokens in image URLs.
- No public media access expansion.
- No production deployment.
- No Git push.
- Website and Android unchanged.

Next:
- Verify real images, SKU, barcode and prices.
- ADMIN-08.4 search and status filters.


## ADMIN-08.3.1 - Pagination State Fix - 2026-12-10 01:42:36

Status:
- URL-based pagination implemented.
- Frontend build PASS.
- Browser acceptance PENDING.

Root cause:
- Pagination was stored in React local state.
- Full page reload reset pagination to its initial value.

Changed:
- admin-frontend/src/pages/products/ProductsPage.tsx

Implementation:
- Replaced local pagination state with URL search parameters.
- URL page numbering starts at 1.
- Backend page numbering remains zero-based.
- Preserved selected page across full reloads.
- Preserved selected page size and category.
- Category changes reset pagination to page 1.
- Page size changes reset pagination to page 1.
- Combined filter and page updates atomically.
- Preserved unrelated URL parameters.
- Added invalid parameter protection.
- Added correction for pages beyond the last available page.
- Browser history supports previous and next navigation.
- Manual refresh retains current pagination.
- Existing premium design preserved.

Verification:
- TypeScript and Vite build PASS.
- Automated tests not executed.
- Browser reload and history verification pending.

Limitations:
- Search and status filters remain pending ADMIN-08.4.
- Future product detail navigation must preserve list URL.
- Future mutation flows must preserve pagination.
- No claim of completed browser acceptance.

Safety:
- No backend changes.
- No database changes.
- No authentication changes.
- No product image changes.
- No production deployment.
- No Git push.
- Website and Android unchanged.

Next:
- Verify pagination with F5 and Ctrl+F5.
- Verify browser back and forward navigation.
- ADMIN-08.4 search and status filters.


## ADMIN-08.4 - Product Search and Filters - 2026-12-10 01:44:35

Status:
- Product search and smart filters implemented.
- Frontend build PASS.
- Browser acceptance PENDING.

Changed:
- admin-frontend/src/pages/products/ProductsPage.tsx
- admin-frontend/src/pages/products/products.css

Implementation:
- Existing admin catalog APIs reused.
- Search across all catalog pages within configured limit.
- Uzbek and Russian product names searchable.
- Product slug searchable.
- All variant SKU and barcode values searchable.
- Variant titles searchable.
- Case-insensitive normalized matching.
- Explicit search submit prevents requests on every keystroke.
- Category and product status combined filters.
- Custom status dropdown.
- Expandable filter panel.
- Removable active filter chips.
- Clear-all action.
- Filtered result count and pagination.
- Query and status preserved in URL.
- Filter changes reset page to 1.
- Refresh retains active filters.
- Filtered records reused across pagination changes.
- Four concurrent product detail search workers.
- Request cancellation and stale response protection.
- Search errors do not silently return incomplete results.
- Existing premium design preserved.

Limitations:
- Existing list API exposes category filtering only.
- Name, SKU, barcode and status filtering is client-side.
- Search can require one detail request per unmatched product.
- Catalog scan capped at 2000 products and 100 pages.
- Large catalogs require indexed backend search.
- Catalog changes during multi-page reads may affect consistency.
- Search uses substring matching.
- Status options reuse existing UI status definitions.
- Automated tests not executed.
- Runtime verification pending.

Safety:
- Read-only API requests.
- No backend changes.
- No database changes.
- No authentication changes.
- Website and Android unchanged.
- No production deployment.
- No Git push.

Next:
- Verify search by name, SKU and barcode.
- Verify combined filters and pagination.
- Verify F5 and browser history.
- ADMIN-08.5 product details.


## ADMIN-08.4.1 - Automatic Live Search - 2026-12-10 01:46:20

Status:
- Automatic live search implemented.
- Frontend build PASS.
- Browser acceptance PENDING.

Changed:
- admin-frontend/src/pages/products/ProductsPage.tsx

Implementation:
- Search automatically triggered by input onChange.
- Added 350ms debounce.
- Debounce timer cleaned up when input changes.
- Removed mandatory search submit button.
- Added animated search loading indicator.
- Empty search clears query without debounce delay.
- Existing Enter submission remains available.
- Search query persisted in URL.
- Used replace navigation to avoid history spam.
- Search changes reset pagination to page 1.
- Existing request cancellation retained.
- Existing category and status filters retained.
- Existing premium design retained.

Limitations:
- Existing client-side catalog search remains.
- Existing 2000-product search limit remains.
- Requests may continue during the debounce interval.
- Large catalogs require server-side indexed search.
- Automated tests not executed.
- Runtime acceptance pending.

Safety:
- No backend changes.
- No database changes.
- No authentication changes.
- No production deployment.
- No Git push.
- Website and Android unchanged.

Next:
- Verify automatic search and clearing.
- ADMIN-08.5 product details.


## ADMIN-08.4.2 - Premium Search Input - 2026-12-10 01:47:06

Status:
- Search visual redesign implemented.
- Frontend build PASS.
- Browser visual acceptance PENDING.

Changed:
- admin-frontend/src/pages/products/products.css

Implementation:
- Premium dark search container.
- Unified 48px filter control height.
- Soft 14px corner radius.
- Removed conflicting internal input borders.
- Removed conflicting input shadows and backgrounds.
- Corrected icon and text alignment.
- Soft green focus effect.
- Refined placeholder typography.
- Rounded clear button.
- Compact loading spinner.
- Responsive search layout.
- Reduced-motion support.

Preserved:
- Automatic onChange search.
- Existing debounce.
- Existing filters.
- URL pagination.
- Existing API behavior.
- Product images and prices.

Limitations:
- Visual acceptance pending.
- Automated tests not executed.
- Existing catalog search limitations unchanged.

Safety:
- CSS-only changes.
- No backend changes.
- No database changes.
- No authentication changes.
- No production deployment.
- No Git push.
- Website and Android unchanged.

Next:
- User visual acceptance.
- ADMIN-08.5 product details.


## ADMIN-08.5 - Product Detail Page - 2026-12-10 01:48:59

Status:
- Product detail page implemented.
- Frontend build PASS.
- Browser acceptance PENDING.

Created:
- admin-frontend/src/pages/products/ProductDetailPage.tsx
- admin-frontend/src/pages/products/product-detail.css

Modified:
- admin-frontend/src/App.tsx
- admin-frontend/src/pages/products/ProductsPage.tsx
- admin-frontend/src/pages/products/products.css

Implementation:
- Protected product detail route /products/:productId.
- Product name and thumbnail link to detail page.
- Existing URL filters and pagination carried to detail URL.
- Back link restores original list query parameters.
- Product detail loaded from existing authenticated API.
- Product UUID validation.
- Loading, error and retry states.
- Request cancellation and stale response protection.
- Premium dark responsive design.
- Main product image and selectable image gallery.
- Existing authenticated thumbnail component reused.
- Strict same-origin admin image path validation.
- Default variant selection.
- Variant switching.
- Actual regular and sale prices.
- SKU and barcode.
- Category and brand name resolution.
- Product status and warranty.
- Uzbek and Russian descriptions.
- General, variants and SEO tabs.
- Variant dimensions and weight.
- Created, updated and published timestamps.
- Missing values displayed without fabricated data.
- Descriptions rendered as escaped plain text.
- Reduced-motion support.

Limitations:
- Edit action remains disabled until ADMIN-08.7.
- No stock values fabricated.
- Warehouse integration remains pending.
- Image paths must match existing admin image allowlist.
- Reference lookup failures display a warning and available IDs.
- No HTML rich-text rendering.
- Automated tests not executed.
- Browser acceptance pending.

Safety:
- Read-only API requests.
- Existing admin authentication retained.
- No backend changes.
- No database changes.
- No production deployment.
- No Git push.
- Website and Android unchanged.

Next:
- Verify product detail navigation.
- Verify image gallery and variant switching.
- Verify returning to filtered list.
- ADMIN-08.6 product creation.


## ADMIN-08.6.2-A - Product creation foundation - 2026-12-10 01:57:01

Status:
- Integration foundation prepared.
- TypeScript and Vite build PASS.
- Product creation UI connection PENDING.
- Runtime creation acceptance PENDING.

Changes:
- Installed Ant Design 6.7.1 in admin-frontend.
- Copied existing ProductFormDrawer into isolated product-form module.
- Preserved original form validation and variant logic.
- Copied existing product, category, catalog and auth types.
- Copied existing validation, price utilities and translations.
- Added authenticated multipart API adapter.
- Reused adminAuth session handling.
- No real access token exposed to the form.
- Legacy accessToken parameter renamed to sessionMarker.
- Product creation uses existing POST /api/admin/products.
- Browser generates multipart boundary.
- Added restricted authenticated image retrieval.
- Product editing deliberately disabled until ADMIN-08.7.
- Existing website and mobile source code unchanged.

Limitations:
- Tailwind styling integration pending.
- Soft dark Ant Design theme pending.
- Product creation button connection pending.
- Category and brand options connection pending.
- Backend field-level error mapping not yet implemented.
- No product created during this stage.
- No runtime or browser acceptance performed.
- Copied modules must be maintained alongside their original versions.

Safety:
- No backend changes.
- No database changes.
- No production deployment.
- No Git push.

Next:
- ADMIN-08.6.2-B: soft dark form styling and actual UI connection.
- Load real category and brand options.
- Connect product creation button.
- Verify successful creation and list refresh.


## ADMIN-08.6.2-B - Product creation UI integration - 2026-12-10 02:00:58

Status:
- Product creation button connected.
- Existing product creation form mounted.
- TypeScript and Vite build PASS.
- Browser and real product creation acceptance PENDING.

Created:
- src/pages/products/CreateProductDrawer.tsx
- src/pages/products/product-create.css

Modified:
- src/pages/products/ProductsPage.tsx
- src/product-form/components/ProductFormDrawer.tsx
- vite.config.ts
- package.json
- package-lock.json

Implementation:
- Enabled product creation button.
- Connected existing authenticated product form.
- Real categories and brands loaded from admin APIs.
- Inactive references excluded.
- Current category preselected when available.
- Reference loading, error and retry states.
- Request cancellation on component unmount.
- Existing UZ/RU product fields retained.
- Existing variants, images and validations retained.
- Existing multipart adapter retained.
- No real token passed to form.
- Soft dark Ant Design theme.
- Pastel green primary actions.
- Scoped drawer styling.
- Tailwind 4.3.3 utilities without global preflight.
- Mobile responsive drawer.
- Reduced-motion support.
- Success notice only after creation callback.
- Product list refreshed after successful save.
- Existing search, filters and pagination preserved.

Limitations:
- Browser visual acceptance pending.
- Actual product creation and image upload pending.
- Backend field-level error mapping remains limited.
- Product editing remains disabled.
- New product may not appear under current filters.
- No automated tests executed.
- Tailwind utilities may affect matching class names elsewhere.
- Legacy form styling may require additional visual adjustments.

Safety:
- Existing admin authentication preserved.
- No backend source changes.
- No database migrations.
- No automatic product creation.
- No Website or Android source changes.
- No production deployment.
- No Git push.

Next:
- ADMIN-08.6.3: verify real product creation.
- ADMIN-08.7: product editing.


## ADMIN-08.6.4-A - Product workspace routing - 2026-12-10 02:05:47

Status:
- Dedicated product creation route added.
- TypeScript and Vite build PASS.
- Professional Workspace implementation IN PROGRESS.

Changes:
- Added /products/new route.
- Created ProductCreatePage.tsx.
- Product creation button now navigates to dedicated route.
- Existing search parameters preserved.
- Existing category preselection preserved.
- Existing product creation form and API adapter retained.
- Successful creation returns to products list.
- Closing creation returns to products list.

Approved target:
- Professional Workspace design.
- Seven-step vertical navigation.
- Central form.
- Live product preview.
- Soft dark theme and pastel green accents.
- IndexedDB draft storage.
- Draft isolation by authenticated admin.
- Restore fields, images and current step after reload.
- Clear draft only after confirmed successful creation
  or explicit discard confirmation.

Limitations:
- Existing Drawer remains temporarily mounted on new route.
- Old list drawer code retained temporarily.
- Full-page workspace layout pending.
- Seven-step wizard pending.
- IndexedDB persistence pending.
- Success notification after redirect pending.
- Browser acceptance pending.
- No automated tests executed.

Safety:
- No backend changes.
- No database migrations.
- No Website or Android source changes.
- No production deployment.
- No Git push.

Next:
- ADMIN-08.6.4-B: replace Drawer layout with full-page workspace.
- ADMIN-08.6.4-C: IndexedDB draft persistence.
- ADMIN-08.6.4-D: browser acceptance.


## ADMIN-08.6.4-B1 - Professional Workspace layout - 2026-12-10 02:07:08

Status:
- Full-page product workspace implemented.
- TypeScript and Vite build PASS.
- Browser acceptance PENDING.
- Seven-step wizard PENDING.
- IndexedDB persistence PENDING.

Created:
- src/product-form/components/ProductWorkspace.tsx
- src/product-form/components/product-workspace.css

Modified:
- src/product-form/components/ProductFormDrawer.tsx

Implementation:
- Replaced product creation Drawer with inline workspace.
- Retained existing form state and validation.
- Retained existing variant and image management.
- Retained existing authenticated multipart creation API.
- Added workspace header and back navigation.
- Added central product form.
- Added sticky live product preview.
- Live UZ/RU title and brand preview.
- Live default variant price.
- Live primary image preview using existing object URLs.
- Live variant count.
- Soft dark colors and pastel green accents.
- Sticky footer.
- Responsive layout.
- Reduced-motion support.
- Draft indicator explicitly states persistence is not yet active.

Limitations:
- Vertical seven-step navigation not implemented yet.
- Form sections remain visible together.
- IndexedDB persistence not implemented yet.
- Reload may still lose unsaved product data.
- Existing reference loading Drawer remains temporarily.
- Preview is not an exact customer storefront rendering.
- No runtime acceptance or automated tests executed.

Safety:
- No backend source changes.
- No database changes.
- No Website or Android source changes.
- No production deployment.
- No Git push.

Next:
- ADMIN-08.6.4-B2: seven-step navigation and section separation.
- ADMIN-08.6.4-C: account-scoped IndexedDB drafts.
- ADMIN-08.6.4-D: runtime acceptance.


## ADMIN-08.6.4-B2 - Corrected seven-step wizard - 2026-12-10 02:11:31

Status:
- Seven-step navigation implemented.
- TypeScript and Vite build PASS.
- Browser acceptance PENDING.
- IndexedDB persistence PENDING.

Previous failed attempt:
- TS17001 duplicate JSX attribute errors.
- Duplicate onFinishFailed attribute.
- Duplicate className attributes in two Form.Item elements.
- Previous script rolled back modified files.
- Failed attempt was not marked complete.

Corrections:
- Existing onFinishFailed handler preserved.
- No additional onFinishFailed attribute inserted.
- Translation fields grouped using wrapper data attributes.
- Existing Form.Item className attributes preserved.
- Added pre-build checks for handler count.
- Added pre-build checks for ten translation field wrappers.

Modified:
- src/product-form/components/ProductFormDrawer.tsx
- src/product-form/components/ProductWorkspace.tsx
- src/product-form/components/product-workspace.css

Implementation:
- Seven Uzbek wizard steps.
- Vertical desktop navigation.
- Horizontal responsive mobile navigation.
- Active step styling.
- Current step position indicator.
- Previous and next navigation.
- Final review with back navigation.
- Existing form fields grouped by step.
- Hidden fields remain mounted.
- Existing form state retained.
- Existing variant state retained.
- Existing image object URLs retained.
- Existing final validation retained.
- Basic, description and SEO step validation.
- Final review displays full editable form.
- Dimensions expanded on dimensions and review steps.
- Existing multipart product creation API retained.
- Existing live product preview retained.
- Dark variant and dimension panels.
- Hidden native file inputs.
- Keyboard focus indicators.
- Reduced-motion support.
- No new dependencies.

Limitations:
- Variant, image and dimension validation remains
  primarily in existing final submit validation.
- Direct step navigation permits incomplete fields.
- Visited indicators are not validation certificates.
- Final review remains editable.
- Variant-related steps share some existing controls.
- Browser acceptance not performed.
- No automated tests executed.
- IndexedDB persistence not implemented.
- Refresh or navigation may lose unsaved data.

Safety:
- No backend source changes.
- No database changes.
- No Website source changes.
- No Android source changes.
- No production deployment.
- No Git push.

Next:
- ADMIN-08.6.4-C: account-scoped IndexedDB drafts.
- ADMIN-08.6.4-D: runtime acceptance and UI corrections.


## ADMIN-08.6.4-C - Automatic product drafts - 2026-12-10 02:20:24

Status:
- IndexedDB implementation added.
- TypeScript and Vite build PASS.
- Browser acceptance PENDING.

Previous failure:
- Source anchor not found uniquely.
- Actual adminAuth declaration contains spaces.
- Previous attempt was rolled back.
- Corrected declaration matching using whitespace-aware regex.
- Failed attempt was not marked complete.

User requirements:
- Modern slug generator button.
- Remove duplicate inline Save and Cancel buttons.
- Automatically save entered product information.
- Restore entered information after refresh.
- Final product submission only on step seven.

Created:
- src/product-form/services/productDraft.ts

Modified:
- src/services/adminAuth.ts
- src/product-form/components/ProductFormDrawer.tsx
- src/product-form/components/ProductWorkspace.tsx
- src/product-form/components/product-workspace.css

Implementation:
- Versioned IndexedDB storage.
- Authenticated ADMIN account-scoped draft keys.
- Form values persisted.
- Variant information persisted.
- Image File objects persisted.
- Temporary image URLs excluded from storage.
- Image preview URLs reconstructed during restore.
- Current wizard step persisted.
- Serialized draft write queue.
- Obsolete queued writes skipped.
- Loading, saving, saved and error indicators.
- Save-and-exit action.
- Explicit draft discard confirmation.
- Duplicate inline action group removed.
- Final submit available on step seven.
- Existing product validation retained.
- Early implicit submission blocked.
- Draft cleanup attempted after successful product POST.
- Cleanup failure does not repeat product POST.
- Premium dark slug generator design.
- Keyboard focus indicators.
- Reduced-motion support.
- No new dependencies.
- No access or refresh tokens stored in IndexedDB.

Limitations:
- Browser acceptance not performed.
- Automated tests not executed.
- Draft restore requires runtime verification.
- Image restoration requires runtime verification.
- Immediate browser termination before a transaction
  completes may lose the latest changes.
- Browser storage is local to the browser and origin.
- Clearing browser storage removes drafts.
- Multi-tab editing conflicts are not prevented.
- Account key uses username/email rather than UUID.
- Browser storage is not a server-side security boundary.
- Final product creation requires explicit confirmation.

Safety:
- No backend source changes.
- No database changes.
- No Website source changes.
- No Android source changes.
- No production deployment.
- No Git push.

Next:
- ADMIN-08.6.4-D browser acceptance.
- Verify form restoration after F5.
- Verify image restoration.
- Verify step restoration.
- Verify account separation.
- Verify final product submission.
- Verify draft cleanup.
- Verify no duplicate buttons.


## ADMIN-08.6.4-C1 - Premium variant workspace - 2026-12-10 02:25:47

Status:
- Step three visual improvements implemented.
- TypeScript and Vite build PASS.
- Browser visual acceptance PENDING.

User feedback:
- Step three design was visually unsatisfactory.
- Green helper text had insufficient contrast.
- Numeric inputs displayed double borders.
- Variant fields needed clearer visual grouping.

Modified:
- src/product-form/components/product-workspace.css

Implementation:
- Removed green background from variant name section.
- Added variant name section heading.
- Added identification section heading.
- Added pricing section heading.
- Grouped Uzbek and Russian variant names.
- Grouped SKU and barcode into two columns.
- Moved status to a full-width row.
- Improved numeric input borders.
- Improved price typography.
- Added soft green sale-price styling.
- Improved placeholder contrast.
- Improved main variant switch styling.
- Improved add-variant button styling.
- Improved delete-variant button styling.
- Preserved disabled button behavior.
- Preserved visible validation errors.
- Added responsive single-column layout.
- Added reduced-motion support.
- Scoped styles to wizard step three.

Preserved:
- Existing React component logic.
- Variant creation and deletion handlers.
- Default variant selection.
- SKU and barcode values.
- Regular and sale prices.
- Product validation.
- IndexedDB draft implementation.
- Existing product creation API.
- Other wizard steps.

Limitations:
- Browser visual acceptance not performed.
- Existing switch control retained instead of star control.
- Existing status selector retained.
- No automated tests executed.
- No product creation request performed.

Safety:
- CSS-only source modification.
- No backend changes.
- No database changes.
- No Website or Android source changes.
- No new dependencies.
- No production deployment.
- No Git push.

Next:
- Verify step three visually.
- Verify multiple variant cards.
- Verify regular and sale price inputs.
- Continue remaining wizard acceptance.

## ADMIN-08.7.1 - Product edit workspace
Date: 2026-12-10 02:29:07

- Added protected /products/:productId/edit route.
- Added ProductEditPage with UUID validation.
- Reused existing seven-step product workspace.
- Connected edit buttons in product list and detail.
- Existing product detail GET and entity IDs retained.
- Create draft remains isolated from edit mode.
- Edit mode cannot delete the create draft.
- Edit submission is intentionally blocked.
- PUT, edit draft and persistence remain pending.
- Admin frontend build: PASS.
- Browser acceptance: pending.
- No backend, database, production deployment or push.
- Next: ADMIN-08.7.2.


## ADMIN-08.7.2 - Variant editing protection
Date: 2026-12-10 02:31:55

Modified:
- admin-frontend/src/product-form/components/ProductFormDrawer.tsx

Implementation:
- Reused existing variant and image editing functions.
- Added confirmation before removing an existing variant.
- Confirmation applies only to edit mode and persisted variants.
- Preserved the minimum one-variant validation.
- Blocked variant removal during loading and submission.
- Preserved existing variant IDs and image mapping.
- Preserved existing create-mode behavior.
- No new API endpoints or dependencies.

Verification:
- TypeScript and Vite build: PASS.
- Browser functional acceptance: PENDING.
- Actual product update: NOT PERFORMED.
- No automated tests executed.

Limitations:
- Image deletion confirmation remains pending.
- Edit draft persistence remains pending.
- PUT remains disabled.
- Backend deletion semantics must be verified before activation.

Safety:
- No backend source changes.
- No database changes.
- No production deployment.
- No Git push.

Next:
- ADMIN-08.7.3: isolated edit draft persistence.


## ADMIN-08.7.3 - Isolated edit draft persistence
Date: 2026-12-10 02:33:18

Modified:
- admin-frontend/src/product-form/components/ProductFormDrawer.tsx

Implementation:
- Reused existing IndexedDB product draft service.
- Preserved original create-draft storage key.
- Added isolated edit key per administrator and product ID.
- Restores edit draft only after authorized product GET.
- Stores server response snapshot as draft baseline.
- Compares server snapshot before restoring saved changes.
- Blocks automatic restoration when baseline differs.
- Added stale-draft recovery screen.
- Allows retaining or explicitly deleting stale draft.
- Restores product form values.
- Restores variants and persisted entity IDs.
- Restores uploaded files and regenerates preview URLs.
- Restores last workspace step.
- Enables serialized autosave in edit mode.
- Prevents autosave while loading or in conflict state.
- Save and exit waits for pending draft transaction.
- Discard deletes only current product draft.
- Server product remains unchanged by draft deletion.
- Existing edit submission safety guard retained.

Verification:
- TypeScript and Vite build: PASS.
- Browser acceptance: PENDING.
- F5 restoration: PENDING.
- Image restoration: PENDING.
- Cross-product isolation: PENDING.
- Stale draft recovery: PENDING.
- No automated tests executed.

Limitations:
- Drafts remain local to browser and origin.
- Account identity uses existing account-key implementation.
- Concurrent browser tabs are not locked.
- Server snapshot comparison is conservative.
- Changes to response ordering or metadata may trigger conflict.
- Latest unsaved changes may be lost during abrupt browser exit.
- Server-side optimistic locking is not implemented.
- PUT remains disabled.
- Previous image deletion confirmation remains pending.

Safety:
- No backend source changes.
- No database migration.
- No production data changes.
- No Website or Android source changes.
- No new dependencies.
- No production deployment.
- No Git push.

Next:
- ADMIN-08.7.4: verify backend update contract.
- Enable authenticated multipart PUT.
- Validate variant and image deletion semantics.
- Add successful update draft cleanup.
- Verify concurrency and conflict handling.


## ADMIN-08.7.4-B - Safe local product update
Date: 2026-12-10 02:35:38

Modified files:
- admin-frontend/src/product-form/services/productApi.ts
- admin-frontend/src/product-form/components/ProductFormDrawer.tsx

Backend contract reviewed:
- ProductAdminController supports multipart PUT.
- Endpoint: /api/admin/products/{id}.
- JSON multipart part name: product.
- Existing file-part mapping reused.
- ProductFormService.save is transactional.
- Omitted persisted variants are deleted by backend.
- Omitted persisted images may be deleted by backend.
- Existing backend ADMIN authorization retained.

Implementation:
- Enabled authenticated multipart PUT.
- Existing product UUID retained.
- Existing variant and image IDs retained.
- Existing validated payload reused.
- Final workspace step required for submission.
- Edit submission lock added.
- Latest authorized GET performed before PUT.
- Server snapshot compared against editor baseline.
- Changed server snapshot blocks submission.
- Persisted variant omission blocks submission.
- Persisted image omission blocks submission.
- Explicit confirmation required before PUT.
- Successful response product ID checked.
- Edit draft autosave stopped after successful response.
- Only current edit draft deleted after successful PUT.
- Draft cleanup failure does not repeat the PUT.
- Non-HTTP errors now display a submission error.
- Existing create POST behavior retained.
- Edit mutation restricted to local admin port 3001.

Verification:
- TypeScript and Vite build: PASS.
- Actual PUT request: NOT EXECUTED BY SCRIPT.
- Browser acceptance: PENDING.
- PostgreSQL persistence verification: PENDING.
- No automated tests executed.

Limitations:
- Existing variant deletion intentionally blocked.
- Existing image deletion intentionally blocked.
- Image replacement must retain existing image ID.
- GET preflight is not atomic with PUT.
- Server-side optimistic concurrency protection pending.
- Concurrent modifications between GET and PUT remain possible.
- Multiple browser tabs are not locked.
- Order-reference deletion safety remains unverified.
- Production activation is not approved.

Safety:
- No backend source changes.
- No database migration.
- No direct SQL execution.
- No Website source changes.
- No Android source changes.
- No production deployment.
- No Git push.

Next:
- ADMIN-08.7.5: local browser and database acceptance.
- Verify update, draft cleanup and identity preservation.
- Verify create-product regression.
- Resolve concurrency and deletion limitations before production.


## ADMIN-08.7.4-C - Product edit improvements
Date: 2026-12-10 02:39:16

Modified:
- admin-frontend/src/product-form/components/ProductFormDrawer.tsx

Implementation:
- Replaced native save confirmation with Ant Design modal.
- Reused existing dark theme ConfigProvider.
- Added Uzbek modal titles and action buttons.
- Added product name and selected status to confirmation.
- Added variant deletion confirmation.
- Added existing image deletion confirmation.
- Removed temporary frontend deletion blocks.
- Calculates omitted variants and images before PUT.
- Displays deletion counts in final confirmation.
- Deletions are submitted together with product PUT.
- No separate immediate DELETE requests.
- Existing variant and image IDs retained for remaining items.
- Existing product status options retained.
- Existing variant status options retained.
- Existing status payload mapping retained.
- Added clearer HTTP 409 conflict message.
- Existing draft cleanup retained.
- Existing local-only PUT restriction retained.
- Rechecks server snapshot after confirmation.
- Prevents repeated confirmation dialogs.

Verification:
- TypeScript and Vite build: PASS.
- Actual variant deletion: PENDING.
- Actual image deletion: PENDING.
- Product status persistence: PENDING.
- Variant status persistence: PENDING.
- Modal browser acceptance: PENDING.
- No automated tests executed.

Limitations:
- Order reference protection is not independently verified.
- Database conflict handling is retained but does not prove
  that every historical order reference is protected.
- GET and PUT are not atomic.
- Server-side optimistic concurrency remains pending.
- Status options were already present; no new backend status
  transitions were implemented in this stage.
- Production activation remains prohibited.
- Other native confirmation dialogs may still remain.

Safety:
- No backend source changes.
- No database migration.
- No direct SQL execution.
- No Website or Android source changes.
- No new dependencies.
- No production deployment.
- No Git push.

Next:
- ADMIN-08.7.5: functional acceptance.
- Verify status changes after reload.
- Verify deletion using disposable local test products.
- Verify historical order integrity before production.


## ADMIN-08.7.6 - Public product preview
Date: 2026-12-10 02:44:37

Modified:
- admin-frontend/src/pages/products/ProductsPage.tsx
- admin-frontend/src/pages/products/products.css

Implementation:
- Added Lucide Eye icon to product row actions.
- Visible only for ACTIVE products.
- Public URL: https://osonmarket24.uz/products/{slug}
- Uses product ID when slug is empty.
- URL path segment encoded.
- Opens in a new tab using target="_blank".
- Uses rel="noopener noreferrer".
- Added Uzbek tooltip and accessible label.
- Added premium dark theme hover animation.
- Added keyboard focus styling.
- Respects reduced motion preferences.
- Existing product actions preserved.
- No API requests added.
- No new dependencies.

Verification:
- TypeScript and Vite build: PASS.
- Browser acceptance: PENDING.
- Production product URL resolution: PENDING.
- No automated tests executed.

Limitations:
- Public website must contain the selected product.
- Local-only products may not exist in production.
- Public slug and UUID routing must be verified.
- No automatic production synchronization.

Safety:
- No backend changes.
- No database changes.
- No Website source changes.
- No Android source changes.
- No production deployment.
- No Git push.

Next:
- ADMIN-08.8.1: Product duplication.


## ADMIN-08.7.7 - Primary image control redesign
Date: 2026-12-10 02:55:06

Modified:
- admin-frontend/src/product-form/components/ProductFormDrawer.tsx
- C:\Users\Ziyatov Zafar\Documents\Codex\2026-11-21\new-chat-3\integration-stage0\admin-frontend\src\product-form\components\product-workspace.css

Implementation:
- Removed old gray primary image button.
- Removed cramped primary image indicator.
- Added dedicated full-width primary image control.
- Added soft green dark theme colors.
- Added consistent 36px minimum control height.
- Added rounded corners and single-line labels.
- Added selected primary image indicator.
- Added hover, active and keyboard focus states.
- Added disabled state.
- Respects reduced motion preferences.
- Existing handleSetPrimaryImage function retained.
- Existing image ordering retained.
- Existing image replacement and deletion retained.
- Existing draft and API behavior retained.
- Applies to create and edit workspaces.

Verification:
- TypeScript and Vite build: PASS.
- Browser visual acceptance: PENDING.
- No automated tests executed.

Limitations:
- Live preview server image issue is outside this stage.
- Actual responsive appearance requires browser verification.

Safety:
- No backend changes.
- No database changes.
- No Website or Android changes.
- No new dependencies.
- No production deployment.
- No Git push.

Next:
- ADMIN-08.8.1: Product duplication.


## ADMIN-08.7.7-A - Primary image color distinction
Date: 2026-12-10 02:55:58

Modified:
- C:\Users\Ziyatov Zafar\Documents\Codex\2026-11-21\new-chat-3\integration-stage0\admin-frontend\src\product-form\components\product-workspace.css

Implementation:
- Selected primary image indicator remains green.
- Unselected primary image action button is now blue.
- Added matching blue icon, hover and focus states.
- Existing dimensions and layout preserved.
- Existing image selection logic preserved.
- Applies to product creation and editing.
- CSS-only modification.

Verification:
- TypeScript and Vite build: PASS.
- Browser visual acceptance: PENDING.
- No automated tests executed.

Safety:
- No backend changes.
- No database changes.
- No Website or Android changes.
- No production deployment.
- No Git push.

Next:
- ADMIN-08.8.1: Product duplication.


## ADMIN-08.7.8 - Professional product image frames
Date: 2026-12-10 03:02:02

Modified:
- C:\Users\Ziyatov Zafar\Documents\Codex\2026-11-21\new-chat-3\integration-stage0\frontend\src\components\SwipeableProductGallery.tsx
- C:\Users\Ziyatov Zafar\Documents\Codex\2026-11-21\new-chat-3\integration-stage0\frontend\src\components\CatalogProductDetailPage.tsx
- C:\Users\Ziyatov Zafar\Documents\Codex\2026-11-21\new-chat-3\integration-stage0\frontend\src\components\product-gallery-frame.css

Implementation:
- Added dedicated gallery viewport and image stage classes.
- Added border directly around displayed product images.
- Added rounded image corners.
- Added subtle image shadows.
- Preserved original image aspect ratio.
- Preserved object-contain behavior.
- Centered images horizontally and vertically.
- Reduced unnecessary image padding.
- Preserved existing carousel aspect ratio.
- Preserved swipe, arrows, dots and automatic rotation.
- Preserved existing image loading and error handling.
- Improved thumbnail dimensions and rounded corners.
- Added purple selected-thumbnail border.
- Added aria-pressed selection state.
- Added responsive mobile styles.
- Preserved existing image files and image background colors.
- No new dependencies.

Verification:
- Website build: PASS.
- Browser visual acceptance: PENDING.
- Light and Dark Mode acceptance: PENDING.
- Android implementation: PENDING.
- No automated tests executed.

Limitations:
- Non-matching image and container aspect ratios may
  still produce empty space.
- Images are not cropped or stretched to eliminate space.
- Small source images may remain smaller than the frame.
- Admin live preview is outside this stage.

Safety:
- No backend changes.
- No database changes.
- No original image modifications.
- No Android source changes.
- No production deployment.
- No Git push.

Next:
- Verify Website image layout.
- Apply equivalent Android image framing.
- Continue ADMIN-08.8.1 after visual acceptance.


## ADMIN-08.7.8-A - Full cover product images
Date: 2026-12-10 03:03:05

Modified:
- C:\Users\Ziyatov Zafar\Documents\Codex\2026-11-21\new-chat-3\integration-stage0\frontend\src\components\product-gallery-frame.css

Implementation:
- Product images fill 100% of gallery width and height.
- Changed object-fit from contain to cover.
- Removed internal image padding and margins.
- Removed separate inner image border.
- Preserved rounded outer gallery corners.
- Preserved existing gallery aspect ratio.
- Applied full cover to catalog images.
- Applied full cover to product detail images.
- Applied full cover to thumbnails.
- Preserved selected thumbnail border.
- Preserved carousel functionality.
- Preserved original image files and colors.

Verification:
- Website build: PASS.
- Browser visual acceptance: PENDING.
- No automated tests executed.

Limitations:
- Cover may crop image edges when aspect ratios differ.
- Android implementation remains pending.

Safety:
- CSS-only modification.
- No backend changes.
- No database changes.
- No production deployment.
- No Git push.


## ADMIN-08.7.8-B - Fullscreen photo viewer
Date: 2026-12-10 03:04:53

Modified:
- C:\Users\Ziyatov Zafar\Documents\Codex\2026-11-21\new-chat-3\integration-stage0\frontend\src\components\ProductPhotoViewer.tsx
- C:\Users\Ziyatov Zafar\Documents\Codex\2026-11-21\new-chat-3\integration-stage0\frontend\src\components\product-photo-viewer-fix.css

Implementation:
- Added isolated fullscreen viewer stylesheet.
- Uses viewport-constrained grid layout.
- Separate toolbar, image stage and thumbnail footer.
- Full image visible at initial scale.
- Uses object-fit contain in fullscreen only.
- Preserves original image proportions.
- Centers image vertically and horizontally.
- Preserves existing inline zoom transforms.
- Preserves existing pointer and keyboard handlers.
- Preserves existing analytics handlers.
- Added background scroll lock.
- Added responsive mobile layout.
- Added selected thumbnail border.
- Preserved catalog and product detail cover styles.
- No original image file changes.
- No new dependencies.

Verification:
- Website build: PASS.
- Desktop visual acceptance: PENDING.
- Mobile browser acceptance: PENDING.
- Zoom and pan acceptance: PENDING.
- No automated tests executed.

Limitations:
- Existing zoom state and pan calculations were not rewritten.
- Actual browser geometry requires visual verification.
- Android native viewer remains unchanged.

Safety:
- No backend changes.
- No database changes.
- No production deployment.
- No Git push.

Next:
- Verify fullscreen viewer.
- Continue ADMIN-08.8.1 after acceptance.


## ADMIN-08.7.9-A - Website product selection persistence

Date: 2026-12-10 03:08:18

Problem:
- USER product detail selection resets after refresh.
- Selected variant and image were held in React state.
- Gallery data refresh could reset the selected image.

Modified source:
- C:\Users\Ziyatov Zafar\Documents\Codex\2026-11-21\new-chat-3\integration-stage0\frontend\src\components\CatalogProductDetailPage.tsx

Implementation:
- Browser sessionStorage selection persistence.
- Variant selection stored per product ID.
- Image selection stored per product and variant ID.
- Explicit selections persisted.
- Automatic defaults not persisted.
- Restored IDs validated against current catalog data.
- Missing images fall back to current primary image.
- Missing variants fall back to current default variant.
- Existing URL and OAuth restoration preserved.
- Gallery arrows, swipe, dots and thumbnails supported.
- Browser storage failures handled safely.
- Native platform persistence disabled.

Scope:
- Website USER product detail page only.
- No Android source changes.
- No backend source changes.
- No admin application source changes.
- No database changes.
- No API contract changes.
- No dependencies added.
- No production deployment.

Verification:
- Website build: PASS.
- F5 variant restoration: PENDING.
- F5 image restoration: PENDING.
- Deleted selection fallback: PENDING.
- Browser runtime acceptance: PENDING.

Limitations:
- Storage is scoped to the browser tab session.
- Fullscreen viewer internal navigation is not persisted by this fix.
- Existing catalog API caching behavior is unchanged.
- Native Android behavior is not runtime-tested.

Next:
- Verify USER product detail refresh behavior.
- Continue product management stages after acceptance.


## ADMIN-08.8.1-A - Product copy confirmation UI

Date: 2026-12-10 03:13:16

Implemented:
- Enabled product row copy action.
- Added dedicated dark confirmation modal.
- Selected product ID and title retained in React state.
- Added responsive layout and reduced-motion support.
- Added native dialog focus management.
- Escape, close button and backdrop dismissal.
- No product mutations or copy requests.
- Confirmation button intentionally disabled until B.

Files:
- src/pages/products/ProductsPage.tsx
- src/pages/products/ProductCopyModal.tsx
- src/pages/products/product-copy.css

Verification:
- Admin frontend build: PASS.
- Browser acceptance: PENDING.
- Actual product duplication: NOT IMPLEMENTED.

Scope:
- Admin frontend only.
- Website source unchanged.
- Android source unchanged.
- Backend source unchanged.
- Database unchanged.
- No production deployment.

Next:
- ADMIN-08.8.1-B: authorized source product loading,
  independent image copying and create form initialization.
- ADMIN-08.8.1-C: isolated copy draft persistence.
- ADMIN-08.8.1-D: save and acceptance.


## ADMIN-08.8.1-B - 2026-12-10 03:16:12

- Enabled product copy confirmation.
- Added copyFrom navigation to existing create route.
- Preserved product list search and filters.
- Isolated copy drafts from normal create and edit drafts.
- Loaded source data using existing authorized ADMIN API.
- Copied descriptions, categories, brand, variants, prices,
  dimensions, warranty, SEO and images.
- Removed original variant and image identifiers.
- Cleared slug, SKU and barcode.
- New product defaults to DRAFT.
- Downloaded and validated images as independent File objects.
- Preserved image order and primary image selection.
- Enforced existing 12-file upload limit.
- Copy failures do not silently omit images.
- Saved copy draft before opening editable form.
- Existing final POST creates the new product.
- Original product remains unchanged.
- Local admin frontend build: PASS.
- Browser acceptance and database verification: PENDING.
- Existing copy draft for the same source is restored.
- Backend, public website and Android source unchanged.
- No production deployment or Git push.
- Next: ADMIN-08.8.1-C runtime acceptance.


## ADMIN-08.8.2 - 2026-12-10 12:38:37

Implemented:
- Quick product status filters:
  ALL, ACTIVE, DRAFT, ARCHIVED.
- Removed variant-only INACTIVE product filter.
- Reused existing URL-based filter state.
- Search, category, pagination and F5 persistence preserved.
- Enabled existing product delete action.
- Added responsive dark confirmation dialog.
- Added product name and status preview.
- Added irreversible-action warning.
- Existing authorized ADMIN DELETE endpoint reused.
- Duplicate submissions prevented.
- Modal dismissal disabled during deletion.
- HTTP errors displayed without false success.
- Product list and statistics refreshed after success.
- Existing pagination correction retained.
- No automatic mutation retry added.

Files:
- src/pages/products/ProductsPage.tsx
- src/pages/products/ProductDeleteModal.tsx
- src/pages/products/product-delete.css

Verification:
- Admin frontend build: PASS.
- Browser filter acceptance: PENDING.
- Actual deletion acceptance: PENDING.
- Backend deletion semantics and order integrity:
  NOT VERIFIED by this frontend stage.

Limitations:
- Existing client-side filtering limit remains.
- Server determines whether deletion is permanent,
  soft deletion or rejected due to dependencies.
- No database records deleted by installation script.

Scope:
- Admin frontend source only.
- Backend source unchanged.
- Website source unchanged.
- Android source unchanged.
- No migration.
- No production deployment.
- No Git push.

Next:
- Verify status filters and delete using a disposable
  local test product.
- Verify existing order history remains intact.
- Continue ADMIN-08.9 after acceptance.


## ADMIN-08.9.1 - 2026-12-10 13:04:57

Purpose:
Enable product table selection before bulk operations.

Implemented:
- Enabled previously disabled product checkboxes.
- Individual product selection by product UUID.
- Current-page select-all and deselect-all.
- Header checkbox indeterminate state.
- Selected product count.
- Clear selection action.
- Animated dark selection toolbar.
- Selected table row highlighting.
- Accessible checkbox labels and keyboard focus.
- Responsive checkbox and toolbar styling.
- Reduced-motion support.
- Selection restricted to currently visible products.
- Selection cleared on URL filter, page, revision,
  loading, error or visible product changes.
- Existing search and status filters preserved.
- Existing product copy, edit and delete preserved.

Files:
- src/pages/products/ProductsPage.tsx
- src/pages/products/product-selection.css

Verification:
- TypeScript and Vite build: PASS.
- Browser checkbox acceptance: PENDING.
- No database mutation performed.

Decisions:
- Select-all applies only to current page.
- Selection is intentionally not persisted.
- No bulk mutation buttons until implemented.
- No automatic destructive action.

Limitations:
- Bulk status changes not implemented yet.
- Bulk deletion not implemented yet.
- Cross-page selection not implemented.

Scope:
- Admin frontend source only.
- Backend, website and Android source unchanged.
- No migrations.
- No production deployment.
- No Git push.

Next:
- ADMIN-08.9.2: safe bulk status operations.
- ADMIN-08.9.3: confirmed bulk deletion.


## ADMIN-08.9.2 - 2026-12-10 13:09:42

Purpose:
Implement atomic bulk product status management.

Backend:
- PATCH /api/admin/products/bulk-status.
- BulkProductStatusRequest DTO.
- Validated list of 1-50 unique product UUIDs.
- Allowed statuses: ACTIVE, DRAFT, ARCHIVED.
- Existing ADMIN authorization preserved.
- Existing catalog product lock namespace reused.
- Deterministic UUID lock ordering.
- Resolve all products before status changes.
- Single transactional service operation.
- Update only status and updatedAt.
- Preserve publishedAt according to existing save behavior.
- Preserve variants, images, prices, translations,
  categories, brand, SKU and barcode.
- Unchanged statuses do not increment changed count.
- Return requested and changed counts.
- No database migration.

Admin frontend:
- Three bulk status actions in selection toolbar.
- Green ACTIVE action.
- Amber DRAFT action.
- Purple ARCHIVED action.
- Disable action when all selected products
  already have the requested status.
- Native accessible dark confirmation dialog.
- Snapshot selected product UUIDs.
- Explicit confirmation before mutation.
- Duplicate submission protection.
- Loading spinner and disabled modal controls.
- Error reporting without automatic mutation retry.
- Success notice with actual changed count.
- Refresh product list and clear selection.
- Responsive styling and reduced-motion support.

Changed files:
- ProductAdminController.java
- ProductAdminService.java
- BulkProductStatusRequest.java
- ProductsPage.tsx
- ProductBulkStatusModal.tsx
- product-bulk-status.css

Verification:
- Backend Maven compile: PASS.
- Admin TypeScript and Vite build: PASS.
- Backend automated tests: NOT RUN.
- Browser and database acceptance: PENDING.
- Transaction rollback and authorization runtime
  verification: PENDING.

Decisions:
- Maximum 50 products per request.
- Current-page selection only.
- All-or-nothing backend transaction.
- No full product PUT request for status changes.
- Preserve existing publishedAt behavior.
- No new activation eligibility rules introduced.
- No automatic retry after ambiguous network failure.

Limitations:
- Activation does not add stock, price or variant
  eligibility checks beyond existing status behavior.
- Concurrent later product edits can change status again.
- Backend restart required.
- Website and Android visibility acceptance pending.
- Bulk deletion remains pending.

Scope:
- Backend and admin frontend source changed.
- Website and Android source unchanged.
- No schema migration.
- No production deployment.
- No Git push.

Next:
- Runtime acceptance of ADMIN-08.9.2.
- ADMIN-08.9.3: safe bulk deletion.


## ADMIN-08.9.2-FIX - 2026-12-10 13:23:11

Reported errors:
- PostgreSQL foreign key violation:
  product_variants referenced by order_items.
- HttpRequestMethodNotSupportedException
  during bulk status operation.

Changes:
- Verified existing bulk PATCH controller mapping.
- Verified existing transactional bulk status service.
- Clean backend recompilation.
- Improved product deletion HTTP 409 message.
- Explained possible order dependencies.
- Recommended archive instead of destructive deletion.
- Improved bulk status HTTP error messages.
- Included actual HTTP status in error display.
- Preserved existing mutation retry protection.

Data integrity:
- Foreign key constraints preserved.
- No database records deleted.
- No cascade deletion introduced.
- Order history preserved by existing constraints.
- No database migration.

Verification:
- Backend clean compile: PASS.
- Compiled controller file: FOUND.
- Admin frontend build: PASS.
- Running backend endpoint verification: PENDING.
- Backend restart: REQUIRED.
- Actual bulk status operation: PENDING.
- Actual deletion conflict response: PENDING.

Limitations:
- Method-not-supported root cause is not yet confirmed.
- A stale running backend is a possible cause.
- Improved delete conflict message applies to HTTP 409.
- Existing server error mapping remains unchanged.
- No claim of successful runtime repair until tested.

Scope:
- Admin frontend source changed.
- Backend source unchanged; recompiled.
- Website and Android source unchanged.
- No production deployment.
- No Git push.

Next:
- Restart local backend.
- Verify bulk status endpoint at runtime.
- Verify protected product deletion.
- Continue ADMIN-08.9.3 only after acceptance.


## ADMIN-08.9.3 - 2026-12-10 13:37:58

Previous stage acceptance:
- ADMIN-08.9.2 bulk status operation confirmed
  working by project owner.
- Previous HTTP 401 issue no longer reproduced
  according to owner confirmation.

Implemented:
- Bulk delete action in product selection toolbar.
- Snapshot of selected product UUIDs and titles.
- Maximum 50 unique products per operation.
- Explicit destructive-action acknowledgement.
- Premium dark confirmation dialog.
- Selected product preview list.
- Sequential authorized DELETE requests.
- Existing transactional deletion service reused.
- Existing database foreign keys preserved.
- No cascade deletion introduced.
- HTTP 409 conflicts recorded as protected.
- HTTP 404 recorded separately.
- Unexpected errors stop further requests.
- No automatic mutation retries.
- Progress indicator and per-product results.
- Stop remaining requests action.
- Successful deletion count.
- Protected product count.
- Other outcome count.
- Product list refresh and selection reset.

Files:
- src/pages/products/ProductsPage.tsx
- src/pages/products/ProductBulkDeleteModal.tsx
- src/pages/products/product-bulk-delete.css

Verification:
- Admin frontend build: PASS.
- Browser acceptance: PENDING.
- Actual deletion and conflict acceptance: PENDING.
- No product deleted by installation script.

Decisions:
- Independent existing DELETE transaction per product.
- Partial success is permitted.
- Existing order foreign keys remain authoritative.
- No new backend endpoint required.
- No automatic archiving of protected products.
- Stop on unexpected errors or session failure.

Limitations:
- No preflight order dependency count.
- HTTP 409 can represent other database conflicts.
- Completed deletions cannot be undone.
- Stopping does not cancel an in-flight request.
- Ambiguous network outcomes require list refresh.
- Operation results are not persisted as an audit log.
- Existing backend deletion behavior remains unchanged.

Scope:
- Admin frontend source only.
- Backend source unchanged.
- Website source unchanged.
- Android source unchanged.
- No migration.
- No production deployment.
- No Git push.

Next:
- Verify disposable product deletion.
- Verify order-linked product protection.
- Verify mixed-result operation.
- Continue ADMIN-08.10 after acceptance.


## ADMIN-08.9.4 - 2026-12-10 13:41:32

Purpose:
Preserve selected product UUIDs across pagination.

Implemented:
- Cross-page product selection.
- Selection survives page and page-size changes.
- Selected product UUIDs and titles stored together.
- Global selected product count.
- Current-page and other-page selected counts.
- Current-page select-all merges selections.
- Current-page deselect-all preserves other pages.
- Header checkbox uses current-page selection count.
- Bulk status uses all selected UUIDs.
- Bulk delete uses all selected UUIDs and stored titles.
- Existing maximum of 50 selected products enforced.
- Selection and mutations disabled during page loading.
- Canceling bulk status confirmation preserves selection.
- Existing bulk confirmation dialogs preserved.

Decisions:
- Search, category and status filter changes clear selection.
- Explicit data revision clears selection.
- Completed bulk operations clear selection.
- Selection is stored in component memory only.
- No localStorage or sessionStorage persistence.
- No changes to backend authorization or mutation endpoints.

Changed source:
- admin-frontend/src/pages/products/ProductsPage.tsx

Verification:
- Admin frontend TypeScript/Vite build: PASS.
- Browser cross-page acceptance: PENDING.
- No database mutation executed by this script.

Limitations:
- Maximum 50 selected products across all pages.
- Browser reload or leaving the product page clears selection.
- Off-page product titles are selection-time snapshots.
- Existing bulk deletion partial-result behavior unchanged.

Scope:
- Admin frontend source only.
- Backend, website and Android source unchanged.
- No database migration.
- No production deployment.
- No Git push.

Next:
- Verify selection across pages and page-size changes.
- Verify current-page select-all and deselect-all.
- Verify bulk confirmation includes off-page products.
- Continue ADMIN-08.10 after acceptance.


## ADMIN-08.9.5 - 2026-12-10 13:44:35

Purpose:
Improve product variant card title presentation.

Implemented:
- Full parent product title in every variant card.
- Clearly separated variant name.
- Uzbek variant title displayed independently.
- Russian variant title displayed independently.
- Whitespace-only titles treated as missing.
- Existing SKU fallback preserved.
- Missing translation displayed as a dash.
- Long product and variant names wrap correctly.
- Responsive translation layout.
- Premium dark-mode styling.
- Reduced-motion preference respected.

Preserved:
- Variant UUID.
- SKU and barcode.
- Regular and sale prices.
- Weight and dimensions.
- Variant status.
- Default variant indicator.
- Existing variant view action.
- Existing authentication and authorization.
- Existing product selection and bulk operations.

Changed files:
- admin-frontend/src/pages/products/ProductDetailPage.tsx
- admin-frontend/src/pages/products/product-detail.css

Decisions:
- Display existing API data without modifying it.
- Parent product title uses existing resolved title.
- Variant heading prefers titleUz, then titleRu, then SKU.
- Missing translations are not automatically generated.
- No additional API requests.

Verification:
- Admin frontend build: PASS.
- Browser visual acceptance: PENDING.
- No database mutation performed.

Limitations:
- Numeric stored variant titles remain numeric.
- Missing titles must be corrected through product editing.
- No database changes or translation generation.

Scope:
- Admin frontend only.
- Backend source unchanged.
- Website source unchanged.
- Android source unchanged.
- No database migration.
- No production deployment.
- No Git push.

Next:
- Verify product variant cards in browser.
- Verify long and missing variant titles.
- Continue ADMIN-08.10 import and export.


## ADMIN-08.9.6 - 2026-12-10 13:51:20

Purpose:
Navigate from admin order items to the exact ordered
product and variant.

Backend:
- Added productId to OrderView.Item.
- Product UUID resolved through ProductType.getProduct().
- Existing variantId and historical snapshot fields preserved.
- Existing Java constructor compatibility preserved.
- Null product relationships handled safely.
- Shared order response receives one additive field.
- No database migration or data mutation.

Admin frontend:
- Order product image and title are clickable.
- React Router navigation without full page reload.
- Destination: /products/{productId}?variantId={variantId}
- Product UUID validated before creating the link.
- Existing orders without productId remain readable.
- Requested variant selected by exact UUID.
- Variants tab opens automatically.
- Ordered variant highlighted with green border and background.
- Ordered variant label displayed.
- Automatic scroll to matching variant.
- Reduced-motion preference respected.
- Missing variant warning displayed.
- URL selection survives browser refresh.
- Browser history supports returning to the order.
- Variant query excluded from product-list back URL.

Changed files:
- backend/src/main/java/uz/osonmarket/order/OrderView.java
- backend/src/main/java/uz/osonmarket/order/OrderService.java
- admin-frontend/src/pages/orders/OrderDetailPage.tsx
- admin-frontend/src/pages/products/ProductDetailPage.tsx
- admin-frontend/src/pages/products/product-detail.css

Preserved:
- Order status transitions.
- Payment calculations and historical prices.
- Order history and fulfillment.
- Product and variant data.
- Authentication and authorization.
- Existing product variant translations.
- Website and Android source files.

Verification:
- Backend main and test compilation: PASS.
- Admin frontend build: PASS.
- Automated test execution: NOT PERFORMED.
- Browser runtime acceptance: PENDING.
- Website and Android runtime compatibility: NOT TESTED.

Limitations:
- Existing shared order API receives an additional productId field.
- Missing product relationships are not guessed.
- Current catalog prices may differ from historical order prices.
- Backend restart required.

Deployment:
- Local development only.
- No production deployment.
- No Git push.

Next:
- Restart backend.
- Open an existing order.
- Click its product image or title.
- Verify exact variant UUID, highlight and scroll.
- Verify F5 and browser back navigation.
- Continue ADMIN-08.10 import and export.


## HAMYON-CANCEL-02 - 2026-12-10 14:49:27

- Provider POST /payment/cancel transport added.
- Content-Type: application/x-www-form-urlencoded.
- Parameters: payment_id and shop_key only.
- HTTP 200 response payment_id must match the request.
- cancel and paid are handled as distinct results.
- cancel requires ok=true.
- Unexpected responses fail closed.
- Existing HTTP timeout and outbound controls preserved.
- No automatic cancellation retry.
- Local mock cancellation support added.
- Mock terminal status preserved during status reads.
- Backend Maven compile: PASS.
- Automated tests and real provider calls: NOT RUN.
- Customer cancel endpoint not connected yet.
- Legacy and V2 settlement guards unchanged.
- FIFO release and bank attribution guards unchanged.
- No database migration or production deployment.
- Next: CANCEL-03 customer service and reconciliation.


## HAMYON-CANCEL-03.1 - 2026-12-10 14:55:42

Status: IMPLEMENTED - COMPILE PASS

### Changes

- HamyonV2StatusService now preserves reconciliation protection
  when applying provider status responses.
- Removed the premature automatic reconciliation release
  based on a missing complete callback.
- Updated JDBC parameter count to match the modified SQL.
- Existing reconciliation conditions remain unchanged.
- Existing payment settlement remains unchanged.
- Existing FIFO database constraints remain unchanged.
- Legacy Hamyon V1 remains unchanged.

### Verification

- Maven backend compilation: PASS.
- Runtime integration tests: NOT EXECUTED.
- Real provider requests: NOT EXECUTED.
- Database records and migrations: unchanged.
- Production: unchanged.

### Limitations

- Merchant cancellation is not enabled by this stage.
- Early cancellation reconciliation still requires integration.
- Late payment attribution safety must remain protected.
- A cancelled payment may continue blocking the same amount
  until reconciliation is completed.

### Next

HAMYON-CANCEL-03.2:
Integrate provider cancellation with ownership validation,
concurrency protection, authoritative status verification,
callback handling and safe queue release.


## HAMYON-CANCEL-03.2 - 2026-12-10 15:07:11

Status: IMPLEMENTED - COMPILE PASS

### Provider contract

- POST /payment/cancel
- payment_id and shop_key required.
- shop_id is not required.
- Response status is authoritative for the cancel operation.
- paid means cancellation did not succeed.
- Existing status verification remains mandatory.

### Provider limitations confirmed on 2026-12-10

- Provider matches incoming transfers by exact amount,
  card network and notification time.
- Matching includes the active five-minute window and
  notifications received up to two minutes before creation.
- Provider cannot distinguish a late transfer from an old
  customer and a transfer from a new equal-amount customer.
- Cancelled payments cannot be reopened.
- Unique amount adjustment was not authorized.
- Original order amount must remain unchanged.

### Implementation

- Added HamyonV2CancelService.
- Connected existing V2 customer cancel endpoint.
- Validates ownership, order, attempt and shop identity.
- Persists cancellation intent before outbound HTTP.
- Conditional state update prevents duplicate dispatch.
- Cancellation moves the attempt to REVIEW.
- Existing payment instructions cannot be restored
  from the REVIEW state.
- Provider HTTP runs outside the claim transaction.
- Shop key is cleared after use.
- Uncertain results remain protected.
- Existing status verification handles provider results.
- Scheduler can verify merchant cancellation attempts.
- Automatic cancelled-payment reconciliation release
  is disabled for both merchant and timeout cancellations.
- FIFO protection remains active.
- Legacy Hamyon V1 remains unchanged.

### Verification

- Backend compilation: PASS.
- Runtime SQL and concurrency tests: NOT EXECUTED.
- Real provider cancellation: NOT EXECUTED.
- Database migrations: unchanged.
- Production: unchanged.

### Open limitations

- Same-amount queue may remain blocked indefinitely.
- Existing historical released attempts are not repaired.
- Provider status alone cannot prove payer identity.
- Existing settlement and callback paths require a
  dedicated attribution safety review before activation.
- Website and Android cancellation UX remain pending.
- Do not enable production payments on this evidence.

### Next

HAMYON-CANCEL-04:
Audit callback, settlement and FIFO release paths.
Implement safe reconciliation and attribution controls.


## HAMYON-CANCEL-04.1 - 2026-12-10 15:11:44

Status: IMPLEMENTED - COMPILE PASS

### Financial risk identified

- HamyonV2SettlementService previously allowed financial
  capture using provider status and complete callback.
- Bank transaction reference fields were null.
- Provider payment ID does not independently identify
  the actual incoming bank transfer.
- Equal-amount late transfers may be attributed to
  another active provider payment.

### Implementation

- Added a fail-closed bank attribution guard before
  financial settlement.
- Unverified paid attempts move to REVIEW.
- Failure code: BANK_ATTRIBUTION_REQUIRED.
- Reconciliation protection remains enabled.
- Existing settlement implementation is preserved.
- No payment capture is created through this guarded
  settlement path without independent attribution.
- No automatic receipt or order-paid transition occurs
  through this guarded path.
- Original order amount remains unchanged.
- Existing FIFO database constraints remain unchanged.
- Legacy Hamyon V1 remains unchanged.

### Verification

- Backend compilation: PASS.
- Runtime database tests: NOT EXECUTED.
- Real provider payments: NOT EXECUTED.
- Existing historical transactions: unchanged.
- Database migrations: unchanged.
- Production: unchanged.

### Limitations

- All Hamyon V2 automatic financial settlement through
  this service is intentionally blocked.
- Legitimate paid attempts also require reconciliation.
- The attribution guard deliberately returns false.
- Independent bank attribution is not yet implemented.
- Manual reconciliation workflow is not yet implemented.
- Other settlement entry points and database paths
  require additional audit.
- Do not activate real customer payments.

### Next

HAMYON-CANCEL-04.2:
Review callback and cancellation concurrency,
terminal state protection and status response races.

HAMYON-CANCEL-04.3:
Review FIFO reservation and reconciliation release.

HAMYON-CANCEL-04.4:
Implement safe administrator reconciliation workflow.


## HAMYON-CANCEL-04.2 - 2026-12-10 15:14:19

Status: IMPLEMENTED - COMPILE PASS

### Implementation

- Added shared PostgreSQL advisory transaction lock
  to merchant cancellation claim.
- Added shared lock to provider status claim.
- Added shared lock to provider status application.
- Lock identifier: 20270107, 541.
- Shared lock is acquired before settings and payment
  row locks in modified claim paths.
- Provider HTTP remains outside these transactions.
- Existing webhook row locking verified.
- Existing prepare and complete callback duplicate
  protection verified.
- Existing terminal-state filters preserved.
- Existing provider identity validation preserved.
- Existing financial attribution guard preserved.
- Automatic financial settlement remains blocked.
- Automatic cancelled-payment queue release remains blocked.
- Original order amount remains unchanged.
- Legacy Hamyon V1 remains unchanged.

### Verification

- Backend compilation: PASS.
- Webhook source protection checks: PASS.
- Runtime concurrency tests: NOT EXECUTED.
- Deadlock and race-condition integration tests:
  NOT EXECUTED.
- Real provider requests: NOT EXECUTED.
- Database migrations: unchanged.
- Production: unchanged.

### Limitations

- Shared locking reduces concurrency risks but does not
  prove all possible race conditions are resolved.
- Stale provider responses and other database writers
  require dedicated integration testing.
- Independent bank attribution remains unavailable.
- Real customer payments must remain disabled.

### Next

HAMYON-CANCEL-04.3:
Review FIFO queue advancement, reservation expiration
and unresolved financial amount protection.


## HAMYON-CANCEL-04.3 - 2026-12-10 15:15:32

Status: SOURCE AUDIT PASS - RUNTIME VALIDATION PENDING

### Verified source protections

- PostgreSQL FIFO queue uses shared advisory transaction lock.
- Queue candidates are processed by queue sequence.
- Earlier equal-amount customers retain priority.
- Equal amounts are isolated by shop and destination account.
- Different amounts are not blocked by equal-amount rules.
- Active order uniqueness constraint exists.
- Active destination and amount uniqueness constraint exists.
- Active shop and amount uniqueness constraint exists.
- Unresolved reconciliation blocks queue advancement.
- Expired active payments retain financial protection.
- Reservation expiration remains two minutes.
- Waiting timeout remains 300 seconds.
- Merchant cancellation intent remains persistent.
- Automatic cancelled-payment release remains disabled.
- Independent bank attribution guard remains fail-closed.
- Original order amount remains unchanged.

### Verification scope

- SQL source checks: PASS.
- Java source checks: PASS.
- No Java or SQL implementation files changed.
- No database connection was opened.
- Installed database function and indexes were not inspected.
- Runtime FIFO and concurrency tests: NOT EXECUTED.
- Real provider requests: NOT EXECUTED.
- Production: unchanged.

### Limitations

- Source checks do not prove installed database behavior.
- Historical released attempts were not repaired.
- Equal-amount queues may remain blocked indefinitely.
- Waiting customers may time out after 300 seconds.
- Provider cannot independently establish payer identity.
- Automatic financial settlement remains disabled.
- Real customer payments must not be activated.

### Next

HAMYON-CANCEL-04.4:
Design administrator reconciliation with independent
bank evidence, unique transaction references, audit history
and protection against duplicate financial capture.


## HAMYON-CANCEL-04.4 - 2026-12-10 15:18:59

Status: ADMIN RECHECK PROTECTION IMPLEMENTED - COMPILE PASS

### Existing administrator functionality

- Hamyon V2 overview endpoint.
- Paginated payment attempt listing.
- Review-only filtering.
- Payment event history.
- Masked card information.
- No-store response caching.
- Reviewer test orders excluded.
- Administrator provider recheck endpoint.

### Implementation

- Preserved existing administrator APIs.
- Removed administrator-triggered automatic
  settlement retry.
- PAID attempts require manual review.
- Provider-paid attempts require manual review.
- BANK_ATTRIBUTION_REQUIRED attempts require
  manual review.
- Existing provider status retry remains available
  for eligible unresolved attempts.
- Existing status mismatch protection preserved.
- Existing administrator transaction lock preserved.
- Existing financial attribution guard preserved.
- Existing FIFO protection preserved.
- Original payment amount remains unchanged.
- No automatic financial approval added.
- No automatic reconciliation release added.

### Verification

- Backend compilation: PASS.
- Existing administrator read API source checks: PASS.
- Runtime administrator authorization tests: NOT EXECUTED.
- Runtime reconciliation tests: NOT EXECUTED.
- Real provider requests: NOT EXECUTED.
- Database migrations: unchanged.
- Production: unchanged.

### Limitations

- This stage protects administrator recheck only.
- Independent bank evidence storage is not implemented.
- Unique bank transaction verification is not implemented.
- Manual financial approval is not implemented.
- Manual refund and safe amount release are not implemented.
- Administrator frontend reconciliation UI is not implemented.
- A provider-paid status is not proof of payer identity.
- Real customer payments must remain disabled.

### Next

HAMYON-CANCEL-04.5:
Local runtime financial safety and concurrency tests.
Full manual reconciliation remains an open requirement.


## HAMYON-CANCEL-04.5 - 2026-12-15 14:25:30

Status: ISOLATED UNIT TESTS PASS

### Added tests

- Cancelled response is not treated as paid.
- Paid response is not treated as cancelled.
- Pending response is not terminal success.
- Disabled configuration blocks administrator recheck.
- Disabled administrator recheck does not access JDBC.
- VerifiedPayment record preserves supplied amount.
- Independent attribution guard remains fail-closed.

### Actual verification

- JUnit tests executed: 6.
- Failures: 0.
- Errors: 0.
- Skipped: 0.
- Fresh Surefire XML report verified.
- Spring Boot context not started by these tests.
- Database operations mocked or not used.
- Real provider requests not executed by these tests.
- Production unchanged.

### Remaining limitations

- These are isolated unit tests.
- PostgreSQL FIFO integration tests remain pending.
- Concurrent callback and cancellation tests remain pending.
- Full financial settlement integration tests remain pending.
- Actual payment amount handling requires integration tests.
- Historical released attempts remain unresolved.
- Independent bank evidence verification is not implemented.
- Administrator manual approval is not implemented.
- Automatic financial settlement remains blocked.
- Real customer payments must not be activated.

### Next

HAMYON-CANCEL-05:
Customer website cancellation integration.


## HAMYON-CANCEL-05 - 2026-12-15 14:41:51

Status: WEBSITE CANCELLATION IMPLEMENTED

### Previous error

- TS2304: Cannot find name Button.
- Previous installation rolled back.
- Corrected missing Ant Design Button import.

### Changes

- Updated HamyonOrderPaymentPanel.tsx.
- Added customer cancellation button.
- Added Uzbek and Russian confirmation dialog.
- Enabled cancellation for OPEN and PENDING.
- Preserved authenticated cancellation endpoint.
- Added synchronous cancellation request lock.
- Added cancellation uncertainty hold.
- Added loading indicator and warning messages.
- Hid payment details during cancellation.
- Blocked automatic instruction retrieval.
- Protected card and amount copying.
- Blocked payment restart during uncertain cancellation.
- Preserved server status polling.
- Preserved CONFIRMED-only payment success.
- Original payment amount unchanged.

### Actual verification

- TypeScript compiler: PASS.
- Backend source unchanged.
- Android source unchanged.
- Database unchanged.
- Production unchanged.

### Remaining limitations

- Browser runtime acceptance tests pending.
- Cancellation API runtime tests pending.
- Cancellation hold is component-local.
- Reload and multi-tab safety require backend enforcement.
- PostgreSQL FIFO and concurrency tests pending.
- Independent bank attribution not implemented.
- Administrator manual approval not implemented.
- Automatic financial settlement remains blocked.
- Real customer payments must not be activated.

### Next

HAMYON-CANCEL-06 - Android cancellation integration.


## HAMYON-CANCEL-06 - 2026-12-15 14:44:41

Status: ANDROID CANCELLATION IMPLEMENTED

### Changes

- Updated mobile/src/components/HamyonOrderPaymentPanel.tsx.
- Added Ant Design Button import.
- Added customer cancellation button.
- Added Uzbek and Russian confirmation dialog.
- Added cancellation loading indicator.
- Enabled cancellation for OPEN and PENDING.
- Preserved authenticated cancellation API.
- Added synchronous cancellation lock.
- Added uncertain cancellation hold.
- Hid card details and payment countdown during cancellation.
- Blocked automatic instruction retrieval during cancellation.
- Blocked payment restart during uncertain cancellation.
- Preserved native biometric authentication.
- Added cancellation checks before and after biometric authentication.
- Added cancellation checks before clipboard copying.
- Preserved Android foreground and background listeners.
- Preserved cancellation hold after background request abort.
- Protected Android hardware back navigation.
- Preserved offline and reconnect status polling.
- Preserved CONFIRMED-only payment success.
- Original payment amount unchanged.

### Actual verification

- Android TypeScript compiler: PASS.
- Website source unchanged.
- Backend source unchanged.
- Native Android source unchanged.
- Database unchanged.
- Production unchanged.

### Remaining limitations

- Android APK build pending.
- Physical device acceptance tests pending.
- Background and foreground runtime tests pending.
- Biometric runtime tests pending.
- Cancellation API runtime integration tests pending.
- Cancellation hold is component-local.
- Persistent cancellation safety requires backend enforcement.
- PostgreSQL FIFO and concurrency tests pending.
- Independent bank attribution not implemented.
- Administrator manual approval not implemented.
- Automatic financial settlement remains blocked.
- Real customer payments must not be activated.

### Next

HAMYON-CANCEL-07 - Final verification and integration tests.


## HAMYON-CANCEL-07.1 - 2026-12-15 14:49:01

Status: BUILD CHECK PASS

### Actual results from December 15, 2026

- Backend Java source files compiled: 572.
- Backend test source files compiled: 36.
- Maven BUILD SUCCESS.
- Backend build duration: 26.325 seconds.
- JUnit tests: 6.
- Failures: 0.
- Errors: 0.
- Skipped: 0.
- Website TypeScript: PASS.
- Website Vite build: PASS.
- Website build duration: 8.78 seconds.
- Android TypeScript: PASS.
- Android web build: PASS.
- Android web build duration: 7.93 seconds.

### Non-blocking warnings

- Mockito dynamic Java agent warning.
- Vite chunks larger than 500 kB.
- No unrelated optimization performed.

### Limitations

- Native Android APK build pending.
- Physical device tests pending.
- Browser runtime tests pending.
- PostgreSQL FIFO integration tests pending.
- Concurrent cancellation and callback tests pending.
- Independent bank attribution not implemented.
- Administrator manual approval not implemented.
- Automatic financial settlement remains blocked.
- Production deployment not performed.
- Real customer payments must not be activated.

### Next

HAMYON-CANCEL-07.2:
Local PostgreSQL and FIFO integration verification.


## HAMYON-ANDROID-URL-UPDATE - 2026-12-15 14:53:35

Status: LOCAL ANDROID BACKEND URL UPDATED

### New backend URL

https://downloadable-ada-ships-faqs.trycloudflare.com

### Modified files

- mobile/.env.local
- mobile/src/analytics/integration/useAnalyticsRuntime.ts
- mobile/src/analytics/sdk/analyticsSdk.ts

### Verification

- Android API URL updated.
- Analytics runtime URL updated.
- Analytics SDK URL updated.
- TypeScript: PASS.
- Android web build: PASS.
- New URL found in compiled assets.
- Previous two tunnel URLs absent from compiled assets.
- Website configuration unchanged.
- Backend configuration unchanged.
- Admin frontend configuration unchanged.
- Database unchanged.
- Production unchanged.

### Limitations

- Cloudflare tunnel connectivity not yet verified.
- Native Android APK not rebuilt yet.
- Physical device tests pending.
- PostgreSQL FIFO integration tests pending.
- Real financial transactions not tested.
- Automatic financial settlement remains blocked.

### Next

- HAMYON-CANCEL-07.2 PostgreSQL integration tests.
- HAMYON-CANCEL-07.3 concurrent cancellation tests.
- Android APK build and device acceptance.


## HAMYON-CANCEL-07.2 - 2026-12-15 15:17:52

Status: ISOLATED POSTGRESQL FIFO TESTS PASS

### Previous database audit

- PostgreSQL 17 local test database.
- Existing payment records: 33.
- CANCELLED: 10.
- CONFIRMED: 14.
- FAILED: 2.
- LEFT: 7.
- Duplicate active shop/amount groups: 0.
- Duplicate active order groups: 0.

### Error and correction

- First test execution failed because queue_seq is GENERATED ALWAYS.
- PostgreSQL rejected explicit identity values.
- Added OVERRIDING SYSTEM VALUE to temporary test inserts.
- No database schema modification was required.
- No application source code modification was required.
- Explicit pg_temp references added to test statements.
- Previous failed execution did not update documentation.

### Runtime verification

- TEST 01: First customer reservation PASS.
- TEST 02: Same amount blocking PASS.
- TEST 03: Different amount reservation PASS.
- TEST 04: FIFO ordering PASS.
- TEST 05: Repeated execution PASS.
- TEST 06: Expired reservation release PASS.
- TEST 07: Next FIFO customer reservation PASS.
- TEST 08: Expired payment safety hold PASS.
- TEST 09: Cancellation safety hold PASS.
- TEST 10: Unique index protection PASS.
- TEST 11: Event history consistency PASS.

### Isolation

- Existing queue function copied into temporary schema.
- Temporary payment, event and settings tables used.
- Existing orders and payments not modified.
- No provider API called.
- Test transaction rolled back.
- Production unchanged.

### Limitations

- Foreign keys and original table triggers not exercised.
- Java service integration pending.
- Concurrent database connection tests pending.
- Provider cancellation and callback race tests pending.
- Historical cancellation reconciliation pending.
- Independent bank attribution not implemented.
- Automatic settlement remains blocked.
- Native Android APK and physical device tests pending.
- Real customer payments must not be activated.

### Next

HAMYON-CANCEL-07.3:
Concurrent cancellation and payment safety tests.


## HAMYON-CANCEL-07.3.1 - 2026-12-15 15:31:38

Status: POSTGRESQL CONCURRENT LOCK TESTS PASS

### Previous stage

- HAMYON-CANCEL-07.2 completed.
- Isolated FIFO tests: 11/11 PASS.
- Existing payments preserved.

### Actual concurrent tests

- TEST 01: Correct local database PASS.
- TEST 02: First transaction owns advisory lock PASS.
- TEST 03: Second connection cannot acquire same lock PASS.
- TEST 04: Independent advisory lock available PASS.
- TEST 05: First transaction rollback PASS.
- TEST 06: Lock reusable after rollback PASS.
- TEST 07: No remaining test locks PASS.

### Implementation and isolation

- Two independent PostgreSQL connections used.
- PostgreSQL transaction-scoped advisory locks tested.
- Separate synthetic lock keys used.
- Application payment locks were not acquired.
- Existing database rows were not modified.
- Database schema unchanged.
- Application source unchanged.
- No provider API requests.
- No production deployment.
- Database password not written to documentation.

### Limitations

- PostgreSQL locking primitive verified.
- Actual Hamyon Java cancellation service not exercised.
- Actual application advisory lock coordination pending.
- Parallel customer payment requests pending.
- Duplicate cancellation requests pending.
- Cancellation versus paid callback race pending.
- Late payment attribution tests pending.
- Independent bank attribution not implemented.
- Automatic financial settlement remains blocked.
- Real customer payments must not be activated.

### Next

HAMYON-CANCEL-07.3.2:
Actual application cancellation concurrency tests.


## HAMYON-CANCEL-07.3.2 - 2026-12-15 15:43:49

Status: JAVA CANCELLATION SERVICE MOCK TESTS PASS

### Added file

- backend/src/test/java/uz/osonmarket/payment/HamyonCancelConcurrencyTest.java

### New tests

1. Concurrent cancellation requests call provider only once.
2. Repeated cancellation after CANCELLED is a no-op.
3. PAID attempt cannot be cancelled.
4. CONFIRMED attempt cannot be cancelled.
5. Uncertain provider response blocks repeated cancellation.
6. Disabled configuration blocks provider calls.
7. Provider paid response cannot return cancellation success.

### Verification

- New Java tests: 7/7 PASS.
- Existing cancellation safety tests: 6/6 PASS.
- Total: 13/13 PASS.
- Maven compilation: PASS.
- Surefire reports checked.
- Two Java worker threads used.
- CountDownLatch controls concurrent execution.
- Transaction manager and JDBC behavior simulated.
- Actual cancellation service methods exercised.
- Provider client mocked.
- No real financial transactions.
- Existing database records unchanged.
- Production unchanged.

### Decisions

- ReentrantLock models transaction serialization in unit tests.
- No production source code modification.
- No real provider credentials required.
- Tests retained for future regression checks.

### Limitations

- Mock tests do not prove real PostgreSQL transaction integration.
- SQL execution and rollback semantics are not exercised by these tests.
- Actual webhook concurrency remains untested.
- Late payment attribution remains unresolved.
- Independent bank attribution is not implemented.
- Automatic financial settlement remains blocked.
- Real customer payments must not be activated.

### Next

HAMYON-CANCEL-07.3.3:
Cancellation versus provider status and callback race testing.


## HAMYON-RETRY-01.1 — 2026-12-20

### Joriy holat

Backend cancellation/retry source bajarildi. Provider status orqali tasdiqlangan cancel uchun domain retry reconciliationdan ajratildi. Paid, pending, timeout, mismatch va moliyaviy dalil bloklari saqlanadi. Yangi INSERT migratsiyagacha `payment.hamyon.retry-schema-ready=false` bilan bloklangan; yangi provider rekvizitlari chiqarish FIFO/bank attribution sabab ochilmagan.

Mahalliy compile/test dalillari va muhit xatolari [bosqich hisobotida](../admin-frontend/docs/stages/HAMYON-RETRY-01.1.md); frontend/mobile/admin UI, real provider, PostgreSQL integration va production NOT TESTED. Java 17 runtime NOT TESTED; JDK 21 bilan release 17 ishlatilgan. Keyingi bosqichga o‘tilmadi.

### Yakuniy tekshiruv — 2026-12-20

- Maven `-DskipTests compile`: PASSED, release 17, JDK 21.0.10 (Java 17 runtime NOT TESTED).
- Maven `-Dtest=HamyonCancelSafetyTest,HamyonCancelConcurrencyTest,HamyonRetryTest -DargLine=-javaagent:target/mockito-agent.jar -DforkedProcessTimeoutInSeconds=60 test`: PASSED; MOCK TESTED — HamyonAPI client, JDBC/PostgreSQL va transaction manager. Jami 20 test: concurrency 7, safety 6, retry 7; failure/error/skipped 0. Yakuniy test lifecycle oxirgi kodni qayta compile qildi.
- Dalil: `backend/target/hamyon-retry-compile.log`, `backend/target/hamyon-retry-tests-final.log`, `backend/target/surefire-reports/TEST-uz.osonmarket.payment.Hamyon*.xml` (00:40:05 +03:00). Bu fayllar generated/ignored bo‘lishi mumkin; Gitga qo‘shilmadi.
- Haqiqiy DB/provider, PostgreSQL SQL/lock/index acceptance, Java 17 runtime va qurilma/production: NOT TESTED. End-to-end darhol qayta to‘lov: NOT VERIFIED; migratsiya/schema gate va FIFO hold sabab ochilmagan.


## HAMYON-RETRY-01.2 — 2026-12-20

### Joriy holat

HAMYON-RETRY-01.2 local PostgreSQL va backend qismi bajarildi. Schema readiness blokirovkasi migratsiyadan keyin yechildi; tasdiqlangan cancel yangi key bilan yangi WAITING urinish beradi. Eski key eski yozuvni qaytaradi; bitta faol operational urinish, advisory lock va FIFO saqlandi. Reconciliation true bo‘lgan eski urinish shu summa/attribution kanali rezervini bloklaydi; darhol yangi provider rekvizitlari ochilgani da’vo qilinmaydi.

Backend source, yangi Flyway migration va local runner o‘zgardi. Fayllar, test metodlari va migration dalili: [HAMYON-RETRY-01.2](../admin-frontend/docs/stages/HAMYON-RETRY-01.2.md). Frontend/native/admin UI integratsiyasiga o‘tilmadi.

### Tekshiruv dalili

- Maven compile: **PASSED**, Java release 17 (JDK21.0.10); Java17 runtime **NOT TESTED**.
- Tegishli testlar: **35/35 PASSED**, 0 failure/error/skipped. 15 ta haqiqiy local PostgreSQL test; provider/configuration/order pricing/settings/key decryption **MOCK TESTED**. Qolgan 20 test JDBC/transaction/repository mocklari bilan bajarilgan.
- Flyway **20270204.1** local `osonmarket_local_test:5432/public`ga qo‘llandi; baseline0 va migration success tekshirildi. Public payments, payment_transactions va attempt maydonlari (yangi retry_closed_at bundan mustasno) oldin/keyin o‘zgarmagan. Sintetik test schemalari qoldig‘i: **0**.
- Haqiqiy provider, pul, production, HTTP app runtime va qurilma: **NOT TESTED**. Deploy/push bajarilmadi, keyingi bosqichga o‘tilmadi.


## HAMYON-RETRY-01.3 — 2026-12-20

### Joriy holat

Website/Android retry source va belgilangan compile/build/test bosqichi bajarildi. Yangi urinish yangi key oladi; uncertain intent uchun key almashtirilmaydi. Tasdiqlangan cancel tugmasi yangi WAITINGga olib borishi mumkin, ammo moliyaviy FIFO holdi rekvizit ochishni bloklashi davom etadi. Client financial permission yaratmaydi; faqat CONFIRMED success bo‘lib qoladi.

Faqat modul hujjatlari yangilandi; backend/SQL yoki ADMIN ilova kodi o‘zgarmadi. Natija va dalil chegaralari: [HAMYON-RETRY-01.3](../admin-frontend/docs/stages/HAMYON-RETRY-01.3.md). Fizik Android/provider acceptance hali bajarilmagan; bu sessiya keyingi bosqichga o‘tmadi.

### Haqiqiy tekshiruv natijalari

- Website va mobile TypeScript `tsc --noEmit`: **PASSED**.
- Website va mobile Vite `npm run build`: **PASSED**.
- Website browser: **11/11 PASSED**; mobile browser: **15/15 PASSED**. **MOCK TESTED — backend HTTP, Capacitor/biometric bridge**; browser/DOM/storage haqiqiy.
- Native isolated Android `assembleDebug`: **PASSED**, Gradle 8.14.3/JBR21/SDK36, 176 task. `testDebugUnitTest`: mavjud **1/1 PASSED** (ExampleUnitTest; payment/biometric native coverage emas).
- Fizik qurilma, haqiqiy biometrik/hardware back/background, haqiqiy backend HTTP/DB bilan client end-to-end, provider/pul/production: **NOT TESTED**. Backend compile/test bu bosqichda qayta bajarilmadi, backend/SQL kodi o‘zgarmadi.
- Deploy/push/release signing/Play upload/APK install bajarilmadi. Keyingi bosqichga o‘tilmadi.
