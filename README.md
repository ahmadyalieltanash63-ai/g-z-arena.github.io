<div align="center">

<img src="Logo.png" alt="GZ Arena logo" width="170" />

# GZ ARENA

### العب. نافس. ارفع مستواك. 🏆

**An Arabic-first gaming hub built for quick challenges, friendly competition, and community play.**

<br />

<a href="https://g-z-arena.github.io/">
  <img src="https://img.shields.io/badge/PLAY%20NOW-Open%20GZ%20Arena-7C3AED?style=for-the-badge&logo=googlechrome&logoColor=white" alt="Play GZ Arena" />
</a>
<a href="https://github.com/g-z-arena/g-z-arena.github.io">
  <img src="https://img.shields.io/badge/SOURCE-GitHub-111827?style=for-the-badge&logo=github&logoColor=white" alt="GitHub source" />
</a>

<br /><br />

<img src="https://img.shields.io/badge/ARABIC-FIRST-06B6D4?style=flat-square&logo=googletranslate&logoColor=white" alt="Arabic first" />
<img src="https://img.shields.io/badge/RTL-Right--to--Left-8B5CF6?style=flat-square" alt="RTL" />
<img src="https://img.shields.io/badge/RESPONSIVE-Mobile%20%2B%20Desktop-10B981?style=flat-square&logo= responsive&logoColor=white" alt="Responsive" />
<img src="https://img.shields.io/badge/STATUS-Live-F59E0B?style=flat-square&logo=githubpages&logoColor=white" alt="Live" />

</div>

---

## ⚡ Welcome to the Arena

**GZ Arena** is a browser-based gaming space where players can jump into mini-games, challenge their skills, earn XP, unlock achievements, and compete through leaderboards and community events.

The experience is designed Arabic-first, with a right-to-left interface, a dark neon-inspired look, and layouts that adapt to phones and desktops.

<div align="center">

### 🎮 [ENTER THE ARENA](https://g-z-arena.github.io/)

*One place. Different challenges. Your next high score.*

</div>

## 🕹️ Game Zone

| Game / Mode | What to expect |
|:--|:--|
| 🐍 **Snake** | Classic arcade gameplay with keyboard and touch controls. |
| ⚡ **Reaction Test** | Challenge your reaction speed across rounds. |
| ⌨️ **Typing Challenge** | Test typing speed and accuracy. |
| 🧠 **Quiz** | Answer game-related questions and collect points. |
| 🎯 **Guess the Game** | Solve emoji clues and identify games. |
| 🕵️ **Spy** | A social party game built around hidden roles and deduction. |
| 💣 **Bomb Squad** | A group challenge where teamwork and quick decisions matter. |

## 🏆 More Than Just Mini-Games

- **Player accounts** — sign up and log in with Firebase Authentication.
- **Player identity** — choose a display name and avatar.
- **XP & levels** — earn experience and progress as you play.
- **Achievements** — unlock badges as you reach milestones.
- **Personal stats** — keep track of performance and results.
- **Leaderboards** — compare scores, wins, and progression.
- **Community events** — join events, challenges, and tournaments.
- **Admin dashboard** — manage supported questions, puzzles, events, and player tools.

## ✨ Built for the Experience

<div align="center">

<img src="https://img.shields.io/badge/DARK%20MODE-070A1C-6366F1?style=for-the-badge" alt="Dark theme" />
<img src="https://img.shields.io/badge/NEON%20ACCENTS-Blue%20%2F%20Purple%20%2F%20Gold-A855F7?style=for-the-badge" alt="Neon accents" />
<img src="https://img.shields.io/badge/TOUCH%20READY-Mobile%20Controls-0D9488?style=for-the-badge" alt="Touch ready" />

</div>

- Arabic-first interface with **RTL** layout.
- Responsive navigation and game layouts.
- Touch-friendly controls for supported games.
- Lightweight static frontend with no frontend build pipeline required by the current structure.

## 🧩 Technology Stack

<div align="center">

<img src="https://img.shields.io/badge/HTML5-E34F26?style=for-the-badge&logo=html5&logoColor=white" alt="HTML5" />
<img src="https://img.shields.io/badge/CSS3-1572B6?style=for-the-badge&logo=css3&logoColor=white" alt="CSS3" />
<img src="https://img.shields.io/badge/JavaScript-F7DF1E?style=for-the-badge&logo=javascript&logoColor=111827" alt="JavaScript" />
<img src="https://img.shields.io/badge/Firebase-FFCA28?style=for-the-badge&logo=firebase&logoColor=111827" alt="Firebase" />
<img src="https://img.shields.io/badge/Firestore-FF6F00?style=for-the-badge&logo=firebase&logoColor=white" alt="Cloud Firestore" />
<img src="https://img.shields.io/badge/GitHub%20Pages-181717?style=for-the-badge&logo=githubpages&logoColor=white" alt="GitHub Pages" />

</div>

| Technology | Purpose |
|:--|:--|
| HTML5 | App structure and screens |
| CSS3 | Layout, responsive design, and visual effects |
| Vanilla JavaScript (ES Modules) | Game logic and application interactions |
| Firebase Authentication | Account registration and sign-in |
| Cloud Firestore | Player data, scores, questions, puzzles, and events |
| Google Fonts | Cairo and Changa typography |
| GitHub Pages | Static site hosting |

> The current app is implemented in a self-contained `index.html` file and loads Firebase Web SDK modules from Google's hosted CDN.

## 🚀 Run It Locally

### 1. Clone the repository

```bash
git clone https://github.com/g-z-arena/g-z-arena.github.io.git
cd g-z-arena.github.io
```

### 2. Configure Firebase

The Firebase web configuration and administrator email are defined near the beginning of the JavaScript module in `index.html`.

1. Create a project in the [Firebase Console](https://console.firebase.google.com/).
2. Register a Web App.
3. Enable **Authentication → Email/Password**.
4. Create a **Cloud Firestore** database.
5. Add your Firebase web-app configuration to the `firebaseConfig` object in `index.html`.
6. Set the intended administrator email in `ADMIN_EMAIL`.
7. Add your local and production domains to Firebase Authentication's authorized domains.

### 3. Start a local server

The app uses JavaScript ES modules, so run it through a local HTTP server instead of opening the HTML file directly.

```bash
python -m http.server 8000
```

Open **http://localhost:8000** in your browser.

### 4. Deploy with GitHub Pages

1. Open **Settings → Pages** in the repository.
2. Select **Deploy from a branch**.
3. Choose the `main` branch and `/ (root)` folder.
4. Save and wait for the deployment to finish.

Your site will be available at **https://g-z-arena.github.io/**.

## 🗂️ Project Layout

```text
g-z-arena.github.io/
├── index.html       # App markup, styles, and JavaScript modules
├── Logo.png         # GZ Arena brand logo
└── assets/
    └── avatars/     # Avatar image assets, including exclusive avatars
```

The current frontend is intentionally lightweight and primarily self-contained in `index.html`.

## 🔐 Security Matters

- Firebase client configuration is designed to be present in browser code; it is **not** a replacement for database security.
- Configure Firestore Security Rules to validate reads and writes and protect player data.
- Enforce administrator-only operations in Firestore Security Rules or trusted server-side logic.
- A client-side `ADMIN_EMAIL` check is useful for interface behavior, but it is **not** a secure authorization boundary.
- Never commit Firebase service-account keys, private credentials, or server-side secrets to this public repository.

## 🧭 Project Notes

GZ Arena is a static web frontend backed by Firebase services. There is no Node.js package installation or build command in the current project structure.

Potential next steps include automated tests for game flows, clearer deployment configuration, accessibility refinements, and further separation of the application into maintainable modules.

## 🤝 Contributing

Ideas, bug reports, and improvements are welcome.

1. Fork the repository.
2. Create a feature branch.
3. Make and test your changes locally.
4. Open a pull request with a clear summary.

## 📄 License

No license file was identified in the repository during this review. Until a license is added, do not assume the project is available for reuse, modification, or redistribution under an open-source license.

---

<div align="center">

<img src="Logo.png" alt="GZ Arena" width="76" />

### Ready for your next challenge?

**[PLAY GZ ARENA](https://g-z-arena.github.io/)**

<sub>Made for players, powered by friendly competition. 💜</sub>

</div>
