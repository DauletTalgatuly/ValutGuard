# Architecture — VaultGuard

## 1. Архитектура стилі

Жоба қабаттарға бөлінген desktop application ретінде құрылған. JavaFX және Console интерфейстері бизнес-логикаға тікелей SQL жібермейді: UI `VaultService` сервисін шақырады, ал сервис криптография және `VaultRepository` арқылы дерекқормен жұмыс істейді.

## 2. Қабаттар иерархиясы

```text
┌─────────────────────────────────────────────┐
│                 Presentation                │
│ FxApp / ConsoleApp                          │
└──────────────────────┬──────────────────────┘
                       │
┌──────────────────────▼──────────────────────┐
│                 Service Layer               │
│                 VaultService                │
│     create / unlock / read / save / delete   │
└───────────────┬─────────────────┬───────────┘
                │                 │
┌───────────────▼──────────┐  ┌───▼──────────────┐
│      Crypto Layer        │  │  Data Access     │
│ CryptoService            │  │ VaultRepository  │
│ VaultEntryCodec          │  │ DatabaseManager  │
│ VaultSession             │  └───┬──────────────┘
└──────────────────────────┘      │
                          ┌───────▼────────────┐
                          │   SQLite Database  │
                          │ vault_meta         │
                          │ vault_entries      │
                          └────────────────────┘
```

## 3. Пакеттердің міндеттері

| Package | Кластар | Жауапкершілік |
|---|---|---|
| `app` | `FxApp`, `App`, `ConsoleApp` | DB инициализациясы және JavaFX/Console іске қосу |
| `ui` | ескі Swing экрандары | JavaFX клиенті `app.FxApp` класында; Swing көздері compatibility үшін сақталған, Maven launcher оларды қолданбайды |
| `service` | `VaultService` | Қолданба сценарийлері және қабаттарды байланыстыру |
| `crypto` | `CryptoService`, `VaultEntryCodec`, `VaultSession` | KDF, AES-GCM, бинарлық сериализация және кілт сессиясы |
| `db` | `DatabaseManager`, `VaultRepository` | SQLite қосылымы және CRUD сұраулары |
| `model` | `VaultEntry`, `VaultMetadata`, `EncryptedEntry` | Домен және сақтау модельдері |
| `util` | `PasswordGenerator`, `PasswordStrength` | Кездейсоқ пароль генерациясы және сапаны эвристикалық бағалау |

## 4. Негізгі деректер ағыны

### Қойманы алғаш жасау

1. `FxApp` SQLite схемасын инициализациялайды.
2. JavaFX authentication экраны қойманың жоқ екенін анықтап, master-парольді екі рет сұрайды.
3. `CryptoService` кездейсоқ salt жасайды және PBKDF2-HMAC-SHA256 арқылы AES-256 кілтін шығарады.
4. Кілтпен тұрақты verifier мәні AES-GCM арқылы шифрланады.
5. Salt, KDF итерация саны және verifier `vault_meta` кестесіне жазылады. Master-пароль сақталмайды.
6. Кілт `VaultSession` ішінде ашық қойма сессиясы уақытында ұсталады.

### Қойманы ашу

1. `VaultRepository` metadata-ны оқиды.
2. Енгізілген master-парольден сақталған salt пен iteration саны бойынша кілт қайта шығарылады.
3. Verifier AES-GCM арқылы тексеріледі.
4. Authentication tag дұрыс болмаса, ашу тоқтатылады.
5. Тексеру сәтті болса, `VaultSession` құрылады.

### Жазбаны сақтау

1. UI формадан мәндерді жинайды.
2. `VaultEntryCodec` өрістерді length-prefixed бинарлық форматқа сериализациялайды.
3. `CryptoService` жаңа nonce жасап, AES-GCM арқылы шифрлайды.
4. `VaultRepository` тек шифрланған payload-ты SQLite-қа жазады.

### Резервтік көшірме жасау

1. UI немесе Console белсенді `VaultSession` арқылы backup сұрайды.
2. `VaultService` сессияның ашық екенін `copyKey()` арқылы тексереді және алынған кілт көшірмесін тазартады.
3. `DatabaseManager` SQLite `VACUUM INTO` командасымен бірізді snapshot жасайды.
4. Жазба payload-тары бастапқы дерекқорда AES-GCM ciphertext болғандықтан, backup-та да шифрланған күйде қалады.

### Жазбаны оқу

1. Repository шифрланған BLOB-тарды оқиды.
2. Service сессия кілтімен әр payload-ты дешифрлайды.
3. Codec өрістерді қайтадан `VaultEntry` моделіне айналдырады.
4. UI decrypted модельдерді кестеде көрсетеді.

## 5. UML диаграммалары

### Use case

```plantuml
@startuml
left to right direction
actor User
rectangle VaultGuard {
  usecase "Create vault" as UC1
  usecase "Unlock vault" as UC2
  usecase "Add credential" as UC3
  usecase "View credentials" as UC4
  usecase "Search credentials" as UC5
  usecase "Edit credential" as UC6
  usecase "Delete credential" as UC7
  usecase "Generate password" as UC8
  usecase "Copy password" as UC9
  usecase "Lock vault" as UC10
  usecase "Create encrypted backup" as UC11
  usecase "Run password quality report" as UC12
}
User --> UC1
User --> UC2
User --> UC3
User --> UC4
User --> UC5
User --> UC6
User --> UC7
User --> UC8
User --> UC9
User --> UC10
User --> UC11
User --> UC12
@enduml
```

### Class diagram

```plantuml
@startuml
class App
class UnlockDialog
class MainFrame
class EntryDialog
class VaultService
class CryptoService
class VaultEntryCodec
class VaultSession
class DatabaseManager
class VaultRepository
class VaultEntry
class VaultMetadata
class EncryptedEntry

App --> VaultService
App --> UnlockDialog
UnlockDialog --> VaultService
UnlockDialog --> VaultSession
MainFrame --> VaultService
MainFrame --> VaultSession
MainFrame --> EntryDialog
VaultService --> CryptoService
VaultService --> VaultEntryCodec
VaultService --> VaultRepository
VaultService --> VaultSession
VaultRepository --> DatabaseManager
VaultRepository --> VaultMetadata
VaultRepository --> EncryptedEntry
VaultEntryCodec --> VaultEntry
@enduml
```

### Sequence — save credential

```plantuml
@startuml
actor User
participant MainFrame
participant VaultService
participant VaultEntryCodec
participant CryptoService
participant VaultRepository
database SQLite
User -> MainFrame: Fill credential form
MainFrame -> VaultService: saveEntry(session, entry)
VaultService -> VaultEntryCodec: encode(entry)
VaultEntryCodec --> VaultService: plaintext bytes
VaultService -> VaultSession: copyKey()
VaultSession --> VaultService: AES key copy
VaultService -> CryptoService: encrypt(key, plaintext)
CryptoService --> VaultService: nonce || ciphertext || tag
VaultService -> VaultRepository: insertEntry(payload)
VaultRepository -> SQLite: INSERT encrypted payload
SQLite --> VaultRepository: row id
VaultRepository --> VaultService: saved
VaultService --> MainFrame: success
MainFrame --> User: Refresh table
@enduml
```

### Component diagram

```plantuml
@startuml
[Desktop UI] --> [Vault Service]
[Vault Service] --> [Crypto Engine]
[Vault Service] --> [Repository]
database "SQLite file" as DB
[Repository] --> DB
[Crypto Engine] --> [Java JCA/JCE]
@enduml
```

## 6. Сақтау моделі

`vault_meta` — қойманың KDF параметрлері және verifier-і. `vault_entries` — шифрланған жазбалар. Service/URL/username/password/notes өрістері plaintext бағандары ретінде сақталмайды. `created_at` және `updated_at` уақыттары ашық сақталады.

SQL схема: [`../src/main/resources/db/schema.sql`](../src/main/resources/db/schema.sql).
