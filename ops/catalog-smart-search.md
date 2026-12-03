# Katalog qidiruvi

Migratsiya src/main/resources/db/manual/20261205_catalog_smart_search.sql faylida. Yangi backendni ishga tushirishdan oldin uni staging bazasida psql -v ON_ERROR_STOP=1 -f orqali tekshiring. Migratsiya egasiga pg_trgm va fuzzystrmatch kengaytmalarini o‘rnatish huquqi kerak.

Migratsiya mahsulot yozuvlarini yangilamaydi. Birinchi indekslash va kategoriya, brend yoki atribut lug‘ati kabi umumiy o‘zgarishlar indeksni qayta quradi. Mahsulot, tarjima, variant yoki atribut qiymati o‘zgarganda tegishli mahsulot indeksi yangilanadi. Katta katalog uchun dastlabki indekslash vaqti va katalog yozuvlarining kutish vaqtini staging’da o‘lchang.

ops/test-catalog-smart-search.sql skriptini bazaviy sxema va migratsiya yuklangan alohida sinov bazasida psql -v ON_ERROR_STOP=1 -f orqali bajaring. Skript sun’iy katalog yaratib, oxirida tranzaksiyani bekor qiladi.

Sinonimlar catalog_search_aliases jadvalida. Mavjud sxemada teg, kalit so‘z va artikul uchun alohida ommaviy maydonlar yo‘q. Artikul SKU yoki ommaviy atributda yozilganida qidiriladi. Variant tavsifi ustunlari mavjud bo‘lsa indekslanadi. Faqat is_filterable=true atributlari qidiruvga kiritiladi.
