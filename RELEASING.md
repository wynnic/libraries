# Release a library

Each library has its own version and its own list of changes. A tag such as `python-v0.2.0` makes GitHub test and build that library. Nothing is public until a person approves it there. After that, GitHub publishes it by itself. The only secrets at GitHub are Java's signing key and a token for Maven Central. They are in the environment `maven`, which only a release that was approved can read.

## A normal release

1. In the library's `CHANGELOG.md`, write what changed under `## Unreleased`. Add that heading at the top if it isn't there.
2. Set the version. Before 1.0, a change that breaks callers raises the middle number and anything else the last one. [COMPATIBILITY.md](COMPATIBILITY.md) says what breaks them.

   ```sh
   scripts/version.sh python 0.2.0
   ```

3. Merge that to `main` with green checks. Then tag it there:

   ```sh
   git switch main && git pull
   git tag -s python-v0.2.0 -m python-v0.2.0
   git push origin python-v0.2.0
   ```

4. GitHub builds the packages and looks into them with `scripts/check_release.py`. It stops at a test, a test address, or a version that is missing from the list of changes.
5. Approve it: open the run under "Actions", choose "Review deployments", and approve `npm`, `maven` or `pypi`. Look at the tag, the commit and the list of changes first. If you didn't start this release, reject it. npm and PyPI have it a minute later. Maven Central takes up to 20 minutes, and the run waits for it.
6. Install it in an empty project and run the README's first example.

If the job `build` fails, nothing went out. Mend it on `main`, delete the tag and set it again. If `publish` fails, look at the registry before you run it again: the version can be there already. For Java, look at [the deployments](https://central.sonatype.com/publishing/deployments), and press "Drop" on one that failed.

## After a bad release

A version that is out can't be changed, and its number can't be used again. A release that waits for approval can be rejected at GitHub, and then nothing went out. After that, always release a mended version, with a higher number. Until then, warn people off the bad one:

| Where | Already public |
|---|---|
| npm | `npm deprecate wynnic@0.2.0 "Broken, use 0.2.1"`. To send new installs back to the old version at once: `npm dist-tag add wynnic@0.1.0 latest`. Within 72 hours, `npm unpublish wynnic@0.2.0` can work too, but breaks whoever has it already |
| Maven Central | Nothing can be taken back. Say so in the list of changes and in the README |
| PyPI | "Yank" the version in the project's release settings, with a reason. Whoever asks for exactly that version still gets it. Don't delete it |

Write what was wrong in `CHANGELOG.md`, in the part of the bad version too.

**If somebody else made the release,** or an account, key or computer may be in the wrong hands:

1. Set `NPM_RELEASES`, `MAVEN_RELEASES` and `PYPI_RELEASES` to `off` in the repository's variables, reject all that waits for approval, and delete the secrets of the environment `maven`.
2. Remove the trusted publisher at npm (`npm trust list wynnic`, then `npm trust revoke --id <id> wynnic`) and at PyPI. End all sessions and tokens at npm, PyPI, Maven Central and GitHub.
3. Warn people off the version as above, and write to the registry: [npm](https://www.npmjs.com/support), [PyPI](https://pypi.org/security/), or central-support@sonatype.com.
4. If the signing key is lost or stolen, revoke it, send that to the key server, and make a new one.
5. Say in the README and the list of changes which versions are bad, and what they did.

## Before the first release

Only once, and in this order. A person does all of it.

**1. The docs.** Release the API first, because it counts the requests of each library. Its docs show the libraries once its setting `LIBRARIES_SINCE` has a day. Set that when all three are out. Before that, set `VERSION` in its `src/libraries.ts` to the version that came out, or the docs tell people to install one that doesn't exist.

**2. GitHub.** Make the repository public. The free plan has none of these protections for a private one.

- Two rulesets. One for `main`: changes only by pull request, with a green `checks`. Require only that one, because the others are skipped if their library didn't change. One for tags `*-v*`: only admins may create, move or delete them.
- Three environments: `npm` for tags `typescript-v*`, `maven` for `java-v*` and `pypi` for `python-v*`. Each has yourself as required reviewer, allows only its tags, and is without "Allow administrators to bypass". **Make them before steps 4 to 6.** If a workflow names an environment that isn't there, GitHub makes one that asks nobody.
- What the README lists under "Keep up with the API".
- A passkey or security key as second factor, here and at the registries.

**3. Accounts.** Use an address of the project, not a person's: npm shows it with every package, and a signing key shows it to everyone. Add a second owner everywhere.

**4. npm.** A package must exist before npm trusts a workflow, so the very first version goes out by hand:

1. Release `0.1.0` as above, up to the tag. The job `publish` is skipped, because `NPM_RELEASES` isn't set.
2. Publish the file that GitHub built. npm asks for your second factor.

   ```sh
   gh run download <run> --name npm --dir first
   npm login
   npm publish first/wynnic-0.1.0.tgz
   ```

3. Let the workflow publish, but only from the environment `npm`. Without `--env npm` it could publish without your approval:

   ```sh
   npm trust github wynnic --repo wynnic/libraries --file release-npm.yml --env npm --allow-publish
   npm logout
   ```

4. In the package's settings, choose "Require two-factor authentication and disallow tokens".
5. Set the repository variable `NPM_RELEASES` to `on`, and release `0.1.1` within 2 days. After that the trust ends if it was never used, and has to be made again.

**5. Maven Central.** Sign in at [central.sonatype.com](https://central.sonatype.com). Add `com.wynnic` as a namespace, put the TXT record that you get at wynnic.com, and press "Verify" only when the record is there. Then make a key that is used for nothing else, and publish it:

```sh
gpg --quick-gen-key "Wynnic <address of the project>" rsa4096 sign 2y
gpg --keyserver keyserver.ubuntu.com --send-keys <key id>
```

Keep a copy of the key and its password where a second person can find them.

Then make a [user token](https://central.sonatype.com/usertoken), and store all four as secrets of the environment `maven`, never of the repository. Each command asks for its value, or reads it from the one before:

```sh
gpg --armor --export-secret-keys <key id> | gh secret set SIGNING_KEY --env maven
gh secret set SIGNING_KEY_PASSWORD --env maven
gh secret set CENTRAL_USERNAME --env maven
gh secret set CENTRAL_PASSWORD --env maven
```

The key's ID is in `release-java.yml`. Set the repository variable `MAVEN_RELEASES` to `on`. Make a new token before the old one ends, and a new key before this one ends on 2028-12-27.

Ask Sonatype before the platform takes money, because they [charge for commercial projects](https://central.sonatype.org/publish/producer-terms/).

**6. PyPI.** Add a [pending publisher](https://pypi.org/manage/account/publishing/) with the name `wynnic`, the repository, the workflow `release-pypi.yml` and the environment `pypi`. Set the repository variable `PYPI_RELEASES` to `on`, and release soon: the name isn't yours until then.
