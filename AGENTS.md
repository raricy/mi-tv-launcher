# AGENTS.md

## Project overview

Apple TV like launcher for Android TV (API 28), without Gradle and external dependencies.

## Stack

Stack: Java 21, Android SDK 28

## Code style guidelines

Naming Conventions

- Classes & Interfaces. Use UpperCamelCase (PascalCase) and choose nouns (e.g., CustomerAccount, PaymentProcessor).
- Methods. Use lowerCamelCase and choose verbs or verb phrases (e.g., calculateTotal(), getUserById()).
- Variables & Parameters. Use lowerCamelCase with meaningful, descriptive names (e.g., itemCount, isActive).
- Constants. Use UPPER_SNAKE_CASE for static final immutable fields (e.g., MAX_CONNECTIONS, DEFAULT_TIMEOUT).


Formatting & Whitespace

- Indentation. Use spaces instead of tabs. Standard Oracle/OpenJDK conventions use 4 spaces per indent level, while Google’s style uses 2 spaces.
- Braces (K&R / Egyptian Style). Place the opening curly brace { at the end of the declaration line, and the closing brace } on its own line. Always use braces for if, else, for, and while blocks, even for single-line statements.
- Line Length. Wrap lines at 80 to 100 characters to ensure readability across different editors and side-by-side diffs.
- Spacing. Place single spaces around binary operators (a + b), after commas, and after control-flow keywords (if (condition)), while avoiding spaces inside parentheses.


File Structure & Practices

- Source File Order. Organize files top-to-bottom as: license/copyright header, package statement, import statements (grouped cleanly without wildcards like import java.util.*), and one top-level class matching the filename.
- Declarations. Declare one variable per line, and prefer Java-style array syntax (String[] args) over C-style (String args[]).
- Annotations & Modifiers. Always include @Override when overriding a method, and use an uppercase L for long literals (100L instead of 100l) to avoid confusion with the number 1.
- Documentation. Use Javadoc comments (/** ... */) for public classes and methods, and standard // or /* ... */ comments sparingly to explain why complex logic exists rather than what the code does.

## PR instructions

- Title format: [\<Component\>] \<Title\>
- Keep diffs small and focused
- Tests are required for new features
- All CI checks must pass

## Boundaries

### Allowed without prompting

- Read files, list directories
- Single file linting, type checking, formatting

### Require approval first

- Package installations
- Git operations (`git push`, `git commit`)
- File deletion
- Running full build or E2E test suites

### Never Do

- Never hardcode API keys, secrets, or local environment variables.
