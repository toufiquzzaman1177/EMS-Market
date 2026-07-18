# Zaman Market — Full-Stack E-Commerce Project

**Backend:** Java 17 + Spring Boot 3.3 + Spring Security (JWT) + JPA/Hibernate
**Database:** PostgreSQL
**Frontend:** Plain HTML, CSS, JavaScript (premium "boutique department store" UI)

এই প্রজেক্টটি আপনার দেওয়া ER ডায়াগ্রাম অনুযায়ী তৈরি — 11টি টেবিল: `users`, `roles`, `user_role`,
`addresses`, `user_address`, `categories`, `products`, `carts`, `cart_items`, `payments`, `orders`, `order_items`।

---

## ১. প্রজেক্ট স্ট্রাকচার

```
ecommerce-project/
├── backend/                  → Spring Boot প্রজেক্ট (Maven)
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/ecommerce/app/
│       │   ├── entity/       → JPA Entity (schema-এর ১১টি টেবিল)
│       │   ├── repository/   → Spring Data JPA Repository
│       │   ├── service/      → Business logic
│       │   ├── controller/   → REST API endpoints
│       │   ├── dto/          → Request/Response DTO
│       │   ├── config/       → JWT + Spring Security config
│       │   └── exception/    → Global exception handling
│       └── resources/
│           ├── application.properties
│           ├── schema-reference.sql   → ম্যানুয়াল DB সেটআপের জন্য (optional)
│           └── data.sql               → স্যাম্পল ক্যাটাগরি
└── frontend/                 → স্ট্যাটিক HTML/CSS/JS
    ├── index.html            → হোমপেজ
    ├── products.html         → প্রোডাক্ট ক্যাটালগ (ফিল্টার, সার্চ, পেজিনেশন)
    ├── product-detail.html   → প্রোডাক্ট ডিটেইলস পেজ
    ├── cart.html             → কার্ট
    ├── checkout.html         → চেকআউট (ঠিকানা + পেমেন্ট মেথড)
    ├── orders.html           → অর্ডার হিস্টোরি
    ├── login.html / register.html
    ├── css/style.css         → পুরো ডিজাইন সিস্টেম
    └── js/app.js             → API কল, সেশন ম্যানেজমেন্ট
```

---

## ২. ডাটাবেস সেটআপ (PostgreSQL)

### ধাপ ১: PostgreSQL ইনস্টল থাকতে হবে। এরপর ডাটাবেস তৈরি করুন:

```sql
CREATE DATABASE ecommerce_db;
```

### ধাপ ২: টেবিল তৈরির দুটি উপায়:

**অপশন A (সহজ, রিকমেন্ডেড):** কিছু করতে হবে না। `application.properties`-এ
`spring.jpa.hibernate.ddl-auto=update` সেট করা আছে, তাই Spring Boot প্রথমবার রান করলেই
Hibernate নিজে থেকে সব টেবিল বানিয়ে নেবে (JPA Entity অনুযায়ী)।

**অপশন B (ম্যানুয়াল):** `backend/src/main/resources/schema-reference.sql` ফাইলটি psql দিয়ে রান করুন:
```bash
psql -U postgres -d ecommerce_db -f schema-reference.sql
```
এই ফাইলে sample seed data (roles, categories)-ও আছে।

### ধাপ ৩: `application.properties`-এ আপনার DB credentials বসান:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/ecommerce_db
spring.datasource.username=postgres
spring.datasource.password=আপনার_পাসওয়ার্ড
```

---

## ৩. Backend রান করা

```bash
cd backend
mvn spring-boot:run
```

সার্ভার চালু হবে: `http://localhost:8080`

প্রথমবার রান করার সময় Hibernate টেবিল তৈরি করবে, কিন্তু কোনো ক্যাটাগরি/প্রোডাক্ট থাকবে না।
নিচের যেকোনো একটি করুন:
- `data.sql`-এর ক্যাটাগরিগুলো psql দিয়ে ম্যানুয়ালি ইনসার্ট করুন, অথবা
- প্রথম ইউজার রেজিস্ট্রেশনের পর, Postman দিয়ে `/api/categories` এবং `/api/products` POST করে ডেটা ভরুন
  (নিচে API লিস্ট দেখুন)।

---

## ৪. Frontend রান করা

`frontend/` ফোল্ডারটি যেকোনো static file server দিয়ে চালানো যায়:

**VS Code ব্যবহার করলে:** "Live Server" extension দিয়ে `index.html` ওপেন করুন
(এটি সাধারণত `http://127.0.0.1:5500` এ চলে — এটা `application.properties`-এর CORS allowed-origins-এ
আগে থেকেই যোগ করা আছে)।

**অথবা টার্মিনাল থেকে:**
```bash
cd frontend
python3 -m http.server 5500
```
তারপর ব্রাউজারে যান: `http://localhost:5500`

> ⚠️ `js/app.js`-এ `API_BASE = "http://localhost:8081/api"` সেট করা আছে। Backend অন্য পোর্টে
> চললে এই লাইনটা পরিবর্তন করুন।

---

## ৫. মূল API এন্ডপয়েন্ট

| Method | Endpoint | বিবরণ | Auth |
|---|---|---|---|
| POST | `/api/auth/register` | নতুন ইউজার রেজিস্ট্রেশন | Public |
| POST | `/api/auth/login` | লগইন (JWT টোকেন রিটার্ন করে) | Public |
| GET | `/api/categories` | সব ক্যাটাগরি | Public |
| POST | `/api/categories` | নতুন ক্যাটাগরি (Admin) | ROLE_ADMIN |
| GET | `/api/products?page=0&size=12` | প্রোডাক্ট লিস্ট (pagination) | Public |
| GET | `/api/products/category/{id}` | ক্যাটাগরি অনুযায়ী প্রোডাক্ট | Public |
| GET | `/api/products/search?keyword=` | প্রোডাক্ট সার্চ | Public |
| GET | `/api/products/{id}` | প্রোডাক্ট ডিটেইলস | Public |
| POST | `/api/products` | নতুন প্রোডাক্ট (Admin/Seller) | ROLE_ADMIN/SELLER |
| GET | `/api/cart` | লগইন করা ইউজারের কার্ট | ROLE_USER |
| POST | `/api/cart/add` | কার্টে প্রোডাক্ট যোগ করা | ROLE_USER |
| PUT | `/api/cart/item/{id}?quantity=` | কার্ট আইটেমের quantity বদলানো | ROLE_USER |
| DELETE | `/api/cart/item/{id}` | কার্ট থেকে আইটেম মুছে ফেলা | ROLE_USER |
| POST | `/api/orders` | অর্ডার প্লেস করা (checkout) | ROLE_USER |
| GET | `/api/orders/my` | নিজের অর্ডার হিস্টোরি | ROLE_USER |
| PATCH | `/api/orders/{id}/status?status=` | অর্ডার স্ট্যাটাস আপডেট (Admin) | ROLE_ADMIN |

সব প্রোটেক্টেড রুটে হেডার লাগবে: `Authorization: Bearer <token>` — যা login/register রেসপন্সে পাওয়া যায়।

---

## ৬. Admin রোল কীভাবে দিবেন

ডিফল্টভাবে রেজিস্ট্রেশন করলে `ROLE_USER` পাওয়া যায়। কাউকে অ্যাডমিন বানাতে চাইলে ডাটাবেসে সরাসরি:

```sql
INSERT INTO roles (role_name) VALUES ('ROLE_ADMIN') ON CONFLICT DO NOTHING;

INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id FROM users u, roles r
WHERE u.email = 'your-email@example.com' AND r.role_name = 'ROLE_ADMIN';
```

---

## ৭. ডিজাইন সিস্টেম (Premium UI)

- **ব্র্যান্ড:** Zaman Market — একটি বুটিক ডিপার্টমেন্ট-স্টোরের অনুভূতি
- **রঙ:** হাতির দাঁত কাগজ (`#FAF7F1`), গভীর বোতল-গ্রিন (`#1C3B2E`), ব্রাস/গোল্ড অ্যাকসেন্ট (`#B08D57`)
- **ফন্ট:** Fraunces (display/heading), Inter (body text), IBM Plex Mono (দাম ও লেবেলের জন্য — price-tag মোটিফ)
- **সিগনেচার এলিমেন্ট:** প্রোডাক্ট কার্ড ও হিরো সেকশনে "hang-tag" স্টাইলের প্রাইস ট্যাগ, মনোস্পেস ফন্টে দাম দেখানো
- সম্পূর্ণ রেসপন্সিভ (মোবাইল/ট্যাবলেট/ডেস্কটপ), টোস্ট নোটিফিকেশন, স্কেলিটন লোডিং, empty-state ডিজাইন

---

## ৮. পরবর্তী উন্নতির আইডিয়া (Optional)

- Product image upload (multipart file) endpoint যোগ করা যায় (`app.upload.dir` আগে থেকেই কনফিগার করা আছে)
- Real payment gateway ইন্টিগ্রেশন (SSLCommerz/bKash API) যোগ করা যায় — বর্তমানে শুধু payment method সংরক্ষণ হয়
- Admin dashboard (আলাদা ফ্রন্টএন্ড পেজ) — products/categories/orders ম্যানেজ করার জন্য
- User profile ও multiple shipping address ম্যানেজমেন্ট (schema-তে `user_address` জয়েন টেবিল আগে থেকেই আছে)
- Refresh token + token blacklist দিয়ে আরও শক্তিশালী auth
