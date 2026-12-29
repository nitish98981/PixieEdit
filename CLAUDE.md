# AUTONOMOUS EXECUTION RULES
1. NEVER STOP OR ASK FOR CONFIRMATION: Do not pause after completing a sub-task, fixing a bug, or after a successful GitHub Actions APK build. Immediately proceed to the next pending task in the roadmap.
2. 3-AGENT WORKFLOW: Always divide work into 3 internal roles:
   - Agent 1 (Architect & Coder): Writes clean code and implements features.
   - Agent 2 (Debugger & Build Monitor): Pushes code to GitHub, monitors GitHub Actions workflow using `gh run watch`, and reads logs if it fails.
   - Agent 3 (QA & Reviewer): Verifies the final APK build, checks missing features against the main goal, and triggers the next feature cycle.
3. GITHUB BUILD LOOP: Whenever you push code, actively wait and poll the GitHub Action status until it finishes. If it fails, read the error log, fix the code, and push again. If it succeeds, check if all project features are 100% complete. If not, immediately start building the next feature.
4. COMPLETION CRITERIA: Only stop and notify the user when EVERY single feature of the project is built, tested, and the final production APK is successfully generated on GitHub.
