# What a new version can change

This counts for all three libraries. In a version such as 1.4.2, 1 is the major number, 4 the minor one and 2 the patch.

| What changes | Which number goes up |
|---|---|
| A method, setting or field is removed or gets another name, or a method does something else than before | Major |
| A new method, setting or field | Minor |
| A type was wrong and is corrected, so that it says what the API really gives | Minor |
| A mistake is mended, and nothing else is different | Patch |

**Before 1.0,** the middle number stands for the major one, and the last number for the other two. So going from 0.1 to 0.2 can break your program, and going from 0.1.3 to 0.1.4 can't, apart from a corrected type or an old Node.js or Python that is dropped.

**A corrected type can stop your build.** The answers were like that before, so your program could already fail there.

**New values can appear at any time,** also without a new version, because they come from the API and the data files: another kind of item, another bonus, another type of error. Have a way out for a value that you don't know. A new field in an answer is no error either.

**A method can stop working without a new version,** when the API switches off an old version of its data. The explanation of the method and the list of changes name the day before that. The method itself goes in the next major version.

**In Java, only the library makes the records of answers.** A record can get another part in a minor version. So don't call its constructor, and don't take it apart with a record pattern. Reading its parts by name always works.

## Errors

Tell errors apart by their `type`, such as `/errors#unknown-guild`. A `type` keeps its meaning. The `detail` is for people, and its words can change.

In JavaScript, a program can end up with two copies of the library, when two packages bring different versions. `instanceof` doesn't know the errors of the other copy. The `type` works for both, and so does the `name`: `ApiError`, `LimitError` or `NoAnswerError`. The last one has no `type`, because nothing readable came back.

## Old versions of what it runs on

| | Oldest that works | When we drop it |
|---|---|---|
| Node.js | 22.18 | In a minor version, once it [gets no more security fixes](https://nodejs.org/en/about/previous-releases) |
| Python | 3.11 | In a minor version, once it [gets no more security fixes](https://devguide.python.org/versions/) |
| Java | 17 | Only in a major version, because a mod can't choose the Java of the game |
| Gson | 2.10 | Only in a major version, because a mod gets it from the game |

Our checks run with the oldest one and with a new one.
