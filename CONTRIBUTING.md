# Contributing to Bytw Client

This document describes what we expect from pull requests. Maintainer review time is the limiting resource, so PRs that
do not meet these requirements may be closed without detailed review.

## Before you start

- **Bugs:** check existing issues first. A PR for a bug should link its issue or include reproduction steps.
- **New features / large changes:** open an issue first. Unsolicited large PRs may be declined
  regardless of quality.
- **Small fixes** (typos, obvious bugs) can go straight to a PR.

### Scope

Bytw is a utility client for Minecraft 1.21.4 on Fabric: automation, combat, movement, player and render modules, plus
the core API addons build on.

**In scope**

- New modules, settings, and quality-of-life work.
- Fixes to existing modules for the current Minecraft version.
- Core API pieces that modules and addons need (placing, interacting, rotating, inventory, packets).
- Rendering, HUD, and GUI work.

**Out of scope**

- Churn that touches every file without a behavior reason.
- Anything that breaks the build on the targeted Minecraft version.

**Addons** Standalone features belong in an addon. If an addon needs a hook or API that does not exist, a PR exposing
it in core is welcome.

**Unsure?** Open an issue before writing code.
## Building

```
git clone https://github.com/ninokiru/Bytw-Client-Minecraft
cd Bytw-Client-Minecraft
./gradlew build
```

## Code standards

- The source header must be present on all Java source files.
- Never commit IDE or system files. Add them to `.gitignore` locally instead.
- Match the surrounding code. Favor readability over compactness.
- Keep PRs focused: one logical change per PR, no unrelated formatting or refactors.
- Do not add dependencies without prior discussion.

## Pull request requirements

Every PR must:

1. Fill in the PR template. Required sections cannot be removed; sub-blocks that don't apply to your change type (e.g.
   the bug-fix block on a feature PR) may be deleted.
2. Build locally with `./gradlew build`.
3. Be tested in-game by the author, with the results described in the PR (see below).
4. Target the `main` branch.

### Title

PRs are squash-merged, so the title becomes the commit message on `main`. Please use a
short [Conventional Commits](https://www.conventionalcommits.org)-style prefix, e.g. `feat: add X to Y`,
`fix: crash when Z`. Types:

- `feat`: new feature or module
- `fix`: bug fix
- `refactor`: code change with no behavior change
- `docs`: documentation only
- `build`: Gradle, dependencies, CI
- `chore`: other maintenance (cleanup, version bumps)

This is a recommendation, not a requirement; maintainers may retitle on merge.

### Testing

"It compiles" is not testing. State:

- **Bug fix:** how to reproduce, behavior before, behavior after.
- **Feature:** how to exercise it and which edge cases you tried.
- **Refactor:** how you confirmed behavior is unchanged.

Include the Minecraft version and whether you tested in singleplayer or on a server. Screenshots, video, or logs are
welcome. If something cannot be tested, say so explicitly.

## AI / LLM policy

AI tools are allowed. Undisclosed or unaccountable use is not.

### Disclosure

Every PR must declare its AI usage in the template:

| Level                      | Meaning                                                                                                                                          |
|----------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------|
| None                       | Written without AI tools.                                                                                                                        |
| Assisted                   | Author wrote the change; AI provided limited help (explanations, review, boilerplate, small snippets) that the author rewrote or fully verified. |
| Substantially AI-generated | A model produced most of the code.                                                                                                               |

Name the tool/model and what it was used for. Trivial editor autocomplete and spell-checking need no disclosure.

### Requirements for all AI-involved PRs

- **You are the author.** You are accountable for every line. "The model wrote it" is not a justification for a design
  or a bug.
- **You must understand the change.** If you cannot explain why a line exists during review, the PR will be closed.
- **You must test it yourself.** A model's claim that something works is not evidence. Run it in-game.
- **No autonomous submissions.** PRs must not be opened or driven by agents or bot accounts.
- **Review replies are yours.** Do not paste model output as responses to review comments, and do not use a model to
  "address" feedback you have not understood.
- **Licensing.** Only submit code you authored or are permitted to submit; do not paste code from an incompatible source.

### Enforcement

A PR may be closed without further review if:

- AI use was not disclosed or was misrepresented (maintainers may ask).
- The author cannot explain or justify the change.
- The change is untested, or the described testing does not match the behavior.
- The author does not respond to review for **14 days**. Closed PRs can be reopened once the author is available.

Repeated violations may result in contributors being blocked from the repository.

## Review process

- Respond to review comments in a timely manner. Push fixes as new commits; maintainers may squash on merge.
- Maintainers may request changes, reject a PR, or rewrite parts of it. A merged PR does not guarantee future
  maintenance by the maintainers, so be available for follow-up bug reports about your change.

## Licensing

Only submit code you authored or are permitted to submit. Do not submit code copied from projects with incompatible licenses.

## Questions

Open an issue at https://github.com/ninokiru/Bytw-Client-Minecraft/issues.
