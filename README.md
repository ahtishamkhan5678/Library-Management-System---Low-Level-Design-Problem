# Library Management System

A Java application that helps librarians manage books, patrons and lending. Built for the Airtribe Low-Level Design assignment. All data is kept in memory, as the brief asks.

## Run it

Needs JDK 17+ and Maven.

```bash
mvn clean package              # build and run the tests
java -jar target/library.jar   # demo of every feature
```

## Features

| Area | What it does |
|---|---|
| Books | Add, update, remove; search by title, author or ISBN |
| Patrons | Add, update, preferred genres, borrowing history |
| Lending | Checkout and return, with a loan limit and a due date for each patron type |
| Inventory | Every copy is `AVAILABLE`, `BORROWED` or `ON_HOLD` |
| Branches (optional) | Several branches; transfer copies between them |
| Reservations (optional) | First-come, first-served queue; the patron is notified when the book is ready |
| Recommendations (optional) | From the patron's own taste, or from patrons with a similar history |

## Class diagram

```mermaid
classDiagram
    direction TB

    class Library {
        +addCopy(isbn, branchId) BookCopy
    }
    class Inventory {
        -Map books
        -Map copies
        +addBook(Book)
        +updateBook(isbn, title, author, year, genre) Book
        +removeBook(isbn)
        +search(SearchStrategy, query) List
        +getCopiesByStatus(CopyStatus) List
    }
    class PatronService {
        -Map patrons
        +addPatron(type, name, email) Patron
        +updatePatron(id, name, email) Patron
    }
    class LendingService {
        -Map activeLoans
        +checkout(isbn, patronId, branchId) Loan
        +returnCopy(copyId) Loan
    }
    class ReservationService {
        -Map queues
        +reserve(isbn, patronId) int
        +cancel(isbn, patronId)
        +addCopy(isbn, Branch) BookCopy
    }
    class BranchService {
        -Map branches
        +addBranch(id, name) Branch
        +transfer(copyId, toBranchId)
    }
    class RecommendationService {
        +recommend(patronId, strategy, limit) List
    }

    class Book {
        -String isbn
        -String title
        -String author
        -int publicationYear
    }
    class BookCopy {
        -String id
        +markBorrowed(Patron)
        +markAvailable()
        +holdFor(Patron)
        +moveTo(Branch)
    }
    class Branch {
        -String id
        -String name
    }
    class Loan {
        -LocalDate checkoutDate
        -LocalDate dueDate
        -LocalDate returnDate
    }
    class Patron {
        <<abstract>>
        -String id
        -String name
        -String email
        +getMaxLoans()* int
        +getLoanDays()* int
        +getBorrowingHistory() List
    }
    class StudentPatron
    class FacultyPatron
    class Genre {
        <<enumeration>>
    }
    class CopyStatus {
        <<enumeration>>
        AVAILABLE
        BORROWED
        ON_HOLD
    }

    class PatronFactory {
        +create(type, name, email) Patron
    }
    class SearchStrategy {
        <<interface>>
        +matches(Book, query) boolean
    }
    class SearchByTitle
    class SearchByAuthor
    class SearchByIsbn
    class RecommendationStrategy {
        <<interface>>
        +score(Patron, candidates) Map
    }
    class PreferenceStrategy
    class SimilarPatronsStrategy
    class ReservationObserver {
        <<interface>>
        +onBookReady(Patron, BookCopy)
    }
    class ConsoleNotifier

    Library *-- Inventory
    Library *-- PatronService
    Library *-- LendingService
    Library *-- ReservationService
    Library *-- BranchService
    Library *-- RecommendationService

    LendingService --> ReservationService
    LendingService --> BranchService
    LendingService --> Inventory
    LendingService --> PatronService
    ReservationService --> Inventory
    ReservationService --> PatronService
    BranchService --> Inventory
    RecommendationService --> Inventory
    RecommendationService --> PatronService

    Inventory o-- Book
    Inventory o-- BookCopy
    BranchService o-- Branch
    PatronService o-- Patron
    PatronService --> PatronFactory
    PatronFactory ..> Patron : creates
    BookCopy --> Book
    BookCopy --> Branch
    BookCopy --> CopyStatus
    Book --> Genre
    Patron o-- Loan
    Loan --> BookCopy
    Patron <|-- StudentPatron
    Patron <|-- FacultyPatron

    Inventory ..> SearchStrategy
    SearchStrategy <|.. SearchByTitle
    SearchStrategy <|.. SearchByAuthor
    SearchStrategy <|.. SearchByIsbn
    RecommendationService ..> RecommendationStrategy
    RecommendationStrategy <|.. PreferenceStrategy
    RecommendationStrategy <|.. SimilarPatronsStrategy
    ReservationService o-- ReservationObserver
    ReservationObserver <|.. ConsoleNotifier
```

## Design

### Patterns

- **Strategy**: `SearchStrategy` and `RecommendationStrategy`. A new kind of search or recommendation is a new class; the services do not change.
- **Observer**: `ReservationObserver`. `ReservationService` announces that a book is ready without knowing how the patron is told.
- **Factory**: `PatronFactory` is the only place that knows which class belongs to each patron type.

### OOP

- **Abstraction and inheritance**: `Patron` is abstract; `StudentPatron` and `FacultyPatron` extend it.
- **Polymorphism**: `LendingService` calls `getMaxLoans()` and never checks the patron's type.
- **Encapsulation**: a `BookCopy` changes its own status and refuses invalid changes. Lists are returned as read-only views or copies.

### SOLID

- **Single responsibility**: each service has one job, such as lending or reservations.
- **Open/closed**: new searches, notifiers and recommendations are added as new classes.
- **Liskov substitution**: any `Patron` type works wherever a `Patron` is expected.
- **Interface segregation**: each interface has one method.
- **Dependency inversion**: services receive what they need through their constructors, and depend on interfaces where behaviour can vary. The services themselves are concrete classes, because each has only one implementation.

### Collections

- `Map` finds books, copies, patrons and open loans by ID.
- `Deque` is the reservation queue.
- `Set` holds preferred genres and finds the books two patrons share.
- `List` keeps the borrowing history in order.

### Choices worth knowing

- **`Book` and `BookCopy` are separate.** The library can own several copies of one title, in different branches.
- **A returned book that is reserved goes `ON_HOLD`**, so nobody can take it before the patron who is next in the queue.
- **Recommendations** give 3 points for a preferred genre, 2 for each book read by the same author and 1 for each book read in the same genre. The second strategy suggests what patrons with shared books have read.

### Limits

- There are no late fees, and a book on hold does not expire.
- The application is for one user at a time; it is not thread-safe.

## Logging

SLF4J with Logback. Events are logged as `INFO`, requests refused by a service as `WARN` and a failing notifier as `ERROR`. Invalid details, such as a malformed ISBN, are reported to the caller through the exception. Patron names and emails are not logged. Settings: `src/main/resources/logback.xml`.

## Tests

`LibraryTest` has 21 JUnit 5 tests for the rules above, including refused requests. Run them with `mvn test`.

## Project structure

```
src/main/java/com/airtribe/library/
├── Main.java         demo
├── Library.java      creates and connects the services
├── model/            Book, BookCopy, Branch, Patron, Loan and the enums
├── service/          Inventory, PatronService, LendingService, ReservationService,
│                     BranchService, RecommendationService
├── search/           SearchStrategy and three searches
├── recommendation/   RecommendationStrategy and two strategies
├── notification/     ReservationObserver, ConsoleNotifier
├── factory/          PatronFactory
└── exception/        LibraryException, NotFoundException
```
