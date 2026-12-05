package io.github.enesozkayaa.kuranwidget;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Random;

/**
 * Ayet / hadis seçimi ve ayarlar.
 * Metinler assets/veri içinde (QuranEnc: Ali Özek ve ark. meali, HadeethEnc: Türkçe hadisler); hiçbir metin değiştirilmez.
 */
public final class Icerik {
    static final String[] SURELER = { "", "Fâtiha", "Bakara", "Âl-i İmrân", "Nisâ", "Mâide", "En'âm", "A'râf", "Enfâl", "Tevbe", "Yûnus",
        "Hûd", "Yûsuf", "Ra'd", "İbrâhîm", "Hicr", "Nahl", "İsrâ", "Kehf", "Meryem", "Tâhâ", "Enbiyâ", "Hac", "Mü'minûn", "Nûr", "Furkân",
        "Şuarâ", "Neml", "Kasas", "Ankebût", "Rûm", "Lokmân", "Secde", "Ahzâb", "Sebe'", "Fâtır", "Yâsîn", "Sâffât", "Sâd", "Zümer",
        "Mü'min", "Fussilet", "Şûrâ", "Zuhruf", "Duhân", "Câsiye", "Ahkâf", "Muhammed", "Fetih", "Hucurât", "Kâf", "Zâriyât", "Tûr",
        "Necm", "Kamer", "Rahmân", "Vâkıa", "Hadîd", "Mücâdele", "Haşr", "Mümtehine", "Saf", "Cuma", "Münâfikûn", "Teğâbün", "Talâk",
        "Tahrîm", "Mülk", "Kalem", "Hâkka", "Meâric", "Nûh", "Cin", "Müzzemmil", "Müddessir", "Kıyâme", "İnsân", "Mürselât", "Nebe'",
        "Nâziât", "Abese", "Tekvîr", "İnfitâr", "Mutaffifîn", "İnşikâk", "Bürûc", "Târık", "A'lâ", "Gâşiye", "Fecr", "Beled", "Şems",
        "Leyl", "Duhâ", "İnşirâh", "Tîn", "Alak", "Kadr", "Beyyine", "Zilzâl", "Âdiyât", "Kâria", "Tekâsür", "Asr", "Hümeze", "Fîl",
        "Kureyş", "Mâûn", "Kevser", "Kâfirûn", "Nasr", "Tebbet", "İhlâs", "Felak", "Nâs" };

    private static JSONArray kuran, secme, hadis;
    private static final Random rast = new Random();

    static SharedPreferences ayar(Context c) { return c.getSharedPreferences("ayar", Context.MODE_PRIVATE); }

    static String oku(Context c, String ad) throws Exception {
        try (InputStream g = c.getAssets().open(ad)) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] tampon = new byte[65536];
            int n;
            while ((n = g.read(tampon)) > 0) b.write(tampon, 0, n);
            return new String(b.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static synchronized void yukle(Context c) throws Exception {
        if (kuran == null) kuran = new JSONArray(oku(c, "veri/kuran.json"));
        if (secme == null) secme = new JSONArray(oku(c, "veri/secme.json"));
        if (hadis == null) hadis = new JSONArray(oku(c, "veri/hadis.json"));
    }

    /** Ayet dizisindeki yeri (sure s, ayet a). Sure başlangıçlarını bir kez hesaplar. */
    private static int[] sureBasi;
    private static int yer(int s, int a) throws Exception {
        if (sureBasi == null) {
            sureBasi = new int[116];
            int onceki = 0;
            for (int i = 0; i < kuran.length(); i++) {
                int ss = kuran.getJSONArray(i).getInt(0);
                if (ss != onceki) { sureBasi[ss] = i; onceki = ss; }
            }
        }
        return sureBasi[s] + a - 1;
    }

    private static final String ARAP_RAKAM = "٠١٢٣٤٥٦٧٨٩";
    private static String arapSayi(int n) {
        StringBuilder b = new StringBuilder();
        for (char ch : String.valueOf(n).toCharArray()) b.append(ARAP_RAKAM.charAt(ch - '0'));
        return b.toString();
    }

    /** s:b-e ayetlerini tek parça yap */
    static JSONObject ayet(Context c, int s, int b, int e) throws Exception {
        yukle(c);
        StringBuilder ar = new StringBuilder(), tr = new StringBuilder();
        for (int a = b; a <= e; a++) {
            JSONArray x = kuran.getJSONArray(yer(s, a));
            if (ar.length() > 0) ar.append(' ');
            ar.append(x.getString(2)).append(" ﴿").append(arapSayi(a)).append("﴾");
            if (tr.length() > 0) tr.append(' ');
            if (e > b) tr.append('(').append(a).append(") ");
            tr.append(x.getString(3));
        }
        JSONObject o = new JSONObject();
        o.put("tip", "ayet").put("s", s).put("b", b).put("e", e);
        o.put("ar", ar.toString()).put("tr", tr.toString());
        o.put("ref", SURELER[s] + " Sûresi, " + (e > b ? b + "-" + e + ". âyetler" : b + ". âyet"));
        o.put("kisa", SURELER[s] + " " + s + ":" + (e > b ? b + "-" + e : String.valueOf(b)));
        return o;
    }

    static JSONObject hadisAl(Context c, int i) throws Exception {
        yukle(c);
        JSONObject h = hadis.getJSONObject(i);
        JSONObject o = new JSONObject();
        o.put("tip", "hadis").put("id", h.getInt("id"));
        o.put("ar", h.optString("ar")).put("tr", h.getString("m"));
        o.put("ref", (h.optString("k") + " " + h.optString("d")).trim());
        o.put("kisa", "Hadis-i Şerif");
        o.put("link", h.optString("l"));
        return o;
    }

    /** Ayarlara göre yeni bir ayet ya da hadis seç ve kaydet. Son gösterilenler tekrar etmesin diye kısa bir geçmiş tutulur. */
    static synchronized JSONObject yeni(Context c) {
        try {
            yukle(c);
            SharedPreferences a = ayar(c);
            String tur = a.getString("tur", "ayet");
            boolean hadisMi = "hadis".equals(tur) || ("karisik".equals(tur) && rast.nextBoolean());
            String gecmis = a.getString("gecmis", "");
            JSONObject o = null;
            for (int deneme = 0; deneme < 12; deneme++) {
                if (hadisMi) o = hadisAl(c, rast.nextInt(hadis.length()));
                else if ("tum".equals(a.getString("kaynak", "secme"))) {
                    JSONArray x = kuran.getJSONArray(rast.nextInt(kuran.length()));
                    o = ayet(c, x.getInt(0), x.getInt(1), x.getInt(1));
                } else {
                    JSONArray x = secme.getJSONArray(rast.nextInt(secme.length()));
                    o = ayet(c, x.getInt(0), x.getInt(1), x.getInt(2));
                }
                if (!gecmis.contains("|" + anahtar(o) + "|")) break;
            }
            // geçmiş: son 40 içerik
            String yeniGecmis = "|" + anahtar(o) + gecmis;
            String[] p = yeniGecmis.split("\\|");
            if (p.length > 42) yeniGecmis = yeniGecmis.substring(0, yeniGecmis.indexOf("|" + p[41] + "|") + 1);
            if (!yeniGecmis.endsWith("|")) yeniGecmis += "|";
            a.edit().putString("simdiki", o.toString()).putString("gecmis", yeniGecmis).putLong("degisti", System.currentTimeMillis()).apply();
            return o;
        } catch (Exception e) {
            return null;
        }
    }

    private static String anahtar(JSONObject o) {
        return "hadis".equals(o.optString("tip")) ? "h" + o.optInt("id") : o.optInt("s") + ":" + o.optInt("b");
    }

    /** Şu an gösterilen içerik (yoksa yenisini seçer) */
    static JSONObject simdiki(Context c) {
        String s = ayar(c).getString("simdiki", null);
        if (s != null) { try { return new JSONObject(s); } catch (Exception e) { /* bozuk */ } }
        return yeni(c);
    }
}
