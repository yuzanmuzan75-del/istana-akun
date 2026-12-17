package com.muse.istanaakun;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Istana Akun: pengelola multi-akun, sesi WebView terpisah per akun. */
public class MainActivity extends Activity {
    static final int BG = Color.parseColor("#0B1220");
    static final int CARD = Color.parseColor("#16233C");
    static final int CARD2 = Color.parseColor("#1D2E4D");
    static final int TEAL = Color.parseColor("#14B8A6");
    static final int TEXT = Color.parseColor("#F1F5F9");
    static final int MUTED = Color.parseColor("#94A3B8");
    static final int GOLD = Color.parseColor("#FBBF24");

    static final String[][] CATEGORIES = {
        {"AI", "Flow|https://labs.google/fx/tools/flow", "Suno|https://suno.com",
         "ElevenLabs|https://elevenlabs.io", "Claude|https://claude.ai",
         "ChatGPT|https://chatgpt.com", "Gemini|https://gemini.google.com",
         "Dola|https://www.dola.com", "Muse AI|https://muse.ai"},
        {"Media Sosial", "YouTube|https://www.youtube.com", "Instagram|https://www.instagram.com",
         "Threads|https://www.threads.net", "Facebook|https://www.facebook.com"},
        {"Akun", "Gmail|https://mail.google.com", "Outlook|https://outlook.live.com",
         "Proton Mail|https://mail.proton.me", "Shopee|https://shopee.co.id"},
    };

    private SharedPreferences prefs;
    private JSONArray accounts;
    private int tab = 0;
    private String openService = null; // "Nama|url" bila sedang melihat akun layanan
    private String query = "";
    private LinearLayout content;
    private LinearLayout tabBar;
    private TextView statsView;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("istana", MODE_PRIVATE);
        load();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        TextView title = tv("Istana Akun", 26, TEXT, true);
        title.setPadding(dp(18), dp(18), dp(18), dp(2));
        root.addView(title);
        TextView sub = tv("Banyak akun, sesi terpisah, sekali login tetap login.", 13, MUTED, false);
        sub.setPadding(dp(18), 0, dp(18), dp(4));
        root.addView(sub);
        statsView = tv("", 12, TEAL, true);
        statsView.setPadding(dp(18), 0, dp(18), dp(10));
        root.addView(statsView);

        if (!WebActivity.profileSupported()) {
            TextView warn = tv("Catatan: WebView di HP ini belum mendukung profil terpisah. "
                + "Perbarui Android System WebView / Chrome di Play Store agar sesi tiap akun benar-benar terpisah.",
                12, GOLD, false);
            warn.setPadding(dp(18), 0, dp(18), dp(10));
            root.addView(warn);
        }

        EditText search = new EditText(this);
        search.setHint("Cari akun…");
        search.setHintTextColor(MUTED);
        search.setTextColor(TEXT);
        search.setSingleLine(true);
        search.setBackground(round(CARD, 14));
        search.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.setMargins(dp(16), 0, dp(16), dp(10));
        root.addView(search, sp);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            public void onTextChanged(CharSequence s, int a, int c, int d) {
                query = s.toString().trim().toLowerCase();
                render();
            }
            public void afterTextChanged(Editable s) {}
        });

        tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setPadding(dp(16), 0, dp(16), dp(10));
        root.addView(tabBar);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), 0, dp(16), dp(24));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        render();
    }

    @Override protected void onResume() { super.onResume(); if (content != null) render(); }

    @Override public void onBackPressed() {
        if (openService != null) { openService = null; render(); }
        else super.onBackPressed();
    }

    private void load() {
        try { accounts = new JSONArray(prefs.getString("accounts", "[]")); }
        catch (Exception e) { accounts = new JSONArray(); }
    }
    private void save() { prefs.edit().putString("accounts", accounts.toString()).apply(); }

    private List<JSONObject> accountsOf(String serviceName) {
        List<JSONObject> out = new ArrayList<>();
        for (int i = 0; i < accounts.length(); i++) {
            JSONObject a = accounts.optJSONObject(i);
            if (a != null && serviceName.equals(a.optString("service"))) out.add(a);
        }
        out.sort((x, y) -> {
            int f = Boolean.compare(y.optBoolean("fav"), x.optBoolean("fav"));
            if (f != 0) return f;
            return Long.compare(y.optLong("lastOpened"), x.optLong("lastOpened"));
        });
        return out;
    }

    private void render() {
        if (statsView != null) {
            int fav = 0;
            for (int i = 0; i < accounts.length(); i++) {
                JSONObject a = accounts.optJSONObject(i);
                if (a != null && a.optBoolean("fav")) fav++;
            }
            statsView.setText(accounts.length() + " akun tersimpan  ·  " + fav + " favorit  ·  16 layanan");
        }
        tabBar.removeAllViews();
        for (int i = 0; i < CATEGORIES.length; i++) {
            final int idx = i;
            Button btn = new Button(this);
            btn.setText(CATEGORIES[i][0]);
            btn.setAllCaps(false);
            btn.setTextColor(i == tab && openService == null ? Color.WHITE : MUTED);
            btn.setBackground(round(i == tab && openService == null ? TEAL : CARD, 12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(i == 0 ? 0 : dp(6), 0, 0, 0);
            btn.setOnClickListener(v -> { tab = idx; openService = null; render(); });
            tabBar.addView(btn, lp);
        }
        content.removeAllViews();

        if (!query.isEmpty()) { renderSearch(); return; }
        if (openService != null) { renderAccounts(openService); return; }

        String[] cat = CATEGORIES[tab];
        for (int i = 1; i < cat.length; i++) {
            final String svc = cat[i];
            String name = svc.split("\\|")[0];
            int count = accountsOf(name).size();
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(round(CARD, 16));
            row.setPadding(dp(16), dp(14), dp(12), dp(14));
            TextView avatar = tv(name.substring(0, 1), 18, Color.WHITE, true);
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackground(round(TEAL, 24));
            LinearLayout.LayoutParams av = new LinearLayout.LayoutParams(dp(48), dp(48));
            av.setMargins(0, 0, dp(12), 0);
            row.addView(avatar, av);
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.addView(tv(name, 17, TEXT, true));
            texts.addView(tv(count + " akun", 12, MUTED, false));
            row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
            Button add = smallButton("+ Akun");
            add.setOnClickListener(v -> addAccount(svc));
            row.addView(add);
            row.setOnClickListener(v -> { openService = svc; render(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(0, 0, 0, dp(10));
            content.addView(row, lp);
        }
    }

    private void renderSearch() {
        List<JSONObject> hits = new ArrayList<>();
        for (int i = 0; i < accounts.length(); i++) {
            JSONObject a = accounts.optJSONObject(i);
            if (a == null) continue;
            String hay = (a.optString("name") + " " + a.optString("service")).toLowerCase();
            if (hay.contains(query)) hits.add(a);
        }
        content.addView(tv("Hasil pencarian: " + hits.size() + " akun", 15, TEXT, true));
        addGrid(hits, true);
    }

    private void renderAccounts(String svc) {
        String name = svc.split("\\|")[0];
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        Button back = smallButton("‹ Kembali");
        back.setOnClickListener(v -> { openService = null; render(); });
        head.addView(back);
        TextView t = tv("  " + name, 20, TEXT, true);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        Button add = smallButton("+ Tambah");
        add.setOnClickListener(v -> addAccount(svc));
        head.addView(add);
        content.addView(head);

        List<JSONObject> list = accountsOf(name);
        if (list.isEmpty()) {
            TextView empty = tv("Belum ada akun. Tap + Tambah, beri nama, lalu BUKA dan login sekali. "
                + "Sesi akun ini terpisah dari akun lain.", 13, MUTED, false);
            empty.setPadding(0, dp(16), 0, 0);
            content.addView(empty);
        }
        addGrid(list, false);
    }

    private void addGrid(List<JSONObject> list, boolean showService) {
        for (int i = 0; i < list.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(card(list.get(i), showService),
                new LinearLayout.LayoutParams(0, -2, 1));
            if (i + 1 < list.size()) {
                View c = card(list.get(i + 1), showService);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                lp.setMargins(dp(10), 0, 0, 0);
                row.addView(c, lp);
            } else {
                row.addView(new View(this), new LinearLayout.LayoutParams(0, -2, 1));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(0, dp(10), 0, 0);
            content.addView(row, lp);
        }
    }

    private View card(JSONObject a, boolean showService) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(round(CARD, 16));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = tv(a.optString("name"), 16, TEXT, true);
        top.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        TextView star = tv(a.optBoolean("fav") ? "★" : "☆", 20,
            a.optBoolean("fav") ? GOLD : MUTED, false);
        star.setPadding(dp(6), 0, dp(2), 0);
        star.setOnClickListener(v -> {
            try { a.put("fav", !a.optBoolean("fav")); } catch (Exception ignored) {}
            save(); render();
        });
        top.addView(star);
        TextView menu = tv("⋮", 20, MUTED, false);
        menu.setPadding(dp(8), 0, dp(2), 0);
        menu.setOnClickListener(v -> accountMenu(a));
        top.addView(menu);
        card.addView(top);

        if (showService) card.addView(tv(a.optString("service"), 12, MUTED, false));
        long last = a.optLong("lastOpened");
        card.addView(tv(last > 0 ? "Terakhir dibuka " + ago(last) : "Belum pernah dibuka",
            11, last > 0 ? TEAL : MUTED, false));

        Button open = new Button(this);
        open.setText("BUKA");
        open.setTextColor(Color.WHITE);
        open.setTypeface(Typeface.DEFAULT_BOLD);
        open.setBackground(round(TEAL, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(10), 0, 0);
        open.setOnClickListener(v -> {
            try { a.put("lastOpened", System.currentTimeMillis()); } catch (Exception ignored) {}
            save();
            Intent it = new Intent(this, WebActivity.class);
            it.putExtra("id", a.optString("id"));
            it.putExtra("name", a.optString("name"));
            it.putExtra("service", a.optString("service"));
            it.putExtra("url", a.optString("url"));
            startActivity(it);
        });
        card.addView(open, lp);
        card.setAlpha(0f);
        card.setTranslationY(dp(14));
        card.animate().alpha(1f).translationY(0f).setDuration(260).start();
        card.setOnLongClickListener(v -> { accountMenu(a); return true; });
        return card;
    }

    private void addAccount(String svc) {
        String serviceName = svc.split("\\|")[0];
        String url = svc.split("\\|")[1];
        if (accountsOf(serviceName).size() >= 100) {
            Toast.makeText(this, "Sudah 100 akun untuk " + serviceName, Toast.LENGTH_LONG).show();
            return;
        }
        EditText input = new EditText(this);
        input.setHint("Nama akun, mis. Akun 1");
        input.setText("Akun " + (accountsOf(serviceName).size() + 1));
        input.setSelection(input.getText().length());
        new AlertDialog.Builder(this)
            .setTitle("Tambah akun " + serviceName)
            .setView(input)
            .setPositiveButton("Simpan", (d, w) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) name = "Akun " + (accountsOf(serviceName).size() + 1);
                try {
                    JSONObject a = new JSONObject();
                    a.put("id", String.valueOf(System.currentTimeMillis()));
                    a.put("service", serviceName);
                    a.put("url", url);
                    a.put("name", name);
                    a.put("fav", false);
                    accounts.put(a);
                    save();
                    openService = svc;
                    render();
                } catch (Exception e) {
                    Toast.makeText(this, "Gagal menyimpan akun", Toast.LENGTH_LONG).show();
                }
            })
            .setNegativeButton("Batal", null)
            .show();
    }

    private void accountMenu(JSONObject a) {
        new AlertDialog.Builder(this)
            .setTitle(a.optString("name"))
            .setItems(new String[]{"Ganti nama", "Hapus akun"}, (d, which) -> {
                if (which == 0) rename(a); else confirmDelete(a);
            })
            .show();
    }

    private void rename(JSONObject a) {
        EditText input = new EditText(this);
        input.setText(a.optString("name"));
        input.setSelection(input.getText().length());
        new AlertDialog.Builder(this)
            .setTitle("Ganti nama akun")
            .setView(input)
            .setPositiveButton("Simpan", (d, w) -> {
                String name = input.getText().toString().trim();
                if (!name.isEmpty()) {
                    try { a.put("name", name); } catch (Exception ignored) {}
                    save(); render();
                }
            })
            .setNegativeButton("Batal", null)
            .show();
    }

    private void confirmDelete(JSONObject a) {
        new AlertDialog.Builder(this)
            .setTitle("Hapus " + a.optString("name") + "?")
            .setMessage("Kartu akun dan sesi loginnya di HP ini akan dihapus. Akun aslinya di layanan tidak terhapus.")
            .setPositiveButton("Hapus", (d, w) -> {
                JSONArray next = new JSONArray();
                for (int i = 0; i < accounts.length(); i++) {
                    JSONObject x = accounts.optJSONObject(i);
                    if (x != null && !x.optString("id").equals(a.optString("id"))) next.put(x);
                }
                accounts = next;
                save();
                WebActivity.deleteProfile(a.optString("id"));
                render();
            })
            .setNegativeButton("Batal", null)
            .show();
    }

    private String ago(long t) {
        long m = (System.currentTimeMillis() - t) / 60000;
        if (m < 1) return "baru saja";
        if (m < 60) return m + " menit lalu";
        long h = m / 60;
        if (h < 24) return h + " jam lalu";
        return (h / 24) + " hari lalu";
    }
    private TextView tv(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
    private Button smallButton(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(TEXT);
        b.setBackground(round(CARD2, 12));
        return b;
    }
    private GradientDrawable round(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
