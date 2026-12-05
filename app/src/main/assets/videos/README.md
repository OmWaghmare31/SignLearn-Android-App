# Lesson videos

Only **Basic Signs** and **Basic sentences** play videos. Numbers and the Alphabet use photos (see `signs/isl/ASSET_MAP.md`).

```
videos/basic/<slug>.mp4     Basic Signs (27 recorded clips bundled)
videos/sentences/<slug>.mp4 Basic sentences (8 recorded clips bundled)
```

The app detects each file automatically. The video plays muted, loops, has a 0.5× speed button, and the card takes the clip's own shape (portrait for signs, wide for sentences). Every Level 3–4 lesson has its own clip (a unit test checks this). If a file were ever missing, a simple drawn symbol is shown instead of an error.

## Basic Signs clips

Each clip is one cell cut from the original 3×3 Basic Signs grid videos (the source videos are not kept in the repository):

- Only the video area was kept. The printed word under each cell was left out so quizzes don't give away the answer.
- Audio was removed.
- Each file was re-encoded as H.264 (main profile, yuv420p, faststart).

| Grid video | Cells (row by row) | Cell size |
|---|---|---|
| `WhatsApp Video 2026-12-05 at 5.54.50 PM.mp4` (720×1280, 4.2 s) | remember, confusion, responsibility / hold, forget, pay_attention / explain, example, postpone | 220×326 |
| `WhatsApp Video 2026-12-05 at 5.54.52 PM.mp4` (478×850, 3.0 s) | happy, sad, angry / worried, stress, shy / jealous, fear, ego | ~126×192 |
| `WhatsApp Video 2026-12-05 at 5.54.55 PM.mp4` (478×850, 2.3 s) | patience, decide, different / possible, impossible, difficult / culture, above, below | 144×214 |

A still frame from each clip is saved as `signs/isl/basic/<slug>.png` and used as its list thumbnail.

## Basic Sentences clips

Each clip is one row cut from the original 1×4 Basic Sentences stacked videos (not kept in the repository). All rows sign at the same time, so every clip keeps the full ~15 s. A 4 px inset drops the panel outline. Audio was removed and each clip was re-encoded as H.264.

| Stacked video | Rows, top → bottom | Clip size |
|---|---|---|
| `WhatsApp Video 2026-12-05 at 6.13.06 PM.mp4` (478×850) | i_like_you_a_lot, sorry_i_fell_asleep, its_very_cold_outside, leave_me_alone | 408×194–202 |
| `WhatsApp Video 2026-12-05 at 6.13.01 PM.mp4` (720×1280) | please_help_yourself, i_hope_so, i_hope_you_understand, i_will_call_you_later | 618×294–304 |

The printed sentence stays visible in lessons. In quizzes, `LessonVideoView` shows only the signer band on the left (`LessonCatalog.quizCropRight`), so the caption never gives the answer away. A signer-only still frame for each clip is saved as `signs/isl/sentences/<slug>.png` and used as its list thumbnail.
