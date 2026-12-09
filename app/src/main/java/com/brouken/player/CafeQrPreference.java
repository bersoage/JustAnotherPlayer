package com.brouken.player;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.ImageView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

/** Los QR de «☕ Invitame un cafecito» (Cafecito y PayPal), para la tele que no tiene navegador. */
public class CafeQrPreference extends Preference {
    public CafeQrPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.pref_cafe_qr);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        set((ImageView) holder.findViewById(R.id.cafe_qr_cafecito), "https://cafecito.app/bersoage");
        set((ImageView) holder.findViewById(R.id.cafe_qr_paypal), "https://paypal.me/bersoage");
    }

    private static void set(ImageView v, String url) {
        if (v == null) return;
        // 8 píxeles por módulo y sin suavizar: queda nítido a cualquier tamaño.
        android.graphics.drawable.BitmapDrawable d = new android.graphics.drawable.BitmapDrawable(v.getResources(), Qr.bitmap(url, 8));
        d.setFilterBitmap(false);
        v.setImageDrawable(d);
    }
}
