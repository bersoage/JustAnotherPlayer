package com.brouken.player;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.StateListDrawable;
import android.preference.PreferenceManager;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.Player;
import androidx.media3.common.TrackSelectionOverride;
import androidx.media3.common.Tracks;

import java.util.ArrayList;
import java.util.List;

/**
 * Subtitle menu (the subtitle button): tracks, "None" and the translation switches, all in one
 * place. Same narrow panel on the right as the sound panel. Built for the remote: focus starts on
 * the track in use and goes back to the subtitle button when it closes.
 */
final class SubtitleMenu {

    /** Height and size of the subtitles, adjusted from the menu with a sample on screen. */
    interface Tuning {
        String positionLabel();

        String sizeLabel();

        void position(int delta);

        void size(int delta);

        /** Show (true) or take away (false) the sample text, if no real line is on screen. */
        void preview(boolean on);
    }

    /** The subtitles were picked by hand in this video: a late language detection must not change them. */
    static boolean userChose;

    private SubtitleMenu() {
    }

    /**
     * @param onTranslateOn called when translation is switched on with no subtitles on screen,
     *                      so the activity can pick a track by itself.
     */
    static void show(final Context context, final Player player, final View anchor,
                     final CustomDefaultTrackNameProvider names, final Runnable onTranslateOn,
                     final Tuning tuning) {
        if (player == null) {
            return;
        }
        final float density = context.getResources().getDisplayMetrics().density;
        final ColorStateList accent = ColorStateList.valueOf(context.getResources().getColor(R.color.green));

        final ScrollView scroll = new ScrollView(context);
        final LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        final int pad = Math.round(14 * density);
        column.setPadding(pad, pad, pad, pad);
        scroll.addView(column);

        final TextView title = new TextView(context);
        title.setText(R.string.subtitle_menu_title);
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setPadding(0, 0, 0, Math.round(6 * density));
        column.addView(title);

        final RadioGroup group = new RadioGroup(context);
        column.addView(group);

        final View divider = new View(context);
        divider.setBackgroundColor(0x40FFFFFF);
        final LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, Math.round(density)));
        dividerParams.setMargins(0, Math.round(8 * density), 0, Math.round(8 * density));
        column.addView(divider, dividerParams);

        final CheckBox translate = checkBox(context, accent, density);
        final CheckBox original = checkBox(context, accent, density);
        column.addView(translate);
        column.addView(original);

        // Height and size: "−  Height: 3  +". Left/right moves between − and + with the remote.
        final View divider2 = new View(context);
        divider2.setBackgroundColor(0x40FFFFFF);
        column.addView(divider2, new LinearLayout.LayoutParams(dividerParams));
        final List<View> tuningViews = new ArrayList<>();
        final TextView positionLabel = new TextView(context);
        final TextView sizeLabel = new TextView(context);
        column.addView(tuningRow(context, density, positionLabel, tuningViews, delta -> {
            tuning.position(delta);
            positionLabel.setText(tuning.positionLabel());
            tuning.preview(true);
        }));
        column.addView(tuningRow(context, density, sizeLabel, tuningViews, delta -> {
            tuning.size(delta);
            sizeLabel.setText(tuning.sizeLabel());
            tuning.preview(true);
        }));
        positionLabel.setText(tuning.positionLabel());
        sizeLabel.setText(tuning.sizeLabel());
        // The sample is up while the focus is on these buttons.
        scroll.getViewTreeObserver().addOnGlobalFocusChangeListener((oldFocus, newFocus) ->
                tuning.preview(newFocus != null && tuningViews.contains(newFocus)));

        final AlertDialog dialog = new AlertDialog.Builder(context).setView(scroll).create();

        // Rebuilt after every change, so names ("→ Español (traducido)") and checks stay right.
        final Runnable[] fill = new Runnable[1];
        final View[] focusTarget = new View[1];
        fill[0] = () -> {
            group.setOnCheckedChangeListener(null);
            group.removeAllViews();
            final List<Runnable> actions = new ArrayList<>();

            final RadioButton none = radio(context, accent, density);
            none.setText(R.string.subtitle_menu_none);
            none.setId(View.generateViewId());
            group.addView(none);
            actions.add(() -> player.setTrackSelectionParameters(player.getTrackSelectionParameters().buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    .setIgnoredTextSelectionFlags(~C.SELECTION_FLAG_FORCED)
                    .build()));
            RadioButton checked = none;
            boolean anySelected = false;

            for (Tracks.Group trackGroup : player.getCurrentTracks().getGroups()) {
                if (trackGroup.getType() != C.TRACK_TYPE_TEXT) {
                    continue;
                }
                for (int i = 0; i < trackGroup.length; i++) {
                    if (!trackGroup.isTrackSupported(i)) {
                        continue;
                    }
                    final Format format = trackGroup.getTrackFormat(i);
                    final RadioButton button = radio(context, accent, density);
                    button.setText(names.getTrackName(format));
                    button.setId(View.generateViewId());
                    group.addView(button);
                    final int index = i;
                    final Tracks.Group g = trackGroup;
                    actions.add(() -> {
                        final List<Integer> indexes = new ArrayList<>();
                        indexes.add(index);
                        player.setTrackSelectionParameters(player.getTrackSelectionParameters().buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                .setOverrideForType(new TrackSelectionOverride(g.getMediaTrackGroup(), indexes))
                                .build());
                    });
                    if (trackGroup.isTrackSelected(i) && !anySelected) {
                        checked = button;
                        anySelected = true;
                    }
                }
            }
            group.check(checked.getId());
            focusTarget[0] = checked;

            group.setOnCheckedChangeListener((radioGroup, id) -> {
                for (int i = 0; i < radioGroup.getChildCount(); i++) {
                    if (radioGroup.getChildAt(i).getId() == id) {
                        userChose = true;
                        actions.get(i).run();
                        break;
                    }
                }
            });

            translate.setOnCheckedChangeListener(null);
            translate.setChecked(SubtitleTranslator.enabled);
            translate.setText(context.getString(R.string.subtitle_menu_translate,
                    SubtitleTranslator.displayName(SubtitleTranslator.target)));
            original.setOnCheckedChangeListener(null);
            original.setChecked(SubtitleTranslator.showOriginal);
            original.setEnabled(SubtitleTranslator.enabled);
            original.setText(R.string.pref_translate_show_original);

            final boolean nothingOnScreen = !anySelected;
            translate.setOnCheckedChangeListener((b, on) -> {
                PreferenceManager.getDefaultSharedPreferences(context).edit()
                        .putBoolean(SubtitleTranslator.PREF_ENABLED, on).apply();
                SubtitleTranslator.load(context);
                SubtitleTranslator.setActive(selected(player));
                SubtitleTranslator.refresh();
                if (on && nothingOnScreen && onTranslateOn != null) {
                    onTranslateOn.run();
                }
                // Let the player apply a new track before the list is redrawn.
                anchor.postDelayed(() -> {
                    if (dialog.isShowing()) {
                        fill[0].run();
                    }
                }, 300);
            });
            original.setOnCheckedChangeListener((b, on) -> {
                PreferenceManager.getDefaultSharedPreferences(context).edit()
                        .putBoolean(SubtitleTranslator.PREF_SHOW_ORIGINAL, on).apply();
                SubtitleTranslator.showOriginal = on;
                SubtitleTranslator.refresh();
            });
        };
        fill[0].run();

        dialog.setOnShowListener(d -> {
            if (focusTarget[0] != null) {
                focusTarget[0].requestFocus();
            }
        });
        // Paused while the menu is open, so nothing is missed while adjusting.
        final boolean wasPlaying = player.isPlaying();
        if (wasPlaying) {
            player.pause();
        }
        dialog.setOnDismissListener(d -> {
            tuning.preview(false);
            if (wasPlaying) {
                player.play();
            }
            // After the bar redraws (the controller may grab the focus first).
            anchor.requestFocus();
            anchor.postDelayed(anchor::requestFocus, 150);
        });
        dialog.show();

        final Window w = dialog.getWindow();
        if (w != null) {
            final DisplayMetrics dm = context.getResources().getDisplayMetrics();
            final int width = Math.min(Math.round(380 * dm.density), Math.round(dm.widthPixels * 0.5f));
            w.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setBackgroundDrawable(new ColorDrawable(0xE6181818));
            w.setLayout(width, WindowManager.LayoutParams.MATCH_PARENT);
        }
    }

    static Format selected(final Player player) {
        for (Tracks.Group group : player.getCurrentTracks().getGroups()) {
            if (group.getType() != C.TRACK_TYPE_TEXT) {
                continue;
            }
            for (int i = 0; i < group.length; i++) {
                if (group.isTrackSelected(i)) {
                    return group.getTrackFormat(i);
                }
            }
        }
        return null;
    }

    private static View tuningRow(final Context context, final float density, final TextView label,
                                  final List<View> tuningViews, final java.util.function.IntConsumer change) {
        final LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        final TextView minus = stepButton(context, density, "\u2212");
        final TextView plus = stepButton(context, density, "+");
        minus.setOnClickListener(v -> change.accept(-1));
        plus.setOnClickListener(v -> change.accept(1));
        label.setTextColor(Color.WHITE);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        label.setGravity(Gravity.CENTER);
        row.addView(minus);
        row.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(plus);
        tuningViews.add(minus);
        tuningViews.add(plus);
        return row;
    }

    private static TextView stepButton(final Context context, final float density, final String text) {
        final TextView button = new TextView(context);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        button.setGravity(Gravity.CENTER);
        final int size = Math.round(44 * density);
        button.setMinWidth(size);
        button.setMinHeight(size);
        button.setFocusable(true);
        button.setClickable(true);
        final StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_focused}, new ColorDrawable(0x55FFFFFF));
        background.addState(new int[]{android.R.attr.state_pressed}, new ColorDrawable(0x55FFFFFF));
        background.addState(new int[]{}, new ColorDrawable(Color.TRANSPARENT));
        button.setBackground(background);
        return button;
    }

    private static RadioButton radio(final Context context, final ColorStateList accent, final float density) {
        final RadioButton button = new RadioButton(context);
        button.setTextColor(Color.WHITE);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        button.setMinHeight(Math.round(44 * density));
        button.setFocusable(true);
        button.setButtonTintList(accent);
        return button;
    }

    private static CheckBox checkBox(final Context context, final ColorStateList accent, final float density) {
        final CheckBox box = new CheckBox(context);
        box.setTextColor(Color.WHITE);
        box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        box.setMinHeight(Math.round(44 * density));
        box.setFocusable(true);
        box.setButtonTintList(accent);
        return box;
    }
}
