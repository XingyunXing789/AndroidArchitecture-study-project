# Pull Request

## What and why

<!-- One or two sentences: what does this PR change, and which problem does it solve? Link the issue with Closes #N. -->

Closes #

## How it was tested

<!-- Which tests cover this change? Mention new test names or why no test was added. -->

## Self-review checklist

Reviewed my own diff before opening this PR:

- [ ] Changes stay inside the modules this feature is allowed to touch (no cross-feature imports)
- [ ] New logic has unit tests; edge cases covered (blank input, missing rows)
- [ ] Error paths return typed `AppError`, no exception text leaks to the UI
- [ ] User-facing copy comes from `strings.xml` (guard rule R7)
- [ ] No secrets, tokens, or local paths committed
- [ ] Commit messages follow Conventional Commits
