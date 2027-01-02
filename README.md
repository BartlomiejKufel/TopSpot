# TopSpot - terenowy notatnik wspinaczkowy

## 📝 Zarys projektu

TopSpot to prosta aplikacja mobilna na Androida stworzona jako prywatny notatnik wspinaczkowy.
Pozwala zaznaczać skały na mapie OpenStreetMap, dodawać do nich zdjęcia, notatki i wycenę trudności oraz zapisywać swoje próby i zdobyte topy.

Aplikacja działa **lokalnie** - bez serwera i bez chmury. Każdy użytkownik ma swoje konto w lokalnej bazie danych Room (SQLite) i widzi wyłącznie własne punkty.

### 🧗 Tabela wycen (V-scale ↔ Francuska)

Każdy punkt przechowuje jednocześnie wycenę w skali V oraz w skali francuskiej, a w aplikacji wyświetla się ta, którą użytkownik ustawił w profilu.

| V-scale | Boulder (Font/Fb) | Droga z liną (francuska) |
|---------|:-----------------:|:------------------------:|
| **VB**  | 4                 | 4a                       |
| **V0**  | 5A                | 5b                       |
| **V1**  | 5B                | 6a                       |
| **V2**  | 5C                | 6a+                      |
| **V3**  | 6A                | 6b                       |
| **V4**  | 6B                | 6c                       |
| **V5**  | 6C                | 7a                       |
| **V6**  | 7A                | 7b                       |
| **V7**  | 7A+               | 7c                       |
| **V8**  | 7B                | 7c+                      |
| **V9**  | 7C                | 8a                       |
| **V10** | 7C+               | 8a+                      |
| **V11** | 8A                | 8b                       |
| **V12** | 8A+               | 8b+                      |
| **V13** | 8B                | 8c                       |
| **V14** | 8B+               | 8c+                      |
| **V15** | 8C                | 9a                       |
| **V16** | 8C+               | 9a+                      |
| **V17** | 9A                | 9b                       |
| **V18** | 9A+               | 9c                       |


### ✅ Wymagania funkcjonalne

* **Logowanie i rejestracja** po nazwie użytkownika i haśle (min. 6 znaków) z wyborem preferowanej skali wyceny.
* **Zapamiętywanie sesji** (`Zapamiętaj mnie`) oraz zmiana hasła i wylogowanie w profilu.
* **Mapa OpenStreetMap** z pinami skał (zielony = zaliczony, pomarańczowy = niezaliczony), wycentrowaniem na pozycję użytkownika oraz dodawaniem nowego punktu przez długie przytrzymanie mapy.
* **Dodawanie, edycja i usuwanie punktów** - nazwa, kategoria, współrzędne GPS, wycena trudności, notatki i max 3 zdjęcia (z aparatu lub galerii).
* **Liczniki Prób i Topów** w szczegółach punktu (`Próby` = nieudane, `Topy` = udane).
* **Lista wszystkich tras** z filtrami (`Wszystkie`, `Tylko polubione`, `Zaliczone`, `Boulder`,  `Droga z liną`) oraz suwakiem zakresu trudności (`VB–V18`).
* **Udostępnianie offline przez kody QR** (dane punktu bez zdjęć) oraz skanowanie i import punktu do własnej bazy z zabezpieczeniem przed duplikatami.
* **Profil użytkownika** ze statystykami (`Zapisane punkty`, `Łącznie topów`), przełącznikiem skali wyceny oraz przyciskiem do zmiany hasła.

### ⚙️ Wymagania niefunkcjonalne

* **Działanie offline** - konta, baza punktów, zdjęcia oraz kody QR działają bez internetu (sieć potrzebna jest tylko do pobierania nowych części mapy).
* **Bezpieczeństwo** - hasła są hashowane algorytmem `PBKDF2WithHmacSHA256` z losową solą, a dane użytkowników są od siebie odizolowane.
* **Wydajność** - zdjęcia są przed zapisem skalowane (max 1280 px) i kompresowane do JPEG, a przy usuwaniu punktu usuwane są też z pamięci aplikacji.
* **Czytelność w terenie** - jasny, kontrastowy interfejs i duże przyciski wygodne do klikania w słońcu.

### 📱 Użyte sensory i moduły

Łącznie wykorzystanych jest **7 elementów** z wytycznych projektu (**13 pkt technicznych**):

| Grupa | Element | Punkty |
|:-----:|---------|:------:|
| **Grupa 3** | GPS + mapy | 3 pkt |
| **Grupa 3** | Baza danych SQLite | 3 pkt |
| **Grupa 2** | Wykonywanie zdjęć | 2 pkt |
| **Grupa 2** | Skanowanie kodów QR | 2 pkt |
| **Grupa 1** | Galeria zdjęć | 1 pkt |
| **Grupa 1** | SharedPreferences | 1 pkt |
| **Grupa 1** | Wibracje | 1 pkt |

## 💻 Jak uruchomić aplikację?

### Uruchomienie aplikacji
1. Otwórz folder **TopSpot** w programie **Android Studio**.
2. Poczekaj na zakończenie synchronizacji Gradle (lub kliknij **Sync Now**).
3. Podłącz telefon z Androidem 8.0+ albo uruchom emulator i kliknij **Run**.

### Aby korzystać z aplikacji
Przy pierwszym uruchomieniu przejdź na ekran rejestracji i utwórz lokalne konto (wybierając przy okazji preferowaną skalę wyceny, zawsze możesz ją później zmienić w profilu). Baza danych SQLite (`topspot.db`) tworzy się automatycznie przy starcie aplikacji.
