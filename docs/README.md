# Published files

GitHub Pages serves this folder at `https://mdenis-web.github.io/wave-skein/`.
The [Pages workflow](../.github/workflows/pages.yml) publishes it after a change in `master` and once a day.
It needs **Settings → Pages → Source: GitHub Actions**.

GitHub turns off daily runs after 60 days without activity in the repository. Then enable the workflow again in **Actions**.

## blocked-stations.json

Stations that every installed copy of the app hides: at a rights holder's request, or when the law requires it.
The app reads the file at most once a day. Every build also contains it, for the time before the first download.
Stations with the tags `erotic`, `explicit`, `nsfw`, `porn` or `xxx` are hidden by the app itself and are not listed here.

```json
{
  "stations": [
    { "id": "00000000-0000-0000-0000-000000000000", "hide": "station" },
    { "id": "11111111-1111-1111-1111-111111111111", "hide": "logo" }
  ]
}
```

- `id`: the `stationuuid` from [Radio Browser](https://www.radio-browser.info/).
- `hide`: `station` hides the station everywhere and stops it, `logo` hides only its picture.

Do not add names of people who asked for the change, or the reasons: the file is public.

## catalog/stations.jsonl.gz

The 20,000 most popular working stations of Radio Browser, without the hidden ones.
The workflow makes the file with [build-catalog-copy.py](../scripts/build-catalog-copy.py), and it is not kept in Git.
The app downloads it when no directory server answers, at most once a week.

## legal

The terms of use, the privacy policy and the copyright policy in English and Russian.
The app opens them by the address from `permalink`, so do not change it.
When to update them: see "Legal documents" in [AGENTS.md](../AGENTS.md).
