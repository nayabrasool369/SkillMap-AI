🚀 SkillMap AI: Intelligent Skill Assessment and Career Guidance Platform

SkillMap AI is an AI-powered, gamified mobile application designed to bridge the gap between students' current academic skills and real-world industry requirements. It features SkillBuddy, an interactive multilingual AI toy mentor that guides, teaches, and motivates learners in their preferred language (English, Telugu, Tanglish, Hindi).

✨ Key Features

• 🤖 Interactive AI Toy Mentor ("SkillBuddy"): An expressive, animated mascot that communicates in the user's preferred native language via text and voice (Text-to-Speech), explaining concepts and offering personalized career mentorship.
• 📄 Smart Resume Skill Extractor: Automatically parses pasted resume text using Gemini AI to identify existing technical/soft skills and proficiency levels.
• 🎯 Adaptive Skill Assessment Engine: Dynamically generates role-specific MCQs and coding scenarios, reacting in real time to user answers and calculating a Verified Skill Score (0–100%).
• 📊 Skill-Gap Radar Chart & Career Matcher: Visually compares verified user skills against industry benchmarks for target roles (Full-Stack Developer, Data Analyst, AI/ML Engineer, Mobile Developer, UI/UX Designer) and recommends top-fit career paths.
• 🎤 AI Mock Interviewer Mode: Simulates real HR and technical interviews with role-specific questions, evaluating responses for accuracy and confidence.
• 🔍 Job Description (JD) Match Analyzer: Compares user skills against any pasted LinkedIn/Naukri job description to highlight match percentage and missing resume keywords.
• 🗺️ Personalized Learning Roadmap & Gamification: Generates a week-by-week study checklist with mini-project ideas, daily streaks, XP points, and a Shareable Verified Skill Certificate.

🛠️ Tech Stack

• Mobile Frontend: Kotlin, Jetpack Compose, Material Design 3
• AI & NLP Engine: Google Gemini API (Multilingual Mentoring, Quiz Generation, Resume & JD Parsing)
• Backend & Database: Firebase Firestore / Authentication
• Speech & Visualization: Android Text-to-Speech (TTS), Custom Compose Canvas Charts & Animated Mascot UI

⚙️ Installation & Setup

1. Clone the Repository:bash
git clone https://github.com/<your-username>/SkillMap-AI.git
cd SkillMap-AI
Use code with caution.
2. Open in Android Studio:
	• Launch Android Studio and select Open an Existing Project.
	• Choose the cloned SkillMap-AI directory and allow Gradle to sync.
3. Configure Gemini API Key:
	• Obtain a free API key from Google AI Studio.
	• Add your key in local.properties:properties
GEMINI_API_KEY=your_api_key_here
Use code with caution.
4. Build & Run:
	• Connect an Android device or start an Android Emulator and click Run (Shift + F10).
	• To generate an installable APK: Build → Build Bundle(s) / APK(s) → Build APK(s).

🎯 Demo Flow (1-Click Testing)

1. Launch the app and tap "Load Demo Profile (1-Click)" on the onboarding screen.
2. Interact with SkillBuddy in Telugu, Tanglish, Hindi, or English using text or voice readout.
3. Complete a 5-question Adaptive Skill Quiz to update verified scores.
4. Explore the Skill-Gap Radar Chart, JD Matcher, Mock Interview, and download the Verified Skill Scorecard.

👨‍💻 Project Team

• Developed by: [Your Friend's Name] – Final Year Project
• Guided by: [Project Guide / Professor Name]
