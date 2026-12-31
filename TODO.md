# TODO — obsługa firm w SpotRacer

Plan dalszego rozwoju obsługi firm. Reguły parkingowe opisuje [dokument domeny](docs/ai/domain.md).

## Błędy do poprawy

### Nadanie `COMPANY_ADMIN` użytkownikowi bez firmy

- [ ] Zablokuj nadanie `COMPANY_ADMIN` kontu bez przypisanej firmy. `RoleService.addRole` pozwala dziś `ADMIN` zapisać ten stan. Odczyt pracowników w roli `COMPANY_ADMIN` bez uprawnień `ADMIN` kończy się wtedy odpowiedzią `500`.
- Brak firmy u `COMPANY_ADMIN` jest naruszeniem reguły danych. Odczyt wykrywa już ten stan. Poprawkę zacznij w ścieżce nadawania roli, przed zapisem.
- **Gotowe, gdy** test potwierdza odmowę nadania roli użytkownikowi bez firmy oraz zachowanie jego dotychczasowych ról. Nadanie tej roli użytkownikowi z firmą nadal działa. [RoleService.java](src/main/java/pl/net/karion/SpotRacer/user/service/RoleService.java) · [RoleControllerTest.java](src/test/java/pl/net/karion/SpotRacer/user/api/RoleControllerTest.java)

### Aktualizacja użytkownika przez konto z dwiema rolami administracyjnymi

- [ ] Daj `ADMIN` pierwszeństwo przy ustalaniu zakresu aktualizacji w `UserService`. Dziś konto z rolami `ADMIN` i `COMPANY_ADMIN` podlega sprawdzeniu firmy, które może odrzucić aktualizację pracownika spoza jego firmy.
- **Gotowe, gdy** konto z obiema rolami może zaktualizować dane pracownika innej firmy przy zachowaniu przypisania pracownika. Konto z samą rolą `COMPANY_ADMIN` nadal otrzymuje odmowę w tym samym scenariuszu. Zachowaj wspólne reguły zmiany firmy pracownika. [UserService.java](src/main/java/pl/net/karion/SpotRacer/user/service/UserService.java) · [UserControllerTest.java](src/test/java/pl/net/karion/SpotRacer/user/api/UserControllerTest.java)

### Deadlock przy równoczesnej aktualizacji przydziałów

- [ ] Obsłuż konflikt współbieżnych aktualizacji w `AssignmentService.update`, który może zakończyć się deadlockiem podczas sprawdzania ograniczenia `ex_sp_assignment_no_overlap`.
- **Zaobserwowane 2026-10-25:** pełny zestaw testów raz zakończył się błędem w `AssignmentControllerTest.shouldBlockUpdatingAssignmentWithOverlappingInSameMoment`; ponowne uruchomienie przeszło. Log wskazywał wzajemne oczekiwanie dwóch transakcji i `CannotAcquireLockException` opakowany w `ServletException` oraz `ExecutionException`.
- **Przyczyna do uwzględnienia:** dwa żądania zmieniają różne przydziały tego samego miejsca na nakładające się zakresy. Obecna obsługa `DataIntegrityViolationException` i SQLSTATE `23P01` nie obejmuje deadlocku (`40P01`).
- **Punkt startowy:** [AssignmentService.java](src/main/java/pl/net/karion/SpotRacer/assignment/service/AssignmentService.java), metoda `update`; [AssignmentControllerTest.java](src/test/java/pl/net/karion/SpotRacer/assignment/api/AssignmentControllerTest.java), powyższy test i jego `CyclicBarrier`; [V6](src/main/resources/db/migration/V6__sp_assignment_range_validation.sql).
- **Kierunki do rozważenia:** uporządkowanie operacji dla jednego miejsca przez blokadę rekordu `Spot` przed walidacją albo ograniczone ponawianie całej transakcji po deadlocku. Ponowienie musi obejmować ponowny odczyt i walidację w nowej transakcji; samo ponowienie `saveAndFlush` w przerwanej transakcji nie wystarcza.
- **Test:** dostosuj synchronizację do wybranej strategii. Przy blokadzie pierwsza transakcja nie może czekać na barierze na drugą, która czeka na tę blokadę; przy ponawianiu samotna kolejna próba nie może utknąć na barierze dla dwóch uczestników. Zachowaj ograniczenie bazy i nie maskuj problemu automatycznym ponawianiem całego testu.
- **Gotowe, gdy:** równoczesne żądania z tego scenariusza kończą się odpowiedziami 200 i 409 w ustalonym formacie, a odczyt bazy potwierdza brak nakładających się przydziałów i brak częściowego zapisu przegranej operacji. Test obejmuje wybraną obsługę współbieżności; pojedynczy udany przebieg nie jest wystarczającym potwierdzeniem poprawki.

## Ustalenia biznesowe

- Zarządca parkingów zarządza miejscami i przydziela konkretne miejsca firmom.
- `Location` jest informacją porządkującą miejsca, a nie granicą dostępu ani poziomem przydziału. Jedna lokalizacja może obejmować miejsca różnych firm.
- Pracownik należy do jednej firmy. Każda firma samodzielnie zarządza swoimi pracownikami i polityką udostępniania miejsc.
- Przydział miejsca firmie ma datę początku i opcjonalną datę końca. Przydziały tego samego miejsca nie mogą się nakładać.
- Przydział miejsca firmie i obecne `Assignment` pracownika to osobne pojęcia. Robocza nazwa nowego pojęcia: `CompanySpotAllocation`.
- Przydział pracownika musi mieścić się w okresie przydziału miejsca jego firmie. Rezerwacja musi dotyczyć dnia, w którym firma dysponuje miejscem.
- Obowiązuje zasada **najpierw porządek, potem zmiana**: skrócenie przydziału firmie jest odrzucane, jeśli pozostawiłoby poza okresem przydziały pracowników lub rezerwacje. Uporządkowanie danych to osobne operacje; skrócenie nie anuluje ich automatycznie.
- Zarządca może interweniować w przydziały pracowników i rezerwacje, w tym anulować rezerwacje. Jest to uprawnienie do interwencji, a nie podstawa codziennego zarządzania firmą.

## Etap 1. Firma, pracownicy i uprawnienia

Działają już `Company`, powiązanie użytkownika z firmą i operacje tworzenia, odczytu oraz aktualizacji firm. `POST /api/user` dopuszcza `ADMIN` i `COMPANY_ADMIN` przez kontrolę na poziomie metody. Odczyt listy i szczegółów korzysta z `CurrentUserProvider` i danych firmy z bazy. Lista ogranicza zakres przed paginacją, również dla `totalElements`. W szczegółach `COMPANY_ADMIN` dostaje jednakowe `404` dla braku rekordu, pracownika obcej firmy i użytkownika bez firmy. Błędy nadawania ról i aktualizacji są opisane wyżej.

### Przypisanie użytkowników i status firmy

- [ ] Zaplanuj przypisanie istniejących użytkowników do firm i przejście na docelowy podział ról w środowisku z danymi. Migracja V8 dodaje opcjonalne `company_id`. `ADMIN` może już przypisać firmę użytkownikowi bez firmy przez aktualizację użytkownika.
- [ ] Ustal, czy dopuścić przenoszenie pracownika między firmami. Aktualnie przypisanej firmy nie można zmienić ani usunąć przez aktualizację użytkownika. Jeśli transfer wejdzie do zakresu, określ los przydziałów, rezerwacji i dostępu do wcześniejszych danych.
- [ ] Ustal skutki dezaktywacji firmy dla pracowników i przyszłych rezerwacji. `active` wpływa obecnie na ograniczenie unikalności nazwy. Sprawdzenia zakresu odczytu pracowników i nadawania ról nie używają tego pola. [V7](src/main/resources/db/migration/V7__sp_company.sql) · [CompanyService.java](src/main/java/pl/net/karion/SpotRacer/company/service/CompanyService.java)

### Zachowanie JWT po zmianie ról

- [ ] Osobno ustal, od kiedy nadanie lub odebranie roli ma wpływać na już wydane tokeny. `JwtService` zapisuje role w JWT w momencie logowania.
- [ ] Dodaj test z rzeczywistym tokenem z logowania. Użyj go po odebraniu roli i sprawdź zachowanie zgodne z przyjętą regułą. Wzorzec logowania i użycia tokena jest w [LoginControllerTest.java](src/test/java/pl/net/karion/SpotRacer/security/api/controller/LoginControllerTest.java).

## Etap 2. Przydziały miejsc firmom i dostępność

**Cel:** firma i jej pracownicy korzystają z miejsca tylko w okresie przydzielonym przez zarządcę.

### 2.1. Przydział miejsca firmie

Pierwszy scenariusz obejmuje przydzielenie jednego miejsca firmie na okres z obiema granicami włącznie i odrzucenie drugiego przydziału, który nakłada się na ten okres. Powiązanie z przydziałami pracowników, rezerwacjami i kalendarzem jest kolejnym krokiem.

- [ ] Opisz kontrakt `CompanySpotAllocation`: firma, konkretne miejsce oraz zakres dat. Zachowaj obie granice włącznie, zgodnie z obecnym `Assignment`; brak końca oznacza okres otwarty.
- [ ] Zaplanuj przydziały firmowe dla istniejących miejsc tak, aby obejmowały zachowywane przydziały pracowników i rezerwacje. Ustal sposób rozpoznawania niespójnych danych przed migracją.
- [ ] Dodaj tworzenie, odczyt i zmianę przydziałów firmowych przez zarządcę oraz odczyt własnych przydziałów przez firmę.
- [ ] Waliduj poprawność zakresu i brak nakładania się przydziałów tego samego miejsca, również dla tej samej firmy i okresów otwartych. Zapewnij ochronę przy równoczesnych zapisach.
- [ ] Odrzucaj skrócenie okresu, jeśli istnieją zależne przydziały pracowników lub rezerwacje poza nowymi granicami. Zadbaj, aby inne udostępnione operacje, np. usunięcie przydziału, nie pozwalały ominąć tej zasady.
- [ ] Ustal kontrakt informacji o konflikcie, tak aby uprawniona osoba mogła odnaleźć dane wymagające uporządkowania.

### 2.2. Powiązanie z istniejącymi funkcjami

- [ ] Ogranicz tworzenie i zmianę `Assignment` do pracownika własnej firmy, jej miejsca i okresu objętego firmowym przydziałem.
- [ ] W tworzeniu rezerwacji sprawdzaj firmę pracownika, dla którego wykonywana jest rezerwacja, oraz przydział miejsca tej firmie w dniu rezerwacji. Uwzględnij rezerwowanie przez administratora dla pracownika.
- [ ] Dostosuj listy miejsc, odczyty szczegółów, przydziały i rezerwacje do zakresu uprawnień. Firma może korzystać z miejsc z kilku lokalizacji bez uzyskiwania dostępu do pozostałych miejsc tych lokalizacji.
- [ ] Dostosuj `CalendarService`, aby uwzględniał firmowy przydział osobno dla każdego dnia. Ustal sposób prezentacji dni poza przydziałem; nie pokazuj ich jako wolnych dla pracownika tej firmy.
- [ ] Zachowaj spójność kalendarza i `ReservationAvailabilityService`: miejsce bez przydziału firmowego nie jest ogólnodostępne, a zwolnienie pierwszeństwa pracownika udostępnia je tylko w obrębie uprawnionej firmy.
- [ ] Zapewnij spójność przy równoczesnym skracaniu przydziału firmie i tworzeniu rezerwacji lub przydziału pracownika. Samo wcześniejsze sprawdzenie zależności nie wystarcza.

**Punkt startowy:** `AssignmentService`, `AssignmentRepository`, migracja `V6__sp_assignment_range_validation.sql` jako przykład istniejącej ochrony zakresów, `ReservationService`, `ReservationAvailabilityService` i `CalendarService`. Wzorce testów: `AssignmentServiceTest`, `AssignmentControllerTest`, `ReservationControllerTest` i `CalendarServiceTest`.

**Scenariusze testowe:** dzień przed początkiem, obie granice i dzień po końcu; okres otwarty; nakładające się zakresy; kolejne przydziały A i B bez nakładania; dwie firmy w tej samej lokalizacji; rezerwacja cudzym `spotId`; przydział pracownika dłuższy od firmowego; odrzucone skrócenie nie zmienia danych; skrócenie po uporządkowaniu zależności działa; równoczesne operacje nie pozostawiają danych poza firmowym przydziałem.

**Gotowe, gdy:** zakres firmowego przydziału obowiązuje w zapisach i odczytach, a kalendarz odpowiada możliwości rezerwacji. Na tym etapie można nadal korzystać ze wspólnych ustawień polityki rezerwacji.

## Etap 3. Polityka rezerwacji firmy

**Cel:** każda firma ustala zasady udostępniania własnych miejsc pracownikom.

### Zadania

- [ ] Potwierdź zakres pierwszej wersji polityki. Proponowany punkt wyjścia to obecne parametry: `standardWindowDays`, `assignedWindowDays` i `releaseAssignedSpotsAt`.
- [ ] Ustal wartości początkowe dla nowych i istniejących firm oraz zasady ich walidacji, w tym relację między długościami okien.
- [ ] Dodaj zapis, odczyt i aktualizację polityki przez administratora właściwej firmy.
- [ ] Ustal wpływ zmiany polityki na już zapisane rezerwacje oraz moment obowiązywania nowych ustawień przed implementacją aktualizacji.
- [ ] Dostosuj walidację rezerwacji i kalendarz do tej samej polityki firmy pracownika. Zachowaj korzystanie z `Clock` i obecną strefę czasu.
- [ ] Ogranicz okno rezerwacji okresem przydziału miejsca firmie. Dłuższe okno firmowe nie daje dostępu poza tym okresem.

**Punkt startowy:** `ReservationProperties`, `ReservationAvailabilityService`, `CalendarService`, `ReservationPropertiesValidationTest` oraz testy serwisów rezerwacji i kalendarza.

**Scenariusze testowe:** firmy A i B z różnymi oknami i godzinami zwolnienia; granice dat; chwila przed, dokładnie o i po godzinie zwolnienia; odmowa edycji cudzej polityki; koniec przydziału przed końcem okna; spójność kalendarza i walidacji przy rezerwacji przez administratora dla pracownika.

**Gotowe, gdy:** ustawienia jednej firmy nie wpływają na dostępność miejsc drugiej firmy, a zmiana polityki ma ustalone i przetestowane skutki dla istniejących rezerwacji.

## Etap 4. Interwencje zarządcy parkingów

**Cel:** zarządca może uporządkować dane blokujące zmianę przydziału miejsca firmie.

### Zadania

- [ ] Określ szczegółowy zakres odczytu danych potrzebnych zarządcy do interwencji oraz operacje porządkowe na przydziałach pracowników i rezerwacjach.
- [ ] Udostępnij zarządcy zamykanie zakresów przydziałów pracowników i anulowanie rezerwacji blokujących planowaną zmianę przydziału firmie.
- [ ] Zachowaj osobne operacje porządkowe i zmianę przydziału firmie. Przy końcowej zmianie ponownie sprawdzaj zależności i zabezpiecz ich spójność z równoczesnymi zapisami.
- [ ] Sprawdź, że uprawnienia interwencyjne zarządcy nie nadają administratorowi firmy dostępu do innych firm.
- [ ] Ustal, czy interwencja wymaga podania powodu i zapisu wykonawcy, czasu oraz zmienionych danych. Propozycja do potwierdzenia: historia interwencji dostępna administratorowi zainteresowanej firmy.

Punktem wyjścia są istniejące operacje aktualizacji i usuwania w `AssignmentService` oraz anulowania w `ReservationService`. W tym etapie trzeba powiązać je z obsługą konfliktów firmowego przydziału z etapu 2.

**Scenariusze testowe:** firma ma miejsce do grudnia i zależne dane na grudzień; skrócenie do listopada jest odrzucone; zarządca porządkuje przydziały i rezerwacje; ponowiona zmiana działa; nowa zależność powstała przed końcową zmianą nadal ją blokuje; administrator innej firmy nie może przeprowadzić interwencji.

**Gotowe, gdy:** zarządca może przeprowadzić cały scenariusz porządkowania przez API, a zmiana przydziału nadal przestrzega zasady „najpierw porządek, potem zmiana”.

## Weryfikacja i dokumentacja

- [ ] W każdym etapie dopisz testy związane z nowym zachowaniem i dostosuj istniejące fixture'y do firm. Stosuj [wytyczne testów](src/test/AGENTS.md).
- [ ] Zweryfikuj migracje na bazie zawierającej dotychczasowe dane, w odizolowanym środowisku testowym.
- [ ] Przejdź pełny scenariusz: zarządca tworzy firmę i przydziela jej miejsce, administrator firmy dodaje pracownika i nadaje pierwszeństwo, pracownik loguje się i rezerwuje, zarządca porządkuje zależności przed skróceniem okresu.
- [ ] Sprawdź regresje: równoczesną rezerwację tego samego miejsca, pierwszeństwo pracownika, JWT, format błędów, stronicowanie oraz wydajność kalendarza po dodaniu danych firmowych. Wykorzystaj istniejący `CalendarPerformanceTest`.
- [ ] Po wdrożeniu kolejnych etapów aktualizuj `docs/ai/domain.md` i opis kontraktów API tak, aby przedstawiały faktycznie działające zachowanie.
- [ ] Przed testami sprawdź `make status`. Testy uruchamiaj przez `make test` / `make mvn-test`, a pełną weryfikację całości przez `make mvn-verify`. Wymagane są działający kontener `app`, infrastruktura testowa i klucze JWT zgodnie z wytycznymi projektu.

Weryfikacja z 2026-12-31 objęła `make mvn-verify` w kontenerze `app`. Przeszło 239 testów, Maven zbudował JAR, a Flyway zastosował 8 migracji na pustej bazie PostgreSQL z Testcontainers. Test równoczesnej aktualizacji przydziałów przeszedł w tym przebiegu. Zadanie dotyczące deadlocku pozostaje otwarte.

## Pomysły na przyszłość

### Udostępnienie przypisanego miejsca wszystkim na wybrany dzień

- **Pomysł:** użytkownik posiadający przydział może wcześniej zrezygnować z pierwszeństwa na konkretny dzień, udostępniając miejsce wszystkim uprawnionym użytkownikom swojej firmy.
- **Korzyść:** osoba planująca nieobecność pozwala innym wcześniej zarezerwować miejsce i zaplanować dojazd.
- **Koszt złożoności:** wyjątki dla poszczególnych dni trzeba przechowywać i pobierać wraz z przydziałami oraz spójnie uwzględniać w `CalendarService` i `ReservationAvailabilityService`.
- **Do ustalenia:** okno rezerwacji udostępnionego miejsca oraz zasady cofania udostępnienia, szczególnie po dokonaniu rezerwacji przez inną osobę.
- **Status:** odłożone do czasu potwierdzenia potrzeby biznesowej uzasadniającej dodatkową złożoność.
