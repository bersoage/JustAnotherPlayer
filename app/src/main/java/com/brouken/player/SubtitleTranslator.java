package com.brouken.player;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.LruCache;

import androidx.annotation.Nullable;
import androidx.media3.common.Format;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.text.Cue;
import androidx.media3.common.text.CueGroup;
import androidx.media3.exoplayer.text.TextOutput;
import androidx.media3.extractor.text.CuesWithTiming;
import androidx.media3.extractor.text.DefaultSubtitleParserFactory;
import androidx.media3.extractor.text.SubtitleParser;

import com.google.android.gms.tasks.Task;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.languageid.LanguageIdentification;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Automatic subtitle translation, on the device, with ML Kit (no key, no internet once the
 * language packs are in). Any subtitle track whose language is not the chosen one is shown
 * translated. The language packs download by themselves, quietly, the first time they are needed.
 * <p>
 * Lines are translated twice over: ahead of time when the subtitles are read from the file
 * ({@link #wrapParserFactory}), and on screen ({@link #wrapOutput}), which uses the cache and only
 * waits a moment for a line that isn't ready (then shows the original).
 */
final class SubtitleTranslator {

    static final String PREF_ENABLED = "translateSubtitles";
    static final String PREF_TARGET = "translateTarget";
    static final String PREF_SHOW_ORIGINAL = "translateShowOriginal";
    static final String TARGET_DEVICE = "device";

    /** How long a line may wait for its translation before the original is shown. */
    private static final long WAIT_MS = 700;

    static volatile boolean enabled = true;
    static volatile boolean showOriginal = false;
    /** ML Kit language code of the language subtitles are shown in, e.g. "es". */
    static volatile String target = TranslateLanguage.SPANISH;
    /** Source language of the subtitle track on screen when it is being translated, else null. */
    static volatile String activeSource = null;
    /** The subtitle track on screen, to redo the choice once its language is detected. */
    private static volatile Format activeFormat = null;

    // Tracks with no language in the file: guessed from their first lines (ML Kit Language ID).
    private static final int DETECT_CHARS = 120;
    private static final int DETECT_MAX_CUES = 6;
    private static final Map<String, String> detected = new ConcurrentHashMap<>();
    private static final Map<String, StringBuilder> sample = new ConcurrentHashMap<>();
    private static final Set<String> detecting = ConcurrentHashMap.newKeySet();
    /** The device can't run the translator (x86 emulators: its native part isn't in the APK). */
    private static volatile boolean unavailable = false;

    private static final Handler main = new Handler(Looper.getMainLooper());
    /** Re-sends the line on screen through the newest player's output (main thread). */
    private static volatile Runnable refresher;
    /** Called (main thread) when a track's language was just detected, to pick subtitles again. */
    static volatile Runnable onDetected;
    private static final LruCache<String, String> cache = new LruCache<>(5000);
    private static final Set<String> pending = new HashSet<>();
    private static final Map<String, Translator> translators = new HashMap<>();
    private static final Map<String, Task<Void>> ready = new HashMap<>();
    private static final Map<String, Long> lastAttempt = new HashMap<>();

    private SubtitleTranslator() {
    }

    static void load(final Context context) {
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        enabled = prefs.getBoolean(PREF_ENABLED, true) && !unavailable;
        showOriginal = prefs.getBoolean(PREF_SHOW_ORIGINAL, false);
        target = resolveTarget(prefs.getString(PREF_TARGET, TARGET_DEVICE));
        if (!enabled) {
            activeSource = null;
        }
    }

    /** Shows the line on screen again with the current settings (after a switch is flipped). */
    static void refresh() {
        final Runnable r = refresher;
        if (r != null) {
            r.run();
        }
    }

    static String resolveTarget(final String value) {
        String code = value;
        if (code == null || TARGET_DEVICE.equals(code)) {
            code = Locale.getDefault().getLanguage();
        }
        final String language = TranslateLanguage.fromLanguageTag(code);
        return language != null ? language : TranslateLanguage.SPANISH;
    }

    /** Called when Just opens: brings the pack of the chosen language in, quietly. */
    static void prepare(final Context context) {
        load(context);
        if (!enabled) {
            return;
        }
        // English is built in, and English subtitles are the usual case: the target pack is enough.
        if (!TranslateLanguage.ENGLISH.equals(target)) {
            ensureReadySafe(TranslateLanguage.ENGLISH, target);
        }
    }

    /** ML Kit language of a track, from the language written in the file; null if unknown or unsupported. */
    @Nullable
    static String languageOf(@Nullable final Format format) {
        if (format == null) {
            return null;
        }
        final String written = writtenLanguage(format);
        return written != null ? written : detected.get(trackKey(format));
    }

    /** True if the language of this track was guessed, not written in the file. */
    static boolean isDetected(@Nullable final Format format) {
        return format != null && writtenLanguage(format) == null && detected.containsKey(trackKey(format));
    }

    /** Same track before and after Media3 turns it into cues (ids may get a "period:" prefix). */
    private static String trackKey(final Format format) {
        String id = format.id == null ? "" : format.id;
        final int colon = id.lastIndexOf(':');
        if (colon >= 0) {
            id = id.substring(colon + 1);
        }
        return VideoMemory.currentUri + "|" + id + "|" + format.label;
    }

    @Nullable
    private static String writtenLanguage(final Format format) {
        if (format.language == null) {
            return null;
        }
        String tag = format.language;
        final int dash = tag.indexOf('-');
        if (dash > 0) {
            tag = tag.substring(0, dash);
        }
        tag = tag.toLowerCase(Locale.ROOT);
        if (tag.length() == 3) {
            // ISO 639-2 that Media3 couldn't shorten (e.g. "spa" stays when there is no match).
            try {
                for (String iso : Locale.getISOLanguages()) {
                    if (new Locale(iso).getISO3Language().equals(tag)) {
                        tag = iso;
                        break;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        if ("und".equals(tag) || "mul".equals(tag) || "zxx".equals(tag)) {
            return null;
        }
        return TranslateLanguage.fromLanguageTag(tag);
    }

    static boolean isTarget(@Nullable final Format format) {
        return target.equals(languageOf(format));
    }

    /** True if this subtitle track would be shown translated. */
    static boolean translates(@Nullable final Format format) {
        if (!enabled || format == null) {
            return false;
        }
        final String language = languageOf(format);
        return language != null && !language.equals(target) && !isBitmap(format);
    }

    /** Subtitles drawn as pictures (Blu-ray PGS, DVD VobSub, DVB): no text to translate. */
    static boolean isBitmap(final Format format) {
        return isBitmapMime(format.sampleMimeType) || isBitmapMime(format.codecs);
    }

    private static boolean isBitmapMime(@Nullable final String mime) {
        return MimeTypes.APPLICATION_PGS.equals(mime) || MimeTypes.APPLICATION_VOBSUB.equals(mime)
                || MimeTypes.APPLICATION_DVBSUBS.equals(mime);
    }

    /** The subtitle track on screen changed (null: none). */
    static void setActive(@Nullable final Format format) {
        activeFormat = format;
        activeSource = translates(format) ? languageOf(format) : null;
        if (activeSource != null) {
            ensureReadySafe(activeSource, target);
        }
    }

    static String displayName(final String language) {
        final Locale locale = new Locale(language);
        String name = locale.getDisplayLanguage(Locale.getDefault());
        if (name.isEmpty()) {
            return language;
        }
        return name.substring(0, 1).toUpperCase(Locale.getDefault()) + name.substring(1);
    }

    // ---- Translation ----

    private static String key(final String source, final String text) {
        return source + '>' + target + '|' + text;
    }

    private static synchronized Translator translator(final String source, final String dest) {
        final String pair = source + '>' + dest;
        Translator translator = translators.get(pair);
        if (translator == null) {
            translator = Translation.getClient(new TranslatorOptions.Builder()
                    .setSourceLanguage(source)
                    .setTargetLanguage(dest)
                    .build());
            translators.put(pair, translator);
        }
        return translator;
    }

    /** Like {@link #ensureReady(String, String)}, but turns translation off if the device can't do it. */
    private static void ensureReadySafe(final String source, final String dest) {
        try {
            ensureReady(source, dest);
        } catch (Throwable e) {
            markUnavailable(e);
        }
    }

    private static void markUnavailable(final Throwable e) {
        e.printStackTrace();
        unavailable = true;
        enabled = false;
        activeSource = null;
    }

    /** Downloads what the pair needs (once; a failed attempt is retried next time). */
    private static synchronized Task<Void> ensureReady(final String source, final String dest) {
        final String pair = source + '>' + dest;
        Task<Void> task = ready.get(pair);
        final long now = android.os.SystemClock.elapsedRealtime();
        // A failed download (no internet) is tried again, but not more than once a minute.
        if (task == null || (task.isComplete() && !task.isSuccessful() && now - lastAttempt.getOrDefault(pair, 0L) > 60_000)) {
            task = translator(source, dest).downloadModelIfNeeded(new DownloadConditions.Builder().build());
            ready.put(pair, task);
            lastAttempt.put(pair, now);
        }
        return task;
    }

    /** Asks for a translation; {@code done} runs on the main thread once it's in the cache. */
    private static void request(final String source, final String text, @Nullable final Runnable done) {
        final String key = key(source, text);
        final String dest = target;
        synchronized (pending) {
            if (!pending.add(key)) {
                return;
            }
        }
        final Translator translator;
        final Task<Void> readyTask;
        try {
            translator = translator(source, dest);
            readyTask = ensureReady(source, dest);
        } catch (Throwable e) {
            synchronized (pending) {
                pending.remove(key);
            }
            markUnavailable(e);
            return;
        }
        readyTask
                .onSuccessTask(v -> translator.translate(text))
                .addOnCompleteListener(task -> {
                    synchronized (pending) {
                        pending.remove(key);
                    }
                    if (task.isSuccessful() && task.getResult() != null) {
                        cache.put(key, task.getResult());
                        if (done != null) {
                            done.run();
                        }
                    }
                });
    }

    /**
     * Pieces of a line that are translated one by one: each speaker of a dialogue ("- Hi.\n- Hello.")
     * on its own; otherwise the lines together, since a sentence is often broken in two.
     */
    static List<String> pieces(final String text) {
        final String[] lines = text.split("\n");
        final List<String> out = new ArrayList<>();
        boolean dialogue = lines.length > 1;
        for (String line : lines) {
            final String trimmed = line.trim();
            if (!(trimmed.startsWith("-") || trimmed.startsWith("–") || trimmed.startsWith("—"))) {
                dialogue = false;
            }
        }
        if (dialogue) {
            for (String line : lines) {
                if (!line.trim().isEmpty()) {
                    out.add(line.trim());
                }
            }
        } else {
            final StringBuilder joined = new StringBuilder();
            for (String line : lines) {
                final String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (joined.length() > 0) {
                    joined.append(' ');
                }
                joined.append(trimmed);
            }
            if (joined.length() > 0) {
                out.add(joined.toString());
            }
        }
        return out;
    }

    /** The translated text of a line, or null if some piece isn't translated yet (it's then asked for). */
    @Nullable
    private static String translated(final String source, final String text, @Nullable final Runnable done) {
        final StringBuilder out = new StringBuilder();
        boolean missing = false;
        for (String piece : pieces(text)) {
            final String translation = cache.get(key(source, piece));
            if (translation == null) {
                missing = true;
                request(source, piece, done);
            } else {
                if (out.length() > 0) {
                    out.append('\n');
                }
                out.append(translation);
            }
        }
        return missing ? null : out.toString();
    }

    // ---- Ahead of time: while the subtitles are read from the file ----

    static SubtitleParser.Factory wrapParserFactory() {
        final SubtitleParser.Factory real = new DefaultSubtitleParserFactory();
        return new SubtitleParser.Factory() {
            @Override
            public boolean supportsFormat(Format format) {
                return real.supportsFormat(format);
            }

            @Override
            public int getCueReplacementBehavior(Format format) {
                return real.getCueReplacementBehavior(format);
            }

            @Override
            public SubtitleParser create(Format format) {
                final SubtitleParser parser = real.create(format);
                final boolean unlabeled = writtenLanguage(format) == null && !isBitmap(format);
                return new SubtitleParser() {
                    @Override
                    public void parse(byte[] data, int offset, int length, OutputOptions outputOptions,
                                      Consumer<CuesWithTiming> output) {
                        parser.parse(data, offset, length, outputOptions, cues -> {
                            if (unlabeled) {
                                collect(format, cues);
                            }
                            prefetch(languageOf(format), cues);
                            output.accept(cues);
                        });
                    }

                    @Override
                    public void reset() {
                        parser.reset();
                    }

                    @Override
                    public int getCueReplacementBehavior() {
                        return parser.getCueReplacementBehavior();
                    }
                };
            }
        };
    }

    /** Gathers the first lines of a track with no language and guesses it once there's enough. */
    private static void collect(final Format format, final CuesWithTiming cues) {
        final String key = trackKey(format);
        if (detected.containsKey(key) || detecting.contains(key)) {
            return;
        }
        final StringBuilder text = sample.computeIfAbsent(key, k -> new StringBuilder());
        synchronized (text) {
            for (Cue cue : cues.cues) {
                if (cue.text != null) {
                    text.append(cue.text.toString().replace('\n', ' ')).append(' ');
                }
            }
            text.append('\u0000'); // one mark per cue, to stop after a few if they're short
            int marks = 0;
            for (int i = 0; i < text.length(); i++) {
                if (text.charAt(i) == '\u0000') marks++;
            }
            if (text.length() - marks < DETECT_CHARS && marks < DETECT_MAX_CUES) {
                return;
            }
            if (!detecting.add(key)) {
                return;
            }
        }
        final String lines = sample.remove(key).toString().replace("\u0000", "").trim();
        if (lines.isEmpty()) {
            return;
        }
        LanguageIdentification.getClient().identifyLanguage(lines)
                .addOnFailureListener(e -> Utils.log("langid fail " + e))
                .addOnSuccessListener(tag -> {
                    final String language = "und".equals(tag) ? null : TranslateLanguage.fromLanguageTag(tag);
                    if (language == null) {
                        return; // stays unknown; detecting keeps it from trying again
                    }
                    detected.put(key, language);
                    final Runnable picker = onDetected;
                    if (picker != null) {
                        picker.run();
                    }
                    final Format on = activeFormat;
                    if (on != null && key.equals(trackKey(on))) {
                        setActive(on);
                        refresh();
                    }
                });
    }

    private static void prefetch(@Nullable final String language, final CuesWithTiming cues) {
        // Only the track on screen: a file with twenty subtitle tracks shouldn't translate them all.
        if (language == null || !language.equals(activeSource)) {
            return;
        }
        for (Cue cue : cues.cues) {
            if (cue.text != null) {
                for (String piece : pieces(cue.text.toString())) {
                    if (cache.get(key(language, piece)) == null) {
                        request(language, piece, null);
                    }
                }
            }
        }
    }

    // ---- On screen ----

    static TextOutput wrapOutput(final TextOutput real) {
        final class Output implements TextOutput {
            private CueGroup last;
            private Runnable fallback;

            /** The line on screen, sent again (after a switch is flipped). */
            void resend() {
                if (last != null) {
                    onCues(last);
                }
            }

            @Override
            public void onCues(List<Cue> cues) {
                real.onCues(cues);
            }

            @Override
            public void onCues(CueGroup group) {
                last = group;
                if (fallback != null) {
                    main.removeCallbacks(fallback);
                    fallback = null;
                }
                final String source = activeSource;
                if (source == null || group.cues.isEmpty()) {
                    real.onCues(group);
                    return;
                }
                final CueGroup out = build(source, group, () -> {
                    // A piece came in: show the line if it's still on screen and now complete.
                    if (last == group && activeSource != null) {
                        final CueGroup now = build(activeSource, group, null);
                        if (now != null) {
                            if (fallback != null) {
                                main.removeCallbacks(fallback);
                                fallback = null;
                            }
                            real.onCues(now);
                        }
                    }
                });
                if (out != null) {
                    real.onCues(out);
                    return;
                }
                // Not ready: nothing for a moment, then the original if it still isn't.
                real.onCues(new CueGroup(new ArrayList<>(), group.presentationTimeUs));
                fallback = () -> {
                    fallback = null;
                    if (last == group) {
                        real.onCues(group);
                    }
                };
                main.postDelayed(fallback, WAIT_MS);
            }
        }
        final Output output = new Output();
        refresher = output::resend;
        return output;
    }

    /** The group with its lines translated, or null if some line isn't ready. */
    @Nullable
    private static CueGroup build(final String source, final CueGroup group, @Nullable final Runnable done) {
        final List<Cue> out = new ArrayList<>(group.cues.size());
        boolean missing = false;
        for (Cue cue : group.cues) {
            if (cue.text == null || cue.text.toString().trim().isEmpty()) {
                out.add(cue);
                continue;
            }
            final String original = cue.text.toString();
            final String translation = translated(source, original, done);
            if (translation == null) {
                missing = true;
                continue;
            }
            out.add(cue.buildUpon().setText(compose(translation, original)).build());
        }
        return missing ? null : new CueGroup(out, group.presentationTimeUs);
    }

    private static CharSequence compose(final String translation, final String original) {
        if (!showOriginal) {
            return translation;
        }
        final SpannableStringBuilder text = new SpannableStringBuilder(translation);
        text.append('\n');
        final int start = text.length();
        text.append(original.trim());
        text.setSpan(new RelativeSizeSpan(0.65f), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new ForegroundColorSpan(Color.rgb(190, 190, 190)), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text;
    }
}
