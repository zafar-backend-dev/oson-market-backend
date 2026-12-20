# HamyonAPI 2.5 — mijoz API shartnomasi va ochiq savollar

## Hozir mavjud yo‘llar

`GET /api/orders/{orderId}/payment` buyurtmaning mavjud to‘lov parametrlarini qaytaradi. So‘rov tanasi yo‘q. Javob namunasi (qisqartirilgan) `{"cards":[],"drafts":[],"cashAvailable":true}`. Skrinshot uchun `POST /api/orders/{orderId}/payment/instructions` va naqd uchun `POST /api/orders/{orderId}/payment/cash` mavjud. HamyonAPI mijoz yo‘llari quyida rejalashtirilgan.

`GET /api/admin/hamyon-payment-reviews?after=0&limit=50` ADMIN uchun o‘qish API’si. So‘rov tanasi yo‘q. Javob `[{"cursor":8,"attemptId":"<attempt-uuid>","orderId":"<order-uuid>","amount":100000.00,"currency":"UZS","state":"REVIEW","reason":"UNATTRIBUTED","providerStatus":"paid","statusProblem":null}]`. Keyingi sahifada oxirgi `cursor` qiymatini `after` sifatida yuborish kerak.

## 3.1–3.3 uchun rejalashtirilgan yo‘llar

Prefiks `/api/orders/{orderId}/payment/hamyon/attempts`. Bearer JWT va buyurtma egasi tekshiriladi. UUID va server vaqti ISO-8601 formatida, summalar o‘nlik satrda berilishi rejalashtiriladi. Mijoz summa, valyuta yoki karta raqamini yubormaydi.

| Metod va yo‘l | So‘rov | Javob |
| --- | --- | --- |
| `POST` prefiksning o‘zi | `Idempotency-Key: <uuid>`, tana yo‘q | `200` va urinish holati |
| `GET /{attemptId}` | Tana yo‘q | `200` va navbat, taymer yoki tranzaksiya holati |
| `POST /{attemptId}/instructions` | Tana yo‘q, avval haqiqiy rezerv kerak | `200` va rekvizitlar yoki `409` mavjud holat bilan |
| `DELETE /{attemptId}/queue` | Tana yo‘q | `200` va `LEFT` holati |
| `POST /{attemptId}/cancel` | Tana yo‘q | Kontrakt ochiq bo‘lganda `503`, tasdiqlangan to‘lovda `409`. Keyinroq natijasi noma’lum bo‘lsa `202` va tekshiruv holati. |

Navbat javobi:

```json
{"attemptId":"<attempt-uuid>","state":"WAITING","queuePosition":1,"estimatedWaitSeconds":100,"activeRemainingSeconds":100,"serverTime":"2026-12-04T10:00:00Z","reservedUntil":null,"canPay":false,"blockedReason":"providerWindowEstimate"}
```

Rekvizit javobi (faqat kelajakda, haqiqiy rezerv va tekshirilgan provayder javobidan keyin):

```json
{"attemptId":"<attempt-uuid>","amount":"100000.00","currency":"UZS","provider":"UZCARD","cardNumber":"<validated-card-number>","holderName":"<card-holder>","bankName":"<bank>","expiresAt":"2026-12-04T10:01:40Z","serverTime":"2026-12-04T10:00:00Z"}
```

Alohida tekshiruv `{"state":"REVIEW","canPay":false,"estimatedWaitSeconds":null,"blockedReason":"awaitingVerification"}`. `providerWindowEstimate` mavjud to‘lov oynasi qoldig‘ini bildiradi. U navbat ochilish va’dasi emas. Ishonchli bank dalili bilan yakunlash kelajakda `{"state":"CONFIRMED","canPay":false,"confirmedAt":"2026-12-04T10:00:45Z"}` beradi. Ikkala holatda ham klient rekvizit taymerini to‘xtatadi. Faqat serverdagi `CONFIRMED` muvaffaqiyat interfeysini ochadi.

Mavjud `/ws/orders` kanalida `{"type":"ORDER_CHANGED","orderId":"<order-uuid>"}` kelajakdagi yakunlashdan keyin qayta o‘qish signali sifatida ishlatiladi. WebSocket uzilsa, egaga cheklangan GET orqali server holati olinadi.

## Atomar yakunlash uchun shart

Provayder holatiga qo‘shimcha ravishda mustaqil bank manbasidan o‘zgarmas operatsiya identifikatori, summa, valyuta, qabul qiluvchi hisob va egani aynan shu urinishga bog‘laydigan dalil zarur. Dalil kelgach, bitta PostgreSQL tranzaksiyasi order va urinishni lock qiladi, dalilni takror ishlatishni unique cheklov bilan rad etadi, ledger va to‘lov tarixini yozadi, buyurtma va urinishni yangilaydi hamda deduplikatsiyalangan xabar ishini saqlaydi. Commitdan so‘ng mavjud real-time event yuboriladi. Xabar yetkazish xatosi to‘lov yozuvini o‘chirmaydi. Navbatni bo‘shatish uchun keyingi o‘tkazma bilan chalkashmaslik sharti ham tekshiriladi. Hozirgi migratsiya `CONFIRMED` va `RELEASED` holatlarini DB darajasida bloklaydi.

## Provayder bilan ochiq savollar

| Masala | Ochiq rasmiy hujjatlardagi holat |
| --- | --- |
| Cancel API | POST yo‘li bor. Parametrlar, autentifikatsiya, javob va takroriy bekor qilish semantikasi tasdiqlanmagan. |
| Prepare/complete | HTTP 200 tavsiya qilingan, imzo formulasi va `paid`/`cancel` ko‘rsatilgan. Har bir yordamchi maydonning majburiyligi, prepare va create ketma-ketligi va to‘liq javob kontrakti tasdiqlanmagan. |
| Summa | Create uchun so‘mdagi son ko‘rsatilgan. Imzodagi summa matni, kasr, scale va kanonik yozilishning to‘liq qoidasi tasdiqlanmagan. |
| Bank identifikatori va yuboruvchi | Ochiq shartlarda summa bo‘yicha bog‘lash aytilgan. Mustaqil bank operatsiya IDsi yoki yuboruvchini ishonchli bog‘lash kontrakti topilmadi. |
| Kechikkan yoki boshqa summadagi o‘tkazma | Hujjat kechikish yoki aniqlanmaslik ehtimolini ko‘rsatadi. Bunday bank operatsiyalarining to‘liq ro‘yxati, yuboruvchi ma’lumoti yoki alohida API maydoni tasdiqlanmagan. Mahalliy `UNDERPAID`/`OVERPAID` sabablari provider javobidagi summa farqini bildiradi. |

Manbalar [HamyonAPI qo‘llanmasi](https://hamyon-api.uz/) va [Merchant API shartlari](https://hamyon-api.uz/terms).

## 3.1 amaldagi holat

Jadvaldagi besh mijoz marshruti backendda mavjud. Sozlamalar GET javobida oldingi maydonlar saqlanib, `activeElectronicSystem` va `hamyonAvailable` qo‘shildi. `hamyonAvailable` faollik, reviewer izolyatsiyasi, valyuta va amaldagi to‘lash mumkin bo‘lgan qoldiqdan kelib chiqadi. Yakuniy ruxsat POST vaqtida servis tomonidan qayta tekshiriladi. Website shu bosqichda faqat urinish ochish va asosiy holatni o‘qish oqimini ishlatadi. Bekor qilish kontrakti va tasdiqlash bloklari ochiq.
