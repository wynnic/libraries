# Release a library

Each library has its own version and its own list of changes. A tag such as `python-v0.2.0` makes GitHub test and build that library. Nothing is public until a person approves it. No token or signing key is stored at GitHub.

## A normal release

1. In the library's `CHANGELOG.md`, write what changed under `## Unreleased`. Add that heading at the top if it isn't there.
2. Set the version. Before 1.0, a change that breaks callers raises the middle number and anything else the last one.

   ```sh
   scripts/version.sh python 0.2.0
   ```

3. Merge that to `main` with green checks. Then tag it there:

   ```sh
   git switch main && git pull
   git tag -s python-v0.2.0 -m python-v0.2.0
   git push origin python-v0.2.0
   ```

4. GitHub builds the packages and looks into them with `scripts/check_release.py`. It stops at a test, a leftover of the temporary name, a test address, or a version that is missing from the list of changes.
5. Approve it, as below. Look at the tag, the commit and the list of changes first. If you didn't start this release, refuse it.
6. Install it in an empty project and run the README's first example.

If the build fails, nothing went out. Mend it on `main`, delete the tag and set it again.

### TypeScript: approve at npm

```sh
npm login
npm stage list <name>
npm stage download <stage id>   # look inside
npm stage approve <stage id>    # asks for your second factor
npm logout
```

The npm website has the same under "Staged Packages". To refuse, use `npm stage reject <stage id>`.

### Python: approve at GitHub

Open the run under "Actions", choose "Review deployments", and approve `pypi`. PyPI has it a minute later.

### Java: sign and upload

You need `gh`, `gpg` and `zip`, and the key from "Before the first release".

```sh
gh run list --workflow release-java.yml            # the number of the run
gh run download <run> --name maven --dir signed    # what GitHub built
scripts/sign_java.sh signed <key id>               # asks for the key's password
```

Go to [central.sonatype.com](https://central.sonatype.com/publishing/deployments), choose "Publish Component" and upload `signed/bundle.zip`. When it says "Validated", press "Publish". To refuse, press "Drop". Then delete the folder `signed`.

## After a bad release

A version that is out can't be changed, and its number can't be used again. So always release a mended version, with a higher number. Until then, warn people off the bad one:

| Where | Not approved yet | Already public |
|---|---|---|
| npm | `npm stage reject <stage id>` | `npm deprecate <name>@0.2.0 "Broken, use 0.2.1"`. To send new installs back to the old version at once: `npm dist-tag add <name>@0.1.0 latest`. Within 72 hours, `npm unpublish <name>@0.2.0` can work too, but breaks whoever has it already |
| PyPI | Reject it at GitHub | "Yank" the version in the project's release settings, with a reason. Whoever asks for exactly that version still gets it. Don't delete it |
| Maven Central | "Drop" | Nothing can be taken back. Say so in the list of changes and in the README |

Write what was wrong in `CHANGELOG.md`, in the part of the bad version too.

**If somebody else made the release,** or an account, key or computer may be in the wrong hands:

1. Set `NPM_RELEASES` and `PYPI_RELEASES` to `off` in the repository's variables, and refuse all that waits for approval.
2. Remove the trusted publisher at npm (`npm trust list <name>`, then `npm trust revoke --id <id> <name>`) and at PyPI. End all sessions and tokens at npm, PyPI, Maven Central and GitHub.
3. Warn people off the version as above, and write to the registry: [npm](https://www.npmjs.com/support), [PyPI](https://pypi.org/security/), or central-support@sonatype.com.
4. If the signing key is lost or stolen, revoke it, send that to the key server, and make a new one.
5. Say in the README and the list of changes which versions are bad, and what they did.

## Before the first release

Only once, and in this order. A person does all of it.

**1. The name.** Buy the domain, and rename the GitHub organisation if that is planned, because the settings below contain its name. Then give the libraries their name, the domain backwards, and the repository:

```sh
python3 scripts/rename.py townlamp dev.townlamp townlamp/libraries
```

It changes the npm and Python packages, the Java group, package, module and mod ID, the names in `User-Agent`, and the READMEs. It stops if the old name is left somewhere, and removes itself when it is done. Then run all checks from the [README](README.md). Three things it can't change:

- The API counts requests by the libraries' names. Change them in `src/library-requests.ts` in the API's repository, and release the API first.
- The addresses of the API and the data files, in `typescript/src/about.ts`, `python/src/*/_about.py`, `About.java` and `java/README.md`. A release stops while the test addresses are there.
- `LICENSE` names the GitHub organisation, and has a copy in `typescript` and in `python`.

In each README, take out "It is not released yet" and "Later you install it with" when that library comes out. The same goes for "work after the first release" in the one for Java.

**2. GitHub.** Make the repository public. The free plan has none of these protections for a private one.

- Two rulesets. One for `main`: changes only by pull request, with green checks. One for tags `*-v*`: only admins may create, move or delete them.
- An environment named `pypi`, with yourself as required reviewer, only for tags `python-v*`, and without "Allow administrators to bypass". **Make it before step 5.** If a workflow names an environment that isn't there, GitHub makes one that asks nobody.
- What the README lists under "Keep up with the API".
- A passkey or security key as second factor, here and at the registries.

**3. Accounts.** Use an address of the project, not a person's: npm shows it with every package, and a signing key shows it to everyone. Add a second owner everywhere.

**4. npm.** A package must exist before npm trusts a workflow, so the very first version goes out by hand:

1. Release `0.1.0` as above, up to the tag. The job `stage` is skipped, because `NPM_RELEASES` isn't set.
2. Publish the file that GitHub built. npm asks for your second factor.

   ```sh
   gh run download <run> --name npm --dir first
   npm login
   npm publish first/<name>-0.1.0.tgz
   ```

3. Let the workflow stage versions, but not publish them. `--allow-publish` must not be there:

   ```sh
   npm trust github <name> --repo <owner>/<repository> --file release-npm.yml --allow-stage-publish
   npm logout
   ```

4. In the package's settings, choose "Require two-factor authentication and disallow tokens".
5. Set the repository variable `NPM_RELEASES` to `on`, and release `0.1.1` within 2 days. After that the trust ends if it was never used, and has to be made again.

**5. PyPI.** Add a [pending publisher](https://pypi.org/manage/account/publishing/) with the name, the repository, the workflow `release-pypi.yml` and the environment `pypi`. Set the repository variable `PYPI_RELEASES` to `on`, and release soon: the name isn't yours until then.

**6. Maven Central.** Sign in at [central.sonatype.com](https://central.sonatype.com). Add the group as a namespace, put the TXT record that you get at the domain, and press "Verify" only when the record is there. Then make a key that is used for nothing else, and publish it:

```sh
gpg --quick-gen-key "<name> <address of the project>" rsa4096 sign 2y
gpg --keyserver keyserver.ubuntu.com --send-keys <key id>
```

Keep a copy of the key and its password where a second person can find them, but not at GitHub. You need no token of the portal, because you upload by hand. Ask Sonatype before the platform takes money, because they [charge for commercial projects](https://central.sonatype.org/publish/producer-terms/).
