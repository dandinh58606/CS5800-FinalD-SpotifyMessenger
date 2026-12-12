# Spotify Song Sharing App (Part 2 — Distributed Application)

## Overview
This application is a way for users to share songs and recommendations with friends on Spotify more easily. Beyond direct song sharing with notes, users can unsend mistaken shares, browse two-way conversation threads, block unwanted messages, and receive personalized song recommendations based on preferred genres or friend activity—backed by a REST API layer, Spotify catalog integration with local caching/fallback, and Apache Kafka event streaming.

> **Course Note:** This project is Part 2 of the final project for **CS 5800: Advanced Software Engineering** at Cal Poly Pomona, demonstrating distributed system boundaries, object-oriented design patterns, external API and message-broker integration, refactoring, and automated testing. Per the project brief, **AI assistance was permitted and used** to accelerate scaffolding and iteration while focusing on problem modeling, design patterns, and code refactoring.

---

## App Features
- **Song Sharing & Unsend Retraction:** Registered members can send tracks with custom captions to friends or retract their most recent share so it disappears from visible inboxes.
- **Privacy & Blocking Controls:** Per-member block lists prevent blocked users from delivering messages or influencing friend-based recommendations.
- **Two-Way Conversation Threads:** Steps sequentially through non-retracted messages between two friends while skipping retracted posts.
- **Spotify Catalog Lookup & Caching:** Searches and retrieves track metadata via `SpotifyCatalogClient`, backed by a local `SampleSongLibrary` fallback and `CachedMusicCatalog` proxy cache so offline demos and tests run smoothly without live API credentials.
- **Personalized Song Recommendations:** Generates unseen track recommendations using swappable algorithms (`GenreMatchAlgorithm` and `FriendActivityAlgorithm`) and notifies member alert feeds.
- **REST & Kafka Activity Streaming (`songchat.api`):** Exposes service actions via `SongChatRestController` and streams `SongActivityEvent` messages through `KafkaSongEventProducer` and `KafkaSongEventConsumer` with a reachability-first fallback when no broker is running on `localhost:9092`.

---

## Set Up & Usage

### Prerequisites
- **Java Development Kit (JDK):** Java 17 or higher (tested on JDK 26)
- **Apache Maven:** 3.8+ (or IntelliJ IDEA with built-in Maven support)
- **Apache Kafka (Optional):** Running on `localhost:9092` for live broker streaming (not required—the producer automatically detects broker reachability and falls back to local event delivery when offline)

### 1. Clone the Repository
Clone the repository onto your local machine and move into the Maven project folder:

    git clone https://github.com/dandinh58606/CS5800-FinalD-SpotifyMessenger.git
    cd CS5800-FinalD-SpotifyMessenger/SpotifySongShare

### 2. Compile & Run the Application (`Main`)
**Using Maven (Command Line):**

    mvn compile exec:java -Dexec.mainClass="songchat.app.Main"

**Using IntelliJ IDEA:**
1. Open the `SpotifySongShare` directory as a Maven project.
2. Navigate to `src/main/java/songchat/app` and open `Main.java`.
3. Click the green **Run** button next to `public static void main(String[] args)` to run the everyday group-chat and recommendation walkthrough in the console.

### 3. Run the Unit Tests
**Using Maven (Command Line):**

    mvn test

**Using IntelliJ IDEA:**
1. Right-click `src/test/java` in the Project tool window.
2. Click **Run 'All Tests'** to execute all feature-based JUnit 5 test suites.

---

## Design Patterns Used (7 Patterns)
1. **Proxy / Caching (`CachedMusicCatalog` over `SpotifyCatalogClient`):** Caches track lookups and search results in memory while delegating cache misses to the underlying catalog client.
2. **Mediator (`SongChatHub` implementing `ChatRoomRouter`):** Decouples `MusicMember` instances by routing song deliveries, retractions, block checks, and observer notifications through a central hub.
3. **Observer (`ActivityObserver` & `MemberAlertFeed`):** Pushes formatted share, retraction, block, and recommendation notifications to subscribed user alert feeds.
4. **Strategy (`SongDiscoveryEngine` with `GenreMatchAlgorithm` & `FriendActivityAlgorithm`):** Switches recommendation ranking algorithms dynamically at runtime.
5. **Iterator (`ConversationCursor`):** Traverses two-way conversation history between two members while automatically skipping retracted posts.
6. **Memento / Snapshot Retraction (`SharedSongPost` & `UserSongInbox`):** Preserves share state and undo history so users can retract their latest sent post cleanly.
7. **Facade / Service Assembly (`SongChatRestController` & `SongChatServiceAssembler`):** Encapsulates subsystem wiring and exposes clean service endpoints over catalog, messaging, recommendations, and Kafka events.

---

## Project Structure

    SpotifySongShare/
    ├── pom.xml
    ├── src/
    │   ├── main/java/songchat/
    │   │   ├── catalog/          # SpotifyCatalogClient, SampleSongLibrary, CachedMusicCatalog, SongTrack
    │   │   ├── messaging/        # SongChatHub, MemberDirectory, MusicMember, UserSongInbox, ConversationCursor
    │   │   ├── notifications/    # ActivityObserver, MemberAlertFeed, AlertFormatter
    │   │   ├── recommendations/  # SongDiscoveryEngine, GenreMatchAlgorithm, FriendActivityAlgorithm, CandidateSongRanker
    │   │   ├── api/              # SongChatRestController, SongActivityEvent, SongEventSerializer, Kafka producer/consumer
    │   │   └── app/              # SongChatServiceAssembler, Main
    │   └── test/java/            # Feature-based JUnit 5 tests (Catalog, Messaging, Threads, Recommendations, API/Events)
    └── UML Diagrams/             # Distributed architecture, class, sequence, and activity diagrams
