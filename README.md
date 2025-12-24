# VOTE! 🗳️

A real-time, multiplayer "Who wrote it?" party game. Players answer quirky questions, and then everyone must vote on who they think provided each answer.

## ✨ Features

- **Real-time Gameplay:** Powered by WebSockets (STOMP) for instant interaction.
- **Room Management:** Create private rooms with unique codes.
- **Multilingual Support:** Full support for English and German.
- **Customizable Rules:** 
    - **Blind Mode:** Hide questions in the lobby for a surprise.
    - **Host Only:** Toggle whether only the host can add or remove questions.
- **Responsive Design:** Beautiful, modern UI built with Vue 3 and Tailwind CSS.

## 🚀 Tech Stack

### Backend
- **Framework:** Spring Boot 4.0 (Kotlin)
- **Communication:** Spring WebSocket (STOMP)
- **Build Tool:** Gradle (Kotlin DSL)

### Frontend
- **Framework:** Vue 3 (Composition API)
- **Store:** Pinia
- **Styling:** Tailwind CSS 4.0
- **I18n:** Vue I18n
- **Build Tool:** Vite

## 🛠️ Getting Started

### Prerequisites
- **Java 21** or higher
- **Node.js** (and `pnpm` recommended)

### Running the Application

The project is configured to build the frontend and serve it through Spring Boot automatically.

1.  **Clone the repository**
2.  **Build and Run:**
    ```bash
    ./gradlew bootRun
    ```
    *This will install frontend dependencies, build the Vue app, and start the Spring Boot server.*

3.  **Access the game:**
    Open [http://localhost:8080](http://localhost:8080) in your browser.

### Development Mode

If you want to run the frontend with Hot Module Replacement (HMR):

1.  **Start the Backend:**
    ```bash
    ./gradlew bootRun
    ```
2.  **Start the Frontend:**
    ```bash
    cd frontend
    pnpm install
    pnpm dev
    ```
    The frontend will be available at `http://localhost:5173`.

## 🎮 How to Play

1.  **Create a Room:** One player creates a room and shares the code.
2.  **Add Questions:** Players (or just the host) add funny or provocative questions to the pool.
3.  **Answer:** In each round, everyone secretly answers the same question.
4.  **Discuss & Vote:** One answer will be randomly revealed. The group discusses and votes on who they think wrote it.
5.  **Score:**
    - **Team wins:** If the group correctly identifies the author (+3 points for voters).
    - **Author wins:** If the author remains undetected (+5 points for the author).

## 📄 License
This project is open-source and available under the [MIT License](LICENSE).
