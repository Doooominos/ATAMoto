# ATAMoto – system sprzedaży samochodów

ATAMoto to aplikacja do zarządzania ogłoszeniami samochodów. Projekt składa się z backendu udostępniającego REST API oraz aplikacji desktopowej.

| Moduł | Technologie | Rola |
|---|---|---|
| `backend/` | Java 21, Spring Boot 4.1, Spring Security (JWT), Spring Data JPA, MySQL, springdoc-openapi | REST API, logika biznesowa i dostęp do bazy danych |
| `client/` | JavaFX, `java.net.http`, Gson | Aplikacja desktopowa korzystająca z REST API |

## Spis treści

1. [Funkcje](#funkcje)
2. [Architektura i zasady SOLID](#architektura-i-zasady-solid)
3. [Struktura projektu](#struktura-projektu)
4. [Uruchomienie](#uruchomienie)
5. [Role i uprawnienia](#role-i-uprawnienia)
6. [Dokumentacja REST API (OpenAPI)](#dokumentacja-rest-api-openapi)
7. [Przegląd endpointów](#przegląd-endpointów)
8. [Format importu i eksportu JSON](#format-importu-i-eksportu-json)
9. [Testy](#testy)
10. [Decyzje projektowe](#decyzje-projektowe)

## Funkcje

- rejestracja i logowanie użytkowników z wykorzystaniem JWT (ważność tokenu: 1 godzina),
- przeglądanie samochodów,
- wyszukiwanie samochodów według marki, modelu i maksymalnej ceny,
- filtrowanie listy samochodów,
- dodawanie ogłoszeń oraz edycja i usuwanie własnych ogłoszeń,
- zarządzanie kategoriami przez administratora,
- import i eksport samochodów w formacie JSON przez administratora,
- aplikacja desktopowa z tabelą samochodów, filtrami i formularzem dodawania/edycji.

## Architektura i zasady SOLID

### Backend (`com.atamoto`)

| Klasa | Odpowiedzialność |
|---|---|
| `security.SecurityConfig` | reguły dostępu, polityka sesji i konfiguracja resource server |
| `security.JwtConfig` | konfiguracja klucza oraz kodowania i dekodowania JWT |
| `security.JwtRoleConverter` | zamiana claimu `role` na uprawnienia Spring Security |
| `controller.*` | obsługa żądań HTTP i walidacja parametrów; bez logiki biznesowej |
| `service.CarService` | operacje biznesowe na samochodach |
| `service.CarImportService` | odczyt pliku JSON i walidacja importowanych rekordów |
| `service.CarAccessService` | sprawdzanie reguły „właściciel lub administrator” |
| `service.CurrentUserService` | pobieranie aktualnie zalogowanego użytkownika |
| `service.CarMapper` | mapowanie encji na obiekty DTO |
| `service.AuthService` | rejestracja i logowanie użytkowników |
| `service.CategoryService` | operacje CRUD na kategoriach i kontrola możliwości ich usunięcia |

Zastosowane zasady SOLID:

- **SRP (Single Responsibility Principle)** – klasy mają rozdzielone odpowiedzialności. Przykładowo reguła sprawdzania właściciela ogłoszenia znajduje się w `CarAccessService`.
- **OCP (Open/Closed Principle)** – zachowanie można rozszerzać bez niepotrzebnego modyfikowania istniejących klas. Przykładem po stronie klienta są osobne filtry, takie jak `AvailabilityFilter`.
- **DIP (Dependency Inversion Principle)** – zależności są przekazywane do klas, przede wszystkim przez konstruktor. Ułatwia to testowanie z użyciem mocków i podmienialnych implementacji, np. `AsyncTaskRunner` oraz `ScreenNavigator`.

### Klient (`com.atamoto.client`)

| Klasa | Odpowiedzialność |
|---|---|
| `MainApp` | uruchamianie aplikacji i przełączanie ekranów |
| `AppContainer` | *composition root* – tworzenie i łączenie obiektów aplikacji |
| `controller.LoginController` | obsługa ekranu logowania i rejestracji |
| `controller.DashboardController` | lista samochodów, filtry i akcje użytkownika |
| `controller.CarDialogController` | formularz samochodu i jego walidacja |
| `api.ApiClient` | podstawowa komunikacja HTTP/JSON; korzysta z wstrzykniętych `HttpClient` i `Gson` |
| `api.FileApiClient` | wysyłanie i pobieranie plików |
| `service.AuthService`, `CarClientService`, `CategoryClientService` | komunikacja z odpowiednimi zasobami REST API |
| `service.FileClientService` | obsługa importu i eksportu plików oraz komunikaty o błędach |
| `service.AuthTokenManager` | przechowywanie tokenu JWT w czasie działania aplikacji |
| `filter.CarFilter`, `AvailabilityFilter` | filtrowanie listy po stronie klienta |
| `ui.AlertService`, `ErrorMessageResolver`, `AsyncTaskRunner` | wspólne komunikaty, tłumaczenie błędów i wykonywanie zadań w tle |

## Struktura projektu

Projekt zawiera dwa główne obszary:

```text
ATAMoto/
├── backend/       # aplikacja Spring Boot i REST API
└── client/        # aplikacja desktopowa JavaFX
```

Nazwy i położenie katalogów należy dostosować do faktycznego układu repozytorium. Backend i klient są uruchamiane niezależnie.

## Uruchomienie

### Wymagania

- JDK 21,
- Gradle lub dołączony do projektu Gradle Wrapper,
- serwer MySQL,
- utworzona baza danych `atamoto`.

### Konfiguracja backendu

W pliku `src/main/resources/application.properties` skonfiguruj połączenie z bazą danych oraz sekret JWT. Przykładowa konfiguracja:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/atamoto
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=update

# Sekret podpisujący JWT – co najmniej 32 bajty.
atamoto.jwt.secret=${ATAMOTO_JWT_SECRET}
```

Przed uruchomieniem ustaw zmienne środowiskowe `DB_USER`, `DB_PASSWORD` oraz `ATAMOTO_JWT_SECRET`. Sekret JWT powinien być losową, bezpieczną wartością o długości co najmniej 32 bajtów. Nie należy umieszczać prawdziwych haseł ani sekretów w repozytorium.

### Uruchomienie backendu

Otwórz terminal w katalogu backendu i uruchom:

```powershell
.\gradlew.bat bootRun
```

Na systemie Linux/macOS:

```bash
./gradlew bootRun
```

Domyślnie backend uruchamia się pod adresem `http://localhost:8080`.

### Uruchomienie klienta

Uruchom klienta jako osobną aplikację JavaFX z poziomu konfiguracji uruchomieniowej IDE. Upewnij się, że backend jest uruchomiony i że adres API skonfigurowany w kliencie wskazuje na właściwy serwer.

Uruchomienie klienta w terminalu projektu:

```powershell
.\gradlew.bat :client:run
```

## Role i uprawnienia

| Operacja | Anonimowy | USER | ADMIN |
|---|:---:|:---:|:---:|
| Odczyt i wyszukiwanie samochodów oraz kategorii | ✔ | ✔ | ✔ |
| Dodanie samochodu | ✘ | ✔ | ✔ |
| Edycja lub usunięcie samochodu | ✘ | tylko własnego | każdego |
| Dodanie, edycja i usunięcie kategorii | ✘ | ✘ | ✔ |
| Import i eksport JSON | ✘ | ✘ | ✔ |

Reguły dostępu do endpointów są konfigurowane w `SecurityConfig`. Uprawnienie do zmiany konkretnego ogłoszenia sprawdza `CarAccessService`. Endpoint `DELETE /api/cars/**` jest dostępny dla ról `USER` i `ADMIN`, ale serwis odrzuca próbę usunięcia cudzego ogłoszenia kodem HTTP 403. Aby zalogować się jako administrator, trzeba stowrzyć ręcznie konto z rolą admin w bazie MySQL.

## Dokumentacja REST API (OpenAPI)

Dokumentacja jest generowana automatycznie na podstawie adnotacji w kontrolerach przy użyciu springdoc-openapi. Po uruchomieniu backendu jest dostępna pod adresami:

| Zasób | Adres |
|---|---|
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| Specyfikacja OpenAPI (JSON) | `http://localhost:8080/v3/api-docs` |

Aby wywołać chronione endpointy w Swagger UI:

1. Wykonaj `POST /api/auth/login` i zaloguj się.
2. Skopiuj wartość pola `token` z odpowiedzi.
3. Kliknij **Authorize**.
4. Wklej token zgodnie z konfiguracją zabezpieczeń API (jeżeli schemat Bearer jest skonfigurowany standardowo, użyj tokenu bez ręcznego dopisywania prefiksu `Bearer`).

Dokumentacja endpointów powinna zawierać opisy, wymagane role i kody odpowiedzi. Test `OpenApiDocsIntegrationTest` sprawdza dostępność i zawartość specyfikacji OpenAPI.

## Przegląd endpointów

### Uwierzytelnianie

| Metoda | Ścieżka | Opis |
|---|---|---|
| POST | `/api/auth/register` | rejestracja użytkownika; zwraca token (201) |
| POST | `/api/auth/login` | logowanie; zwraca token (200) |

### Samochody

| Metoda | Ścieżka | Dostęp | Opis |
|---|---|---|---|
| GET | `/api/cars` | publiczny | lista samochodów |
| GET | `/api/cars/{id}` | publiczny | szczegóły samochodu |
| GET | `/api/cars/search?brand=` | publiczny | wyszukiwanie po marce (bez rozróżniania wielkości liter) |
| GET | `/api/cars/search/model?model=` | publiczny | wyszukiwanie po fragmencie modelu |
| GET | `/api/cars/search/price?maxPrice=` | publiczny | wyszukiwanie po maksymalnej cenie (`maxPrice` > 0) |
| POST | `/api/cars` | USER, ADMIN | dodanie samochodu (201) |
| PUT | `/api/cars/{id}` | właściciel, ADMIN | edycja samochodu |
| DELETE | `/api/cars/{id}` | właściciel, ADMIN | usunięcie samochodu (204) |
| GET | `/api/cars/export` | ADMIN | eksport samochodów do JSON |
| POST | `/api/cars/import` | ADMIN | import z pliku (multipart, pole `file`) |

### Kategorie

| Metoda | Ścieżka | Dostęp | Opis |
|---|---|---|---|
| GET | `/api/categories` | publiczny | lista kategorii |
| GET | `/api/categories/{id}` | publiczny | szczegóły kategorii |
| GET | `/api/categories/search?name=` | publiczny | wyszukiwanie po fragmencie nazwy |
| POST | `/api/categories` | ADMIN | dodanie kategorii (201) |
| PUT | `/api/categories/{id}` | ADMIN | edycja kategorii |
| DELETE | `/api/categories/{id}` | ADMIN | usunięcie kategorii (204); 409, gdy kategoria jest używana |

## Format importu i eksportu JSON

Plik importu zawiera tablicę obiektów w formacie `CarRequest`. Przykład:

```json
[
  {
    "brand": "Toyota",
    "model": "Corolla",
    "year": 2020,
    "mileage": 50000,
    "fuelType": "Benzyna",
    "price": 55000.00,
    "available": true,
    "categoryId": 1
  }
]
```

Import jest atomowy: błąd w dowolnym rekordzie (komunikat powinien wskazywać numer rekordu) powoduje odrzucenie całego pliku. Samochody zaimportowane przez administratora zostają przypisane do konta administratora wykonującego import. Eksport zwraca obiekty w formacie `CarResponse`, zawierające również pola odpowiedzi, takie jak `id` i `categoryName`. Pola nieznane podczas importu są ignorowane, jeśli tak skonfigurowano deserializację JSON.

## Testy

Testy backendu uruchom z katalogu backendu:

```powershell
.\gradlew.bat test
```

Na systemie Linux/macOS:

```bash
./gradlew test
```

Testy backendu korzystają z bazy H2 w pamięci, dlatego nie wymagają uruchomionego serwera MySQL.

### Backend

| Poziom | Klasy | Co sprawdzają |
|---|---|---|
| Jednostkowe (Mockito) | `CarServiceTest`, `CategoryServiceTest`, `AuthServiceTest` | logikę biznesową, uprawnienia i obsługę konfliktów |
| Jednostkowe | `CarImportServiceTest`, `CarAccessServiceTest`, `CurrentUserServiceTest`, `JwtRoleConverterTest` | import i walidację JSON, regułę właściciel/administrator, bieżącego użytkownika i mapowanie ról |
| Warstwa web (`@WebMvcTest`) | `CarControllerTest`, `CategoryControllerTest` | mapowanie HTTP, walidację parametrów, reguły dostępu (401/403) i serializację danych |
| Integracyjne (`@SpringBootTest`) | `CarControllerIntegrationTest`, `CategoryControllerIntegrationTest`, `AuthControllerIntegrationTest` | przepływ rejestracji, JWT i operacji na zasobach, własność ogłoszeń oraz usuwanie używanej kategorii |
| Dokumentacja | `OpenApiDocsIntegrationTest` | dostępność i zawartość specyfikacji OpenAPI |
| Start aplikacji | `AtaMotoApplicationTests` | ładowanie kontekstu Springa |

## Decyzje projektowe

- **Cena jako `BigDecimal`** – pozwala uniknąć typowych błędów zaokrągleń liczb zmiennoprzecinkowych; walidacja ogranicza liczbę miejsc po przecinku.
- **Spójne uprawnienia DELETE** – endpoint jest dostępny dla `USER` i `ADMIN`, natomiast `CarAccessService` sprawdza, czy użytkownik jest właścicielem ogłoszenia. Jeżeli usuwać mają wyłącznie administratorzy, regułę można zmienić na `hasRole("ADMIN")`.
- **Unikalność na poziomie bazy** – `AppUser.email` i `Category.name` mają ograniczenia unikalności. Konflikty są obsługiwane przez aplikację. Unikalność nazw kategorii z uwzględnieniem wielkości liter zależy od konfiguracji i kolacji bazy danych.
- **Walidacja parametrów** – ograniczenia na parametrach żądań powinny zwracać błąd walidacji HTTP 400, a nie błąd serwera 500.
- **Interfejsy tylko tam, gdzie są uzasadnione** – nie każdy serwis wymaga osobnego interfejsu. Warto je stosować tam, gdzie umożliwiają podmianę zachowania lub ułatwiają testowanie, np. `AsyncTaskRunner` i `ScreenNavigator`.
