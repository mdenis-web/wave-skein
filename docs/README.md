# Published files

GitHub Pages serves this folder at `https://mdenis-web.github.io/wave-skein/`.

## blocked-stations.json

Stations that every installed copy of the app hides, usually at a rights holder's request.
The app reads the file at most once a day.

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

Do not add names of people who asked for the change: the file is public.

## legal

The terms of use, the privacy policy and the copyright policy in English and Russian.
The app opens them by the address from `permalink`, so do not change it.
When to update them: see "Legal documents" in [AGENTS.md](../AGENTS.md).
