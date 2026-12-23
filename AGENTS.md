# AGENTS.md

Instructions for AI agents and contributors working in this repository.

## General - self improvement

During developments, at every significant commit, if a new good best practise, that can be of general use, emerges, write down in a general way in this file, in order to be used for the next sessions.

## Java Source Code Documentation

Use Javadoc to document every public and protected class, interface, enum, record, constructor, and method. Document package-private code when its purpose or behavior is not obvious from the implementation. Comments must explain the contract and the reason behind non-obvious decisions, not repeat the code.

### General Rules

- Write a complete sentence in the first line of every Javadoc comment and end it with a period.
- Describe what the type or member does, its important constraints, side effects, lifecycle, and failure behavior.
- Use `@param` for every parameter, `@return` for non-`void` results, and `@throws` for exceptions callers may need to handle.
- Use `{@code ...}` for code symbols and short code fragments. Use `{@link ...}` when linking to a related type or member improves navigation.
- Document units, nullability, mutability, ordering, thread-safety, blocking behavior, and resource ownership when applicable.
- Keep documentation current with the implementation. Update it in the same change as the code it describes.
- Do not add `@author`, `@version`, or `@since` tags unless the project explicitly requires them.
- Do not document private implementation details unless they prevent a likely maintenance mistake; prefer clear names and code first.

### Class Template

Use this template for a class, interface, enum, or record. Keep only the sections that apply.

```java
/**
 * Represents or provides [the primary responsibility of this type].
 *
 * <p>[Describe important collaboration, lifecycle, invariants, or usage constraints.]
 *
 * @see RelatedType
 */
public class Example {
    // implementation
}
```

For a class, explain its responsibility and important invariants. For an interface, describe the contract implementations must satisfy. For an enum or record, explain the meaning of its values or components and any validation rules.

### Method Template

Use this template for public and protected methods, including constructors when their behavior is not obvious.

```java
/**
 * [Verb] [what the method does and the result or state change].
 *
 * <p>[Describe side effects, ordering, blocking behavior, or important edge cases.]
 *
 * @param input [meaning, valid range, and nullability]
 * @return [meaning of the result; omit for void methods]
 * @throws IllegalArgumentException if [an argument is invalid]
 * @throws ExampleException if [the operation cannot be completed]
 */
public Result perform(Input input) throws ExampleException {
    // implementation
}
```

Use the following rules when completing the template:

- Start with a verb such as `Creates`, `Returns`, `Loads`, `Validates`, or `Starts`.
- Describe observable behavior rather than the internal algorithm.
- List every exception that is part of the method contract, including relevant unchecked exceptions. Do not list exceptions that cannot reasonably occur for callers.
- State whether a returned collection or object is mutable, whether it may be `null`, and whether it is a copy or a live view when that matters.
- For overrides, write documentation only when adding behavior or clarifying an inherited contract; otherwise use `{@inheritDoc}`.
- For simple getters, setters, constructors, and private methods, a Javadoc comment is optional when the name and signature fully express the behavior.

## Logging

- Prefer Lombok's `@Slf4j` annotation over hand-written logger fields. It generates a
  `private static final Logger log` field, removing boilerplate and keeping logger naming
  consistent across the codebase.
- Access the generated logger as `log`; never declare your own `Logger` field or call
  `LoggerFactory.getLogger(...)` directly.
- Use the appropriate SLF4J level (`trace`, `debug`, `info`, `warn`, `error`) with parameterized
  messages, and never log stack traces with `e.printStackTrace()`.

## Conventional Commits

Format:

```text
<type>(optional-scope): short description
```

Example:

```text
feat(shell): add run start command
```

| Type | Meaning |
|---|---|
| `feat` | Add a new user-visible feature |
| `fix` | Fix a bug or incorrect behavior |
| `docs` | Documentation-only changes |
| `refactor` | Change code structure without changing behavior |
| `test` | Add or modify tests |
| `chore` | Maintenance work that does not affect application behavior |
| `build` | Changes to dependencies, Maven, Gradle, or build configuration |
| `ci` | Changes to continuous integration or deployment workflows |
| `perf` | Improve performance |
| `style` | Formatting or stylistic changes with no behavior change |
| `revert` | Revert a previous commit |

Examples for this project:

```text
feat(shell): add app info command
feat(graph): add plan node
fix(dispatcher): resume from last successful node
docs: describe Spring Shell architecture
test(shell): verify run status command
refactor(agent): extract Codex process runner
build: upgrade Spring Shell
chore: remove generated build artifacts
ci: add Maven test workflow
```

For breaking changes:

```text
feat(graph)!: replace file state format
```

Or include a footer:

```text
feat(graph): change run manifest format

BREAKING CHANGE: existing manifests must be migrated
```

Recommended rules:

- Use the imperative mood: `add`, `fix`, `update`, not `added` or `fixes`.
- Keep the subject short, ideally under 72 characters.
- Do not end the subject with a period.
- Use `docs`, not `doc`, to follow the conventional name.
- Keep one logical change per commit.
- Use a scope when it adds clarity: `shell`, `graph`, `sonar`, `build`, or `docs`.
- Do not use `chore` for feature or bug-fix work.

## Naming for Project and Packages

Reference: [Model Context Protocol (MCP)](https://modelcontextprotocol.io/)

### Repository Name and Maven Artifact

- Repository name: kebab-case (`mcp-server-git`). Git systems and web URLs prefer hyphens, which are considered standard word separators for SEO and URL readability.
- Maven artifactId: kebab-case (`mcp-server-git`). In Maven, the artifact identifier faithfully reflects the project name, and it is universal convention to write it in kebab-case (e.g. `spring-boot-starter-web`).
- Maven groupId: classic Java dot notation (e.g. `com.example.mcp` or `org.ignazioc.mcp`).

### Spring Boot Configuration (application.properties / yml)

- `spring.application.name`: kebab-case (`mcp-server-git`). Spring Boot uses kebab-case internally to map properties and to register with any service discovery services.

### Java Source Code (Package and Classes)

- Package name: lowercase dot notation without hyphens or underscores. Java packages do not support kebab-case (the hyphen `-` is a subtraction operator).
  - Recommended option: `com.example.mcp.server.git` (dots as natural separators).
  - If you must join words: `mcpservergit` is acceptable; `mcp_server_git` is technically valid but discouraged.
- Configuration classes: PascalCase (e.g. `McpServerGitApplication`).

### Summary Table of Naming Conventions

| Component | Recommended Style | Practical Example |
|---|---|---|
| Git Repo Name | kebab-case | mcp-server-git |
| Maven artifactId | kebab-case | mcp-server-git |
| Spring Application Name | kebab-case | mcp-server-git |
| Java Package | dot-notation | com.example.mcp.server.git |
| Java Class | PascalCase | GitMcpServer |

## Formatting

Code style is enforced by [Checkstyle 14.3.0](https://checkstyle.org/) via the `maven-checkstyle-plugin 3.6.0`.
The rule file lives at [`config/checkstyle/checkstyle.xml`](config/checkstyle/checkstyle.xml).

### Running Checkstyle

```bash
# Check only (prints violations to the console)
./mvnw checkstyle:check

# Full build – Checkstyle runs automatically during the verify phase
./mvnw verify
```

The build is currently configured with `<failsOnError>false</failsOnError>` so violations produce
**warnings** rather than build failures. Once the codebase is fully aligned, flip that flag to `true`
in `pom.xml` to enforce compliance in CI.

### Rules in Effect

| Category | Rules |
|---|---|
| **File** | `NewlineAtEndOfFile` (LF), `FileTabCharacter` (no tabs), `LineLength` (max 160) |
| **Imports** | `UnusedImports`, `RedundantImport`, `IllegalImport` (`sun.*`), `ImportOrder` |
| **Naming** | `TypeName`, `ConstantName`, `MethodName`, `LocalVariableName`, `ParameterName`, `PackageName` |
| **Whitespace** | `WhitespaceAround`, `NoWhitespaceAfter`, `GenericWhitespace`, `EmptyLineSeparator`, `OperatorWrap`, `ParenPad` |
| **Indentation** | 4 spaces; 8-space continuation wrap (`Indentation`) |
| **Blocks** | `NeedBraces`, `LeftCurly`, `RightCurly`, `EmptyBlock`, `OneStatementPerLine`, `MultipleVariableDeclarations` |
| **Coding** | `EqualsHashCode`, `SimplifyBooleanExpression`, `SimplifyBooleanReturn`, `StringLiteralEquality`, `NoFinalizer`, `MissingSwitchDefault`, `FallThrough`, `MagicNumber` |
| **Javadoc** | `MissingJavadocType` and `MissingJavadocMethod` (public scope), `JavadocMethod` |
| **Misc** | `UpperEll`, `ArrayTypeStyle`, `ModifierOrder`, `TrailingComment` |

Rules intentionally **excluded** to avoid noise on Spring-annotated code:
`DesignForExtension`, `VisibilityModifier`, `HideUtilityClassConstructor`, `JavadocVariable`,
`ThrowsCount`, `CyclomaticComplexity` — revisit these as the codebase matures.

### Code Style Conventions

- **Indentation**: 4 spaces everywhere; no tab characters.
- **Line length**: max 160 characters. Long `@Tool` description strings may use string concatenation (`+`) to wrap.
- **Import order**: project imports first, then `java.*` / `javax.*` / `jakarta.*`, then third-party (`org.*`, `com.*`). Each group separated by a blank line. No wildcard imports.
- **Constants**: `UPPER_SNAKE_CASE` for `static final` fields (e.g. `SHORT_HASH_LENGTH`, `MAX_DIFF_SIZE`). Avoid magic numbers — extract them as named constants.
- **Braces**: always required for `if`, `for`, `while`, `do` blocks — even single-statement bodies.
- **Switch**: every `switch` statement must include a `default` branch.
- **One statement per line**: no inline one-liners for methods or lambdas.
- **End of file**: every `.java` file must end with exactly one newline (LF).

### IDE Integration

Install the **Checkstyle-IDEA** plugin (IntelliJ) or the **Checkstyle for Java** extension (VS Code)
and point them at `config/checkstyle/checkstyle.xml` for live in-editor feedback.

## Test Coverage (JaCoCo)

JaCoCo is configured in `pom.xml` via `jacoco-maven-plugin` (0.8.15): the `prepare-agent`
goal instruments the test JVM and the `report` goal, bound to the `verify` phase, generates
the coverage report. There is currently no `check` goal and no minimum-coverage rules, so
coverage is **informational only** — it never fails the build.

### When a new release is generated

- Run `./mvnw verify` to build, run the tests, and regenerate the report. Do not rely on a
  stale report left in `target/` from an earlier build.
- Analyze the fresh report at `target/site/jacoco/index.html` (with `jacoco.csv` /
  `jacoco.xml` for machine-readable totals) and summarize the overall and per-package/class
  line and branch coverage, explicitly flagging uncovered or partially covered code —
  especially code added or changed for the release, and missed branches in error handling
  and edge cases.
- Distinguish real gaps from excluded code: `**/config/**`, `**/dto/**`, `**/model/**`, and
  `**/*Application.class` are excluded from measurement, so do not report missing coverage
  for them as a problem.
- Surface any notable gaps or regressions in the release summary and, where appropriate,
  recommend tests to close them. Do not block a release solely on a coverage number, and do
  not present a threshold (for example, 80%) as a requirement until a `check` goal with
  explicit rules is added. Adding such a gate is a deliberate `build` change, not part of a
  routine coverage review.

## TypeScript and Vue 3 Frontend Best Practices (2026 Standards)

When developing or modifying the Vue 3 + TypeScript frontend located in `morse-code-app/`, follow these modern idiomatic guidelines:

### 1. Component Structure & Composition API
- **Script Setup**: Always use `<script setup lang="ts">` for concise, highly performant, type-safe Single File Components (SFCs).
- **Organization**: Order SFC blocks logically: `<template>`, then `<script setup lang="ts">`, followed by scoped or utility `<style>` (or Tailwind classes).
- **Naming Conventions**:
  - Component filenames and folders: PascalCase (e.g., `InspectorSidebar.vue`, `NotificationBanner.vue`).
  - Composables: camelCase prefixed with `use` (e.g., `useWorkflowState.ts`).
  - TypeScript types and interfaces: PascalCase defined in dedicated `types.ts` or co-located interface files.

### 2. Typing & Reactivity
- **Explicit Typing**: Avoid `any`. Explicitly type component props using `defineProps<Props>()`, emits using `defineEmits()`, and reactive state using `ref<Type>()`.
- **Reactivity Best Practices**:
  - Use `ref()` for primitive values and structured objects where reference replacement is expected.
  - Use `computed()` for derived reactive state to avoid redundant calculations.
  - Avoid mutating reactive props directly from child components; always emit events upward.

### 3. Styling & CSS
- **Tailwind CSS v4**: Prefer Tailwind utility classes directly in templates for consistency, scalability, and fast rendering.
- **Scoped Styles**: When custom CSS is necessary, scope styles (`<style scoped>`) or use CSS variables aligned with the design system.

### 4. Error Handling & Quality Checks
- **Type Checking**: Run `npm run build` (which invokes `vue-tsc -b`) to catch type errors across all Vue components before submitting code.
- **API Resilience**: Wrap asynchronous HTTP requests (`fetch` or client wrappers) in `try/catch` blocks with robust fallback UI states and user notifications.
