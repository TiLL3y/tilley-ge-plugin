# Till3yGP

A RuneLite plugin designed to store GE transactions in a nice, lite manner. Then the world's your oyster!

## What it does

- Listens to all GE slot activity in real time
- Captures the **offer price at placement** (the price you actually set, which other plugins miss)
- Tracks fill progress, completions, cancellations, and slot state
- Writes all data atomically to `~/.runelite/tilley-ge/offers.json`

## Output

The plugin writes to `%USERPROFILE%\.runelite\tilley-ge\offers.json` with the following structure:

```json
{
  "slots": {
    "0": {
      "itemId": 12934,
      "itemName": "Zulrah's scales",
      "offerPrice": 181,
      "isBuy": true,
      "totalQty": 10000,
      "filledQty": 4200,
      "spent": 760200,
      "state": "BUYING",
      "placedAt": 1711234567890,
      "updatedAt": 1711234599000
    }
  },
  "history": [
    {
      "itemId": 565,
      "itemName": "Blood rune",
      "offerPrice": 316,
      "isBuy": false,
      "totalQty": 5000,
      "filledQty": 5000,
      "spent": 1580000,
      "state": "SOLD",
      "placedAt": 1711234100000,
      "completedAt": 1711234567000
    }
  ],
  "lastUpdated": 1711234599000
}
```

## Use case

Designed to feed local GE tracking dashboards that need accurate offer prices and real-time fill data. Works alongside or as a replacement for Flipper2 and Flipping Utilities as a data source.
