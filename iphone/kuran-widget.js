// Kur'an Widget — iPhone (Scriptable)
// Kurulum: enesozkayaa.github.io/kuran-widget/iphone.html
// Meal: Türkçe Meal - Dr. Ali Özek ve arkadaşları (QuranEnc.com), hadisler: HadeethEnc.com (Türkçe).
// Metinler kaynaktaki gibi, hiç değiştirilmeden gösterilir. Ücretsiz, reklamsız.

// ===== AYARLAR-BAŞ (kurulum sayfası burayı senin seçimine göre yazar) =====
const AYAR = {
  tur: "ayet",        // "ayet" | "hadis" | "karisik"
  kaynak: "secme",    // "secme" (seçme ayetler) | "tum" (tüm Kur'an'dan)
  siklik: 60,         // dakika (15, 30, 60, 180, 360, 720) ya da "gun" (her gece 00:00)
  arapca: true,       // Arapçasını da göster
  tema: "koyu",       // "koyu" | "acik"
};
// ===== AYARLAR-SON =====

const ADRES = "https://enesozkayaa.github.io/kuran-widget/android/assets/veri/";
const SURELER = ["", "Fâtiha", "Bakara", "Âl-i İmrân", "Nisâ", "Mâide", "En'âm", "A'râf", "Enfâl", "Tevbe", "Yûnus",
  "Hûd", "Yûsuf", "Ra'd", "İbrâhîm", "Hicr", "Nahl", "İsrâ", "Kehf", "Meryem", "Tâhâ", "Enbiyâ", "Hac", "Mü'minûn", "Nûr", "Furkân",
  "Şuarâ", "Neml", "Kasas", "Ankebût", "Rûm", "Lokmân", "Secde", "Ahzâb", "Sebe'", "Fâtır", "Yâsîn", "Sâffât", "Sâd", "Zümer",
  "Mü'min", "Fussilet", "Şûrâ", "Zuhruf", "Duhân", "Câsiye", "Ahkâf", "Muhammed", "Fetih", "Hucurât", "Kâf", "Zâriyât", "Tûr",
  "Necm", "Kamer", "Rahmân", "Vâkıa", "Hadîd", "Mücâdele", "Haşr", "Mümtehine", "Saf", "Cuma", "Münâfikûn", "Teğâbün", "Talâk",
  "Tahrîm", "Mülk", "Kalem", "Hâkka", "Meâric", "Nûh", "Cin", "Müzzemmil", "Müddessir", "Kıyâme", "İnsân", "Mürselât", "Nebe'",
  "Nâziât", "Abese", "Tekvîr", "İnfitâr", "Mutaffifîn", "İnşikâk", "Bürûc", "Târık", "A'lâ", "Gâşiye", "Fecr", "Beled", "Şems",
  "Leyl", "Duhâ", "İnşirâh", "Tîn", "Alak", "Kadr", "Beyyine", "Zilzâl", "Âdiyât", "Kâria", "Tekâsür", "Asr", "Hümeze", "Fîl",
  "Kureyş", "Mâûn", "Kevser", "Kâfirûn", "Nasr", "Tebbet", "İhlâs", "Felak", "Nâs"];

// Widget ayarındaki "Parameter" kutusuna yazılanlar bu kutuya özel ayarı değiştirir.
// Örnek: "hadis", "karisik", "gun", "30", "arapcasiz", "acik"
function parametreUygula(p) {
  for (const k of String(p || "").toLowerCase().split(/[\s,;]+/).filter(Boolean)) {
    if (["ayet", "hadis", "karisik"].includes(k)) AYAR.tur = k;
    else if (k === "tum" || k === "secme") AYAR.kaynak = k;
    else if (k === "gun") AYAR.siklik = "gun";
    else if (/^\d+$/.test(k)) AYAR.siklik = Math.max(15, +k);
    else if (k === "arapcasiz") AYAR.arapca = false;
    else if (k === "arapcali") AYAR.arapca = true;
    else if (k === "acik" || k === "koyu") AYAR.tema = k;
  }
}

// ---- Veri: ilk açılışta indirilir, telefonda saklanır, ayda bir tazelenir ----
const fm = FileManager.local();
const klasor = fm.joinPath(fm.documentsDirectory(), "kuran-widget");
if (!fm.fileExists(klasor)) fm.createDirectory(klasor, true);

async function veri(ad) {
  const yol = fm.joinPath(klasor, ad);
  const var_ = fm.fileExists(yol);
  const eski = var_ && (Date.now() - fm.modificationDate(yol).getTime()) > 30 * 864e5;
  if (!var_ || eski) {
    try {
      const metin = await new Request(ADRES + ad).loadString();
      JSON.parse(metin);
      fm.writeString(yol, metin);
    } catch (e) {
      if (!var_) throw new Error("İlk açılışta internet gerekli. İnternete bağlanıp tekrar dene.");
    }
  }
  return JSON.parse(fm.readString(yol));
}

// ---- Seçim: aynı zaman diliminde hep aynı içerik, dilim değişince yenisi ----
function dilim(simdi) {
  if (AYAR.siklik === "gun") {
    const g = new Date(simdi.getFullYear(), simdi.getMonth(), simdi.getDate());
    return { no: Math.floor(g.getTime() / 864e5), sonraki: new Date(g.getTime() + 864e5) };
  }
  const p = Math.max(15, Number(AYAR.siklik) || 60) * 60000;
  const no = Math.floor(simdi.getTime() / p);
  return { no, sonraki: new Date((no + 1) * p) };
}
function rastgele(tohum) {
  let t = (tohum * 2654435761) >>> 0;
  return function () {
    t += 0x6D2B79F5;
    let r = Math.imul(t ^ (t >>> 15), 1 | t);
    r ^= r + Math.imul(r ^ (r >>> 7), 61 | r);
    return ((r ^ (r >>> 14)) >>> 0) / 4294967296;
  };
}

function ayetParcasi(kuran, basi, s, b, e) {
  const ar = [], tr = [];
  for (let a = b; a <= e; a++) {
    const x = kuran[basi[s] + a - 1];
    ar.push(x[2] + " ﴿" + String(a).replace(/\d/g, d => "٠١٢٣٤٥٦٧٨٩"[d]) + "﴾");
    tr.push((e > b ? "(" + a + ") " : "") + x[3]);
  }
  return {
    tip: "ayet", ar: ar.join(" "), tr: tr.join(" "),
    ref: SURELER[s] + " Sûresi, " + (e > b ? b + "-" + e + ". âyetler" : b + ". âyet"),
    kisa: SURELER[s] + " " + s + ":" + (e > b ? b + "-" + e : b),
  };
}

// sinir: bu boyuttaki widget'a sığacak en uzun meal (harf)
async function icerikSec(sinir, tohum) {
  const r = rastgele(tohum);
  const hadisMi = AYAR.tur === "hadis" || (AYAR.tur === "karisik" && r() < 0.5);
  if (hadisMi) {
    const h = (await veri("hadis.json")).filter(x => x.m.length <= sinir);
    const x = h[Math.floor(r() * h.length)];
    return { tip: "hadis", ar: x.ar, tr: x.m, ref: (x.k + " " + x.d).trim(), kisa: "Hadis-i Şerif", link: x.l };
  }
  const kuran = await veri("kuran.json");
  const basi = [];
  kuran.forEach((x, i) => { if (basi[x[0]] === undefined) basi[x[0]] = i; });
  const uz = (s, b, e) => { let n = 0; for (let a = b; a <= e; a++) n += kuran[basi[s] + a - 1][3].length; return n; };
  let aday;
  if (AYAR.kaynak === "tum") aday = kuran.filter(x => x[3].length <= sinir).map(x => [x[0], x[1], x[1]]);
  else aday = (await veri("secme.json")).filter(x => uz(x[0], x[1], x[2]) <= sinir);
  if (!aday.length) aday = [[94, 5, 6]];
  const [s, b, e] = aday[Math.floor(r() * aday.length)];
  return ayetParcasi(kuran, basi, s, b, e);
}

// ---- Görünüm ----
const RENK = AYAR => AYAR.tema === "acik"
  ? { arka: new Color("#F6EFDC"), yazi: new Color("#1F2A24"), altin: new Color("#8A6A10") }
  : { arka: new Color("#0F3D2E"), yazi: new Color("#F6EFDC"), altin: new Color("#D9B43A") };

const SINIR = { small: 110, medium: 230, large: 560, extraLarge: 700, accessoryRectangular: 75, accessoryInline: 45, accessoryCircular: 0 };

async function widgetYap(aile, simdi) {
  const d = dilim(simdi);
  let sinir = SINIR[aile] || 230;
  if (AYAR.arapca && (aile === "medium" || aile === "large")) sinir = Math.round(sinir * 0.72);  // Arapçaya yer kalsın
  const o = await icerikSec(sinir, d.no * 7 + (aile.length || 1));
  const w = new ListWidget();
  w.refreshAfterDate = d.sonraki;
  if (aile === "accessoryInline") {
    w.addText((o.tip === "hadis" ? "" : "📖 ") + o.tr);
    return { w, o };
  }
  if (aile === "accessoryRectangular") {
    const t = w.addText(o.tr);
    t.font = Font.systemFont(13); t.minimumScaleFactor = 0.6; t.lineLimit = 3;
    const k = w.addText(o.tip === "hadis" ? "Hadis-i Şerif" : o.kisa);
    k.font = Font.boldSystemFont(10); k.textOpacity = 0.7; k.lineLimit = 1;
    return { w, o };
  }
  const R = RENK(AYAR);
  const g = new LinearGradient();
  g.colors = AYAR.tema === "acik" ? [new Color("#FBF7EC"), new Color("#EFE5CC")] : [new Color("#145240"), new Color("#0B2E22")];
  g.locations = [0, 1];
  w.backgroundGradient = g;
  w.setPadding(12, 14, 10, 14);

  const ust = w.addStack();
  ust.layoutHorizontally();
  const b = ust.addText(o.tip === "hadis" ? "Hadis-i Şerif" : "Kur'an-ı Kerim");
  b.font = Font.boldSystemFont(aile === "small" ? 10 : 12); b.textColor = R.altin;
  ust.addSpacer();
  if (aile !== "small" && o.tip === "ayet") { const k = ust.addText(o.kisa); k.font = Font.systemFont(11); k.textColor = R.altin; }
  w.addSpacer(4);

  const arGoster = AYAR.arapca && o.tip === "ayet" && o.ar && aile !== "small";
  if (arGoster) {
    const a = w.addText(o.ar);
    a.font = new Font("GeezaPro", aile === "medium" ? 17 : 22);
    a.textColor = R.yazi; a.centerAlignText(); a.minimumScaleFactor = 0.45;
    a.lineLimit = aile === "medium" ? 2 : 5;
    w.addSpacer(4);
  }
  const t = w.addText(o.tr);
  t.font = Font.systemFont(aile === "small" ? 13 : aile === "medium" ? 14 : 17);
  t.textColor = R.yazi; t.centerAlignText(); t.minimumScaleFactor = 0.5;
  w.addSpacer();
  const alt = w.addText(o.ref);
  alt.font = Font.systemFont(9); alt.textColor = R.altin; alt.rightAlignText(); alt.lineLimit = 1; alt.minimumScaleFactor = 0.7;
  return { w, o };
}

// Uygulamada açılınca (widget'a dokununca): tam metin + kaynaklar
function sayfa(o) {
  const es = s => String(s || "").replace(/[&<>]/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;" }[c]));
  return `<!doctype html><meta name=viewport content="width=device-width,initial-scale=1"><style>
  body{margin:0;background:#0F3D2E;color:#F6EFDC;font:17px/1.55 -apple-system,sans-serif;padding:22px 18px 40px}
  .k{background:#F6EFDC;color:#1F2A24;border-radius:18px;padding:18px;border:1px solid #C9A22788}
  .t{color:#8A6A10;font-weight:700;font-size:14px}.ar{direction:rtl;text-align:center;font-size:25px;line-height:2;margin:10px 0}
  .tr{text-align:center;font-size:18px}.r{color:#8A6A10;text-align:right;font-size:13px;margin-top:10px}
  h3{color:#C9A227;font-size:14px;margin:26px 4px 6px}p{font-size:13px;color:#9FB8AC;margin:4px}a{color:#C9A227}</style>
  <div class=k><div class=t>${o.tip === "hadis" ? "Hadis-i Şerif" : "Kur'an-ı Kerim"}</div>
  ${o.ar ? `<div class=ar>${es(o.ar)}</div>` : ""}<div class=tr>${es(o.tr)}</div><div class=r>${es(o.ref)}</div></div>
  <h3>Kaynaklar</h3>
  <p>Meal: Türkçe Meal – Dr. Ali Özek ve arkadaşları (sürüm 1.0.0), <a href="https://quranenc.com/tr/browse/turkish_shahin">QuranEnc.com</a></p>
  <p>Hadisler: Tercüme Edilmiş Nebevî Hadisler Ansiklopedisi (Türkçe, sürüm 1.71.0), <a href="https://hadeethenc.com/tr">HadeethEnc.com</a></p>
  <p>Metinler kaynaktaki gibi, hiç değiştirilmeden gösterilir. Kur'an Widget — ücretsiz, reklamsız.</p>`;
}

// ---- Çalıştır ----
parametreUygula(args.widgetParameter);
try {
  if (config.runsInWidget || config.runsInAccessoryWidget) {
    const { w } = await widgetYap(config.widgetFamily || "medium", new Date());
    Script.setWidget(w);
  } else {
    const { o } = await widgetYap("large", new Date());
    await WebView.loadHTML(sayfa(o), null, null, true);
  }
} catch (e) {
  const w = new ListWidget();
  w.backgroundColor = new Color("#0F3D2E");
  const t = w.addText("Kur'an Widget: " + e.message);
  t.textColor = Color.white(); t.font = Font.systemFont(12);
  Script.setWidget(w);
  if (!config.runsInWidget) await w.presentMedium();
}
Script.complete();
