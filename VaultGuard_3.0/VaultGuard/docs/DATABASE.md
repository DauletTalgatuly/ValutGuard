# Database Design

VaultGuard SQLite дерекқорын пайдаланады. Дерекқор қолданба бірінші рет іске қосылғанда автоматты түрде жасалады.

## ER / логикалық модель

```plantuml
@startuml
entity "vault_meta" as META {
  * id : INTEGER <<PK>>
  --
  salt : BLOB
  iterations : INTEGER
  verifier : BLOB
  created_at : TEXT
}
entity "vault_entries" as ENTRY {
  * id : INTEGER <<PK>>
  --
  payload : BLOB
  created_at : TEXT
  updated_at : TEXT
}
note right of META
  Бір vault үшін бір metadata жазбасы.
  id әрқашан 1.
end note
note right of ENTRY
  payload ішінде service, website,
  username, password, notes AES-GCM
  арқылы шифрланған.
end note
@enduml
```

## Кестелер

### `vault_meta`

| Column | Type | Constraint | Meaning |
|---|---|---|---|
| `id` | INTEGER | PK, CHECK(id = 1) | Бір қоймаға арналған жалғыз metadata |
| `salt` | BLOB | NOT NULL | PBKDF2 үшін кездейсоқ salt |
| `iterations` | INTEGER | NOT NULL | PBKDF2 итерация саны |
| `verifier` | BLOB | NOT NULL | Кілтті тексеретін AES-GCM шифрмәтін |
| `created_at` | TEXT | NOT NULL | ISO-8601 уақыт белгісі |

### `vault_entries`

| Column | Type | Constraint | Meaning |
|---|---|---|---|
| `id` | INTEGER | PK, AUTOINCREMENT | Жазбаның ID-і |
| `payload` | BLOB | NOT NULL | AES-GCM арқылы шифрланған бинарлық payload |
| `created_at` | TEXT | NOT NULL | Жасалған уақыт |
| `updated_at` | TEXT | NOT NULL | Соңғы жаңарту уақыты |

## Қауіпсіздік шекарасы

`vault_entries` кестесіндегі қызмет атауы, URL, логин, пароль және ескертпелер жеке SQL бағандарына бөлінбейді. Олардың бәрі `VaultEntryCodec` арқылы бір бинарлық объектке жиналып, `CryptoService` арқылы шифрланып, содан кейін ғана BLOB ретінде жазылады.

Salt, алгоритм параметрлері, verifier және уақыт белгілері ашық сақталады. Бұлар құпия аккаунт мазмұны емес, кілтті шығару және қолданба жұмысын қамтамасыз ететін metadata.
