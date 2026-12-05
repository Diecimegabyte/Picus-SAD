# Contribution guidelines

## Workflow

1. Select an Issue from the current iteration.
2. Create a short-lived branch from `main`.
3. Use a descriptive branch name, such as `feature/request-search`, `bugfix/login-validation`, or `architecture/persistence-baseline`.
4. Commit small, coherent changes and reference the related Issue.
5. Open a Pull Request toward `main`.
6. Obtain the required review and ensure that all automated checks pass.
7. Merge the Pull Request and delete the branch.

Per l'ambiente di sviluppo, la disposizione del codice e i primi passi nel progetto, vedi le guide in italiano in [docs/sviluppo/](docs/sviluppo/README.md).

## Definition of Done

An item is Done when:

- all acceptance criteria have been satisfied;
- the implementation has been reviewed through a Pull Request;
- automated tests have been added or updated where appropriate;
- *(Proposal, S2-12, to be validated by the team)* every fixed bug has a test that failed before the fix, and no test is disabled (`@Disabled`) to make the build pass;
- all tests and build checks pass;
- relevant documentation and architectural decisions have been updated;
- no credentials, personal data or generated build artefacts have been committed;
- the related Issue and Project fields have been updated.

## Commit messages

Use concise imperative messages. When appropriate, reference the Issue, for example:

```text
Add request status validation (#42)
```

## Intellectual property and external materials

Contributors must not add source code, documents, images, datasets or other
materials unless their use is permitted by the applicable license.

External materials must be properly attributed, and their licenses must be
compatible with the intended use of the project.

Pages must not load resources from other domains (CDNs, Google Fonts,
analytics, tile maps, embedded videos). Such resources send visitor data to
third parties and may require a cookie banner. If one is really needed, update
the cookie section of `/privacy` (`templates/shell/privacy.html`) and the
cookie analysis in #170 in the same pull request. `NoExternalResourcesTests`
fails on any `src`, `srcset`, `poster`, `data`, `<link href>` or CSS `url()`
pointing to another domain. Plain navigation links (`<a href>`) to other sites
are allowed, because the browser loads nothing until the visitor clicks them.
